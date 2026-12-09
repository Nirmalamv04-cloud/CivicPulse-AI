package com.civicpulse.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** POST {AI_BASE_URL}/api/v1/classify */
public record AiClassificationRequest(
        @JsonProperty("complaint_id") Long complaintId,
        String title,
        String description,
        double latitude,
        double longitude) {
}
