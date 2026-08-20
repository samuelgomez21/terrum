package com.terrum.projects.dto;

import com.terrum.projects.entity.ProjectStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;
import java.math.BigDecimal;
import java.util.List;

public record CreateProjectRequest(
        @NotBlank(message = "El nombre del proyecto es obligatorio")
        @Size(max = 160, message = "El nombre no puede superar 160 caracteres")
        String name,

        @NotBlank(message = "La ubicacion es obligatoria")
        @Size(max = 160, message = "La ubicacion no puede superar 160 caracteres")
        String location,

        @NotBlank(message = "La descripcion es obligatoria")
        String description,

        @Size(max = 280, message = "La descripcion corta no puede superar 280 caracteres")
        String shortDescription,

        @NotNull(message = "El estado del proyecto es obligatorio")
        ProjectStatus status,

        @NotNull(message = "El precio base es obligatorio")
        @DecimalMin(value = "1.0", message = "El precio base debe ser mayor a cero")
        BigDecimal startingPrice,

        @NotBlank(message = "El rango de area es obligatorio")
        @Size(max = 80, message = "El rango de area no puede superar 80 caracteres")
        String areaRange,

        Boolean featured,

        Boolean published,

        Integer sortOrder,

        @URL(message = "La URL de la imagen principal no es valida")
        String mainImageUrl,

        @Size(max = 180, message = "El meta titulo no puede superar 180 caracteres")
        String metaTitle,

        @Size(max = 300, message = "La meta descripcion no puede superar 300 caracteres")
        String metaDescription,

        @Valid
        @NotEmpty(message = "Debe registrar al menos un lote")
        List<CreateLotRequest> lots
) {
}
