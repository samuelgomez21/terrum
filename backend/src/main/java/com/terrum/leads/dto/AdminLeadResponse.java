package com.terrum.leads.dto;

import com.terrum.leads.entity.LeadStatus;
import java.time.OffsetDateTime;

public record AdminLeadResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        String message,
        String source,
        LeadStatus status,
        Long projectId,
        String projectName,
        Long lotId,
        String lotCode,
        OffsetDateTime createdAt
) {
}
