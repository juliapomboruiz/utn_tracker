package com.tuusuario.utntracker.documentos;

import com.tuusuario.utntracker.service.PlanDeEstudios;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Controla los textos reales que va a usar el asistente. */
class DocumentosTest {

    private static final List<Fragmento> FRAGMENTOS = new LectorDeDocumentos().leerTodos();

    @Test
    @DisplayName("todos los fragmentos se pueden citar y no hay dos con el mismo título en una norma")
    void sePuedenCitar() {
        assertThat(FRAGMENTOS).allSatisfy(f -> {
            assertThat(f.url()).startsWith("https://").contains(".utn.edu.ar/");
            if (f.norma().startsWith("Ordenanza")) assertThat(f.punto()).as(f.titulo()).isNotNull();
        });
        assertThat(FRAGMENTOS).extracting(f -> f.norma() + f.titulo()).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("están las 36 obligatorias del plan, con el mismo nombre y año que en la app")
    void materiasDelPlan() {
        String[] anios = {"primer", "segundo", "tercer", "cuarto", "quinto"};

        for (var materia : PlanDeEstudios.deLaApp().values()) {
            if (Boolean.TRUE.equals(materia.getEsElectiva())) continue;
            // La app abrevia el nombre de una sola materia; el documento usa el oficial.
            String nombre = materia.getNombre().replace("Estr. de Datos", "Estructuras de Datos");

            assertThat(FRAGMENTOS).as(materia.getNombre()).filteredOn(f -> ("8, materia " + materia.getId()).equals(f.punto()))
                    .singleElement().satisfies(f -> {
                        assertThat(f.titulo()).isEqualTo(nombre + ": qué se ve y objetivos");
                        assertThat(f.texto())
                                .startsWith("Materia de %s año, ".formatted(anios[materia.getAnio() - 1]))
                                .contains("Contenidos mínimos:\n- ", "Objetivos:\n- ");
                    });
        }
        assertThat(FRAGMENTOS).filteredOn(f -> f.titulo().endsWith(": qué se ve y objetivos")).hasSize(36);
    }

    @Test
    @DisplayName("no incluyen lo que se decidió dejar afuera: exenciones para rendir, créditos RTF y fechas")
    void loQueQuedaAfuera() {
        assertThat(FRAGMENTOS).extracting(Fragmento::texto).allSatisfy(texto -> assertThat(texto)
                .doesNotContainIgnoringCase("rtf")
                .doesNotContain("no serán exigidas", "no le serán exigidas")
                .doesNotContainPattern("\\b\\d{1,2}/\\d{1,2}(/\\d{2,4})?\\b"));
        assertThat(FRAGMENTOS).filteredOn(f -> f.punto() != null && f.punto().startsWith("7.2"))
                .extracting(Fragmento::texto).allSatisfy(t -> assertThat(t).doesNotContainIgnoringCase("correlativ"));
    }
}
