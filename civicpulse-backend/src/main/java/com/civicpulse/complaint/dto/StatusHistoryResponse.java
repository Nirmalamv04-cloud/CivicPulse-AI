package com.civicpulse.complaint.dto;

import com.civicpulse.complaint.enums.ComplaintStatus;
import java.time.Instant;

public record StatusHistoryResponse(
        Long id,
        ComplaintStatus previousStatus,
        ComplaintStatus newStatus,
        UserRef changedBy,
        Instant changedAt,
        String remarks) {
}
