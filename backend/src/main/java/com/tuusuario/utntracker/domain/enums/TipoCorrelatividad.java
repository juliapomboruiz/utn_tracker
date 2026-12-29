package com.tuusuario.utntracker.domain.enums;

public enum TipoCorrelatividad {
    /** Tiene que estar cursada (regular) para cursar. */
    CURSAR,
    /** Tiene que estar aprobada para cursar. */
    APROBAR,
    /** Tiene que estar aprobada para rendir. Solo la usan las electivas. */
    RENDIR
}
