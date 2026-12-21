package com.payflow.auth.dto;

import com.payflow.user.dto.UserResponse;

public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds,
                           UserResponse user) {
}
