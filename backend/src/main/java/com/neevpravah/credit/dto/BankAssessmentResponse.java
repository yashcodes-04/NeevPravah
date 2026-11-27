package com.neevpravah.credit.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Institutional / Bank-facing response:
 * - Full numerical Trust Score (300 - 900)
 * - Individual sub-scores for FD, Banking History, and Nominee
 * - Complete risk tiering, collateral limits, and underwriting notes
 */
public record BankAssessmentResponse(
        UUID assessmentId,
        UUID applicantId,
        String applicantName,
        String applicantEmail,
        int trustScore, // 300 to 900
        BigDecimal fdScore, // 0 to 100
        BigDecimal bankDisciplineScore, // 0 to 100
        BigDecimal nomineeScore, // 0 to 100
        String qualitativeBand,
        String riskTier,
        BigDecimal eligibleLoanAmount,
        BigDecimal collateralFdLimit,
        BigDecimal unsecuredCashflowLimit,
        String assessmentNotes,
        OffsetDateTime evaluatedAt
) {}
