package com.terrum.projects.dto;

import com.terrum.projects.entity.LotStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreateLotRequest(
        @NotBlank(message = "El codigo del lote es obligatorio")
        @Size(max = 40, message = "El codigo del lote no puede superar 40 caracteres")
        String code,

        @NotNull(message = "El area del lote es obligatoria")
        @DecimalMin(value = "1.0", message = "El area del lote debe ser mayor a cero")
        BigDecimal areaSquareMeters,

        @NotNull(message = "El precio del lote es obligatorio")
        @DecimalMin(value = "1.0", message = "El precio del lote debe ser mayor a cero")
        BigDecimal price,

        @NotNull(message = "El estado del lote es obligatorio")
        LotStatus status,

        @Size(max = 80, message = "La topografia no puede superar 80 caracteres")
        String topography,

        @Size(max = 240, message = "La observacion comercial no puede superar 240 caracteres")
        String commercialNote
) {
}
