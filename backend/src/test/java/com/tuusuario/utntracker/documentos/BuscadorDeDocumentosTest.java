package com.tuusuario.utntracker.documentos;

import com.tuusuario.utntracker.repository.FragmentoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BuscadorDeDocumentosTest {

    private static final float[] VECTOR_PREGUNTA = {1};
    private static final float[] VECTOR_CONSULTA = {2};

    @Mock Vectorizador        vectorizador;
    @Mock FragmentoRepository repositorio;
    @InjectMocks BuscadorDeDocumentos buscador;

    private final Fragmento copia  = fragmento("Copia de un examen");
    private final Fragmento notas  = fragmento("Notas");
    private final Fragmento finales = fragmento("Finales");

    @Test
    @DisplayName("junta lo que encuentra con la pregunta y con la consulta del modelo, sin repetir")
    void dosBusquedas() {
        when(vectorizador.deConsulta("¿puedo ver el examen?")).thenReturn(VECTOR_PREGUNTA);
        when(vectorizador.deConsulta("examen desaprobado")).thenReturn(VECTOR_CONSULTA);
        encuentra(VECTOR_PREGUNTA, copia, notas);
        encuentra(VECTOR_CONSULTA, notas, finales);

        assertThat(buscador.buscar("¿puedo ver el examen?", "examen desaprobado"))
                .containsExactly(copia, notas, finales);
    }

    @Test
    @DisplayName("si el modelo busca con la misma pregunta, no gasta cupo dos veces")
    void mismaPregunta() {
        when(vectorizador.deConsulta("¿puedo ver el examen?")).thenReturn(VECTOR_PREGUNTA);
        encuentra(VECTOR_PREGUNTA, copia);

        assertThat(buscador.buscar("¿puedo ver el examen?", "¿puedo ver el examen?")).containsExactly(copia);
        verify(vectorizador, times(1)).deConsulta("¿puedo ver el examen?");
    }

    private void encuentra(float[] vector, Fragmento... fragmentos) {
        when(repositorio.masCercanos(eq(vector), anyDouble(), anyInt())).thenReturn(List.of(fragmentos));
    }

    private static Fragmento fragmento(String titulo) {
        return new Fragmento(titulo, null, "Norma", "https://a", titulo);
    }
}
