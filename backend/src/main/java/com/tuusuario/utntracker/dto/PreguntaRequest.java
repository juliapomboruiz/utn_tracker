package com.tuusuario.utntracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PreguntaRequest(
        @NotBlank(message = "Escribí una pregunta")
        @Size(max = 500, message = "La pregunta puede tener hasta 500 caracteres")
        String pregunta
) {}
