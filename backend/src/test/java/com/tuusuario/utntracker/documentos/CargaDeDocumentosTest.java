package com.tuusuario.utntracker.documentos;

import com.tuusuario.utntracker.repository.FragmentoRepository;
import com.tuusuario.utntracker.repository.FragmentoRepository.Clave;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.tuusuario.utntracker.documentos.CargaDeDocumentos.huella;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CargaDeDocumentosTest {

    private static final Fragmento FALTAS = new Fragmento("Faltas", "7.1", "Ord. 1", "https://a", "Hasta el 25 %.");
    private static final Fragmento NOTAS = new Fragmento("Notas", "8.2", "Ord. 1", "https://a", "Se aprueba con 6.");
    private static final float[] VECTOR = {0.1f, 0.2f};

    @Mock LectorDeDocumentos lector;
    @Mock Vectorizador vectorizador;
    @Mock FragmentoRepository repositorio;
    CargaDeDocumentos carga;

    @BeforeEach
    void preparar() {
        carga = new CargaDeDocumentos(lector, vectorizador, repositorio, true, Duration.ZERO, Duration.ZERO);
    }

    @Test
    @DisplayName("con la base vacía carga todos los textos")
    void baseVacia() {
        archivos(FALTAS, NOTAS);
        guardados(Map.of());
        when(vectorizador.deFragmento(any())).thenReturn(VECTOR);

        assertThat(carga.actualizar()).isEqualTo(2);

        verify(repositorio).guardar(FALTAS, huella(FALTAS), VECTOR);
        verify(repositorio).guardar(NOTAS, huella(NOTAS), VECTOR);
    }

    @Test
    @DisplayName("si nada cambió, no le pide nada a Gemini ni escribe en la base")
    void sinCambios() {
        archivos(FALTAS, NOTAS);
        guardados(Map.of(Clave.de(FALTAS), huella(FALTAS), Clave.de(NOTAS), huella(NOTAS)));

        assertThat(carga.actualizar()).isZero();

        verifyNoInteractions(vectorizador);
        verify(repositorio, never()).guardar(any(), any(), any());
        verify(repositorio, never()).borrar(any());
    }

    @Test
    @DisplayName("si se corrigió un texto, recalcula solo ese")
    void textoCorregido() {
        var corregido = new Fragmento("Notas", "8.2", "Ord. 1", "https://a", "Se aprueba con 6 o más.");
        archivos(FALTAS, corregido);
        guardados(Map.of(Clave.de(FALTAS), huella(FALTAS), Clave.de(NOTAS), huella(NOTAS)));
        when(vectorizador.deFragmento(corregido)).thenReturn(VECTOR);

        assertThat(carga.actualizar()).isEqualTo(1);

        verify(repositorio).guardar(corregido, huella(corregido), VECTOR);
        verify(vectorizador, never()).deFragmento(FALTAS);
        verify(repositorio, never()).borrar(any());
    }

    @Test
    @DisplayName("borra de la base el texto que ya no está en los archivos")
    void textoQuitado() {
        archivos(FALTAS);
        guardados(Map.of(Clave.de(FALTAS), huella(FALTAS), Clave.de(NOTAS), huella(NOTAS)));

        carga.actualizar();

        verify(repositorio).borrar(Clave.de(NOTAS));
        verify(repositorio, never()).borrar(Clave.de(FALTAS));
    }

    @Test
    @DisplayName("si Gemini falla siempre, guarda lo que pudo y deja de insistir al tercer intento")
    void fallaGemini() {
        archivos(FALTAS, NOTAS);
        guardados(Map.of());
        when(vectorizador.deFragmento(FALTAS)).thenReturn(VECTOR);
        when(vectorizador.deFragmento(NOTAS)).thenThrow(new IllegalStateException("sin cupo"));

        assertThatCode(carga::intentarActualizar).doesNotThrowAnyException();

        verify(repositorio, atLeastOnce()).guardar(FALTAS, huella(FALTAS), VECTOR);
        verify(repositorio, never()).guardar(eq(NOTAS), any(), any());
        verify(vectorizador, times(3)).deFragmento(NOTAS);
    }

    @Test
    @DisplayName("si se agotó el cupo del minuto, el segundo intento sigue desde donde quedó")
    void retoma() {
        archivos(FALTAS, NOTAS);
        when(repositorio.huellas()).thenReturn(new HashMap<>())
                .thenReturn(new HashMap<>(Map.of(Clave.de(FALTAS), huella(FALTAS))));
        when(vectorizador.deFragmento(FALTAS)).thenReturn(VECTOR);
        when(vectorizador.deFragmento(NOTAS)).thenThrow(new IllegalStateException("sin cupo")).thenReturn(VECTOR);

        carga.intentarActualizar();

        verify(repositorio).guardar(FALTAS, huella(FALTAS), VECTOR);
        verify(repositorio).guardar(NOTAS, huella(NOTAS), VECTOR);
    }

    @Test
    @DisplayName("sin clave de Gemini no hace nada")
    void asistenteApagado() {
        new CargaDeDocumentos(lector, vectorizador, repositorio, false, Duration.ZERO, Duration.ZERO).alArrancar();

        verifyNoInteractions(lector, vectorizador, repositorio);
    }

    private void archivos(Fragmento... fragmentos) {
        when(lector.leerTodos()).thenReturn(List.of(fragmentos));
    }

    private void guardados(Map<Clave, String> huellas) {
        when(repositorio.huellas()).thenReturn(new HashMap<>(huellas));
    }
}
