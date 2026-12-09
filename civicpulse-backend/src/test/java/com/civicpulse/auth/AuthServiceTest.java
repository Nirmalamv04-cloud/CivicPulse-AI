package com.civicpulse.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.civicpulse.auth.dto.AuthResponse;
import com.civicpulse.auth.dto.LoginRequest;
import com.civicpulse.auth.service.AuthService;
import com.civicpulse.common.exception.ForbiddenOperationException;
import com.civicpulse.common.exception.InvalidCredentialsException;
import com.civicpulse.security.JwtService;
import com.civicpulse.support.TestProperties;
import com.civicpulse.user.entity.Role;
import com.civicpulse.user.entity.User;
import com.civicpulse.user.service.UserService;
import java.time.Clock;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserService userService;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private AuthService authService;

    @BeforeEach
    void setUp() {
        JwtService jwt = new JwtService(TestProperties.create(), Clock.systemUTC());
        authService = new AuthService(userService, encoder, jwt);
    }

    private User user(boolean enabled) {
        User u = new User();
        ReflectionTestUtils.setField(u, "id", 5L);
        u.setEmail("citizen@example.com");
        u.setFullName("Asha Rao");
        u.setPasswordHash(encoder.encode("CorrectHorse1"));
        u.setRole(Role.CITIZEN);
        u.setEnabled(enabled);
        return u;
    }

    @Test
    void login_withCorrectPassword_returnsBearerToken() {
        when(userService.findByEmail("citizen@example.com")).thenReturn(Optional.of(user(true)));

        AuthResponse response = authService.login(new LoginRequest("citizen@example.com", "CorrectHorse1"));

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().email()).isEqualTo("citizen@example.com");
        assertThat(response.user().role()).isEqualTo(Role.CITIZEN);
    }

    @Test
    void login_withWrongPassword_isRejectedWithGenericError() {
        when(userService.findByEmail("citizen@example.com")).thenReturn(Optional.of(user(true)));

        assertThatThrownBy(() -> authService.login(new LoginRequest("citizen@example.com", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void login_withUnknownEmail_isIndistinguishableFromWrongPassword() {
        when(userService.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@example.com", "whatever1")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void login_toDisabledAccount_isForbidden() {
        when(userService.findByEmail("citizen@example.com")).thenReturn(Optional.of(user(false)));

        assertThatThrownBy(() -> authService.login(new LoginRequest("citizen@example.com", "CorrectHorse1")))
                .isInstanceOf(ForbiddenOperationException.class);
    }
}
