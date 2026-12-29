package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.dto.ProgresoDTO;

/**
 * El progreso, sin nada que el modelo tenga que deducir. Con el promedio en null, inventaba uno:
 * por eso acá la falta de notas va escrita.
 */
public record AvanceParaModelo(int obligatoriasAprobadas, int obligatoriasTotales, int porcentajeDeLaCarrera,
                        int materiasEnCurso, int materiasRegulares,
                        int creditosDeElectivasObtenidos, int creditosDeElectivasRequeridos,
                        String promedioDeNotas) {

    static final String SIN_NOTAS = "todavía no se puede calcular, porque no hay notas cargadas";

    static AvanceParaModelo from(ProgresoDTO p) {
        return new AvanceParaModelo(p.obligatoriasAprobadas(), p.obligatorias(), p.porcentaje(),
                p.cursando(), p.regulares(), p.creditosElectivas(), p.creditosRequeridos(),
                p.promedio() == null ? SIN_NOTAS : p.promedio().toPlainString());
    }
}
