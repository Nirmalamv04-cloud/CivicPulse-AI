package com.civicpulse.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 72, message = "Password must be 8-72 characters") String password,
        @NotBlank @Size(max = 150) String fullName,
        @Pattern(regexp = "^[+]?[0-9 ()-]{7,20}$", message = "Invalid phone number") String phone) {
}
