package com.tuusuario.utntracker.dto;

import com.tuusuario.utntracker.seguridad.Emails;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank(message = "Escribí tu email") String email,
                           @NotBlank(message = "Escribí tu contraseña") String password) {
    public LoginRequest {
        email = Emails.normalizar(email);
    }

    @Override
    public String toString() {
        return "LoginRequest[oculto]";
    }
}
