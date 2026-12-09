package com.civicpulse.complaint.enums;

import java.util.EnumSet;
import java.util.Set;

public enum ComplaintStatus {
    SUBMITTED,
    UNDER_REVIEW,
    ASSIGNED,
    IN_PROGRESS,
    RESOLVED,
    CLOSED,
    REJECTED,
    REOPENED;

    /** Statuses in which a complaint still needs work ("pending" in analytics, "workload" for departments). */
    public static final Set<ComplaintStatus> OPEN = EnumSet.of(SUBMITTED, UNDER_REVIEW, ASSIGNED, IN_PROGRESS, REOPENED);

    public boolean isOpen() {
        return OPEN.contains(this);
    }
}
