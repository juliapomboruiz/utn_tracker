package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.asistente.AsistenteNoDisponibleException;
import com.tuusuario.utntracker.asistente.AsistenteService;
import com.tuusuario.utntracker.asistente.LimiteAlcanzadoException;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import com.tuusuario.utntracker.seguridad.JwtService;
import com.tuusuario.utntracker.config.SecurityConfig;
import com.tuusuario.utntracker.dto.FuenteDTO;
import com.tuusuario.utntracker.dto.IntercambioDTO;
import com.tuusuario.utntracker.dto.RespuestaAsistenteDTO;
import com.tuusuario.utntracker.service.UserDetailsServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Collections;
import java.util.List;

import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AsistenteController.class, properties = "app.cors.allowed-origins=http://localhost:3000")
@Import(SecurityConfig.class)
class AsistenteControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean AsistenteService asistenteService;
    @MockitoBean JwtService jwtService;                         // los necesita el filtro JWT
    @MockitoBean UsuarioRepository usuarioRepository;
    @MockitoBean UserDetailsServiceImpl userDetailsService;    // y este, SecurityConfig

    @Test
    @WithMockUser("alumno@utn.edu.ar")
    @DisplayName("responde la pregunta del usuario de la sesión")
    void responde() throws Exception {
        when(asistenteService.responder("alumno@utn.edu.ar", "¿Qué puedo cursar?", List.of()))
                .thenReturn(new RespuestaAsistenteDTO("Física II",
                        List.of(new FuenteDTO("Ordenanza 1878, Anexo I", "https://example.com/1878.pdf")), 19));

        preguntar("¿Qué puedo cursar?")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.respuesta").value("Física II"))
                .andExpect(jsonPath("$.fuentes[0].titulo").value("Ordenanza 1878, Anexo I"))
                .andExpect(jsonPath("$.fuentes[0].url").value("https://example.com/1878.pdf"))
                .andExpect(jsonPath("$.preguntasRestantes").value(19));
    }

    @Test
    @WithMockUser("alumno@utn.edu.ar")
    @DisplayName("503 con un mensaje claro si el asistente no está disponible")
    void noDisponible() throws Exception {
        when(asistenteService.responder("alumno@utn.edu.ar", "Hola", List.of()))
                .thenThrow(new AsistenteNoDisponibleException(null));

        preguntar("Hola")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").isNotEmpty());
    }

    @Test
    @WithMockUser("alumno@utn.edu.ar")
    @DisplayName("429 si ya no le quedan preguntas por hoy")
    void sinPreguntas() throws Exception {
        when(asistenteService.responder("alumno@utn.edu.ar", "Hola", List.of()))
                .thenThrow(new LimiteAlcanzadoException("Ya usaste las de hoy"));

        preguntar("Hola")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error").value("Ya usaste las de hoy"));
    }

    @Test
    @WithMockUser
    @DisplayName("rechaza preguntas vacías o demasiado largas sin llamar al modelo")
    void invalida() throws Exception {
        preguntar(" ").andExpect(status().isBadRequest());
        preguntar("a".repeat(501)).andExpect(status().isBadRequest());
        verifyNoInteractions(asistenteService);
    }

    @Test
    @WithMockUser("alumno@utn.edu.ar")
    @DisplayName("acepta hasta tres preguntas anteriores, y las pasa al asistente")
    void conAnteriores() throws Exception {
        var anterior = "{\"pregunta\":\"¿Puedo cursar Física II?\",\"respuesta\":\"No.\"}";
        when(asistenteService.responder("alumno@utn.edu.ar", "¿Por qué?",
                List.of(new IntercambioDTO("¿Puedo cursar Física II?", "No."))))
                .thenReturn(new RespuestaAsistenteDTO("Te falta Física I", List.of(), 18));

        preguntar("¿Por qué?", anterior).andExpect(status().isOk())
                .andExpect(jsonPath("$.respuesta").value("Te falta Física I"));

        clearInvocations(asistenteService);
        preguntar("Hola", String.join(",", Collections.nCopies(4, anterior))).andExpect(status().isBadRequest());
        preguntar("Hola", "{\"pregunta\":\"Hola\",\"respuesta\":\"\"}").andExpect(status().isBadRequest());
        preguntar("Hola", "null").andExpect(status().isBadRequest());
        verifyNoInteractions(asistenteService);
    }

    @Test
    @DisplayName("sin sesión no se puede preguntar")
    void sinSesion() throws Exception {
        preguntar("Hola").andExpect(status().isUnauthorized());
        verifyNoInteractions(asistenteService);
    }

    private ResultActions preguntar(String pregunta) throws Exception {
        return mockMvc.perform(post("/api/asistente").contentType(MediaType.APPLICATION_JSON)
                .content("{\"pregunta\":\"%s\"}".formatted(pregunta)));
    }

    private ResultActions preguntar(String pregunta, String anteriores) throws Exception {
        return mockMvc.perform(post("/api/asistente").contentType(MediaType.APPLICATION_JSON)
                .content("{\"pregunta\":\"%s\",\"anteriores\":[%s]}".formatted(pregunta, anteriores)));
    }
}
