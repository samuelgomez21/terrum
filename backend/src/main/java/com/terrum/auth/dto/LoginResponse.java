package com.terrum.auth.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record LoginResponse(
        String tokenType,
        String accessToken,
        String role,
        boolean requiresTwoFactor,
        UUID challengeId,
        OffsetDateTime challengeExpiresAt
) {
    public static LoginResponse twoFactor(UUID challengeId, OffsetDateTime expiresAt) {
        return new LoginResponse(null, null, null, true, challengeId, expiresAt);
    }

    public static LoginResponse authenticated(String tokenType, String accessToken, String role) {
        return new LoginResponse(tokenType, accessToken, role, false, null, null);
    }
}
