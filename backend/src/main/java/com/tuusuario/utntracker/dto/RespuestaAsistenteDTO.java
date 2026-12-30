package com.tuusuario.utntracker.dto;

import java.util.List;

/**
 * fuentes: los documentos en los que se basó. Vacía si respondió con los datos del alumno.
 * preguntasRestantes: las que le quedan hoy al usuario.
 */
public record RespuestaAsistenteDTO(String respuesta, List<FuenteDTO> fuentes, int preguntasRestantes) {}
