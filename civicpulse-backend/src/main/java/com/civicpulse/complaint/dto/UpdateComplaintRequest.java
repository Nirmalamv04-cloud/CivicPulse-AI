package com.civicpulse.complaint.dto;

import com.civicpulse.complaint.enums.Category;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdateComplaintRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(min = 10, max = 5000) String description,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude,
        @Size(max = 500) String addressText,
        Category category) {
}
