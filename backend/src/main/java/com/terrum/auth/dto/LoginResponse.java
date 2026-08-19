package com.terrum.auth.dto;

public record LoginResponse(
        String tokenType,
        String accessToken,
        String role
) {
}
