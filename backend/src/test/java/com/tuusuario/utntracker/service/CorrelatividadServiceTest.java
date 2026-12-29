package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.service.Faltante.Requisito;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;
import java.util.Set;

import static com.tuusuario.utntracker.domain.enums.Estado.*;
import static org.assertj.core.api.Assertions.assertThat;

/** La regla, con materias armadas a mano. No hay mocks porque el servicio no depende de nada. */
class CorrelatividadServiceTest {

    private final CorrelatividadService service = new CorrelatividadService();

    @ParameterizedTest(name = "con la correlativa {0} se puede cursar: {1}")
    @CsvSource({"PENDIENTE,false", "CURSANDO,false", "REGULAR,true", "APROBADA,true"})
    @DisplayName("una correlativa cursada se cumple recién en Regular")
    void correlativaCursada(Estado estadoFisica1, boolean esperado) {
        var fisica2 = materia(10, "Física II");
        fisica2.setCorrelativasCursar(Set.of(materia(3, "Física I")));

        assertThat(service.puedeCursar(fisica2, Map.of(3, estadoFisica1))).isEqualTo(esperado);
    }

    @ParameterizedTest(name = "con la correlativa {0} se puede cursar: {1}")
    @CsvSource({"PENDIENTE,false", "CURSANDO,false", "REGULAR,false", "APROBADA,true"})
    @DisplayName("una correlativa aprobada se cumple solo en Aprobada")
    void correlativaAprobada(Estado estadoAnalisis1, boolean esperado) {
        var economia = materia(18, "Economía");
        economia.setCorrelativasAprobar(Set.of(materia(1, "Análisis Matemático I")));

        assertThat(service.puedeCursar(economia, Map.of(1, estadoAnalisis1))).isEqualTo(esperado);
    }

    @Test
    @DisplayName("los faltantes dicen qué se pide de cada correlativa y cómo está")
    void faltantes_conDetalle() {
        var numerico = materia(22, "Análisis Numérico");
        numerico.setCorrelativasCursar(Set.of(materia(9, "Análisis Matemático II")));
        numerico.setCorrelativasAprobar(Set.of(materia(2, "Álgebra"), materia(1, "Análisis Matemático I")));

        assertThat(service.calcularFaltantes(numerico, CURSANDO, Map.of(9, CURSANDO, 1, REGULAR)))
                .containsExactly(
                        new Faltante(9, "Análisis Matemático II", Requisito.CURSADA, CURSANDO),
                        new Faltante(1, "Análisis Matemático I", Requisito.APROBADA, REGULAR),
                        new Faltante(2, "Álgebra", Requisito.APROBADA, PENDIENTE));
    }

    @Test
    @DisplayName("una correlativa pedida cursada y aprobada se informa una sola vez, como aprobada")
    void faltantes_sinRepetir() {
        var concurrente = materia(115, "Programación Concurrente");
        concurrente.setCorrelativasCursar(Set.of(materia(15, "Sistemas Operativos")));
        // otro objeto con el mismo id: la comparación tiene que ser por id
        concurrente.setCorrelativasAprobar(Set.of(materia(15, "Sistemas Operativos")));

        assertThat(service.calcularFaltantes(concurrente, CURSANDO, Map.of(15, CURSANDO)))
                .containsExactly(new Faltante(15, "Sistemas Operativos", Requisito.APROBADA, CURSANDO));
    }

    @Test
    @DisplayName("volver una materia a Pendiente nunca pide correlativas")
    void volverAPendiente() {
        var fisica2 = materia(10, "Física II");
        fisica2.setCorrelativasCursar(Set.of(materia(3, "Física I")));

        assertThat(service.calcularFaltantes(fisica2, PENDIENTE, Map.of())).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"CURSANDO", "REGULAR", "APROBADA"})
    @DisplayName("no se ofrece cursar una materia que ya está empezada o aprobada")
    void yaEmpezada(Estado estado) {
        assertThat(service.puedeCursar(materia(1, "Análisis Matemático I"), Map.of(1, estado))).isFalse();
    }

    @Test
    @DisplayName("no se ofrece una electiva que ya no se dicta, pero se puede registrar")
    void yaNoSeDicta() {
        var estadistica = materia(112, "Estadística Aplicada");
        estadistica.setSeDicta(false);

        assertThat(service.puedeCursar(estadistica, Map.of())).isFalse();
        assertThat(service.calcularFaltantes(estadistica, APROBADA, Map.of())).isEmpty();
    }

    @Nested
    @DisplayName("electiva que pide más para rendir que para cursar")
    class ParaRendir {

        // Métodos Ágiles: Diseño de Sistemas cursada para cursar y aprobada para rendir
        private final Materia agiles = materia(114, "Métodos Ágiles");

        ParaRendir() {
            agiles.setCorrelativasCursar(Set.of(materia(23, "Diseño de Sistemas")));
            agiles.setCorrelativasRendir(Set.of(materia(23, "Diseño de Sistemas")));
        }

        @ParameterizedTest
        @CsvSource({"CURSANDO", "REGULAR"})
        @DisplayName("con Diseño regular se puede cursar y regularizar")
        void cursarla(Estado destino) {
            assertThat(service.calcularFaltantes(agiles, destino, Map.of(23, REGULAR))).isEmpty();
        }

        @Test
        @DisplayName("para aprobarla, Diseño tiene que estar aprobada")
        void aprobarla() {
            assertThat(service.calcularFaltantes(agiles, APROBADA, Map.of(23, REGULAR)))
                    .containsExactly(new Faltante(23, "Diseño de Sistemas", Requisito.APROBADA, REGULAR));
            assertThat(service.calcularFaltantes(agiles, APROBADA, Map.of(23, APROBADA))).isEmpty();
        }
    }

    private static Materia materia(int id, String nombre) {
        var m = new Materia();
        m.setId(id);
        m.setNombre(nombre);
        return m;
    }
}
