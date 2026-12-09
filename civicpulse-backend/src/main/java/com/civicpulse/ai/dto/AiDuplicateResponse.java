package com.civicpulse.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AiDuplicateResponse(List<Match> matches) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Match(@JsonProperty("complaint_id") Long complaintId, Double similarity) {
    }
}
