package com.civicpulse.ai.service;

import com.civicpulse.ai.dto.AiPredictionResponse;
import com.civicpulse.ai.dto.DuplicateLinkResponse;
import com.civicpulse.ai.entity.AiPrediction;
import com.civicpulse.ai.entity.ComplaintDuplicateLink;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.mapper.ComplaintMapper;

/** Entity -> DTO mapping for the AI module. Call inside a transaction. */
final class AiMapper {

    private AiMapper() {
    }

    static AiPredictionResponse toResponse(AiPrediction p) {
        return new AiPredictionResponse(p.getId(), p.getComplaint().getId(), p.getStatus(),
                p.getPredictedCategory(), p.getPredictedPriority(),
                ComplaintMapper.department(p.getRecommendedDepartment()), p.getConfidence(), p.getModelVersion(),
                p.getFailureReason(), p.getReviewStatus(), p.getCorrectedCategory(), p.getCorrectedPriority(),
                ComplaintMapper.department(p.getCorrectedDepartment()), p.getReviewedAt(), p.getReviewNotes(),
                p.getCreatedAt());
    }

    static DuplicateLinkResponse toResponse(ComplaintDuplicateLink l) {
        Complaint c = l.getCandidateComplaint();
        return new DuplicateLinkResponse(l.getId(), l.getComplaint().getId(),
                new DuplicateLinkResponse.Candidate(c.getId(), c.getComplaintNumber(), c.getTitle(), c.getStatus()),
                l.getSimilarityScore(), l.getReviewStatus(), l.getCreatedAt());
    }
}
