package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.dto.ProgresoDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class AvanceParaModeloTest {

    @Test
    @DisplayName("sin notas lo dice con palabras, para que el modelo no invente un promedio")
    void sinNotas() {
        assertThat(conPromedio(null).promedioDeNotas()).isEqualTo(AvanceParaModelo.SIN_NOTAS);
    }

    @Test
    @DisplayName("con notas pasa el promedio y cada dato en su lugar")
    void conNotas() {
        assertThat(conPromedio(new BigDecimal("8.50")))
                .isEqualTo(new AvanceParaModelo(20, 36, 56, 1, 2, 12, 40, "8.50"));
    }

    private static AvanceParaModelo conPromedio(BigDecimal promedio) {
        return AvanceParaModelo.from(new ProgresoDTO(36, 20, 56, 1, 2, 12, 40, promedio));
    }
}
