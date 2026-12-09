package com.civicpulse.verification.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** remarks are mandatory when rejecting. */
public record EvidenceReviewRequest(
        @NotNull EvidenceDecision decision,
        @Size(max = 1000) String remarks) {
}
