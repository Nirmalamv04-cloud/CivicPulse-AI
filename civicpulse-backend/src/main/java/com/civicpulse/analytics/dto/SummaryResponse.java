package com.civicpulse.analytics.dto;

import com.civicpulse.complaint.enums.ComplaintStatus;
import java.util.Map;

/** pending = SUBMITTED, UNDER_REVIEW, ASSIGNED, IN_PROGRESS, REOPENED; resolved = RESOLVED + CLOSED. */
public record SummaryResponse(
        long total,
        long pending,
        long resolved,
        long rejected,
        Map<ComplaintStatus, Long> byStatus) {
}
