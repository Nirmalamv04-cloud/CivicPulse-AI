package com.civicpulse.user.dto;

import com.civicpulse.user.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Admin-only: create an account with any role. departmentId is required for DEPARTMENT_OFFICER. */
public record CreateUserRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 150) String fullName,
        @Pattern(regexp = "^[+]?[0-9 ()-]{7,20}$", message = "Invalid phone number") String phone,
        @NotNull Role role,
        Long departmentId) {
}
