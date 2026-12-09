package com.civicpulse.ai.dto;

import com.civicpulse.ai.enums.DuplicateReviewStatus;
import com.civicpulse.complaint.enums.ComplaintStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record DuplicateLinkResponse(
        Long id,
        Long complaintId,
        Candidate candidate,
        BigDecimal similarityScore,
        DuplicateReviewStatus reviewStatus,
        Instant createdAt) {

    public record Candidate(Long id, String complaintNumber, String title, ComplaintStatus status) {
    }
}
