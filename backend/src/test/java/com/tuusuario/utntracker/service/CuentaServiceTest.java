package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.repository.MateriaEstadoRepository;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import com.tuusuario.utntracker.seguridad.DemasiadosIntentosException;
import com.tuusuario.utntracker.seguridad.LimiteDeIntentos;
import com.tuusuario.utntracker.seguridad.PoliticaDeContrasenas;
import com.tuusuario.utntracker.seguridad.UsuarioAutenticado;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Lo que hace falta para confirmar una acción delicada. El recorrido completo está en IntegracionTest. */
@ExtendWith(MockitoExtension.class)
class CuentaServiceTest {

    private static final UsuarioAutenticado ANA = new UsuarioAutenticado(1L, "ana@example.com", "Ana", "hash", 0);

    @Mock UsuarioRepository usuarioRepository;
    @Mock MateriaEstadoRepository materiaEstadoRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock PoliticaDeContrasenas politica;
    @Mock LimiteDeIntentos limite;
    @Mock TransactionTemplate transaccion;
    @InjectMocks CuentaService servicio;

    @Test
    @DisplayName("con la contraseña equivocada no cambia ni borra nada, y el intento queda contado")
    void contrasenaEquivocada() {
        assertThatThrownBy(() -> servicio.cambiarContrasena(ANA, "ip", "mala", "una frase nueva larga"))
                .isInstanceOf(ContrasenaActualIncorrectaException.class);
        assertThatThrownBy(() -> servicio.borrar(ANA, "ip", "mala"))
                .isInstanceOf(ContrasenaActualIncorrectaException.class);

        verify(limite, times(2)).antesDeEntrar("ana@example.com", "ip");
        verify(limite, never()).entro(any(), any());
        verifyNoInteractions(usuarioRepository, transaccion);
    }

    @Test
    @DisplayName("con demasiados intentos ni siquiera compara la contraseña")
    void demasiadosIntentos() {
        doThrow(new DemasiadosIntentosException(Duration.ofMinutes(1))).when(limite).antesDeEntrar(any(), any());

        assertThatThrownBy(() -> servicio.borrar(ANA, "ip", "la correcta")).isInstanceOf(DemasiadosIntentosException.class);
        verifyNoInteractions(passwordEncoder, transaccion);
    }
}
