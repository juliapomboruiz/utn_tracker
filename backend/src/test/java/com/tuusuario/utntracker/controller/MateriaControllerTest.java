package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.repository.UsuarioRepository;
import com.tuusuario.utntracker.seguridad.JwtService;
import com.tuusuario.utntracker.config.SecurityConfig;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.service.CorrelatividadesPendientesException;
import com.tuusuario.utntracker.service.Faltante;
import com.tuusuario.utntracker.service.MateriaService;
import com.tuusuario.utntracker.service.UserDetailsServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = MateriaController.class, properties = "app.cors.allowed-origins=http://localhost:3000")
@Import(SecurityConfig.class)
class MateriaControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean MateriaService materiaService;
    @MockitoBean JwtService jwtService;                         // los necesita el filtro JWT
    @MockitoBean UsuarioRepository usuarioRepository;
    @MockitoBean UserDetailsServiceImpl userDetailsService;    // y este, SecurityConfig

    @Test
    @WithMockUser("alumno@utn.edu.ar")
    @DisplayName("PUT estado responde 409 con las correlativas que faltan")
    void actualizarEstado_409_siFaltanCorrelativas() throws Exception {
        var fisica1 = new Faltante(3, "Física I", Faltante.Requisito.CURSADA, Estado.CURSANDO);
        when(materiaService.updateEstado(eq(10), eq("alumno@utn.edu.ar"), any()))
                .thenThrow(new CorrelatividadesPendientesException("Física II", List.of(fisica1)));

        mockMvc.perform(put("/api/materias/10/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"CURSANDO\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("No cumplís las correlatividades de Física II"))
                .andExpect(jsonPath("$.faltantes[0].nombre").value("Física I"))
                .andExpect(jsonPath("$.faltantes[0].requiere").value("CURSADA"))
                .andExpect(jsonPath("$.faltantes[0].actual").value("CURSANDO"));
    }
}
