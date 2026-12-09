package com.civicpulse.complaint.controller;

import com.civicpulse.complaint.dto.ChangeStatusRequest;
import com.civicpulse.complaint.dto.StatusChangeResponse;
import com.civicpulse.complaint.service.ComplaintLifecycleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/complaints/{id}/status")
@Tag(name = "Complaint lifecycle", description = "Validated status transitions")
public class ComplaintLifecycleController {

    private final ComplaintLifecycleService lifecycleService;

    public ComplaintLifecycleController(ComplaintLifecycleService lifecycleService) {
        this.lifecycleService = lifecycleService;
    }

    @PostMapping
    @Operation(summary = "Change status. Validity and permission depend on current status, caller role and ownership")
    public StatusChangeResponse change(@PathVariable Long id, @Valid @RequestBody ChangeStatusRequest request) {
        return lifecycleService.changeStatus(id, request);
    }
}
