package com.civicpulse.complaint.dto;

import java.time.Instant;

public record AttachmentResponse(
        Long id,
        String originalName,
        String contentType,
        long sizeBytes,
        String downloadUrl,
        Instant uploadedAt) {
}
