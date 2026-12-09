package com.civicpulse.complaint.service;

import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.common.exception.ForbiddenOperationException;
import com.civicpulse.common.exception.ResourceNotFoundException;
import com.civicpulse.complaint.dto.ChangeStatusRequest;
import com.civicpulse.complaint.dto.StatusChangeResponse;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.entity.ComplaintStatusHistory;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.lifecycle.StatusTransitionGuard;
import com.civicpulse.complaint.lifecycle.StatusTransitionPolicy;
import com.civicpulse.complaint.repository.ComplaintRepository;
import com.civicpulse.complaint.repository.ComplaintStatusHistoryRepository;
import com.civicpulse.config.CivicPulseProperties;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.user.service.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Enforces the complaint state machine and writes the status audit trail. */
@Service
public class ComplaintLifecycleService {

    private static final Logger log = LoggerFactory.getLogger(ComplaintLifecycleService.class);

    private final ComplaintRepository complaintRepository;
    private final ComplaintStatusHistoryRepository historyRepository;
    private final StatusTransitionPolicy policy;
    private final ComplaintAccessPolicy accessPolicy;
    private final List<StatusTransitionGuard> guards;
    private final CurrentUserProvider currentUser;
    private final UserService userService;
    private final CivicPulseProperties.ComplaintSettings settings;
    private final Clock clock;

    public ComplaintLifecycleService(ComplaintRepository complaintRepository,
                                     ComplaintStatusHistoryRepository historyRepository,
                                     StatusTransitionPolicy policy, ComplaintAccessPolicy accessPolicy,
                                     List<StatusTransitionGuard> guards, CurrentUserProvider currentUser,
                                     UserService userService, CivicPulseProperties properties, Clock clock) {
        this.complaintRepository = complaintRepository;
        this.historyRepository = historyRepository;
        this.policy = policy;
        this.accessPolicy = accessPolicy;
        this.guards = guards;
        this.currentUser = currentUser;
        this.userService = userService;
        this.settings = properties.complaint();
        this.clock = clock;
    }

    /** API entry point: POST /complaints/{id}/status. */
    @Transactional
    public StatusChangeResponse changeStatus(Long complaintId, ChangeStatusRequest request) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = complaintRepository.findWithDetailsById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint", complaintId));
        accessPolicy.assertCanView(actor, complaint);

        if (request.newStatus() == ComplaintStatus.ASSIGNED && complaint.getCurrentDepartment() == null) {
            throw new BusinessRuleException("Use the assignment endpoints to assign a complaint to a department");
        }
        ComplaintStatus previous = complaint.getStatus();
        ComplaintStatusHistory entry = transition(complaint, request.newStatus(), actor, request.remarks());
        return new StatusChangeResponse(complaintId, previous, entry.getNewStatus(), entry.getChangedAt(),
                entry.getRemarks());
    }

    /**
     * Core transition used by this module's API and by the assignment / verification modules.
     * Must run inside a transaction so the status, timestamps and history commit together.
     */
    @Transactional
    public ComplaintStatusHistory transition(Complaint complaint, ComplaintStatus target,
                                             AuthenticatedUser actor, String remarks) {
        ComplaintStatus from = complaint.getStatus();
        if (from == target) {
            throw new BusinessRuleException("Complaint is already " + target);
        }
        if (!policy.isAllowed(from, target)) {
            throw new BusinessRuleException("A complaint cannot move from " + from + " to " + target
                    + ". Allowed next statuses: " + policy.allowedNext(from));
        }
        if (!policy.allowedRoles(from, target).contains(actor.getRole())) {
            throw new ForbiddenOperationException("Your role is not permitted to move a complaint from "
                    + from + " to " + target);
        }
        checkActorScope(complaint, actor);

        boolean remarksRequired = target == ComplaintStatus.REJECTED || target == ComplaintStatus.REOPENED;
        if (remarksRequired && (remarks == null || remarks.isBlank())) {
            throw new BusinessRuleException("Remarks are required when moving a complaint to " + target);
        }

        Instant now = Instant.now(clock);
        if (target == ComplaintStatus.REOPENED) {
            checkReopenAllowed(complaint, actor, now);
        }
        for (StatusTransitionGuard guard : guards) {
            guard.check(complaint, target, actor);
        }

        complaint.setStatus(target);
        switch (target) {
            case RESOLVED -> complaint.setResolvedAt(now);
            case CLOSED -> {
                complaint.setClosedAt(now);
                if (complaint.getResolvedAt() == null) {
                    complaint.setResolvedAt(now);
                }
            }
            case REOPENED -> {
                complaint.setReopenCount(complaint.getReopenCount() + 1);
                complaint.setResolvedAt(null);
                complaint.setClosedAt(null);
            }
            default -> { }
        }

        ComplaintStatusHistory entry = historyRepository.save(new ComplaintStatusHistory(
                complaint, from, target, userService.getReference(actor.getId()), now,
                remarks == null || remarks.isBlank() ? null : remarks.trim()));
        log.info("Complaint {} moved {} -> {} by {}", complaint.getComplaintNumber(), from, target, actor.getEmail());
        return entry;
    }

    private void checkActorScope(Complaint complaint, AuthenticatedUser actor) {
        if (actor.isCitizen()) {
            accessPolicy.assertOwner(actor, complaint);
        } else if (actor.isOfficer()) {
            Long departmentId = complaint.departmentId();
            if (departmentId == null || !departmentId.equals(actor.getDepartmentId())) {
                throw new ForbiddenOperationException("This complaint is not assigned to your department");
            }
            if (complaint.getCurrentOfficer() != null && !complaint.getCurrentOfficer().getId().equals(actor.getId())) {
                throw new ForbiddenOperationException("This complaint is assigned to another officer");
            }
        }
    }

    private void checkReopenAllowed(Complaint complaint, AuthenticatedUser actor, Instant now) {
        if (actor.isAdmin()) {
            return;
        }
        if (complaint.getReopenCount() >= settings.maxReopens()) {
            throw new BusinessRuleException("This complaint has already been reopened the maximum of "
                    + settings.maxReopens() + " times");
        }
        if (complaint.getStatus() == ComplaintStatus.CLOSED && complaint.getClosedAt() != null
                && now.isAfter(complaint.getClosedAt().plus(Duration.ofDays(settings.reopenWindowDays())))) {
            throw new BusinessRuleException("The " + settings.reopenWindowDays()
                    + "-day window to reopen this complaint has expired");
        }
    }
}
