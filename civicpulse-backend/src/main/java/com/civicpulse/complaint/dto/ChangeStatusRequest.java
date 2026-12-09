package com.civicpulse.complaint.dto;

import com.civicpulse.complaint.enums.ComplaintStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeStatusRequest(
        @NotNull ComplaintStatus newStatus,
        @Size(max = 1000) String remarks) {
}
