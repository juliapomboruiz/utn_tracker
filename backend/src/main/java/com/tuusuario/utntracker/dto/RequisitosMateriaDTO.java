package com.tuusuario.utntracker.dto;

import com.tuusuario.utntracker.service.Faltante;

import java.util.List;

/**
 * Qué le falta al alumno para una materia. Si el nombre buscado no corresponde a una sola,
 * materia es null y coincidencias trae los nombres posibles.
 */
public record RequisitosMateriaDTO(
        MateriaResumenDTO materia,
        boolean seDicta,
        List<Faltante> faltaParaCursar,
        List<Faltante> faltaParaAprobar,
        List<String> coincidencias
) {}
