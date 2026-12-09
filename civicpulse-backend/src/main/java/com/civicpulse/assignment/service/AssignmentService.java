package com.civicpulse.assignment.service;

import com.civicpulse.assignment.dto.AssignRequest;
import com.civicpulse.assignment.dto.AssignmentResponse;
import com.civicpulse.assignment.entity.ComplaintAssignment;
import com.civicpulse.assignment.repository.ComplaintAssignmentRepository;
import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.complaint.dto.DepartmentRef;
import com.civicpulse.complaint.dto.UserRef;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.mapper.ComplaintMapper;
import com.civicpulse.complaint.service.ComplaintAccessPolicy;
import com.civicpulse.complaint.service.ComplaintLifecycleService;
import com.civicpulse.complaint.service.ComplaintService;
import com.civicpulse.department.entity.Department;
import com.civicpulse.department.service.DepartmentService;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.user.entity.Role;
import com.civicpulse.user.entity.User;
import com.civicpulse.user.service.UserService;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssignmentService {

    private static final Logger log = LoggerFactory.getLogger(AssignmentService.class);
    private static final Set<ComplaintStatus> ASSIGNABLE =
            EnumSet.of(ComplaintStatus.SUBMITTED, ComplaintStatus.UNDER_REVIEW, ComplaintStatus.REOPENED);
    private static final Set<ComplaintStatus> REASSIGNABLE =
            EnumSet.of(ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS);

    private final ComplaintAssignmentRepository assignmentRepository;
    private final ComplaintService complaintService;
    private final ComplaintLifecycleService lifecycleService;
    private final ComplaintAccessPolicy accessPolicy;
    private final DepartmentService departmentService;
    private final UserService userService;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public AssignmentService(ComplaintAssignmentRepository assignmentRepository, ComplaintService complaintService,
                             ComplaintLifecycleService lifecycleService, ComplaintAccessPolicy accessPolicy,
                             DepartmentService departmentService, UserService userService,
                             CurrentUserProvider currentUser, Clock clock) {
        this.assignmentRepository = assignmentRepository;
        this.complaintService = complaintService;
        this.lifecycleService = lifecycleService;
        this.accessPolicy = accessPolicy;
        this.departmentService = departmentService;
        this.userService = userService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    /** First assignment (or re-routing of a reopened complaint). */
    @Transactional
    public AssignmentResponse assign(Long complaintId, AssignRequest request) {
        return doAssign(complaintId, request, false);
    }

    /** Change department and/or officer of a complaint that is already ASSIGNED or IN_PROGRESS. */
    @Transactional
    public AssignmentResponse reassign(Long complaintId, AssignRequest request) {
        return doAssign(complaintId, request, true);
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponse> history(Long complaintId) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = complaintService.loadEntity(complaintId);
        accessPolicy.assertCanView(actor, complaint);
        return assignmentRepository.findByComplaintIdOrderByAssignedAtDescIdDesc(complaintId).stream()
                .map(this::toResponse).toList();
    }

    private AssignmentResponse doAssign(Long complaintId, AssignRequest request, boolean reassign) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = complaintService.loadEntity(complaintId);

        ComplaintStatus status = complaint.getStatus();
        if (reassign ? !REASSIGNABLE.contains(status) : !ASSIGNABLE.contains(status)) {
            throw new BusinessRuleException((reassign
                    ? "Only ASSIGNED or IN_PROGRESS complaints can be reassigned"
                    : "Only SUBMITTED, UNDER_REVIEW or REOPENED complaints can be assigned")
                    + " (current status: " + status + ")");
        }

        Department department = departmentService.getActiveEntity(request.departmentId());
        User officer = resolveOfficer(request.officerId(), department);
        Instant now = Instant.now(clock);

        // Close the current assignment first (flushed) so the one-active-per-complaint index is never violated.
        assignmentRepository.findByComplaintIdAndActiveTrue(complaintId).ifPresent(current -> {
            current.setActive(false);
            current.setUnassignedAt(now);
            assignmentRepository.saveAndFlush(current);
        });

        ComplaintAssignment assignment = new ComplaintAssignment();
        assignment.setComplaint(complaint);
        assignment.setDepartment(department);
        assignment.setOfficer(officer);
        assignment.setAssignedBy(userService.getReference(actor.getId()));
        assignment.setAssignedAt(now);
        assignment.setActive(true);
        assignment.setRemarks(request.remarks() == null || request.remarks().isBlank() ? null : request.remarks().trim());
        assignment = assignmentRepository.save(assignment);

        complaint.setCurrentDepartment(department);
        complaint.setCurrentOfficer(officer);

        String remarks = "Assigned to " + department.getName() + (officer != null ? " / " + officer.getFullName() : "");
        if (reassign) {
            if (status == ComplaintStatus.IN_PROGRESS) {
                lifecycleService.transition(complaint, ComplaintStatus.ASSIGNED, actor, "Reassigned: " + remarks);
            }
        } else {
            if (status == ComplaintStatus.SUBMITTED) {
                lifecycleService.transition(complaint, ComplaintStatus.UNDER_REVIEW, actor, "Moved to review for assignment");
            }
            lifecycleService.transition(complaint, ComplaintStatus.ASSIGNED, actor, remarks);
        }
        log.info("Complaint {} {} to department {} officer {}", complaint.getComplaintNumber(),
                reassign ? "reassigned" : "assigned", department.getCode(), officer == null ? "-" : officer.getEmail());
        return toResponse(assignment);
    }

    private User resolveOfficer(Long officerId, Department department) {
        if (officerId == null) {
            return null;
        }
        User officer = userService.getEntity(officerId);
        if (officer.getRole() != Role.DEPARTMENT_OFFICER || !officer.isEnabled()) {
            throw new BusinessRuleException("User " + officerId + " is not an active department officer");
        }
        if (!department.getId().equals(officer.getDepartmentId())) {
            throw new BusinessRuleException("Officer " + officerId + " does not belong to department "
                    + department.getName());
        }
        return officer;
    }

    private AssignmentResponse toResponse(ComplaintAssignment a) {
        DepartmentRef department = ComplaintMapper.department(a.getDepartment());
        UserRef officer = ComplaintMapper.user(a.getOfficer());
        UserRef by = ComplaintMapper.user(a.getAssignedBy());
        return new AssignmentResponse(a.getId(), a.getComplaint().getId(), department, officer, by,
                a.getAssignedAt(), a.getUnassignedAt(), a.isActive(), a.getRemarks());
    }
}
