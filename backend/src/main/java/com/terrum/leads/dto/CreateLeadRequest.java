package com.terrum.leads.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateLeadRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 160, message = "El nombre no puede superar 160 caracteres")
        String fullName,

        @NotBlank(message = "El telefono o WhatsApp es obligatorio")
        @Size(max = 40, message = "El telefono no puede superar 40 caracteres")
        String phone,

        @Email(message = "El correo no es valido")
        @Size(max = 160, message = "El correo no puede superar 160 caracteres")
        String email,

        @Size(max = 1000, message = "El mensaje no puede superar 1000 caracteres")
        String message,

        @Size(max = 60, message = "La fuente no puede superar 60 caracteres")
        String source,

        Long projectId,
        Long lotId
) {
}
