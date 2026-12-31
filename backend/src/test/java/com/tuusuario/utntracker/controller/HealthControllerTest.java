package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.repository.UsuarioRepository;
import com.tuusuario.utntracker.seguridad.JwtService;
import com.tuusuario.utntracker.config.SecurityConfig;
import com.tuusuario.utntracker.service.HealthService;
import com.tuusuario.utntracker.service.UserDetailsServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Levanta solo la capa web con la seguridad real, para comprobar que /health no pide token. */
@WebMvcTest(controllers = HealthController.class, properties = "app.cors.allowed-origins=http://localhost:3000")
@Import(SecurityConfig.class)
class HealthControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean HealthService healthService;
    @MockitoBean JwtService jwtService;                         // los necesita el filtro JWT
    @MockitoBean UsuarioRepository usuarioRepository;
    @MockitoBean UserDetailsServiceImpl userDetailsService;    // y este, SecurityConfig

    @Test
    @DisplayName("GET /health responde 200 sin token cuando la base está disponible")
    void health_200_sinToken() throws Exception {
        when(healthService.baseDeDatosDisponible()).thenReturn(true);

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.database").value("UP"));
    }

    @Test
    @DisplayName("GET /health responde 503 cuando la base no está disponible")
    void health_503_siLaBaseNoResponde() throws Exception {
        when(healthService.baseDeDatosDisponible()).thenReturn(false);

        mockMvc.perform(get("/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.database").value("DOWN"));
    }

    @Test
    @DisplayName("abrir /health no abre el resto de la API")
    void otrosEndpoints_siguenProtegidos() throws Exception {
        mockMvc.perform(get("/api/materias")).andExpect(status().isUnauthorized());
    }
}
