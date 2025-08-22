package com.bytebrain.api.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {}

    public record SignupRequest(String fullName, String email, String password) {}
    public record LoginRequest(String email, String password) {}
    public record RefreshRequest(String refreshToken) {}

    public record AuthResponse(
            boolean success,
            String message,
            UserProfile user,
            String accessToken,
            String refreshToken,
            long expiresIn
    ) {}

    public record TokenValidationResponse(boolean valid, Instant expiresAt, UserProfile user) {}

    public record UserProfile(
            UUID id,
            String fullName,
            String email,
            String profileImageUrl,
            Instant createdAt,
            Instant lastLoginAt,
            boolean isEmailVerified,
            Map<String, Object> preferences
    ) {}

    public record UpdateProfileRequest(String fullName, String profileImageUrl, Map<String, Object> preferences) {}

    public record SyncUploadRequest(
            String deviceId,
            String dataset,
            long version,
            Map<String, Long> clock,
            String data,
            String contentHash
    ) {}

    public record SyncDownloadResponse(
            String deviceId,
            String dataset,
            long version,
            Map<String, Long> clock,
            String data,
            String contentHash,
            Instant createdAt
    ) {}
}

