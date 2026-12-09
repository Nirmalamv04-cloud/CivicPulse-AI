package com.civicpulse.analytics.dto;

public enum Granularity {
    DAY("%Y-%m-%d"),
    WEEK("%x-W%v"),
    MONTH("%Y-%m");

    private final String mysqlFormat;

    Granularity(String mysqlFormat) {
        this.mysqlFormat = mysqlFormat;
    }

    /** Fixed, enum-controlled DATE_FORMAT pattern (never user input). */
    public String mysqlFormat() {
        return mysqlFormat;
    }
}
