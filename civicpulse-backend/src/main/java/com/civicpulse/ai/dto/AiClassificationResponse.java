package com.civicpulse.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response of /api/v1/classify. One call yields category, priority and department recommendation.
 * category is one of ROAD_DAMAGE, GARBAGE, WATER_SUPPLY, DRAINAGE, STREETLIGHT, SANITATION, OTHER;
 * priority one of LOW, MEDIUM, HIGH, CRITICAL; department_code a department code; confidence 0..1.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiClassificationResponse(
        String category,
        String priority,
        @JsonProperty("department_code") String departmentCode,
        Double confidence,
        @JsonProperty("model_version") String modelVersion) {
}
