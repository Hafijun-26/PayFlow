package com.payflow.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;
import com.payflow.user.RoleName;

public record UserRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String initialPassword,
        @NotBlank @Size(max = 120) String fullName,
        Set<RoleName> roles
) {
}
