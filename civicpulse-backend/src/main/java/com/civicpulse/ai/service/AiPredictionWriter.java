package com.civicpulse.ai.service;

import com.civicpulse.ai.dto.AiClassificationResponse;
import com.civicpulse.ai.dto.AiDuplicateResponse;
import com.civicpulse.ai.dto.AiPredictionResponse;
import com.civicpulse.ai.entity.AiPrediction;
import com.civicpulse.ai.entity.ComplaintDuplicateLink;
import com.civicpulse.ai.enums.AiPredictionStatus;
import com.civicpulse.ai.enums.AiReviewStatus;
import com.civicpulse.ai.enums.DuplicateReviewStatus;
import com.civicpulse.ai.repository.AiPredictionRepository;
import com.civicpulse.ai.repository.ComplaintDuplicateLinkRepository;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.Priority;
import com.civicpulse.complaint.service.ComplaintService;
import com.civicpulse.config.CivicPulseProperties;
import com.civicpulse.department.service.DepartmentService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Persists AI results. Separate bean so the HTTP call in AiAnalysisService never runs inside a DB transaction. */
@Service
public class AiPredictionWriter {

    private static final Logger log = LoggerFactory.getLogger(AiPredictionWriter.class);

    private final AiPredictionRepository predictionRepository;
    private final ComplaintDuplicateLinkRepository duplicateRepository;
    private final ComplaintService complaintService;
    private final DepartmentService departmentService;
    private final CivicPulseProperties.Ai settings;

    public AiPredictionWriter(AiPredictionRepository predictionRepository,
                              ComplaintDuplicateLinkRepository duplicateRepository,
                              ComplaintService complaintService, DepartmentService departmentService,
                              CivicPulseProperties properties) {
        this.predictionRepository = predictionRepository;
        this.duplicateRepository = duplicateRepository;
        this.complaintService = complaintService;
        this.departmentService = departmentService;
        this.settings = properties.ai();
    }

    @Transactional
    public AiPredictionResponse saveCompleted(Long complaintId, AiClassificationResponse response,
                                              AiDuplicateResponse duplicates, Set<Long> candidateIds) {
        Complaint complaint = complaintService.loadEntity(complaintId);
        Category category = Category.fromAi(response.category());
        Priority priority = Priority.fromAi(response.priority());

        AiPrediction prediction = new AiPrediction();
        prediction.setComplaint(complaint);
        prediction.setStatus(AiPredictionStatus.COMPLETED);
        prediction.setPredictedCategory(category);
        prediction.setPredictedPriority(priority);
        departmentService.findActiveByCode(response.departmentCode()).ifPresent(prediction::setRecommendedDepartment);
        prediction.setModelVersion(truncate(response.modelVersion(), 100));
        prediction.setReviewStatus(AiReviewStatus.PENDING);

        double confidence = 0;
        if (response.confidence() != null) {
            confidence = Math.min(1.0, Math.max(0.0, response.confidence()));
            prediction.setConfidence(BigDecimal.valueOf(confidence).setScale(4, RoundingMode.HALF_UP));
        }
        prediction = predictionRepository.save(prediction);

        // High-confidence results are applied immediately; an administrator can still correct them.
        if (response.confidence() != null && confidence >= settings.autoApplyMinConfidence()) {
            complaintService.applyClassification(complaintId, category, priority, false);
        }

        if (duplicates != null && duplicates.matches() != null) {
            storeDuplicateLinks(complaint, duplicates.matches(), candidateIds);
        }
        return AiMapper.toResponse(prediction);
    }

    @Transactional
    public AiPredictionResponse saveFallback(Long complaintId, AiPredictionStatus status, String reason) {
        AiPrediction prediction = new AiPrediction();
        prediction.setComplaint(complaintService.loadEntity(complaintId));
        prediction.setStatus(status);
        prediction.setFailureReason(truncate(reason, 500));
        prediction.setReviewStatus(AiReviewStatus.PENDING);
        log.warn("AI prediction for complaint {} stored as {}: {}", complaintId, status, reason);
        return AiMapper.toResponse(predictionRepository.save(prediction));
    }

    private void storeDuplicateLinks(Complaint complaint, List<AiDuplicateResponse.Match> matches, Set<Long> candidateIds) {
        for (AiDuplicateResponse.Match match : matches) {
            if (match.complaintId() == null || match.similarity() == null
                    || !candidateIds.contains(match.complaintId())
                    || match.similarity() < settings.duplicateThreshold()
                    || duplicateRepository.existsByComplaintIdAndCandidateComplaintId(complaint.getId(), match.complaintId())) {
                continue;
            }
            ComplaintDuplicateLink link = new ComplaintDuplicateLink();
            link.setComplaint(complaint);
            link.setCandidateComplaint(complaintService.loadEntity(match.complaintId()));
            link.setSimilarityScore(BigDecimal.valueOf(Math.min(1.0, match.similarity())).setScale(4, RoundingMode.HALF_UP));
            link.setReviewStatus(DuplicateReviewStatus.PENDING);
            duplicateRepository.save(link);
        }
    }

    private static String truncate(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
