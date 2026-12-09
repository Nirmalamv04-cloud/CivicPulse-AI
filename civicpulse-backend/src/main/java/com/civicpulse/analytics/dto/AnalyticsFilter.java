package com.civicpulse.analytics.dto;

import java.time.Instant;

/** Resolved filter: optional [from, toExclusive) creation window and optional department scope. */
public record AnalyticsFilter(Instant from, Instant toExclusive, Long departmentId) {
}
