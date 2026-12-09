package com.civicpulse.complaint.service;

import com.civicpulse.common.exception.BadRequestException;
import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.common.exception.ResourceNotFoundException;
import com.civicpulse.common.storage.FileDownload;
import com.civicpulse.common.storage.FileStorageService;
import com.civicpulse.common.storage.FileValidator;
import com.civicpulse.common.storage.StoredFile;
import com.civicpulse.complaint.dto.AttachmentResponse;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.entity.ComplaintAttachment;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.mapper.ComplaintMapper;
import com.civicpulse.complaint.repository.ComplaintAttachmentRepository;
import com.civicpulse.complaint.repository.ComplaintRepository;
import com.civicpulse.config.CivicPulseProperties;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ComplaintAttachmentService {

    private static final Set<ComplaintStatus> ATTACHABLE =
            EnumSet.of(ComplaintStatus.SUBMITTED, ComplaintStatus.UNDER_REVIEW, ComplaintStatus.REOPENED);

    private final ComplaintAttachmentRepository attachmentRepository;
    private final ComplaintRepository complaintRepository;
    private final ComplaintAccessPolicy accessPolicy;
    private final CurrentUserProvider currentUser;
    private final FileStorageService storage;
    private final FileValidator validator;
    private final int maxFiles;

    public ComplaintAttachmentService(ComplaintAttachmentRepository attachmentRepository,
                                      ComplaintRepository complaintRepository,
                                      ComplaintAccessPolicy accessPolicy, CurrentUserProvider currentUser,
                                      FileStorageService storage, FileValidator validator,
                                      CivicPulseProperties properties) {
        this.attachmentRepository = attachmentRepository;
        this.complaintRepository = complaintRepository;
        this.accessPolicy = accessPolicy;
        this.currentUser = currentUser;
        this.storage = storage;
        this.validator = validator;
        this.maxFiles = properties.storage().maxFilesPerComplaint();
    }

    @Transactional
    public List<AttachmentResponse> addToExisting(Long complaintId, List<MultipartFile> files) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = complaintRepository.findWithDetailsById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint", complaintId));
        accessPolicy.assertOwner(actor, complaint);
        if (!ATTACHABLE.contains(complaint.getStatus())) {
            throw new BusinessRuleException("Images can only be added while the complaint is SUBMITTED, "
                    + "UNDER_REVIEW or REOPENED");
        }
        long existing = attachmentRepository.countByComplaintId(complaintId);
        return store(complaint, files, existing);
    }

    /** Validates then stores all files; used for new complaints and for later additions. */
    @Transactional
    public List<AttachmentResponse> store(Complaint complaint, List<MultipartFile> files, long alreadyAttached) {
        List<MultipartFile> nonEmpty = files == null ? List.of()
                : files.stream().filter(f -> f != null && !f.isEmpty()).toList();
        if (nonEmpty.isEmpty()) {
            return List.of();
        }
        if (alreadyAttached + nonEmpty.size() > maxFiles) {
            throw new BadRequestException("A complaint can have at most " + maxFiles + " images");
        }
        nonEmpty.forEach(validator::validate); // fail fast before anything is written

        List<AttachmentResponse> result = new ArrayList<>();
        for (MultipartFile file : nonEmpty) {
            StoredFile stored = storage.store(file, "complaints/" + complaint.getId());
            ComplaintAttachment attachment = new ComplaintAttachment();
            attachment.setComplaint(complaint);
            attachment.setStorageKey(stored.storageKey());
            attachment.setOriginalName(stored.originalName());
            attachment.setContentType(stored.contentType());
            attachment.setSizeBytes(stored.sizeBytes());
            result.add(ComplaintMapper.toAttachment(complaint.getId(), attachmentRepository.save(attachment)));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> list(Long complaintId) {
        return attachmentRepository.findByComplaintIdOrderByIdAsc(complaintId).stream()
                .map(a -> ComplaintMapper.toAttachment(complaintId, a)).toList();
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> listForUser(Long complaintId) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = complaintRepository.findWithDetailsById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint", complaintId));
        accessPolicy.assertCanView(actor, complaint);
        return list(complaintId);
    }

    @Transactional(readOnly = true)
    public FileDownload download(Long complaintId, Long attachmentId) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = complaintRepository.findWithDetailsById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint", complaintId));
        accessPolicy.assertCanView(actor, complaint);

        ComplaintAttachment attachment = attachmentRepository.findById(attachmentId)
                .filter(a -> a.getComplaint().getId().equals(complaintId))
                .orElseThrow(() -> new ResourceNotFoundException("Attachment", attachmentId));
        Resource resource = storage.load(attachment.getStorageKey());
        return new FileDownload(resource, attachment.getOriginalName(), attachment.getContentType());
    }
}
