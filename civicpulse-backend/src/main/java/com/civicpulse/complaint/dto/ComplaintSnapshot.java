package com.civicpulse.complaint.dto;

import com.civicpulse.complaint.enums.Category;
import java.time.Instant;

/** Lightweight, detached view of a complaint for other modules (AI) so they never touch entities. */
public record ComplaintSnapshot(
        Long id,
        String title,
        String description,
        double latitude,
        double longitude,
        Category category,
        Instant createdAt) {
}
