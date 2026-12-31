package com.tuusuario.utntracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CambioContrasenaRequest(@NotBlank(message = "Escribí tu contraseña actual") String actual,
                                      @NotNull(message = "Escribí la contraseña nueva") String nueva) {
    @Override
    public String toString() {
        return "CambioContrasenaRequest[oculto]";
    }
}
