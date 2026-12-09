package com.civicpulse.department.dto;

import jakarta.validation.constraints.NotNull;

public record AssignOfficerRequest(@NotNull Long userId) {
}
