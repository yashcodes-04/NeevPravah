package com.neevpravah.credit.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentResponse(
        UUID id,
        String documentType,
        String fileName,
        String fileUrl,
        String verificationStatus,
        String rejectionReason,
        String extractedMetadata,
        OffsetDateTime createdAt
) {}
