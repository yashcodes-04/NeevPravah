package com.neevpravah.credit.service;

import com.neevpravah.auth.model.User;
import com.neevpravah.auth.repository.UserRepository;
import com.neevpravah.credit.dto.BankAssessmentResponse;
import com.neevpravah.credit.dto.UserAssessmentResponse;
import com.neevpravah.credit.model.BankHistoryRecord;
import com.neevpravah.credit.model.CreditAssessment;
import com.neevpravah.credit.model.FixedDepositRecord;
import com.neevpravah.credit.model.NomineeProfile;
import com.neevpravah.credit.repository.BankHistoryRepository;
import com.neevpravah.credit.repository.CreditAssessmentRepository;
import com.neevpravah.credit.repository.FixedDepositRepository;
import com.neevpravah.credit.repository.NomineeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class UnderwritingService {

    private final UserRepository userRepository;
    private final FixedDepositRepository fixedDepositRepository;
    private final BankHistoryRepository bankHistoryRepository;
    private final NomineeRepository nomineeRepository;
    private final CreditAssessmentRepository creditAssessmentRepository;
    private final TrustScoringEngine scoringEngine;
    private final CreditLimitService limitService;

    public UnderwritingService(
            UserRepository userRepository,
            FixedDepositRepository fixedDepositRepository,
            BankHistoryRepository bankHistoryRepository,
            NomineeRepository nomineeRepository,
            CreditAssessmentRepository creditAssessmentRepository,
            TrustScoringEngine scoringEngine,
            CreditLimitService limitService
    ) {
        this.userRepository = userRepository;
        this.fixedDepositRepository = fixedDepositRepository;
        this.bankHistoryRepository = bankHistoryRepository;
        this.nomineeRepository = nomineeRepository;
        this.creditAssessmentRepository = creditAssessmentRepository;
        this.scoringEngine = scoringEngine;
        this.limitService = limitService;
    }

    /**
     * Executes credit underwriting and persists assessment record.
     */
    @Transactional
    public CreditAssessment evaluateUser(String firebaseUid) {
        User user = userRepository.findByFirebaseUid(firebaseUid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));

        List<FixedDepositRecord> fds = fixedDepositRepository.findByUserId(user.getId());
        BankHistoryRecord bankHistory = bankHistoryRepository.findFirstByUserIdOrderByCreatedAtDesc(user.getId()).orElse(null);
        List<NomineeProfile> nominees = nomineeRepository.findByUserId(user.getId());

        // 1. Calculate Trust Sub-scores & Composite Score
        TrustScoringEngine.SubScores subScores = scoringEngine.computeScores(fds, bankHistory, nominees);

        // 2. Calculate Credit / Loan Limits
        CreditLimitService.LimitResult limitResult = limitService.calculateCreditLimit(
                subScores.compositeTrustScore(),
                fds,
                bankHistory,
                nominees
        );

        // 3. Formulate underwriting audit notes
        String auditNotes = String.format(
                "Evaluated with %d FDs, Bank History present: %b, Nominees count: %d. Collateral Cap: ₹%s, Unsecured Cap: ₹%s",
                fds.size(),
                bankHistory != null,
                nominees.size(),
                limitResult.collateralFdLimit(),
                limitResult.unsecuredCashflowLimit()
        );

        // 4. Save assessment
        CreditAssessment assessment = new CreditAssessment();
        assessment.setUser(user);
        assessment.setTrustScore(subScores.compositeTrustScore());
        assessment.setFdScore(subScores.fdScore());
        assessment.setBankDisciplineScore(subScores.bankDisciplineScore());
        assessment.setNomineeScore(subScores.nomineeScore());
        assessment.setQualitativeBand(subScores.qualitativeBand());
        assessment.setRiskTier(subScores.riskTier());
        assessment.setCollateralFdLimit(limitResult.collateralFdLimit());
        assessment.setUnsecuredCashflowLimit(limitResult.unsecuredCashflowLimit());
        assessment.setEligibleLoanAmount(limitResult.finalRecommendedAmount());
        assessment.setAssessmentNotes(auditNotes);

        return creditAssessmentRepository.save(assessment);
    }

    /**
     * Returns Masked response for the Applicant (Score hidden, credit limit shown).
     */
    @Transactional(readOnly = true)
    public UserAssessmentResponse getUserEligibility(String firebaseUid) {
        User user = userRepository.findByFirebaseUid(firebaseUid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));

        CreditAssessment latest = creditAssessmentRepository.findFirstByUserIdOrderByCreatedAtDesc(user.getId())
                .orElseGet(() -> evaluateUser(firebaseUid));

        List<String> tips = buildImprovementTips(latest);

        return new UserAssessmentResponse(
                latest.getEligibleLoanAmount(),
                latest.getQualitativeBand(),
                latest.getEligibleLoanAmount().compareTo(BigDecimal.ZERO) > 0 ? "APPROVED" : "IN_REVIEW",
                tips,
                latest.getCreatedAt()
        );
    }

    /**
     * Returns Full Institutional view for Banks / Lenders.
     */
    @Transactional(readOnly = true)
    public BankAssessmentResponse getBankAssessment(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Applicant not found."));

        CreditAssessment assessment = creditAssessmentRepository.findFirstByUserIdOrderByCreatedAtDesc(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No assessment generated for this applicant yet."));

        return new BankAssessmentResponse(
                assessment.getId(),
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                assessment.getTrustScore(),
                assessment.getFdScore(),
                assessment.getBankDisciplineScore(),
                assessment.getNomineeScore(),
                assessment.getQualitativeBand(),
                assessment.getRiskTier(),
                assessment.getEligibleLoanAmount(),
                assessment.getCollateralFdLimit(),
                assessment.getUnsecuredCashflowLimit(),
                assessment.getAssessmentNotes(),
                assessment.getCreatedAt()
        );
    }

    private List<String> buildImprovementTips(CreditAssessment assessment) {
        List<String> tips = new ArrayList<>();
        if ("EXCELLENT".equals(assessment.getQualitativeBand())) {
            tips.add("Your profile qualifies for top-tier interest rates and maximum credit limits.");
        } else {
            tips.add("Adding active Fixed Deposits increases your collateral-backed loan limit up to 90%.");
            tips.add("Maintaining a healthy monthly balance and avoiding payment bounces enhances your credit standing.");
            tips.add("Having a parent or guardian verify as co-guarantor unlocks higher unsecured limits.");
        }
        return tips;
    }
}
