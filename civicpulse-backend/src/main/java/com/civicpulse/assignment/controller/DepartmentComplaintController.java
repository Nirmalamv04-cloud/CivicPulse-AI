package com.civicpulse.assignment.controller;

import com.civicpulse.assignment.dto.WorkloadResponse;
import com.civicpulse.assignment.service.DepartmentWorkloadService;
import com.civicpulse.common.response.PageResponse;
import com.civicpulse.complaint.dto.ComplaintSearchRequest;
import com.civicpulse.complaint.dto.ComplaintSummaryResponse;
import com.civicpulse.complaint.service.ComplaintService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Department-scoped complaint views. They live in the assignment module because they need both the
 * department and complaint modules (which must not depend on each other).
 */
@RestController
@RequestMapping("/api/v1/departments/{departmentId}")
@Tag(name = "Departments", description = "Department management")
public class DepartmentComplaintController {

    private final ComplaintService complaintService;
    private final DepartmentWorkloadService workloadService;

    public DepartmentComplaintController(ComplaintService complaintService, DepartmentWorkloadService workloadService) {
        this.complaintService = complaintService;
        this.workloadService = workloadService;
    }

    @GetMapping("/complaints")
    @PreAuthorize("hasAnyRole('ADMIN','DEPARTMENT_OFFICER')")
    @Operation(summary = "Complaints currently assigned to a department")
    public PageResponse<ComplaintSummaryResponse> complaints(@PathVariable Long departmentId,
                                                             @ParameterObject @Valid ComplaintSearchRequest request) {
        return complaintService.searchByDepartment(departmentId, request);
    }

    @GetMapping("/workload")
    @PreAuthorize("hasAnyRole('ADMIN','DEPARTMENT_OFFICER')")
    @Operation(summary = "Workload of a department: counts by status and open complaints per officer")
    public WorkloadResponse workload(@PathVariable Long departmentId) {
        return workloadService.workload(departmentId);
    }
}
