package com.civicpulse.department.mapper;

import com.civicpulse.department.dto.DepartmentResponse;
import com.civicpulse.department.entity.Department;

public final class DepartmentMapper {

    private DepartmentMapper() {
    }

    public static DepartmentResponse toResponse(Department d) {
        return new DepartmentResponse(d.getId(), d.getName(), d.getCode(), d.getDescription(), d.isActive());
    }
}
