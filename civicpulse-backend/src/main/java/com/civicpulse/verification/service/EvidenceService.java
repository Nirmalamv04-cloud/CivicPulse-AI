package com.civicpulse.verification.service;

import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.common.exception.ForbiddenOperationException;
import com.civicpulse.common.exception.ResourceNotFoundException;
import com.civicpulse.common.storage.FileDownload;
import com.civicpulse.common.storage.FileStorageService;
import com.civicpulse.common.storage.StoredFile;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.mapper.ComplaintMapper;
import com.civicpulse.complaint.service.ComplaintAccessPolicy;
import com.civicpulse.complaint.service.ComplaintService;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.user.service.UserService;
import com.civicpulse.verification.dto.EvidenceDecision;
import com.civicpulse.verification.dto.EvidenceResponse;
import com.civicpulse.verification.dto.EvidenceReviewRequest;
import com.civicpulse.verification.entity.ComplaintEvidence;
import com.civicpulse.verification.enums.EvidenceReviewStatus;
import com.civicpulse.verification.repository.ComplaintEvidenceRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class EvidenceService {

    private final ComplaintEvidenceRepository evidenceRepository;
    private final ComplaintService complaintService;
    private final ComplaintAccessPolicy accessPolicy;
    private final FileStorageService storage;
    private final UserService userService;
    private final CurrentUserProvider currentUser;
    private final Clock clock;

    public EvidenceService(ComplaintEvidenceRepository evidenceRepository, ComplaintService complaintService,
                           ComplaintAccessPolicy accessPolicy, FileStorageService storage, UserService userService,
                           CurrentUserProvider currentUser, Clock clock) {
        this.evidenceRepository = evidenceRepository;
        this.complaintService = complaintService;
        this.accessPolicy = accessPolicy;
        this.storage = storage;
        this.userService = userService;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    @Transactional
    public EvidenceResponse upload(Long complaintId, MultipartFile file, String description) {
        AuthenticatedUser actor = currentUser.require();
        if (actor.isCitizen()) {
            throw new ForbiddenOperationException("Only officers and administrators can upload resolution evidence");
        }
        Complaint complaint = complaintService.loadEntity(complaintId);
        accessPolicy.assertCanView(actor, complaint); // officers: only their department's complaints
        if (actor.isOfficer() && complaint.getCurrentOfficer() != null
                && !complaint.getCurrentOfficer().getId().equals(actor.getId())) {
            throw new ForbiddenOperationException("This complaint is assigned to another officer");
        }

        if (complaint.getStatus() != ComplaintStatus.IN_PROGRESS && complaint.getStatus() != ComplaintStatus.RESOLVED) {
            throw new BusinessRuleException("Evidence can only be uploaded while the complaint is IN_PROGRESS or RESOLVED");
        }

        StoredFile stored = storage.store(file, "evidence/" + complaintId);
        ComplaintEvidence evidence = new ComplaintEvidence();
        evidence.setComplaint(complaint);
        evidence.setUploadedBy(userService.getReference(actor.getId()));
        evidence.setStorageKey(stored.storageKey());
        evidence.setOriginalName(stored.originalName());
        evidence.setContentType(stored.contentType());
        evidence.setSizeBytes(stored.sizeBytes());
        evidence.setDescription(description == null || description.isBlank() ? null : description.trim());
        evidence.setReviewStatus(EvidenceReviewStatus.PENDING);
        return toResponse(evidenceRepository.save(evidence));
    }

    /** Citizens only see APPROVED evidence for their own complaints; staff see everything they may access. */
    @Transactional(readOnly = true)
    public List<EvidenceResponse> list(Long complaintId) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = complaintService.loadEntity(complaintId);
        accessPolicy.assertCanView(actor, complaint);

        List<ComplaintEvidence> items = actor.isCitizen()
                ? evidenceRepository.findByComplaintIdAndReviewStatusOrderByIdAsc(complaintId, EvidenceReviewStatus.APPROVED)
                : evidenceRepository.findByComplaintIdOrderByIdAsc(complaintId);
        return items.stream().map(this::toResponse).toList();
    }

    @Transactional
    public EvidenceResponse review(Long complaintId, Long evidenceId, EvidenceReviewRequest request) {
        AuthenticatedUser admin = currentUser.require();
        ComplaintEvidence evidence = find(complaintId, evidenceId);
        if (evidence.getReviewStatus() != EvidenceReviewStatus.PENDING) {
            throw new BusinessRuleException("This evidence has already been reviewed");
        }
        boolean reject = request.decision() == EvidenceDecision.REJECT;
        if (reject && (request.remarks() == null || request.remarks().isBlank())) {
            throw new BusinessRuleException("Remarks are required when rejecting evidence");
        }
        evidence.setReviewStatus(reject ? EvidenceReviewStatus.REJECTED : EvidenceReviewStatus.APPROVED);
        evidence.setReviewedBy(userService.getReference(admin.getId()));
        evidence.setReviewedAt(Instant.now(clock));
        evidence.setReviewRemarks(request.remarks() == null || request.remarks().isBlank() ? null : request.remarks().trim());
        return toResponse(evidence);
    }

    @Transactional(readOnly = true)
    public FileDownload download(Long complaintId, Long evidenceId) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = complaintService.loadEntity(complaintId);
        accessPolicy.assertCanView(actor, complaint);

        ComplaintEvidence evidence = find(complaintId, evidenceId);
        if (actor.isCitizen() && evidence.getReviewStatus() != EvidenceReviewStatus.APPROVED) {
            throw new ForbiddenOperationException("This evidence is not available yet");
        }
        Resource resource = storage.load(evidence.getStorageKey());
        return new FileDownload(resource, evidence.getOriginalName(), evidence.getContentType());
    }

    private ComplaintEvidence find(Long complaintId, Long evidenceId) {
        return evidenceRepository.findByIdAndComplaintId(evidenceId, complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Evidence", evidenceId));
    }

    private EvidenceResponse toResponse(ComplaintEvidence e) {
        Long complaintId = e.getComplaint().getId();
        return new EvidenceResponse(e.getId(), complaintId, ComplaintMapper.user(e.getUploadedBy()),
                e.getOriginalName(), e.getContentType(), e.getSizeBytes(),
                "/api/v1/complaints/" + complaintId + "/evidence/" + e.getId() + "/file",
                e.getDescription(), e.getReviewStatus(), ComplaintMapper.user(e.getReviewedBy()),
                e.getReviewedAt(), e.getReviewRemarks(), e.getCreatedAt());
    }
}
