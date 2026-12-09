package com.civicpulse.user.dto;

import com.civicpulse.user.entity.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateRoleRequest(@NotNull Role role, Long departmentId) {
}
