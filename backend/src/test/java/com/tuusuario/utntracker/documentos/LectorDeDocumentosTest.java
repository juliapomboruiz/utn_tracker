package com.tuusuario.utntracker.documentos;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LectorDeDocumentosTest {

    private static final String ENCABEZADO = "---\nnorma: Ordenanza 1\nurl: https://ejemplo.edu.ar/1.pdf\n---\n";

    private final LectorDeDocumentos lector = new LectorDeDocumentos();

    @Test
    @DisplayName("cada título es un fragmento, con el punto, la norma y el link para citarlo")
    void separaPorTitulo() {
        assertThat(lector.leer("a.md", ENCABEZADO + "\n## [7.1] Faltas\nHasta el 25 %.\n- Con excepciones.\n\n## Trámites\nEn Alumnado.\n"))
                .containsExactly(
                        new Fragmento("Faltas", "7.1", "Ordenanza 1", "https://ejemplo.edu.ar/1.pdf",
                                "Hasta el 25 %.\n- Con excepciones."),
                        new Fragmento("Trámites", null, "Ordenanza 1", "https://ejemplo.edu.ar/1.pdf",
                                "En Alumnado."));
    }

    @Test
    @DisplayName("lee igual un archivo guardado en Windows")
    void saltosDeLineaDeWindows() {
        String contenido = ENCABEZADO + "\n## [1] Tema\nTexto.\n";

        assertThat(lector.leer("a.md", contenido.replace("\n", "\r\n"))).isEqualTo(lector.leer("a.md", contenido));
    }

    @Test
    @DisplayName("rechaza un archivo sin norma ni link, porque no se podría citar")
    void sinEncabezado() {
        assertThatThrownBy(() -> lector.leer("a.md", "## Tema\nTexto."))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("a.md");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Texto suelto.\n\n## Tema\nTexto.", "## Tema vacío\n\n## Otro\nTexto.", "## Tema sin nada"})
    @DisplayName("rechaza textos sueltos y fragmentos vacíos, en vez de perderlos sin avisar")
    void malArmado(String cuerpo) {
        assertThatThrownBy(() -> lector.leer("a.md", ENCABEZADO + cuerpo))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("a.md");
    }
}
