package com.neevpravah.credit.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * User-facing response:
 * - Numerical Trust Score is STRICTLY MASKED / HIDDEN.
 * - Only qualitative band, approved credit limit, and constructive advice are visible.
 */
public record UserAssessmentResponse(
        BigDecimal eligibleLoanAmount,
        String qualitativeBand, // 'EXCELLENT', 'STRONG', 'GOOD', 'NEEDS_IMPROVEMENT'
        String status, // 'APPROVED', 'ELIGIBLE', 'IN_REVIEW'
        List<String> recommendations,
        OffsetDateTime evaluatedAt
) {}
