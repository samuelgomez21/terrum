package com.terrum.users.dto;

import com.terrum.users.entity.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 160, message = "El nombre no puede superar 160 caracteres")
        String fullName,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato valido")
        @Size(max = 180, message = "El correo no puede superar 180 caracteres")
        String email,

        @Size(max = 80, message = "La contrasena no puede superar 80 caracteres")
        String password,

        @NotNull(message = "El rol es obligatorio")
        UserRole role,

        boolean enabled
) {
    public CreateUserRequest(String fullName, String email, UserRole role, boolean enabled) {
        this(fullName, email, null, role, enabled);
    }
}
