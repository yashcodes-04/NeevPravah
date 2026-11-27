package com.neevpravah.credit.service;

import com.neevpravah.credit.model.BankHistoryRecord;
import com.neevpravah.credit.model.FixedDepositRecord;
import com.neevpravah.credit.model.NomineeProfile;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class CreditLimitService {

    public record LimitResult(
            BigDecimal collateralFdLimit,
            BigDecimal unsecuredCashflowLimit,
            BigDecimal finalRecommendedAmount
    ) {}

    /**
     * Determines eligible loan amount using dual-cap underwriting:
     * 1. Collateral Cap: 90% of active unencumbered FDs
     * 2. Cashflow Cap: Monthly disposable income * multiplier based on Trust Score * Nominee guarantor factor
     * 3. Final recommendation = Max(Collateral Cap, Cashflow Cap) bounded by risk limits
     */
    public LimitResult calculateCreditLimit(
            int trustScore,
            List<FixedDepositRecord> fds,
            BankHistoryRecord bankHistory,
            List<NomineeProfile> nominees
    ) {
        // 1. Calculate Collateral FD Limit (90% LTV of active, un-encumbered FDs)
        BigDecimal activeUnencumberedFd = BigDecimal.ZERO;
        if (fds != null) {
            for (FixedDepositRecord fd : fds) {
                if (fd.isActive() && !fd.isLienMarked() && !fd.isPrematurelyClosed()) {
                    activeUnencumberedFd = activeUnencumberedFd.add(fd.getPrincipalAmount());
                }
            }
        }
        BigDecimal collateralFdLimit = activeUnencumberedFd.multiply(BigDecimal.valueOf(0.90))
                .setScale(2, RoundingMode.HALF_UP);

        // 2. Calculate Unsecured Cashflow Limit
        BigDecimal monthlyDisposableIncome = BigDecimal.ZERO;
        if (bankHistory != null) {
            BigDecimal net = bankHistory.getMonthlyInflow().subtract(bankHistory.getMonthlyOutflow());
            if (net.compareTo(BigDecimal.ZERO) > 0) {
                monthlyDisposableIncome = net;
            } else {
                // If outflow >= inflow, use 30% of average balance as conservative monthly capacity
                monthlyDisposableIncome = bankHistory.getAvgMonthlyBalance().multiply(BigDecimal.valueOf(0.30));
            }
        }

        // Multiplier based on Trust Score (10x to 30x monthly capacity)
        double scoreMultiplier;
        if (trustScore >= 750) {
            scoreMultiplier = 24.0; // 2 years disposable income
        } else if (trustScore >= 650) {
            scoreMultiplier = 18.0;
        } else if (trustScore >= 550) {
            scoreMultiplier = 12.0;
        } else {
            scoreMultiplier = 4.0;
        }

        // Nominee Co-guarantor boost (1.25x boost if parents/guardian co-sign)
        boolean hasGuarantor = nominees != null && nominees.stream().anyMatch(NomineeProfile::isCoGuarantor);
        double guarantorBoost = hasGuarantor ? 1.25 : 1.0;

        BigDecimal rawCashflowLimit = monthlyDisposableIncome
                .multiply(BigDecimal.valueOf(scoreMultiplier * guarantorBoost))
                .setScale(2, RoundingMode.HALF_UP);

        // Cap unsecured lending based on risk tier
        BigDecimal maxUnsecuredCap;
        if (trustScore >= 750) {
            maxUnsecuredCap = BigDecimal.valueOf(500000.0); // ₹ 5,00,000
        } else if (trustScore >= 650) {
            maxUnsecuredCap = BigDecimal.valueOf(250000.0); // ₹ 2,50,000
        } else if (trustScore >= 550) {
            maxUnsecuredCap = BigDecimal.valueOf(100000.0); // ₹ 1,00,000
        } else {
            maxUnsecuredCap = BigDecimal.valueOf(25000.0); // ₹ 25,000 micro-limit
        }

        BigDecimal unsecuredCashflowLimit = rawCashflowLimit.min(maxUnsecuredCap);

        // 3. Final Recommended Amount:
        // Users can always borrow at least against their verified FDs (up to 90%),
        // or their cashflow capacity, whichever is higher, subject to sound underwriting.
        BigDecimal finalAmount = collateralFdLimit.max(unsecuredCashflowLimit);

        // Round to nearest 500 for clean sanction amounts
        BigDecimal roundedFinalAmount = roundToNearest(finalAmount, 500);

        return new LimitResult(
                collateralFdLimit,
                unsecuredCashflowLimit,
                roundedFinalAmount
        );
    }

    private BigDecimal roundToNearest(BigDecimal amount, int step) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        double val = amount.doubleValue();
        double rounded = Math.round(val / step) * step;
        return BigDecimal.valueOf(rounded).setScale(2, RoundingMode.HALF_UP);
    }
}
