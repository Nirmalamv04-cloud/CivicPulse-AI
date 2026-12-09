package com.civicpulse.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "civicpulse")
public record CivicPulseProperties(
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Bootstrap bootstrap,
        @Valid @NotNull Cors cors,
        @Valid @NotNull Storage storage,
        @Valid @NotNull Ai ai,
        @Valid @NotNull ComplaintSettings complaint,
        @Valid @NotNull LocationSettings location) {

    public record Jwt(
            @NotBlank
            @Size(min = 44, message = "JWT_SECRET must be a Base64 key of at least 44 characters (256 bits). "
                    + "Generate one with: openssl rand -base64 48")
            String secret,
            @NotBlank String issuer,
            @NotNull Duration accessTokenTtl) {
    }

    /** Optional first-admin bootstrap. Both email and password must be set for it to run. */
    public record Bootstrap(String adminEmail, String adminPassword, String adminName) {
    }

    public record Cors(
            @NotEmpty List<String> allowedOrigins,
            @NotEmpty List<String> allowedMethods,
            @NotNull Duration maxAge) {
    }

    public enum StorageType {
        LOCAL
    }

    public record Storage(
            @NotNull StorageType type,
            @NotBlank String localRoot,
            @NotNull DataSize maxFileSize,
            @Min(1) int maxFilesPerComplaint,
            @NotEmpty List<String> allowedContentTypes) {
    }

    public record Ai(
            boolean enabled,
            @NotBlank String baseUrl,
            @NotNull Duration connectTimeout,
            @NotNull Duration readTimeout,
            @DecimalMin("0.0") @DecimalMax("1.0") double autoApplyMinConfidence,
            @DecimalMin("0.0") @DecimalMax("1.0") double duplicateThreshold,
            @Positive double duplicateRadiusMeters,
            @Min(1) int duplicateLookbackDays,
            @Min(1) int duplicateMaxCandidates) {
    }

    public record ComplaintSettings(
            @NotBlank String numberPrefix,
            @Min(1) int reopenWindowDays,
            @Min(0) int maxReopens) {
    }

    public record LocationSettings(
            @Positive double hotspotCellSizeDegrees,
            @Min(1) int maxMapMarkers) {
    }
}
