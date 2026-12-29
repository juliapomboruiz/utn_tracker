package com.tuusuario.utntracker.dto;

import java.util.List;

/**
 * puedeCursar: cumple las correlativas hoy.
 * siRegularizaLasQueCursa: se le habilitan recién cuando pase a regular todo lo que está cursando.
 */
public record MateriasDisponiblesDTO(
        List<MateriaResumenDTO> puedeCursar,
        List<MateriaResumenDTO> siRegularizaLasQueCursa
) {}
