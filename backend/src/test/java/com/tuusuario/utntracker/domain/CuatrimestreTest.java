package com.tuusuario.utntracker.domain;

import com.tuusuario.utntracker.domain.enums.Cuatrimestre;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class CuatrimestreTest {

    @ParameterizedTest(name = "el {0}, el próximo es el {1} de {2}")
    @DisplayName("calcula el próximo cuatrimestre según la fecha")
    @CsvSource({
            "2026-12-29, PRIMERO, 2027",
            "2027-01-10, PRIMERO, 2027",
            "2027-03-31, PRIMERO, 2027",
            "2027-04-01, SEGUNDO, 2027",
            "2027-08-31, SEGUNDO, 2027",
            "2027-09-01, PRIMERO, 2028"
    })
    void proximo(LocalDate hoy, Cuatrimestre cuatrimestre, int anio) {
        assertThat(Cuatrimestre.proximo(hoy)).isEqualTo(cuatrimestre);
        assertThat(Cuatrimestre.anioDelProximo(hoy)).isEqualTo(anio);
    }
}
