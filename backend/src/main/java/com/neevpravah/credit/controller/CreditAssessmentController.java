package com.neevpravah.credit.controller;

import com.neevpravah.auth.security.FirebasePrincipal;
import com.neevpravah.credit.dto.BankAssessmentResponse;
import com.neevpravah.credit.dto.UserAssessmentResponse;
import com.neevpravah.credit.service.UnderwritingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class CreditAssessmentController {

    private final UnderwritingService underwritingService;

    public CreditAssessmentController(UnderwritingService underwritingService) {
        this.underwritingService = underwritingService;
    }

    /**
     * USER-FACING ENDPOINT:
     * Returns credit eligibility and qualitative band.
     * The actual numerical trust score is STRICTLY HIDDEN from the applicant.
     */
    @GetMapping("/credit/my-eligibility")
    public ResponseEntity<UserAssessmentResponse> getMyEligibility(
            @AuthenticationPrincipal FirebasePrincipal principal
    ) {
        return ResponseEntity.ok(underwritingService.getUserEligibility(principal.uid()));
    }

    /**
     * Re-runs the underwriting engine for the applicant.
     * Returns masked user eligibility response.
     */
    @PostMapping("/credit/evaluate")
    public ResponseEntity<UserAssessmentResponse> evaluate(
            @AuthenticationPrincipal FirebasePrincipal principal
    ) {
        underwritingService.evaluateUser(principal.uid());
        return ResponseEntity.ok(underwritingService.getUserEligibility(principal.uid()));
    }

    /**
     * BANK / INSTITUTION ENDPOINT:
     * Returns complete underwriting profile: exact trust score (300-900),
     * sub-scores for FD, bank discipline, and nominee, plus audit logs.
     * Accessible by lenders/bank personnel.
     */
    @GetMapping("/bank/assessments/{userId}")
    public ResponseEntity<BankAssessmentResponse> getBankAssessment(
            @PathVariable UUID userId
    ) {
        return ResponseEntity.ok(underwritingService.getBankAssessment(userId));
    }
}
