package com.tuusuario.utntracker.dto;

import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.MateriaEstado;
import com.tuusuario.utntracker.domain.enums.Estado;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

/** Una materia del plan con sus correlativas y el estado que tiene para un usuario. */
@Getter
public class MateriaDTO {

    private final Integer id;
    private final String  nombre;
    private final Integer anio;
    private final Integer cuatrimestre;
    private final Boolean esLibre;
    private final Boolean esElectiva;
    private final Integer creditos;
    private final Boolean seDicta;

    private final List<Integer> correlativasCursar;
    private final List<Integer> correlativasAprobar;
    private final List<Integer> correlativasRendir;

    // Estado del alumno autenticado
    private final Estado     estado;
    private final BigDecimal nota;
    private final Boolean    excepcion;

    private MateriaDTO(Materia m, MateriaEstado est) {
        this.id             = m.getId();
        this.nombre         = m.getNombre();
        this.anio           = m.getAnio();
        this.cuatrimestre   = m.getCuatrimestre();
        this.esLibre        = m.getEsLibre();
        this.esElectiva     = m.getEsElectiva();
        this.creditos       = m.getCreditos();
        this.seDicta        = m.getSeDicta();

        this.correlativasCursar  = m.getCorrelativasCursar().stream()
                                    .map(Materia::getId).toList();
        this.correlativasAprobar = m.getCorrelativasAprobar().stream()
                                    .map(Materia::getId).toList();
        this.correlativasRendir  = m.getCorrelativasRendir().stream()
                                    .map(Materia::getId).toList();

        this.estado    = est != null ? est.getEstado() : Estado.PENDIENTE;
        this.nota      = est != null ? est.getNota()   : null;
        this.excepcion = est != null && Boolean.TRUE.equals(est.getExcepcion());
    }

    /** @param est el estado del usuario en esa materia, o null si no tiene ninguno (queda PENDIENTE) */
    public static MateriaDTO from(Materia m, MateriaEstado est) {
        return new MateriaDTO(m, est);
    }
}
