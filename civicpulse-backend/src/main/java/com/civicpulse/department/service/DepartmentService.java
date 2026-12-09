package com.civicpulse.department.service;

import com.civicpulse.common.exception.BusinessRuleException;
import com.civicpulse.common.exception.DuplicateResourceException;
import com.civicpulse.common.exception.ForbiddenOperationException;
import com.civicpulse.common.exception.ResourceNotFoundException;
import com.civicpulse.department.dto.DepartmentRequest;
import com.civicpulse.department.dto.DepartmentResponse;
import com.civicpulse.department.entity.Department;
import com.civicpulse.department.mapper.DepartmentMapper;
import com.civicpulse.department.repository.DepartmentRepository;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.CurrentUserProvider;
import com.civicpulse.user.dto.UserResponse;
import com.civicpulse.user.service.UserService;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final UserService userService;
    private final CurrentUserProvider currentUser;

    public DepartmentService(DepartmentRepository departmentRepository, UserService userService,
                             CurrentUserProvider currentUser) {
        this.departmentRepository = departmentRepository;
        this.userService = userService;
        this.currentUser = currentUser;
    }

    @Transactional
    public DepartmentResponse create(DepartmentRequest request) {
        String name = request.name().trim();
        String code = request.code().trim().toUpperCase();
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A department named '" + name + "' already exists");
        }
        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("A department with code '" + code + "' already exists");
        }
        Department department = new Department();
        department.setName(name);
        department.setCode(code);
        department.setDescription(request.description());
        department.setActive(request.active() == null || request.active());
        return DepartmentMapper.toResponse(departmentRepository.save(department));
    }

    @Transactional
    public DepartmentResponse update(Long id, DepartmentRequest request) {
        Department department = getEntity(id);
        String name = request.name().trim();
        String code = request.code().trim().toUpperCase();
        if (!department.getName().equalsIgnoreCase(name) && departmentRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A department named '" + name + "' already exists");
        }
        if (!department.getCode().equalsIgnoreCase(code) && departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("A department with code '" + code + "' already exists");
        }
        department.setName(name);
        department.setCode(code);
        department.setDescription(request.description());
        if (request.active() != null) {
            department.setActive(request.active());
        }
        return DepartmentMapper.toResponse(department);
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> list(boolean activeOnly) {
        AuthenticatedUser actor = currentUser.require();
        // Only administrators may see inactive departments.
        List<Department> departments = (activeOnly || !actor.isAdmin())
                ? departmentRepository.findAllByActiveTrueOrderByNameAsc()
                : departmentRepository.findAllByOrderByNameAsc();
        return departments.stream().map(DepartmentMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DepartmentResponse get(Long id) {
        return DepartmentMapper.toResponse(getEntity(id));
    }

    @Transactional
    public UserResponse assignOfficer(Long departmentId, Long userId) {
        Department department = getEntity(departmentId);
        if (!department.isActive()) {
            throw new BusinessRuleException("Cannot assign officers to an inactive department");
        }
        return userService.assignToDepartment(userId, departmentId);
    }

    /** Admins see any department's officers; officers only their own department's. */
    @Transactional(readOnly = true)
    public List<UserResponse> listOfficers(Long departmentId) {
        AuthenticatedUser actor = currentUser.require();
        if (!actor.isAdmin() && !(actor.isOfficer() && departmentId.equals(actor.getDepartmentId()))) {
            throw new ForbiddenOperationException("You can only view officers of your own department");
        }
        getEntity(departmentId);
        return userService.findOfficers(departmentId);
    }

    // ---------- used by other modules ----------

    @Transactional(readOnly = true)
    public Department getEntity(Long id) {
        return departmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Department", id));
    }

    @Transactional(readOnly = true)
    public Department getActiveEntity(Long id) {
        Department department = getEntity(id);
        if (!department.isActive()) {
            throw new BusinessRuleException("Department '" + department.getName() + "' is inactive");
        }
        return department;
    }

    @Transactional(readOnly = true)
    public Optional<Department> findActiveByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return departmentRepository.findByCodeIgnoreCase(code.trim()).filter(Department::isActive);
    }
}
