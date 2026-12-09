package com.civicpulse.ai.dto;

import java.util.List;

/** POST {AI_BASE_URL}/api/v1/duplicates */
public record AiDuplicateRequest(AiComplaintPayload complaint, List<AiComplaintPayload> candidates) {
}
