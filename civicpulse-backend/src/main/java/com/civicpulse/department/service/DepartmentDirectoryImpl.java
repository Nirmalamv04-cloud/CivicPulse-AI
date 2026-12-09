package com.civicpulse.department.service;

import com.civicpulse.department.entity.Department;
import com.civicpulse.department.repository.DepartmentRepository;
import com.civicpulse.user.service.DepartmentDirectory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Implements the user module's port. Kept separate from DepartmentService to avoid a bean cycle. */
@Component
public class DepartmentDirectoryImpl implements DepartmentDirectory {

    private final DepartmentRepository departmentRepository;

    public DepartmentDirectoryImpl(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActiveDepartment(Long departmentId) {
        return departmentId != null && departmentRepository.findById(departmentId)
                .map(Department::isActive).orElse(false);
    }
}
