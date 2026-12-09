package com.civicpulse.complaint.dto;

import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.enums.Priority;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ComplaintResponse(
        Long id,
        String complaintNumber,
        String title,
        String description,
        Category category,
        Priority priority,
        ComplaintStatus status,
        BigDecimal latitude,
        BigDecimal longitude,
        String addressText,
        UserRef citizen,
        DepartmentRef department,
        UserRef officer,
        Long duplicateOfId,
        int reopenCount,
        Instant resolvedAt,
        Instant closedAt,
        Instant createdAt,
        Instant updatedAt,
        List<AttachmentResponse> attachments) {
}
