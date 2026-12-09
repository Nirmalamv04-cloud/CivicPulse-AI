package com.civicpulse.complaint.dto;

import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.enums.Priority;
import java.math.BigDecimal;
import java.time.Instant;

public record ComplaintSummaryResponse(
        Long id,
        String complaintNumber,
        String title,
        Category category,
        Priority priority,
        ComplaintStatus status,
        BigDecimal latitude,
        BigDecimal longitude,
        DepartmentRef department,
        UserRef officer,
        Instant createdAt) {
}
