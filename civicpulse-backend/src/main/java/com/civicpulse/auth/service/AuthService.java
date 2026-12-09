package com.civicpulse.auth.service;

import com.civicpulse.auth.dto.AuthResponse;
import com.civicpulse.auth.dto.LoginRequest;
import com.civicpulse.common.exception.ForbiddenOperationException;
import com.civicpulse.common.exception.InvalidCredentialsException;
import com.civicpulse.security.AuthenticatedUser;
import com.civicpulse.security.JwtService;
import com.civicpulse.user.dto.RegisterRequest;
import com.civicpulse.user.entity.User;
import com.civicpulse.user.mapper.UserMapper;
import com.civicpulse.user.service.UserService;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    /** Used to keep login timing similar whether or not the email exists. */
    private final String dummyHash;

    public AuthService(UserService userService, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public AuthResponse register(RegisterRequest request) {
        User user = userService.registerCitizen(request);
        log.info("Citizen registered: {}", user.getEmail());
        return buildResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userService.findByEmail(request.email()).orElse(null);
        String hash = user != null ? user.getPasswordHash() : dummyHash;
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);

        if (user == null || !passwordMatches) {
            log.warn("Failed login attempt for {}", request.email());
            throw new InvalidCredentialsException();
        }
        if (!user.isEnabled()) {
            throw new ForbiddenOperationException("This account has been disabled");
        }
        return buildResponse(user);
    }

    private AuthResponse buildResponse(User user) {
        String token = jwtService.generateToken(AuthenticatedUser.from(user));
        return new AuthResponse(token, "Bearer", jwtService.getTtlSeconds(), UserMapper.toResponse(user));
    }
}
