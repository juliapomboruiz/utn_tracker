package com.tuusuario.utntracker.dto;

import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.enums.Estado;

/** Lo mínimo de una materia para responder una consulta, sin ids ni datos del alumno. */
public record MateriaResumenDTO(String nombre, int anioDelPlan, String dictado, boolean electiva,
                                int creditos, Estado estado) {

    public static MateriaResumenDTO from(Materia m, Estado estado) {
        String dictado = Boolean.FALSE.equals(m.getSeDicta()) ? "ya no se dicta" : switch (m.getCuatrimestre()) {
            case 1  -> "primer cuatrimestre";
            case 2  -> "segundo cuatrimestre";
            default -> "anual";
        };
        return new MateriaResumenDTO(m.getNombre(), m.getAnio(), dictado, m.getEsElectiva(), m.getCreditos(), estado);
    }
}
