package com.tuusuario.utntracker.dto;

import jakarta.validation.constraints.NotBlank;

public record BorrarCuentaRequest(@NotBlank(message = "Escribí tu contraseña") String password) {
    @Override
    public String toString() {
        return "BorrarCuentaRequest[oculto]";
    }
}
