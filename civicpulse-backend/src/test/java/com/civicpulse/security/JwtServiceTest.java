package com.civicpulse.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.civicpulse.support.TestProperties;
import com.civicpulse.user.entity.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private final AuthenticatedUser user =
            new AuthenticatedUser(7L, "citizen@example.com", "hash", Role.CITIZEN, null, true);

    private JwtService service(Duration ttl, String secret) {
        return new JwtService(TestProperties.create(true, ttl, secret), Clock.systemUTC());
    }

    @Test
    void generatedToken_canBeParsed() {
        JwtService service = service(Duration.ofMinutes(5), TestProperties.JWT_SECRET);
        Claims claims = service.parse(service.generateToken(user));

        assertThat(claims.getSubject()).isEqualTo("citizen@example.com");
        assertThat(claims.get("role", String.class)).isEqualTo("CITIZEN");
        assertThat(claims.get("uid", Number.class).longValue()).isEqualTo(7L);
        assertThat(claims.getIssuer()).isEqualTo("civicpulse-test");
    }

    @Test
    void tamperedToken_isRejected() {
        JwtService service = service(Duration.ofMinutes(5), TestProperties.JWT_SECRET);
        String token = service.generateToken(user);
        String tampered = token.substring(0, token.length() - 3) + (token.endsWith("AAA") ? "BBB" : "AAA");

        assertThatThrownBy(() -> service.parse(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherKey_isRejected() {
        String otherSecret = Base64.getEncoder()
                .encodeToString("another-unit-test-secret-key-0123456789-zzzzz".getBytes(StandardCharsets.UTF_8));
        String token = service(Duration.ofMinutes(5), otherSecret).generateToken(user);

        assertThatThrownBy(() -> service(Duration.ofMinutes(5), TestProperties.JWT_SECRET).parse(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void expiredToken_isRejected() {
        JwtService service = service(Duration.ofSeconds(-30), TestProperties.JWT_SECRET);
        String token = service.generateToken(user);

        assertThatThrownBy(() -> service.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void ttlSeconds_matchesConfiguration() {
        assertThat(service(Duration.ofMinutes(30), TestProperties.JWT_SECRET).getTtlSeconds()).isEqualTo(1800);
    }
}
