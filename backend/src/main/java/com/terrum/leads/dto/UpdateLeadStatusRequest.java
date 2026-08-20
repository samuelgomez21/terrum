package com.terrum.leads.dto;

import com.terrum.leads.entity.LeadStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateLeadStatusRequest(
        @NotNull(message = "El estado del lead es obligatorio")
        LeadStatus status
) {
}
