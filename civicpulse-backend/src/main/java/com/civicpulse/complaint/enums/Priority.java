package com.civicpulse.complaint.enums;

import java.util.Locale;

public enum Priority {
    LOW(1),
    MEDIUM(2),
    HIGH(3),
    CRITICAL(4);

    private final int rank;

    Priority(int rank) {
        this.rank = rank;
    }

    /** Sortable rank (LOW=1 ... CRITICAL=4), stored in complaints.priority_rank. */
    public int getRank() {
        return rank;
    }

    public static Priority fromAi(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
