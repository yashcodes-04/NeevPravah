package com.neevpravah.credit.service;

import com.neevpravah.credit.model.BankHistoryRecord;
import com.neevpravah.credit.model.FixedDepositRecord;
import com.neevpravah.credit.model.NomineeProfile;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class TrustScoringEngine {

    public record SubScores(
            BigDecimal fdScore,
            BigDecimal bankDisciplineScore,
            BigDecimal nomineeScore,
            int compositeTrustScore,
            String qualitativeBand,
            String riskTier
    ) {}

    /**
     * Computes the complete composite trust score between 300 and 900.
     */
    public SubScores computeScores(
            List<FixedDepositRecord> fds,
            BankHistoryRecord bankHistory,
            List<NomineeProfile> nominees
    ) {
        BigDecimal fdScore = calculateFdScore(fds);
        BigDecimal bankScore = calculateBankScore(bankHistory);
        BigDecimal nomineeScore = calculateNomineeScore(nominees);

        // Weighted sum (FD 35%, Bank 40%, Nominee 25%)
        BigDecimal weightedSum = fdScore.multiply(BigDecimal.valueOf(0.35))
                .add(bankScore.multiply(BigDecimal.valueOf(0.40)))
                .add(nomineeScore.multiply(BigDecimal.valueOf(0.25)));

        // Scale to 300 - 900 (span = 600 points)
        // Score = 300 + (weightedSum / 100 * 600) = 300 + (weightedSum * 6.0)
        int rawScore = 300 + weightedSum.multiply(BigDecimal.valueOf(6.0)).intValue();
        int trustScore = Math.min(900, Math.max(300, rawScore));

        String qualitativeBand;
        String riskTier;

        if (trustScore >= 750) {
            qualitativeBand = "EXCELLENT";
            riskTier = "LOW";
        } else if (trustScore >= 650) {
            qualitativeBand = "STRONG";
            riskTier = "LOW";
        } else if (trustScore >= 550) {
            qualitativeBand = "GOOD";
            riskTier = "MODERATE";
        } else {
            qualitativeBand = "NEEDS_IMPROVEMENT";
            riskTier = "HIGH";
        }

        return new SubScores(
                fdScore.setScale(2, RoundingMode.HALF_UP),
                bankScore.setScale(2, RoundingMode.HALF_UP),
                nomineeScore.setScale(2, RoundingMode.HALF_UP),
                trustScore,
                qualitativeBand,
                riskTier
        );
    }

    /**
     * Fixed Deposit Factor (0 - 100 points)
     * - Volume of active FDs
     * - Tenor maturity & discipline
     * - Penalty for premature breaking
     */
    public BigDecimal calculateFdScore(List<FixedDepositRecord> fds) {
        if (fds == null || fds.isEmpty()) {
            return BigDecimal.valueOf(10.0); // Baseline token score
        }

        BigDecimal activeFdSum = BigDecimal.ZERO;
        int longTenureCount = 0;
        int prematureCount = 0;

        for (FixedDepositRecord fd : fds) {
            if (fd.isActive()) {
                activeFdSum = activeFdSum.add(fd.getPrincipalAmount());
            }
            if (fd.getTenureMonths() != null && fd.getTenureMonths() >= 12) {
                longTenureCount++;
            }
            if (fd.isPrematurelyClosed()) {
                prematureCount++;
            }
        }

        // Amount score: up to 60 points for active FDs (reaches max at ₹ 2,00,000)
        double amountScore = Math.min(60.0, (activeFdSum.doubleValue() / 200000.0) * 60.0);

        // Tenor bonus: up to 25 points
        double tenorScore = Math.min(25.0, longTenureCount * 12.5);

        // Regular savings bonus: 15 points
        double stabilityBonus = 15.0;

        // Premature penalty: -15 points each
        double penalty = prematureCount * 15.0;

        double total = Math.max(0.0, Math.min(100.0, amountScore + tenorScore + stabilityBonus - penalty));
        return BigDecimal.valueOf(total);
    }

    /**
     * Bank History & Discipline Factor (0 - 100 points)
     * - Average Monthly Balance (AMB)
     * - Net Inflow / Salary stability
     * - Zero Bounces = High Trust; Each bounce incurs heavy penalty
     */
    public BigDecimal calculateBankScore(BankHistoryRecord history) {
        if (history == null) {
            return BigDecimal.valueOf(15.0); // Default baseline if no statement attached
        }

        // 1. Balance score: up to 35 points (reaches max at ₹ 50,000 AMB)
        double balanceScore = Math.min(35.0, (history.getAvgMonthlyBalance().doubleValue() / 50000.0) * 35.0);

        // 2. Net Cashflow (Inflow - Outflow): up to 30 points
        BigDecimal netFlow = history.getMonthlyInflow().subtract(history.getMonthlyOutflow());
        double cashflowScore = 0.0;
        if (netFlow.compareTo(BigDecimal.ZERO) > 0) {
            cashflowScore = Math.min(30.0, (netFlow.doubleValue() / 30000.0) * 30.0);
        }

        // 3. Salary credits bonus: 15 points
        double salaryBonus = history.isSalaryCredits() ? 15.0 : 5.0;

        // 4. Discipline (Bounces penalty): 20 points base, minus 15 per bounce
        double disciplineScore = Math.max(0.0, 20.0 - (history.getBouncesLast6m() * 15.0));

        double total = Math.max(0.0, Math.min(100.0, balanceScore + cashflowScore + salaryBonus + disciplineScore));
        return BigDecimal.valueOf(total);
    }

    /**
     * Nominee / Guardian Factor (0 - 100 points)
     * - Verified Relationship (Parents/Legal Guardian > Others)
     * - KYC verification
     * - Co-guarantor backing & active FD or income
     */
    public BigDecimal calculateNomineeScore(List<NomineeProfile> nominees) {
        if (nominees == null || nominees.isEmpty()) {
            return BigDecimal.valueOf(10.0);
        }

        double maxNomineeScore = 0.0;

        for (NomineeProfile n : nominees) {
            double current = 0.0;

            // Relationship strength: 35 points
            String rel = n.getRelationship() != null ? n.getRelationship().toUpperCase() : "";
            if (rel.contains("FATHER") || rel.contains("MOTHER") || rel.contains("PARENT")) {
                current += 35.0;
            } else if (rel.contains("GUARDIAN") || rel.contains("SPOUSE")) {
                current += 25.0;
            } else {
                current += 15.0;
            }

            // KYC Status: 25 points
            if (n.isKycVerified()) {
                current += 25.0;
            }

            // Co-guarantor willingness: 20 points
            if (n.isCoGuarantor()) {
                current += 20.0;
            }

            // Nominee financial standing (FD or income): 20 points
            if (n.isHasActiveFd() || (n.getMonthlyIncome() != null && n.getMonthlyIncome().doubleValue() > 25000.0)) {
                current += 20.0;
            }

            if (current > maxNomineeScore) {
                maxNomineeScore = current;
            }
        }

        return BigDecimal.valueOf(Math.min(100.0, maxNomineeScore));
    }
}
