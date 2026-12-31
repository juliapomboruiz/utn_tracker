package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.seguridad.JwtService;
import com.tuusuario.utntracker.config.SecurityConfig;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import com.tuusuario.utntracker.seguridad.DemasiadosIntentosException;
import com.tuusuario.utntracker.seguridad.LimiteDeIntentos;
import com.tuusuario.utntracker.seguridad.UsuarioAutenticado;
import com.tuusuario.utntracker.service.CuentaService;
import com.tuusuario.utntracker.service.UserDetailsServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.util.List;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AuthController.class, properties = "app.cors.allowed-origins=http://localhost:3000")
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean CuentaService cuentaService;
    @MockitoBean UsuarioRepository usuarioRepository;
    @MockitoBean LimiteDeIntentos limite;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserDetailsServiceImpl userDetailsService;

    @Test
    @DisplayName("entra con el email en mayúsculas, y el límite se entera de que la contraseña era correcta")
    void entrar() throws Exception {
        existeAna();
        when(jwtService.generar(any())).thenReturn("un-token");

        entrar(" Ana@Example.com ", "la frase correcta")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("un-token"))
                .andExpect(cookie().value("__Host-sesion", "un-token"))
                .andExpect(header().string("Set-Cookie", allOf(
                        containsString("HttpOnly"), containsString("Secure"), containsString("SameSite=Lax"))));

        verify(limite).entro("ana@example.com", "203.0.113.7");
    }

    @Test
    @DisplayName("contraseña mala y cuenta inexistente responden exactamente lo mismo")
    void noRevelaCuentas() throws Exception {
        existeAna();
        when(userDetailsService.loadUserByUsername("nadie@example.com"))
                .thenThrow(new UsernameNotFoundException("no está"));

        for (String email : List.of("ana@example.com", "nadie@example.com")) {
            entrar(email, "otra cosa")
                    .andExpect(status().isUnauthorized())
                    .andExpect(content().json("{\"error\":\"Email o contraseña incorrectos\"}"));
        }
        verify(limite, never()).entro(any(), any());
    }

    @Test
    @DisplayName("con demasiados intentos responde 429 y ni siquiera revisa la contraseña")
    void demasiadosIntentos() throws Exception {
        doThrow(new DemasiadosIntentosException(Duration.ofSeconds(90))).when(limite).antesDeEntrar(any(), any());

        entrar("ana@example.com", "la frase correcta")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "90"))
                .andExpect(jsonPath("$.error").value("Hubo demasiados intentos. Probá de nuevo en 2 minutos."));
        verifyNoInteractions(userDetailsService);
    }

    @Test
    @DisplayName("el registro explica qué campo está mal")
    void registroInvalido() throws Exception {
        pedir("/api/auth/register", "{\"nombre\":\" \",\"email\":\"no-es-un-email\",\"password\":\"x\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").value("Escribí tu nombre"))
                .andExpect(jsonPath("$.errores.email").value("Ese email no es válido"));
        verifyNoInteractions(cuentaService);
    }

    @Test
    @DisplayName("un JSON roto da 400 y no repite lo que mandaron")
    void jsonRoto() throws Exception {
        pedir("/api/auth/login", "{\"password\":\"secreto")
                .andExpect(status().isBadRequest())
                .andExpect(content().json("{\"error\":\"El pedido no tiene el formato esperado\"}"));
    }

    private void existeAna() {
        when(userDetailsService.loadUserByUsername("ana@example.com")).thenAnswer(i -> new UsuarioAutenticado(
                1L, "ana@example.com", "Ana", new BCryptPasswordEncoder().encode("la frase correcta"), 0));
    }

    private ResultActions entrar(String email, String password) throws Exception {
        return pedir("/api/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    private ResultActions pedir(String url, String json) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json)
                .header("X-Forwarded-For", "203.0.113.7, 10.0.0.1"));
    }
}
