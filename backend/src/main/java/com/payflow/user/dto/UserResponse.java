package com.payflow.user.dto;

import com.payflow.user.RoleName;

import java.time.Instant;
import java.util.Set;

public record UserResponse(Long id, String email, String fullName, boolean enabled,
                           Set<RoleName> roles, Instant createdAt) {
}
