package com.civicpulse.ai.dto;

import jakarta.validation.constraints.NotNull;

public record DuplicateReviewRequest(@NotNull DuplicateDecision decision) {
}
