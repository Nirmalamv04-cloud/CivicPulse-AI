package com.civicpulse.assignment.dto;

import com.civicpulse.complaint.dto.DepartmentRef;
import com.civicpulse.complaint.dto.UserRef;
import java.time.Instant;

public record AssignmentResponse(
        Long id,
        Long complaintId,
        DepartmentRef department,
        UserRef officer,
        UserRef assignedBy,
        Instant assignedAt,
        Instant unassignedAt,
        boolean active,
        String remarks) {
}
