package com.civicpulse.complaint.dto;

import jakarta.validation.constraints.Size;

public record WithdrawRequest(@Size(max = 500) String reason) {
}
