package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Busca sobre el plan real, porque lo difícil son justamente sus nombres. */
class BuscadorMateriasTest {

    private static final List<Materia> PLAN = List.copyOf(PlanDeEstudios.deLaApp().values());

    @ParameterizedTest(name = "\"{0}\" es {1}")
    @DisplayName("encuentra la materia aunque no la escriban igual que en el plan")
    @CsvSource({
            "Física II,                         Física II",
            "fisica 2,                          Física II",
            "fisica i,                          Física I",
            "Inglés 1,                          Inglés I",
            "bases de datos,                    Bases de Datos",
            "algoritmos y estructuras de datos, Algoritmos y Estr. de Datos",
            "ingenieria y calidad de software,  Ing. y Calidad de Software",
            "algoritmos,                        Algoritmos y Estr. de Datos",
            "administracion de sistemas de informacion, Adm. de Sistemas de Inf."
    })
    void encuentraUna(String texto, String esperada) {
        assertThat(buscar(texto)).containsExactly(esperada);
    }

    @ParameterizedTest(name = "\"{0}\" es {1}")
    @DisplayName("entiende las siglas que se usan en la facultad")
    @CsvSource({
            "DESO,   Desarrollo de Software",
            "SyPN,   Sistemas y Proc. de Negocio",
            "SyO,    Sistemas y Proc. de Negocio",
            "LyED,   Lógica y Estructuras Discretas",
            "SSL,    Sintaxis y Semántica",
            "AM1,    Análisis Matemático I",
            "am 2,   Análisis Matemático II",
            "AMII,   Análisis Matemático II",
            "fisica2, Física II",
            "AGA,    Álgebra y Geometría Analítica",
            "IO,     Investigación Operativa",
            "so,     Sistemas Operativos"
    })
    void siglas(String sigla, String esperada) {
        assertThat(buscar(sigla)).containsExactly(esperada);
    }

    @Test
    @DisplayName("una sigla que sirve para dos materias trae las dos")
    void siglaAmbigua() {
        assertThat(buscar("DS")).contains("Desarrollo de Software", "Dinámica de Sistemas");
    }

    @Test
    @DisplayName("si el nombre es ambiguo devuelve todas las posibles")
    void ambiguo() {
        assertThat(buscar("analisis matematico"))
                .containsExactly("Análisis Matemático I", "Análisis Matemático II");
    }

    @Test
    @DisplayName("cada materia del plan se encuentra por su propio nombre")
    void todasPorSuNombre() {
        assertThat(PLAN).allSatisfy(m -> assertThat(buscar(m.getNombre())).containsExactly(m.getNombre()));
    }

    @Test
    @DisplayName("un texto sin palabras útiles o desconocido no trae nada")
    void nada() {
        assertThat(buscar("de la")).isEmpty();
        assertThat(buscar("astronomía")).isEmpty();
    }

    private static List<String> buscar(String texto) {
        return BuscadorMaterias.buscar(texto, PLAN).stream().map(Materia::getNombre).toList();
    }
}
