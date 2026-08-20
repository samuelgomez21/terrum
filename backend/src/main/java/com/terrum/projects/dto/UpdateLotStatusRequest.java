package com.terrum.projects.dto;

import com.terrum.projects.entity.LotStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateLotStatusRequest(
        @NotNull(message = "El estado del lote es obligatorio")
        LotStatus status
) {
}
