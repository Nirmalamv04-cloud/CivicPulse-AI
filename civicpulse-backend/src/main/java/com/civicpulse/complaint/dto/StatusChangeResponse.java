package com.civicpulse.complaint.dto;

import com.civicpulse.complaint.enums.ComplaintStatus;
import java.time.Instant;

public record StatusChangeResponse(
        Long complaintId,
        ComplaintStatus previousStatus,
        ComplaintStatus newStatus,
        Instant changedAt,
        String remarks) {
}
