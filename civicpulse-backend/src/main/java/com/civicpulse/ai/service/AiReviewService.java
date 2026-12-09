package com.civicpulse.ai.service;

import com.civicpulse.ai.dto.AiPredictionResponse;
import com.civicpulse.ai.dto.AiReviewRequest;
import com.civicpulse.ai.dto.DuplicateDecision;
import com.civicpulse.ai.dto.DuplicateLinkResponse;
import com.civicpulse.ai.dto.DuplicateReviewRequest;
import com.civicpulse.ai.entity.AiPrediction;
import com.civicpulse.ai.entity.ComplaintDuplicateLink;
import com.civicpulse.ai.enums.AiPredictionStatus;
import com.civicpulse.ai.enums.AiReviewStatus;
import com.civicpulse.ai.enums.DuplicateReviewStatus;
import com.civicpulse.ai.repository.AiPredictionRepository;
import com.civicpulse.ai.repository.ComplaintDuplicateLinkRepository;
import com.civicpulse.common.exception.BadRequestException;
import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.common.exception.ResourceNotFoundException;
import com.civicpulse.complaint.service.ComplaintService;
import com.civicpulse.department.service.DepartmentService;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.user.service.UserService;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Administrator review of AI output: accept, correct or reject predictions; confirm or dismiss duplicates. */
@Service
public class AiReviewService {

    private static final Logger log = LoggerFactory.getLogger(AiReviewService.class);

    private final AiPredictionRepository predictionRepository;
    private final ComplaintDuplicateLinkRepository duplicateRepository;
    private final AiAnalysisService analysisService;
    private final ComplaintService complaintService;
    private final DepartmentService departmentService;
    private final UserService userService;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public AiReviewService(AiPredictionRepository predictionRepository,
                           ComplaintDuplicateLinkRepository duplicateRepository,
                           AiAnalysisService analysisService, ComplaintService complaintService,
                           DepartmentService departmentService, UserService userService,
                           CurrentUserProvider currentUser, Clock clock) {
        this.predictionRepository = predictionRepository;
        this.duplicateRepository = duplicateRepository;
        this.analysisService = analysisService;
        this.complaintService = complaintService;
        this.departmentService = departmentService;
        this.userService = userService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AiPredictionResponse getLatest(Long complaintId) {
        return AiMapper.toResponse(latest(complaintId));
    }

    /** Runs a fresh analysis synchronously (a new prediction row; earlier ones are kept as history). */
    public AiPredictionResponse reanalyze(Long complaintId) {
        complaintService.loadEntity(complaintId); // 404 if the complaint does not exist
        return analysisService.analyze(complaintId);
    }

    @Transactional
    public AiPredictionResponse review(Long complaintId, AiReviewRequest request) {
        AiPrediction prediction = latest(complaintId);
        if (prediction.getReviewStatus() != AiReviewStatus.PENDING) {
            throw new BusinessRuleException("The latest AI prediction has already been reviewed. "
                    + "Request a new analysis to review again");
        }
        AuthenticatedUser admin = currentUser.require();

        switch (request.decision()) {
            case ACCEPT -> {
                if (prediction.getStatus() != AiPredictionStatus.COMPLETED) {
                    throw new BusinessRuleException("There is no AI result to accept; use CORRECT to classify manually");
                }
                complaintService.applyClassification(complaintId, prediction.getPredictedCategory(),
                        prediction.getPredictedPriority(), true);
                prediction.setReviewStatus(AiReviewStatus.ACCEPTED);
            }
            case CORRECT -> {
                if (request.category() == null && request.priority() == null && request.departmentId() == null) {
                    throw new BadRequestException("CORRECT requires a category, priority and/or departmentId");
                }
                prediction.setCorrectedCategory(request.category());
                prediction.setCorrectedPriority(request.priority());
                if (request.departmentId() != null) {
                    prediction.setCorrectedDepartment(departmentService.getActiveEntity(request.departmentId()));
                }
                complaintService.applyClassification(complaintId, request.category(), request.priority(), true);
                prediction.setReviewStatus(AiReviewStatus.CORRECTED);
            }
            case REJECT -> prediction.setReviewStatus(AiReviewStatus.REJECTED);
        }

        prediction.setReviewedBy(userService.getReference(admin.getId()));
        prediction.setReviewedAt(Instant.now(clock));
        prediction.setReviewNotes(request.notes() == null || request.notes().isBlank() ? null : request.notes().trim());
        log.info("AI prediction {} for complaint {} reviewed as {} by {}", prediction.getId(), complaintId,
                prediction.getReviewStatus(), admin.getEmail());
        return AiMapper.toResponse(prediction);
    }

    @Transactional(readOnly = true)
    public List<DuplicateLinkResponse> duplicates(Long complaintId) {
        complaintService.loadEntity(complaintId);
        return duplicateRepository.findByComplaintIdOrderBySimilarityScoreDesc(complaintId).stream()
                .map(AiMapper::toResponse).toList();
    }

    @Transactional
    public DuplicateLinkResponse reviewDuplicate(Long complaintId, Long linkId, DuplicateReviewRequest request) {
        ComplaintDuplicateLink link = duplicateRepository.findByIdAndComplaintId(linkId, complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Duplicate link", linkId));
        if (link.getReviewStatus() != DuplicateReviewStatus.PENDING) {
            throw new BusinessRuleException("This duplicate suggestion has already been reviewed");
        }
        if (request.decision() == DuplicateDecision.CONFIRM) {
            complaintService.markDuplicate(complaintId, link.getCandidateComplaint().getId());
            link.setReviewStatus(DuplicateReviewStatus.CONFIRMED);
        } else {
            link.setReviewStatus(DuplicateReviewStatus.DISMISSED);
        }
        link.setReviewedBy(userService.getReference(currentUser.require().getId()));
        link.setReviewedAt(Instant.now(clock));
        return AiMapper.toResponse(link);
    }

    private AiPrediction latest(Long complaintId) {
        return predictionRepository.findFirstByComplaintIdOrderByIdDesc(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No AI prediction exists yet for complaint " + complaintId));
    }
}
