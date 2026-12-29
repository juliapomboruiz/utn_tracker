package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.repository.MateriaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.transaction.CannotCreateTransactionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HealthServiceTest {

    @Mock MateriaRepository materiaRepository;

    @InjectMocks HealthService service;

    @Test
    @DisplayName("está disponible cuando la consulta a la base funciona")
    void disponible_siLaConsultaFunciona() {
        when(materiaRepository.count()).thenReturn(59L);

        assertThat(service.baseDeDatosDisponible()).isTrue();
        verify(materiaRepository).count(); // la consulta es lo que evita la pausa de Supabase
    }

    @Test
    @DisplayName("no está disponible cuando no se puede abrir la conexión")
    void noDisponible_siNoHayConexion() {
        when(materiaRepository.count()).thenThrow(new CannotCreateTransactionException("sin conexión"));

        assertThat(service.baseDeDatosDisponible()).isFalse();
    }

    @Test
    @DisplayName("no está disponible cuando falla la consulta")
    void noDisponible_siFallaLaConsulta() {
        when(materiaRepository.count()).thenThrow(new QueryTimeoutException("tardó demasiado"));

        assertThat(service.baseDeDatosDisponible()).isFalse();
    }
}
