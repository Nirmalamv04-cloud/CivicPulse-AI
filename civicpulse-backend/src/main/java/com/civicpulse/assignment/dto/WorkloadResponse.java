package com.civicpulse.assignment.dto;

import com.civicpulse.complaint.enums.ComplaintStatus;
import java.util.List;
import java.util.Map;

public record WorkloadResponse(
        Long departmentId,
        String departmentName,
        long totalComplaints,
        long openComplaints,
        Map<ComplaintStatus, Long> byStatus,
        List<OfficerWorkload> officers) {

    public record OfficerWorkload(Long officerId, String officerName, long openComplaints) {
    }
}
