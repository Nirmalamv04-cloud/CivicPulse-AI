package com.civicpulse.ai.dto;

import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.Priority;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** ACCEPT / REJECT need only the decision; CORRECT needs at least one of category, priority, departmentId. */
public record AiReviewRequest(
        @NotNull AiReviewDecision decision,
        Category category,
        Priority priority,
        Long departmentId,
        @Size(max = 1000) String notes) {
}
