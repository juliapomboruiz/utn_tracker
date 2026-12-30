package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.service.Faltante.Requisito;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static com.tuusuario.utntracker.domain.enums.Estado.*;
import static org.assertj.core.api.Assertions.assertThat;

/** La regla aplicada al plan real, el que cargan las migraciones. */
class PlanCompletoTest {

    private static final Map<Integer, Materia> PLAN = PlanDeEstudios.deLaApp();

    private final CorrelatividadService service = new CorrelatividadService();

    @Test
    @DisplayName("el plan de la app coincide, materia por materia, con la tabla de referencia")
    void datosDelPlan() {
        var referencia = PlanDeEstudios.deReferencia();

        assertThat(PLAN.keySet()).isEqualTo(referencia.keySet()).hasSize(61);
        PLAN.forEach((id, materia) ->
                assertThat(PlanDeEstudios.fila(materia)).as("materia %d", id).isEqualTo(referencia.get(id)));
    }

    /** Todas las combinaciones de materia, correlativa y requisito que hay que cumplir para cursar. */
    static Stream<Caso> correlativasParaCursar() {
        return PLAN.values().stream().flatMap(m -> Stream.concat(
                m.getCorrelativasCursar().stream()
                        .filter(c -> !m.getCorrelativasAprobar().contains(c))
                        .map(c -> new Caso(m, c, Requisito.CURSADA)),
                m.getCorrelativasAprobar().stream().map(c -> new Caso(m, c, Requisito.APROBADA))));
    }

    record Caso(Materia materia, Materia correlativa, Requisito requisito) {
        @Override public String toString() {
            return "%s pide %s %s".formatted(materia.getNombre(), correlativa.getNombre(), requisito);
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("correlativasParaCursar")
    @DisplayName("con todo aprobado menos una correlativa, esa sola decide si se puede cursar")
    void cadaCorrelativaCuenta(Caso caso) {
        Map<Integer, Estado> estados = new HashMap<>();
        PLAN.keySet().forEach(id -> estados.put(id, APROBADA));
        estados.put(caso.materia().getId(), PENDIENTE);

        for (Estado estado : Estado.values()) {
            estados.put(caso.correlativa().getId(), estado);
            boolean cumple = estado == APROBADA || (estado == REGULAR && caso.requisito() == Requisito.CURSADA);

            assertThat(service.calcularFaltantes(caso.materia(), CURSANDO, estados))
                    .as("con la correlativa en %s", estado)
                    .isEqualTo(cumple ? List.of() : List.of(new Faltante(
                            caso.correlativa().getId(), caso.correlativa().getNombre(), caso.requisito(), estado)));
        }
    }

    // Los tres casos que siguen están resueltos a mano con la tabla del plan

    @Test
    @DisplayName("un ingresante puede cursar primero, Ingeniería y Sociedad y las electivas sin correlativas")
    void ingresante() {
        assertThat(disponibles(Map.of())).containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 11, 101, 108);
    }

    @Test
    @DisplayName("con primer año regular se habilita segundo, pero no lo que pide materias aprobadas")
    void primerAnioRegular() {
        assertThat(disponibles(todas(REGULAR, 1, 2, 3, 4, 5, 6, 7, 8)))
                .containsExactly(9, 10, 11, 12, 13, 14, 15, 16, 17, 101, 102, 108);
    }

    @Test
    @DisplayName("con primero aprobado y segundo regular se habilita tercero")
    void segundoAnioRegular() {
        var estados = todas(APROBADA, 1, 2, 3, 4, 5, 6, 7, 8);
        estados.putAll(todas(REGULAR, 9, 10, 11, 12, 13, 14, 15, 16));

        assertThat(disponibles(estados)).containsExactly(17, 18, 19, 20, 21, 22, 23, 24, 101, 102, 108);
    }

    @Test
    @DisplayName("Proyecto Final se puede cursar debiendo finales, pero rendirlo pide todas las demás obligatorias")
    void rendirProyectoFinal() {
        Materia proyectoFinal = PLAN.get(36);
        var estados = todas(APROBADA, IntStream.rangeClosed(1, 35).toArray());
        assertThat(service.calcularFaltantes(proyectoFinal, APROBADA, estados)).isEmpty();

        estados.put(8, REGULAR);   // Inglés I no es correlativa para cursarlo
        assertThat(service.calcularFaltantes(proyectoFinal, CURSANDO, estados)).isEmpty();
        assertThat(service.calcularFaltantes(proyectoFinal, APROBADA, estados))
                .containsExactly(new Faltante(8, PLAN.get(8).getNombre(), Requisito.APROBADA, REGULAR));
    }

    private List<Integer> disponibles(Map<Integer, Estado> estados) {
        return PLAN.values().stream().filter(m -> service.puedeCursar(m, estados)).map(Materia::getId).toList();
    }

    private static Map<Integer, Estado> todas(Estado estado, int... ids) {
        Map<Integer, Estado> estados = new HashMap<>();
        Arrays.stream(ids).forEach(id -> estados.put(id, estado));
        return estados;
    }
}
