package com.civicpulse.auth.dto;

import com.civicpulse.user.dto.UserResponse;

public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds, UserResponse user) {
}
