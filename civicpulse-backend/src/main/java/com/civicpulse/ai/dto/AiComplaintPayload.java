package com.civicpulse.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AiComplaintPayload(
        Long id,
        String title,
        String description,
        double latitude,
        double longitude,
        @JsonProperty("created_at") String createdAt) {
}
