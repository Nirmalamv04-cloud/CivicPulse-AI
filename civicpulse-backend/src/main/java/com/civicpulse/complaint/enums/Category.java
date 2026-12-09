package com.civicpulse.complaint.enums;

import java.util.Locale;

public enum Category {
    ROAD_DAMAGE,
    GARBAGE,
    WATER_SUPPLY,
    DRAINAGE,
    STREETLIGHT,
    SANITATION,
    OTHER;

    /** Lenient parse of a value coming from the AI service; unknown values yield null. */
    public static Category fromAi(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace(' ', '_'));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
