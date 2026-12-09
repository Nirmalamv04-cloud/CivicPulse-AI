package com.civicpulse.department.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DepartmentRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Pattern(regexp = "^[A-Z0-9_]{2,30}$", message = "Code must be 2-30 characters: A-Z, 0-9 and _")
        String code,
        @Size(max = 1000) String description,
        Boolean active) {
}
