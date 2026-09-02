package com.terrum.concierge.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.terrum.concierge.model.SearchIntent;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record ConciergeMessageRequest(
        @Size(max = 80, message = "La sesion no puede superar 80 caracteres")
        String sessionId,

        @NotBlank(message = "El mensaje es obligatorio")
        @Size(max = 500, message = "El mensaje no puede superar 500 caracteres")
        String message,

        @Valid
        SearchIntent currentIntent,

        @Min(value = 0, message = "La pagina no puede ser negativa")
        @Max(value = 20, message = "La pagina maxima es 20")
        Integer page,

        @Min(value = 1, message = "El tamano minimo es 1")
        @Max(value = 12, message = "El tamano maximo es 12")
        Integer size
) {
}
