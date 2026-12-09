package com.civicpulse.verification.dto;

import com.civicpulse.complaint.dto.UserRef;
import com.civicpulse.verification.enums.EvidenceReviewStatus;
import java.time.Instant;

public record EvidenceResponse(
        Long id,
        Long complaintId,
        UserRef uploadedBy,
        String originalName,
        String contentType,
        long sizeBytes,
        String downloadUrl,
        String description,
        EvidenceReviewStatus reviewStatus,
        UserRef reviewedBy,
        Instant reviewedAt,
        String reviewRemarks,
        Instant createdAt) {
}
