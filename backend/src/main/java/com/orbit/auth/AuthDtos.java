package com.orbit.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required.")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
            String fullName,

            @NotBlank(message = "Email is required.")
            @Email(message = "Enter a valid email address.")
            @Size(max = 320)
            String email,

            @NotBlank(message = "Password is required.")
            @Size(min = 8, max = 128, message = "Password must be at least 8 characters.")
            String password,

            String timezone
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required.")
            @Email(message = "Enter a valid email address.")
            String email,

            @NotBlank(message = "Password is required.")
            String password
    ) {}

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required.")
            String currentPassword,

            @NotBlank(message = "New password is required.")
            @Size(min = 8, max = 128, message = "New password must be at least 8 characters.")
            String newPassword
    ) {}

    public record UserSummary(
            UUID id,
            String email,
            String fullName,
            String role,
            Instant createdAt
    ) {}

    public record AuthResponse(
            String accessToken,
            String tokenType,
            long expiresInSeconds,
            UserSummary user
    ) {}
}

