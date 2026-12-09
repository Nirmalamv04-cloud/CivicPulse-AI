package com.civicpulse.verification.service;

import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.common.exception.ResourceNotFoundException;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.service.ComplaintAccessPolicy;
import com.civicpulse.complaint.service.ComplaintLifecycleService;
import com.civicpulse.complaint.service.ComplaintService;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.user.service.UserService;
import com.civicpulse.verification.dto.FeedbackRequest;
import com.civicpulse.verification.dto.FeedbackResponse;
import com.civicpulse.verification.entity.ComplaintFeedback;
import com.civicpulse.verification.repository.ComplaintFeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FeedbackService {

    private final ComplaintFeedbackRepository feedbackRepository;
    private final ComplaintService complaintService;
    private final ComplaintLifecycleService lifecycleService;
    private final ComplaintAccessPolicy accessPolicy;
    private final UserService userService;
    private final CurrentUserProvider currentUser;

    public FeedbackService(ComplaintFeedbackRepository feedbackRepository, ComplaintService complaintService,
                           ComplaintLifecycleService lifecycleService, ComplaintAccessPolicy accessPolicy,
                           UserService userService, CurrentUserProvider currentUser) {
        this.feedbackRepository = feedbackRepository;
        this.complaintService = complaintService;
        this.lifecycleService = lifecycleService;
        this.accessPolicy = accessPolicy;
        this.userService = userService;
        this.currentUser = currentUser;
    }

    /**
     * One feedback per complaint (re-submitting updates it, e.g. after a reopen). A satisfied citizen on a
     * RESOLVED complaint closes it.
     */
    @Transactional
    public FeedbackResponse submit(Long complaintId, FeedbackRequest request) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = complaintService.loadEntity(complaintId);
        accessPolicy.assertOwner(actor, complaint);
        if (complaint.getStatus() != ComplaintStatus.RESOLVED && complaint.getStatus() != ComplaintStatus.CLOSED) {
            throw new BusinessRuleException("Feedback can only be given once the complaint is RESOLVED or CLOSED");
        }

        ComplaintFeedback feedback = feedbackRepository.findByComplaintId(complaintId).orElseGet(() -> {
            ComplaintFeedback created = new ComplaintFeedback();
            created.setComplaint(complaint);
            created.setCitizen(userService.getReference(actor.getId()));
            return created;
        });
        feedback.setRating(request.rating());
        feedback.setComment(request.comment() == null || request.comment().isBlank() ? null : request.comment().trim());
        feedback.setSatisfied(request.satisfied());
        feedback = feedbackRepository.save(feedback);

        if (request.satisfied() && complaint.getStatus() == ComplaintStatus.RESOLVED) {
            lifecycleService.transition(complaint, ComplaintStatus.CLOSED, actor,
                    "Closed after the citizen confirmed the resolution");
        }
        return toResponse(feedback);
    }

    @Transactional(readOnly = true)
    public FeedbackResponse get(Long complaintId) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = complaintService.loadEntity(complaintId);
        accessPolicy.assertCanView(actor, complaint);
        return feedbackRepository.findByComplaintId(complaintId).map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No feedback has been given for complaint " + complaintId));
    }

    private FeedbackResponse toResponse(ComplaintFeedback f) {
        return new FeedbackResponse(f.getId(), f.getComplaint().getId(), f.getRating(), f.getComment(),
                f.isSatisfied(), f.getCreatedAt(), f.getUpdatedAt());
    }
}
