package com.civicpulse.support;

import com.civicpulse.config.CivicPulseProperties;
import java.time.Duration;
import java.util.List;
import org.springframework.util.unit.DataSize;

/** Builds a valid CivicPulseProperties for plain unit tests (no Spring context needed). */
public final class TestProperties {

    /** Test-only key (48 bytes, Base64). Never used outside tests. */
    public static final String JWT_SECRET = "dW5pdC10ZXN0LW9ubHktc2VjcmV0LWtleS0wMTIzNDU2Nzg5LWFiY2RlZmdoaWo=";

    private TestProperties() {
    }

    public static CivicPulseProperties create() {
        return create(true, Duration.ofMinutes(30), JWT_SECRET);
    }

    public static CivicPulseProperties create(boolean aiEnabled) {
        return create(aiEnabled, Duration.ofMinutes(30), JWT_SECRET);
    }

    public static CivicPulseProperties create(boolean aiEnabled, Duration jwtTtl, String jwtSecret) {
        return new CivicPulseProperties(
                new CivicPulseProperties.Jwt(jwtSecret, "civicpulse-test", jwtTtl),
                new CivicPulseProperties.Bootstrap("", "", ""),
                new CivicPulseProperties.Cors(List.of("http://localhost:5173"), List.of("GET", "POST"), Duration.ofHours(1)),
                new CivicPulseProperties.Storage(CivicPulseProperties.StorageType.LOCAL, "./target/test-uploads",
                        DataSize.ofMegabytes(10), 5, List.of("image/jpeg", "image/png", "image/webp")),
                new CivicPulseProperties.Ai(aiEnabled, "http://localhost:8000", Duration.ofSeconds(2),
                        Duration.ofSeconds(10), 0.60, 0.80, 300, 90, 25),
                new CivicPulseProperties.ComplaintSettings("CP", 14, 3),
                new CivicPulseProperties.LocationSettings(0.01, 2000));
    }
}
