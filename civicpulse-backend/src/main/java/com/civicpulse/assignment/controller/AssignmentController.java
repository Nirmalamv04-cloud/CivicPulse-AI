package com.civicpulse.assignment.controller;

import com.civicpulse.assignment.dto.AssignRequest;
import com.civicpulse.assignment.dto.AssignmentResponse;
import com.civicpulse.assignment.service.AssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/complaints/{complaintId}/assignments")
@Tag(name = "Assignments", description = "Assign and reassign complaints to departments and officers")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Assign a SUBMITTED / UNDER_REVIEW / REOPENED complaint (ADMIN)")
    public ResponseEntity<AssignmentResponse> assign(@PathVariable Long complaintId,
                                                     @Valid @RequestBody AssignRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assignmentService.assign(complaintId, request));
    }

    @PostMapping("/reassign")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Reassign an ASSIGNED / IN_PROGRESS complaint (ADMIN)")
    public ResponseEntity<AssignmentResponse> reassign(@PathVariable Long complaintId,
                                                       @Valid @RequestBody AssignRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assignmentService.reassign(complaintId, request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','DEPARTMENT_OFFICER')")
    @Operation(summary = "Assignment history of a complaint")
    public List<AssignmentResponse> history(@PathVariable Long complaintId) {
        return assignmentService.history(complaintId);
    }
}
