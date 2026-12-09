package com.civicpulse.user.dto;

import com.civicpulse.user.entity.Role;
import java.time.Instant;

public record UserResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        Role role,
        Long departmentId,
        boolean enabled,
        Instant createdAt) {
}
