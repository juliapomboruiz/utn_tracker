package com.tuusuario.utntracker.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * La conversación la guarda el navegador y manda lo último en cada pregunta: el backend no la almacena.
 * Los máximos limitan cuánto texto se le puede hacer leer al modelo.
 */
public record PreguntaRequest(
        @NotBlank(message = "Escribí una pregunta")
        @Size(max = 500, message = "La pregunta puede tener hasta 500 caracteres")
        String pregunta,
        @Size(max = 3) List<@NotNull @Valid IntercambioDTO> anteriores
) {

    public PreguntaRequest {
        if (anteriores == null) anteriores = List.of();
    }
}
