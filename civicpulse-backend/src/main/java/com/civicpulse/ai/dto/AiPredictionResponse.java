package com.civicpulse.ai.dto;

import com.civicpulse.ai.enums.AiPredictionStatus;
import com.civicpulse.ai.enums.AiReviewStatus;
import com.civicpulse.complaint.dto.DepartmentRef;
import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.Priority;
import java.math.BigDecimal;
import java.time.Instant;

public record AiPredictionResponse(
        Long id,
        Long complaintId,
        AiPredictionStatus status,
        Category predictedCategory,
        Priority predictedPriority,
        DepartmentRef recommendedDepartment,
        BigDecimal confidence,
        String modelVersion,
        String failureReason,
        AiReviewStatus reviewStatus,
        Category correctedCategory,
        Priority correctedPriority,
        DepartmentRef correctedDepartment,
        Instant reviewedAt,
        String reviewNotes,
        Instant createdAt) {
}
