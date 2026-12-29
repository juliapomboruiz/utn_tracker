package com.tuusuario.utntracker.domain.enums;

import java.time.LocalDate;

/** Cuatrimestre en el que empieza una cursada. Las anuales empiezan en el primero. */
public enum Cuatrimestre {
    PRIMERO,
    SEGUNDO;

    /** El próximo a empezar: el primero arranca en marzo y el segundo, en agosto. */
    public static Cuatrimestre proximo(LocalDate hoy) {
        int mes = hoy.getMonthValue();
        return mes >= 4 && mes <= 8 ? SEGUNDO : PRIMERO;
    }

    /** Año en que empieza ese próximo cuatrimestre: de septiembre a diciembre ya es el siguiente. */
    public static int anioDelProximo(LocalDate hoy) {
        return hoy.getMonthValue() >= 9 ? hoy.getYear() + 1 : hoy.getYear();
    }

    /** cuatrimestreDelPlan: 0 = anual, 1 = primero, 2 = segundo (como en Materia). */
    public boolean seEmpieza(int cuatrimestreDelPlan) {
        return this == SEGUNDO ? cuatrimestreDelPlan == 2 : cuatrimestreDelPlan != 2;
    }
}
