package com.civicpulse.assignment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** officerId is optional: a complaint can first be routed to a department, then to an officer. */
public record AssignRequest(
        @NotNull Long departmentId,
        Long officerId,
        @Size(max = 1000) String remarks) {
}
