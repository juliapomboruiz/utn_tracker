package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.repository.UsoAsistenteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LimiteDeUsoTest {

    private static final String EMAIL = "alumno@utn.edu.ar";
    private static final LocalDate HOY = LocalDate.of(2027, 1, 14);

    @Mock UsoAsistenteRepository repository;
    private LimiteDeUso limite;

    @BeforeEach
    void preparar() {
        // 23:30 del 14 en Argentina, que en UTC ya es el 15
        var reloj = Clock.fixed(Instant.parse("2027-01-15T02:30:00Z"), ZoneId.of("America/Argentina/Buenos_Aires"));
        limite = new LimiteDeUso(repository, 20, 150, reloj);
    }

    @Test
    @DisplayName("cuenta la pregunta en el día argentino y dice cuántas quedan")
    void cuenta() {
        when(repository.totalDelDia(HOY)).thenReturn(149);
        when(repository.sumarPregunta(EMAIL, HOY, 20)).thenReturn(Optional.of(3));

        assertThat(limite.registrarPregunta(EMAIL)).isEqualTo(17);
    }

    @Test
    @DisplayName("avisa cuando el usuario ya usó las suyas")
    void usuarioSinPreguntas() {
        when(repository.sumarPregunta(EMAIL, HOY, 20)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> limite.registrarPregunta(EMAIL))
                .isInstanceOf(LimiteAlcanzadoException.class).hasMessageContaining("tus 20 preguntas");
    }

    @Test
    @DisplayName("si la app llegó al total, no le descuenta la pregunta al usuario")
    void totalAgotado() {
        when(repository.totalDelDia(HOY)).thenReturn(150);

        assertThatThrownBy(() -> limite.registrarPregunta(EMAIL)).isInstanceOf(LimiteAlcanzadoException.class);
        verify(repository, never()).sumarPregunta(any(), any(), anyInt());
    }
}
