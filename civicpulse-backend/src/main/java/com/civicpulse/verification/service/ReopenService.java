package com.civicpulse.verification.service;

import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.complaint.dto.StatusChangeResponse;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.entity.ComplaintStatusHistory;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.service.ComplaintAccessPolicy;
import com.civicpulse.complaint.service.ComplaintLifecycleService;
import com.civicpulse.complaint.service.ComplaintService;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.verification.dto.ReopenRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reopening a resolved/closed complaint. Window and maximum-reopen limits are enforced by the lifecycle service. */
@Service
public class ReopenService {

    private final ComplaintService complaintService;
    private final ComplaintLifecycleService lifecycleService;
    private final ComplaintAccessPolicy accessPolicy;
    private final CurrentUserProvider currentUser;

    public ReopenService(ComplaintService complaintService, ComplaintLifecycleService lifecycleService,
                         ComplaintAccessPolicy accessPolicy, CurrentUserProvider currentUser) {
        this.complaintService = complaintService;
        this.lifecycleService = lifecycleService;
        this.accessPolicy = accessPolicy;
        this.currentUser = currentUser;
    }

    @Transactional
    public StatusChangeResponse reopen(Long complaintId, ReopenRequest request) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = complaintService.loadEntity(complaintId);
        if (actor.isCitizen()) {
            accessPolicy.assertOwner(actor, complaint);
        } else {
            accessPolicy.assertCanView(actor, complaint);
        }
        ComplaintStatus previous = complaint.getStatus();
        if (previous != ComplaintStatus.RESOLVED && previous != ComplaintStatus.CLOSED) {
            throw new BusinessRuleException("Only RESOLVED or CLOSED complaints can be reopened here (current status: "
                    + previous + ")");
        }
        ComplaintStatusHistory entry = lifecycleService.transition(complaint, ComplaintStatus.REOPENED, actor,
                request.reason().trim());
        return new StatusChangeResponse(complaintId, previous, entry.getNewStatus(), entry.getChangedAt(),
                entry.getRemarks());
    }
}
