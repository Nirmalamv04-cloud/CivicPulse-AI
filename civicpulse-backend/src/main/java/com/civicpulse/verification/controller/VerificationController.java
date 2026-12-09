package com.civicpulse.verification.controller;

import com.civicpulse.complaint.dto.StatusChangeResponse;
import com.civicpulse.verification.dto.EvidenceResponse;
import com.civicpulse.verification.dto.EvidenceReviewRequest;
import com.civicpulse.verification.dto.FeedbackRequest;
import com.civicpulse.verification.dto.FeedbackResponse;
import com.civicpulse.verification.dto.ReopenRequest;
import com.civicpulse.verification.service.EvidenceService;
import com.civicpulse.verification.service.FeedbackService;
import com.civicpulse.verification.service.ReopenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@Validated
@RequestMapping("/api/v1/complaints/{complaintId}")
@Tag(name = "Resolution verification", description = "Resolution evidence, citizen feedback and reopening")
public class VerificationController {

    private final EvidenceService evidenceService;
    private final FeedbackService feedbackService;
    private final ReopenService reopenService;

    public VerificationController(EvidenceService evidenceService, FeedbackService feedbackService,
                                  ReopenService reopenService) {
        this.evidenceService = evidenceService;
        this.feedbackService = feedbackService;
        this.reopenService = reopenService;
    }

    @PostMapping(value = "/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','DEPARTMENT_OFFICER')")
    @Operation(summary = "Upload resolution evidence (image) for a complaint")
    public ResponseEntity<EvidenceResponse> uploadEvidence(
            @PathVariable Long complaintId,
            @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) @Size(max = 1000) String description) {
        return ResponseEntity.status(HttpStatus.CREATED).body(evidenceService.upload(complaintId, file, description));
    }

    @GetMapping("/evidence")
    @Operation(summary = "List resolution evidence (citizens see approved items only)")
    public List<EvidenceResponse> evidence(@PathVariable Long complaintId) {
        return evidenceService.list(complaintId);
    }

    @GetMapping("/evidence/{evidenceId}/file")
    @Operation(summary = "Download an evidence image")
    public ResponseEntity<Resource> evidenceFile(@PathVariable Long complaintId, @PathVariable Long evidenceId) {
        return evidenceService.download(complaintId, evidenceId).toResponse();
    }

    @PutMapping("/evidence/{evidenceId}/review")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Approve or reject evidence (ADMIN)")
    public EvidenceResponse reviewEvidence(@PathVariable Long complaintId, @PathVariable Long evidenceId,
                                           @Valid @RequestBody EvidenceReviewRequest request) {
        return evidenceService.review(complaintId, evidenceId, request);
    }

    @PostMapping("/feedback")
    @PreAuthorize("hasRole('CITIZEN')")
    @Operation(summary = "Give (or update) feedback on a resolved complaint; a satisfied citizen closes it")
    public FeedbackResponse submitFeedback(@PathVariable Long complaintId, @Valid @RequestBody FeedbackRequest request) {
        return feedbackService.submit(complaintId, request);
    }

    @GetMapping("/feedback")
    @Operation(summary = "Get the feedback for a complaint")
    public FeedbackResponse feedback(@PathVariable Long complaintId) {
        return feedbackService.get(complaintId);
    }

    @PostMapping("/reopen")
    @PreAuthorize("hasAnyRole('CITIZEN','ADMIN')")
    @Operation(summary = "Reopen a RESOLVED or CLOSED complaint (citizens: within the configured window)")
    public StatusChangeResponse reopen(@PathVariable Long complaintId, @Valid @RequestBody ReopenRequest request) {
        return reopenService.reopen(complaintId, request);
    }
}
