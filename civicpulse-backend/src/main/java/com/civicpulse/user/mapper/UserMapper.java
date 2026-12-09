package com.civicpulse.user.mapper;

import com.civicpulse.user.dto.UserResponse;
import com.civicpulse.user.entity.User;

public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getPhone(),
                user.getRole(), user.getDepartmentId(), user.isEnabled(), user.getCreatedAt());
    }
}
