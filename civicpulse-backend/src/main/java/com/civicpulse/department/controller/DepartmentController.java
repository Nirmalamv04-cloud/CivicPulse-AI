package com.civicpulse.department.controller;

import com.civicpulse.department.dto.AssignOfficerRequest;
import com.civicpulse.department.dto.DepartmentRequest;
import com.civicpulse.department.dto.DepartmentResponse;
import com.civicpulse.department.service.DepartmentService;
import com.civicpulse.user.dto.UserResponse;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/departments")
@Tag(name = "Departments", description = "Department and officer management")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a department (ADMIN)")
    public ResponseEntity<DepartmentResponse> create(@Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(departmentService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a department (ADMIN)")
    public DepartmentResponse update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return departmentService.update(id, request);
    }

    @GetMapping
    @Operation(summary = "List departments (non-admins see active ones only)")
    public List<DepartmentResponse> list(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return departmentService.list(activeOnly);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a department")
    public DepartmentResponse get(@PathVariable Long id) {
        return departmentService.get(id);
    }

    @PostMapping("/{id}/officers")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Assign an existing user as an officer of this department (ADMIN)")
    public UserResponse assignOfficer(@PathVariable Long id, @Valid @RequestBody AssignOfficerRequest request) {
        return departmentService.assignOfficer(id, request.userId());
    }

    @GetMapping("/{id}/officers")
    @PreAuthorize("hasAnyRole('ADMIN','DEPARTMENT_OFFICER')")
    @Operation(summary = "List the officers of this department (ADMIN, or officers of the same department)")
    public List<UserResponse> officers(@PathVariable Long id) {
        return departmentService.listOfficers(id);
    }
}
