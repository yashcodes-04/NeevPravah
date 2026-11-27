package com.neevpravah.credit.service;

import com.neevpravah.credit.model.BankHistoryRecord;
import com.neevpravah.credit.model.FixedDepositRecord;
import com.neevpravah.credit.model.NomineeProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TrustScoringEngineTest {

    private TrustScoringEngine scoringEngine;
    private CreditLimitService limitService;

    @BeforeEach
    void setUp() {
        scoringEngine = new TrustScoringEngine();
        limitService = new CreditLimitService();
    }

    @Test
    @DisplayName("High FD and verified parent guarantor should produce Excellent score and high loan limit")
    void testPrimeBorrowerWithFdAndNominee() {
        // Active FD of ₹ 2,00,000 with 24 months tenor
        FixedDepositRecord fd = new FixedDepositRecord();
        fd.setPrincipalAmount(BigDecimal.valueOf(200000.0));
        fd.setTenureMonths(24);
        fd.setActive(true);
        fd.setPrematurelyClosed(false);

        // Healthy bank account with ₹ 40,000 AMB and 0 bounces
        BankHistoryRecord bank = new BankHistoryRecord();
        bank.setAvgMonthlyBalance(BigDecimal.valueOf(40000.0));
        bank.setMonthlyInflow(BigDecimal.valueOf(60000.0));
        bank.setMonthlyOutflow(BigDecimal.valueOf(25000.0));
        bank.setBouncesLast6m(0);
        bank.setSalaryCredits(true);

        // Verified parent nominee who is a co-guarantor
        NomineeProfile nominee = new NomineeProfile();
        nominee.setFullName("Ramesh Sharma");
        nominee.setRelationship("FATHER");
        nominee.setKycVerified(true);
        nominee.setCoGuarantor(true);
        nominee.setMonthlyIncome(BigDecimal.valueOf(50000.0));

        TrustScoringEngine.SubScores subScores = scoringEngine.computeScores(List.of(fd), bank, List.of(nominee));

        assertTrue(subScores.compositeTrustScore() >= 750, "Trust score should be in prime tier (>=750)");
        assertEquals("EXCELLENT", subScores.qualitativeBand());
        assertEquals("LOW", subScores.riskTier());

        CreditLimitService.LimitResult limit = limitService.calculateCreditLimit(
                subScores.compositeTrustScore(),
                List.of(fd),
                bank,
                List.of(nominee)
        );

        // 90% of 200,000 is 180,000
        assertEquals(BigDecimal.valueOf(180000.0).setScale(2), limit.collateralFdLimit());
        assertTrue(limit.finalRecommendedAmount().compareTo(BigDecimal.valueOf(180000.0)) >= 0,
                "Final loan limit must be at least the collateral limit");
    }

    @Test
    @DisplayName("Borrower with multiple bounces and unverified nominee gets lower score and restricted credit")
    void testRiskyBorrowerWithBounces() {
        BankHistoryRecord bank = new BankHistoryRecord();
        bank.setAvgMonthlyBalance(BigDecimal.valueOf(5000.0));
        bank.setMonthlyInflow(BigDecimal.valueOf(15000.0));
        bank.setMonthlyOutflow(BigDecimal.valueOf(14000.0));
        bank.setBouncesLast6m(3); // 3 bounces!
        bank.setSalaryCredits(false);

        TrustScoringEngine.SubScores subScores = scoringEngine.computeScores(List.of(), bank, List.of());

        assertTrue(subScores.compositeTrustScore() < 550, "Trust score should drop due to payment bounces");
        assertEquals("NEEDS_IMPROVEMENT", subScores.qualitativeBand());
        assertEquals("HIGH", subScores.riskTier());

        CreditLimitService.LimitResult limit = limitService.calculateCreditLimit(
                subScores.compositeTrustScore(),
                List.of(),
                bank,
                List.of()
        );

        assertTrue(limit.finalRecommendedAmount().compareTo(BigDecimal.valueOf(25000.0)) <= 0,
                "High-risk profile should be restricted to minimal micro-credit cap");
    }
}
