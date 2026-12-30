package com.tuusuario.utntracker.dto;

import com.tuusuario.utntracker.service.Faltante;

import java.util.List;

/**
 * Qué le falta al alumno para una materia. puedeCursar ya considera todo (estado, correlativas y si se dicta),
 * para que quien lo lea no tenga que deducirlo. tambienFaltaParaAprobar es lo que no es una materia puntual.
 * Si el nombre buscado no corresponde a una sola,
 * materia es null y coincidencias trae los nombres posibles.
 */
public record RequisitosMateriaDTO(
        MateriaResumenDTO materia,
        boolean puedeCursar,
        List<Faltante> faltaParaCursar,
        List<Faltante> faltaParaAprobar,
        List<String> tambienFaltaParaAprobar,
        List<String> coincidencias
) {}
