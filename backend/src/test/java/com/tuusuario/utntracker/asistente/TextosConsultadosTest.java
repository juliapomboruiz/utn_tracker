package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.documentos.Fragmento;
import com.tuusuario.utntracker.dto.FuenteDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class TextosConsultadosTest {

    private static final Fragmento FALTAS = new Fragmento("Faltas", "7.1.1", "Ord. 1549", "https://a", "x");
    private static final Fragmento TRAMITE = new Fragmento("Constancia", null, "Alumnado", "https://b", "y");

    private final TextosConsultados textos = new TextosConsultados();

    @BeforeEach
    void dosTextos() {
        textos.numerar(FALTAS);
        textos.numerar(TRAMITE);
    }

    @Test
    @DisplayName("un texto que aparece en dos búsquedas conserva su número")
    void mismoNumero() {
        assertThat(textos.numerar(TRAMITE)).isEqualTo(2);
        assertThat(textos.numerar(FALTAS)).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Hola.\n\nTEXTOS USADOS: 1, 2", "Hola.\n**Textos usados:** [1] y [2].", "Hola. TEXTOS USADOS: 1,2,1"})
    @DisplayName("reconoce la marca aunque el modelo la escriba distinto")
    void variantes(String respuesta) {
        assertThat(textos.fuentes(respuesta)).containsExactly(
                new FuenteDTO("Ord. 1549, punto 7.1.1", "https://a"), new FuenteDTO("Alumnado", "https://b"));
        assertThat(TextosConsultados.sinMarca(respuesta)).isEqualTo("Hola.");
    }

    @Test
    @DisplayName("un anexo se cita por su nombre, sin la palabra punto")
    void anexo() {
        textos.numerar(new Fragmento("PPS", "Anexo I", "Ord. 1878", "https://c", "z"));

        assertThat(textos.fuentes("TEXTOS USADOS: 3")).containsExactly(new FuenteDTO("Ord. 1878, Anexo I", "https://c"));
    }

    @Test
    @DisplayName("descarta los números que no existen y no confunde los del resto de la respuesta")
    void numerosInventados() {
        assertThat(textos.fuentes("Hasta el 25 %, con 1 excepción.\nTEXTOS USADOS: 0, 7, 99")).isEmpty();
        assertThat(textos.fuentes("Aprobaste 2 materias.")).isEmpty();
    }
}
