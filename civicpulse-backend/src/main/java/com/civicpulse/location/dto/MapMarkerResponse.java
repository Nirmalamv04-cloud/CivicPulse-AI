package com.civicpulse.location.dto;

import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.enums.Priority;
import java.math.BigDecimal;

/** Minimal payload for rendering one pin on the React map. */
public record MapMarkerResponse(
        Long id,
        String complaintNumber,
        String title,
        BigDecimal latitude,
        BigDecimal longitude,
        Category category,
        Priority priority,
        ComplaintStatus status) {
}
