package com.tuusuario.utntracker.dto;

import java.math.BigDecimal;

/** Avance de un alumno. El porcentaje se mide sobre las obligatorias; las electivas suman créditos. */
public record ProgresoDTO(
        int obligatorias,
        int obligatoriasAprobadas,
        int porcentaje,
        int cursando,
        int regulares,
        int creditosElectivas,
        int creditosRequeridos,
        BigDecimal promedio      // null si todavía no hay ninguna aprobada con nota
) {}
