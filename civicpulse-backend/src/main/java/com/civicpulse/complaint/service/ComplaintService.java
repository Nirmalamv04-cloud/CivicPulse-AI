package com.civicpulse.complaint.service;

import com.civicpulse.common.exception.BadRequestException;
import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.common.exception.ForbiddenOperationException;
import com.civicpulse.common.exception.ResourceNotFoundException;
import com.civicpulse.common.response.PageResponse;
import com.civicpulse.common.util.PageRequests;
import com.civicpulse.complaint.dto.AttachmentResponse;
import com.civicpulse.complaint.dto.ClassificationUpdateRequest;
import com.civicpulse.complaint.dto.ComplaintResponse;
import com.civicpulse.complaint.dto.ComplaintSearchCriteria;
import com.civicpulse.complaint.dto.ComplaintSearchRequest;
import com.civicpulse.complaint.dto.ComplaintSummaryResponse;
import com.civicpulse.complaint.dto.CreateComplaintRequest;
import com.civicpulse.complaint.dto.StatusHistoryResponse;
import com.civicpulse.complaint.dto.UpdateComplaintRequest;
import com.civicpulse.complaint.dto.WithdrawRequest;
import com.civicpulse.complaint.entity.Complaint;
import com.civicpulse.complaint.entity.ComplaintStatusHistory;
import com.civicpulse.complaint.enums.Category;
import com.civicpulse.complaint.enums.ComplaintStatus;
import com.civicpulse.complaint.enums.Priority;
import com.civicpulse.complaint.event.ComplaintCreatedEvent;
import com.civicpulse.complaint.mapper.ComplaintMapper;
import com.civicpulse.complaint.repository.ComplaintRepository;
import com.civicpulse.complaint.repository.ComplaintStatusHistoryRepository;
import com.civicpulse.complaint.spec.ComplaintSpecifications;
import com.civicpulse.config.CivicPulseProperties;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.user.service.UserService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.Year;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ComplaintService {

    private static final Logger log = LoggerFactory.getLogger(ComplaintService.class);
    private static final Map<String, String> SORTS = Map.of(
            "createdAt", "createdAt", "updatedAt", "updatedAt", "title", "title",
            "status", "status", "priority", "priorityRank");
    private static final Set<ComplaintStatus> WITHDRAWABLE =
            EnumSet.of(ComplaintStatus.SUBMITTED, ComplaintStatus.UNDER_REVIEW);

    private final ComplaintRepository complaintRepository;
    private final ComplaintStatusHistoryRepository historyRepository;
    private final ComplaintAttachmentService attachmentService;
    private final ComplaintLifecycleService lifecycleService;
    private final ComplaintAccessPolicy accessPolicy;
    private final CurrentUserProvider currentUser;
    private final UserService userService;
    private final ApplicationEventPublisher events;
    private final CivicPulseProperties properties;
    private final Clock clock;

    public ComplaintService(ComplaintRepository complaintRepository,
                            ComplaintStatusHistoryRepository historyRepository,
                            ComplaintAttachmentService attachmentService,
                            ComplaintLifecycleService lifecycleService, ComplaintAccessPolicy accessPolicy,
                            CurrentUserProvider currentUser, UserService userService,
                            ApplicationEventPublisher events, CivicPulseProperties properties, Clock clock) {
        this.complaintRepository = complaintRepository;
        this.historyRepository = historyRepository;
        this.attachmentService = attachmentService;
        this.lifecycleService = lifecycleService;
        this.accessPolicy = accessPolicy;
        this.currentUser = currentUser;
        this.userService = userService;
        this.events = events;
        this.properties = properties;
        this.clock = clock;
    }

    // ---------- create / read ----------

    @Transactional
    public ComplaintResponse create(CreateComplaintRequest request, List<MultipartFile> images) {
        AuthenticatedUser actor = currentUser.require();

        Complaint complaint = new Complaint();
        complaint.setComplaintNumber("TMP-" + UUID.randomUUID()); // replaced below once the id is known
        complaint.setCitizen(userService.getReference(actor.getId()));
        complaint.setTitle(request.title().trim());
        complaint.setDescription(request.description().trim());
        complaint.setCategory(request.category() != null ? request.category() : Category.OTHER);
        complaint.setPriority(Priority.MEDIUM);
        complaint.setStatus(ComplaintStatus.SUBMITTED);
        complaint.setLatitude(scale(request.latitude()));
        complaint.setLongitude(scale(request.longitude()));
        complaint.setAddressText(blankToNull(request.addressText()));
        complaint = complaintRepository.save(complaint);

        complaint.setComplaintNumber("%s-%d-%06d".formatted(properties.complaint().numberPrefix(),
                Year.now(clock).getValue(), complaint.getId()));

        historyRepository.save(new ComplaintStatusHistory(complaint, null, ComplaintStatus.SUBMITTED,
                userService.getReference(actor.getId()), Instant.now(clock), "Complaint submitted"));

        List<AttachmentResponse> attachments = attachmentService.store(complaint, images, 0);
        events.publishEvent(new ComplaintCreatedEvent(complaint.getId()));
        log.info("Complaint {} created by {}", complaint.getComplaintNumber(), actor.getEmail());
        return ComplaintMapper.toResponse(complaint, attachments);
    }

    @Transactional(readOnly = true)
    public ComplaintResponse get(Long id) {
        Complaint complaint = loadEntity(id);
        accessPolicy.assertCanView(currentUser.require(), complaint);
        return toResponse(complaint);
    }

    @Transactional(readOnly = true)
    public PageResponse<ComplaintSummaryResponse> listMine(ComplaintSearchRequest request) {
        AuthenticatedUser actor = currentUser.require();
        ComplaintSearchCriteria criteria = request.toCriteria()
                .withCitizenId(actor.getId()).withDepartmentId(null).withOfficerId(null);
        return page(criteria, request);
    }

    @Transactional(readOnly = true)
    public PageResponse<ComplaintSummaryResponse> search(ComplaintSearchRequest request) {
        AuthenticatedUser actor = currentUser.require();
        ComplaintSearchCriteria criteria = request.toCriteria();
        if (actor.isOfficer()) {
            // Officers are always confined to their own department (-1 matches nothing).
            criteria = criteria.withDepartmentId(actor.getDepartmentId() != null ? actor.getDepartmentId() : -1L);
        } else if (actor.isCitizen()) {
            criteria = criteria.withCitizenId(actor.getId());
        }
        return page(criteria, request);
    }

    @Transactional(readOnly = true)
    public PageResponse<ComplaintSummaryResponse> searchByDepartment(Long departmentId, ComplaintSearchRequest request) {
        AuthenticatedUser actor = currentUser.require();
        if (!actor.isAdmin() && !(actor.isOfficer() && departmentId.equals(actor.getDepartmentId()))) {
            throw new ForbiddenOperationException("You can only view complaints of your own department");
        }
        return page(request.toCriteria().withDepartmentId(departmentId), request);
    }

    @Transactional(readOnly = true)
    public List<StatusHistoryResponse> history(Long id) {
        Complaint complaint = loadEntity(id);
        accessPolicy.assertCanView(currentUser.require(), complaint);
        return historyRepository.findByComplaintIdOrderByChangedAtAscIdAsc(id).stream()
                .map(ComplaintMapper::toHistory).toList();
    }

    // ---------- citizen changes ----------

    @Transactional
    public ComplaintResponse update(Long id, UpdateComplaintRequest request) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = loadEntity(id);
        accessPolicy.assertOwner(actor, complaint);
        if (complaint.getStatus() != ComplaintStatus.SUBMITTED) {
            throw new BusinessRuleException("Only complaints in SUBMITTED status can be edited");
        }
        complaint.setTitle(request.title().trim());
        complaint.setDescription(request.description().trim());
        complaint.setLatitude(scale(request.latitude()));
        complaint.setLongitude(scale(request.longitude()));
        complaint.setAddressText(blankToNull(request.addressText()));
        if (request.category() != null) {
            complaint.setCategory(request.category());
        }
        return toResponse(complaint);
    }

    /** Withdrawal is modelled as REJECTED with a "withdrawn" remark (no extra status). */
    @Transactional
    public ComplaintResponse withdraw(Long id, WithdrawRequest request) {
        AuthenticatedUser actor = currentUser.require();
        Complaint complaint = loadEntity(id);
        accessPolicy.assertOwner(actor, complaint);
        if (!WITHDRAWABLE.contains(complaint.getStatus())) {
            throw new BusinessRuleException("A complaint can only be withdrawn while it is SUBMITTED or UNDER_REVIEW");
        }
        String reason = request == null || request.reason() == null || request.reason().isBlank()
                ? "Withdrawn by citizen" : "Withdrawn by citizen: " + request.reason().trim();
        lifecycleService.transition(complaint, ComplaintStatus.REJECTED, actor, reason);
        return toResponse(complaint);
    }

    // ---------- admin / system changes ----------

    @Transactional
    public ComplaintResponse updateClassification(Long id, ClassificationUpdateRequest request) {
        if (request.category() == null && request.priority() == null) {
            throw new BadRequestException("Provide a category and/or a priority");
        }
        Complaint complaint = loadEntity(id);
        applyClassification(complaint, request.category(), request.priority(), true);
        log.info("Classification of {} updated by {}", complaint.getComplaintNumber(), currentUser.require().getEmail());
        return toResponse(complaint);
    }

    /** Used by the AI module. Category is only overwritten when {@code overwriteCategory} or it is still OTHER. */
    @Transactional
    public void applyClassification(Long id, Category category, Priority priority, boolean overwriteCategory) {
        applyClassification(loadEntity(id), category, priority, overwriteCategory);
    }

    @Transactional
    public void markDuplicate(Long id, Long canonicalId) {
        if (id.equals(canonicalId)) {
            throw new BadRequestException("A complaint cannot be a duplicate of itself");
        }
        Complaint complaint = loadEntity(id);
        Complaint canonical = complaintRepository.findById(canonicalId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint", canonicalId));
        complaint.setDuplicateOf(canonical);
    }

    // ---------- shared with other modules ----------

    @Transactional(readOnly = true)
    public Complaint loadEntity(Long id) {
        return complaintRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint", id));
    }

    // ---------- helpers ----------

    private void applyClassification(Complaint complaint, Category category, Priority priority, boolean overwrite) {
        if (category != null && (overwrite || complaint.getCategory() == Category.OTHER)) {
            complaint.setCategory(category);
        }
        if (priority != null && (overwrite || complaint.getPriority() == Priority.MEDIUM)) {
            complaint.setPriority(priority);
        }
    }

    private ComplaintResponse toResponse(Complaint complaint) {
        return ComplaintMapper.toResponse(complaint, attachmentService.list(complaint.getId()));
    }

    private PageResponse<ComplaintSummaryResponse> page(ComplaintSearchCriteria criteria, ComplaintSearchRequest request) {
        Pageable pageable = PageRequests.of(request.page(), request.size(), request.sortBy(), request.direction(),
                SORTS, "createdAt");
        Page<Complaint> result = complaintRepository.findAll(ComplaintSpecifications.matching(criteria), pageable);
        return PageResponse.of(result, ComplaintMapper::toSummary);
    }

    private static BigDecimal scale(BigDecimal value) {
        return value.setScale(6, RoundingMode.HALF_UP);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
