package com.civicpulse.verification.dto;

import java.time.Instant;

public record FeedbackResponse(
        Long id,
        Long complaintId,
        int rating,
        String comment,
        boolean satisfied,
        Instant createdAt,
        Instant updatedAt) {
}
