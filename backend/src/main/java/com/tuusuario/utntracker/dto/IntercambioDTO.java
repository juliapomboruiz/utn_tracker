package com.tuusuario.utntracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Una pregunta anterior de la misma conversación, con la respuesta que recibió. */
public record IntercambioDTO(@NotBlank @Size(max = 500) String pregunta,
                             @NotBlank @Size(max = 4000) String respuesta) {}
