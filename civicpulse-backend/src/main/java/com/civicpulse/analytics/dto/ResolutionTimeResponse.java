package com.civicpulse.analytics.dto;

import java.util.List;

public record ResolutionTimeResponse(
        long resolvedCount,
        double averageHours,
        double minHours,
        double maxHours,
        List<CategoryAverage> byCategory) {

    public record CategoryAverage(String category, long resolvedCount, double averageHours) {
    }
}
