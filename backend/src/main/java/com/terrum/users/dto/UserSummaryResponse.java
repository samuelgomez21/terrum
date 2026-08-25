package com.terrum.users.dto;

import com.terrum.users.entity.UserRole;
import java.time.OffsetDateTime;

public record UserSummaryResponse(
        Long id,
        String fullName,
        String email,
        UserRole role,
        boolean enabled,
        OffsetDateTime createdAt,
        String invitationStatus
) {
}
