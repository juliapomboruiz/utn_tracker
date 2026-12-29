package com.tuusuario.utntracker.service;

import lombok.Getter;

import java.util.List;

/** El alumno quiso registrar un estado sin cumplir las correlatividades ni marcarlo como excepción. */
@Getter
public class CorrelatividadesPendientesException extends RuntimeException {

    private final transient List<Faltante> faltantes;

    public CorrelatividadesPendientesException(String materia, List<Faltante> faltantes) {
        super("No cumplís las correlatividades de %s".formatted(materia));
        this.faltantes = faltantes;
    }
}
