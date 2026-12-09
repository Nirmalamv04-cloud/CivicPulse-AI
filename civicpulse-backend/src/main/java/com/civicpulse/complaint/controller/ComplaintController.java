package com.civicpulse.complaint.controller;

import com.civicpulse.common.response.PageResponse;
import com.civicpulse.complaint.dto.AttachmentResponse;
import com.civicpulse.complaint.dto.ClassificationUpdateRequest;
import com.civicpulse.complaint.dto.ComplaintResponse;
import com.civicpulse.complaint.dto.ComplaintSearchRequest;
import com.civicpulse.complaint.dto.ComplaintSummaryResponse;
import com.civicpulse.complaint.dto.CreateComplaintRequest;
import com.civicpulse.complaint.dto.StatusHistoryResponse;
import com.civicpulse.complaint.dto.UpdateComplaintRequest;
import com.civicpulse.complaint.dto.WithdrawRequest;
import com.civicpulse.complaint.service.ComplaintAttachmentService;
import com.civicpulse.complaint.service.ComplaintService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/complaints")
@Tag(name = "Complaints", description = "Complaint submission, search and management")
public class ComplaintController {

    private final ComplaintService complaintService;
    private final ComplaintAttachmentService attachmentService;

    public ComplaintController(ComplaintService complaintService, ComplaintAttachmentService attachmentService) {
        this.complaintService = complaintService;
        this.attachmentService = attachmentService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CITIZEN')")
    @Operation(summary = "Submit a complaint (multipart: JSON part 'data' + optional image parts 'images')")
    public ResponseEntity<ComplaintResponse> create(
            @RequestPart("data") @Valid CreateComplaintRequest data,
            @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        ComplaintResponse created = complaintService.create(data, images);
        return ResponseEntity.created(URI.create("/api/v1/complaints/" + created.id())).body(created);
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CITIZEN')")
    @Operation(summary = "List the current citizen's own complaints")
    public PageResponse<ComplaintSummaryResponse> mine(@ParameterObject @Valid ComplaintSearchRequest request) {
        return complaintService.listMine(request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','DEPARTMENT_OFFICER')")
    @Operation(summary = "Search complaints (officers are limited to their department)")
    public PageResponse<ComplaintSummaryResponse> search(@ParameterObject @Valid ComplaintSearchRequest request) {
        return complaintService.search(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a complaint (owner, admin, or officer of the assigned department)")
    public ComplaintResponse get(@PathVariable Long id) {
        return complaintService.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CITIZEN')")
    @Operation(summary = "Edit own complaint while it is still SUBMITTED")
    public ComplaintResponse update(@PathVariable Long id, @Valid @RequestBody UpdateComplaintRequest request) {
        return complaintService.update(id, request);
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('CITIZEN')")
    @Operation(summary = "Withdraw own complaint (only while SUBMITTED or UNDER_REVIEW)")
    public ComplaintResponse withdraw(@PathVariable Long id, @Valid @RequestBody(required = false) WithdrawRequest request) {
        return complaintService.withdraw(id, request);
    }

    @PatchMapping("/{id}/classification")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Override category and/or priority (ADMIN)")
    public ComplaintResponse classify(@PathVariable Long id, @Valid @RequestBody ClassificationUpdateRequest request) {
        return complaintService.updateClassification(id, request);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Status history of a complaint")
    public List<StatusHistoryResponse> history(@PathVariable Long id) {
        return complaintService.history(id);
    }

    @PostMapping(value = "/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CITIZEN')")
    @Operation(summary = "Add images to own complaint")
    public ResponseEntity<List<AttachmentResponse>> addAttachments(
            @PathVariable Long id, @RequestPart("images") List<MultipartFile> images) {
        return ResponseEntity.status(HttpStatus.CREATED).body(attachmentService.addToExisting(id, images));
    }

    @GetMapping("/{id}/attachments")
    @Operation(summary = "List a complaint's images")
    public List<AttachmentResponse> attachments(@PathVariable Long id) {
        return attachmentService.listForUser(id);
    }

    @GetMapping("/{id}/attachments/{attachmentId}/file")
    @Operation(summary = "Download one complaint image (authorised callers only)")
    public ResponseEntity<Resource> attachmentFile(@PathVariable Long id, @PathVariable Long attachmentId) {
        return attachmentService.download(id, attachmentId).toResponse();
    }
}
