package com.civicpulse.ai.controller;

import com.civicpulse.ai.dto.AiPredictionResponse;
import com.civicpulse.ai.dto.AiReviewRequest;
import com.civicpulse.ai.dto.DuplicateLinkResponse;
import com.civicpulse.ai.dto.DuplicateReviewRequest;
import com.civicpulse.ai.service.AiReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/complaints/{complaintId}")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "AI review", description = "AI predictions and duplicate suggestions (ADMIN only)")
public class AiController {

    private final AiReviewService reviewService;

    public AiController(AiReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/ai-prediction")
    @Operation(summary = "Latest AI prediction for a complaint")
    public AiPredictionResponse prediction(@PathVariable Long complaintId) {
        return reviewService.getLatest(complaintId);
    }

    @PostMapping("/ai-prediction/reanalyze")
    @Operation(summary = "Run the AI analysis again (synchronous)")
    public AiPredictionResponse reanalyze(@PathVariable Long complaintId) {
        return reviewService.reanalyze(complaintId);
    }

    @PutMapping("/ai-prediction/review")
    @Operation(summary = "Accept, correct or reject the latest AI prediction")
    public AiPredictionResponse review(@PathVariable Long complaintId, @Valid @RequestBody AiReviewRequest request) {
        return reviewService.review(complaintId, request);
    }

    @GetMapping("/duplicates")
    @Operation(summary = "Suspected duplicates of a complaint")
    public List<DuplicateLinkResponse> duplicates(@PathVariable Long complaintId) {
        return reviewService.duplicates(complaintId);
    }

    @PutMapping("/duplicates/{linkId}/review")
    @Operation(summary = "Confirm or dismiss a suspected duplicate")
    public DuplicateLinkResponse reviewDuplicate(@PathVariable Long complaintId, @PathVariable Long linkId,
                                                 @Valid @RequestBody DuplicateReviewRequest request) {
        return reviewService.reviewDuplicate(complaintId, linkId, request);
    }
}
