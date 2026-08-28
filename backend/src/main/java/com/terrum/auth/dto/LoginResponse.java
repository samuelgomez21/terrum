package com.terrum.auth.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record LoginResponse(
        boolean requiresTwoFactor,
        UUID challengeId,
        OffsetDateTime challengeExpiresAt
) {
    public static LoginResponse twoFactor(UUID challengeId, OffsetDateTime expiresAt) {
        return new LoginResponse(true, challengeId, expiresAt);
    }

    public static LoginResponse authenticated() {
        return new LoginResponse(false, null, null);
    }
}
