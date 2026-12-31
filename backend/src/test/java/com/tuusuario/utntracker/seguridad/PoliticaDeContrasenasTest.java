package com.tuusuario.utntracker.seguridad;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PoliticaDeContrasenasTest {

    private static final String EMAIL = "ana@example.com";

    @Mock ContrasenasFiltradas filtradas;
    @InjectMocks PoliticaDeContrasenas politica;

    @Test
    @DisplayName("acepta una frase larga, sin exigir símbolos ni mayúsculas")
    void frase() {
        assertThatCode(() -> politica.validar("tres gatos en el techo", EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("rechaza 14 caracteres y no consulta afuera por una que ya se descartó")
    void corta() {
        rechaza("catorce letras", "al menos 15 caracteres");
        verify(filtradas, never()).contiene(any());
    }

    @Test
    @DisplayName("mide el máximo en bytes: 40 eñes ocupan 80 y BCrypt ignoraría el final")
    void larga() {
        rechaza("ñ".repeat(40), "demasiado larga");
        assertThatCode(() -> politica.validar("n".repeat(72), EMAIL)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("rechaza la que incluye el email, aunque cambien las mayúsculas")
    void conEmail() {
        rechaza("ANA@example.com1", "tu email");
    }

    @Test
    @DisplayName("rechaza una que ya se filtró en otro sitio")
    void filtrada() {
        when(filtradas.contiene("123456789012345")).thenReturn(true);
        rechaza("123456789012345", "filtraciones");
    }

    private void rechaza(String contrasena, String motivo) {
        assertThatThrownBy(() -> politica.validar(contrasena, EMAIL))
                .isInstanceOf(ContrasenaInvalidaException.class).hasMessageContaining(motivo);
    }
}
