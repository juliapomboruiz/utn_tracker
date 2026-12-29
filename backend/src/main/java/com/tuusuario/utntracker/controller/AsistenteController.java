package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.asistente.AsistenteService;
import com.tuusuario.utntracker.dto.PreguntaRequest;
import com.tuusuario.utntracker.dto.RespuestaAsistenteDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/asistente")
@RequiredArgsConstructor
public class AsistenteController {

    private final AsistenteService asistenteService;

    /**
     * POST /api/asistente
     * Responde una pregunta del usuario autenticado sobre su carrera.
     */
    @PostMapping
    public ResponseEntity<RespuestaAsistenteDTO> preguntar(@RequestBody @Valid PreguntaRequest request,
                                                           Authentication auth) {
        return ResponseEntity.ok(new RespuestaAsistenteDTO(
                asistenteService.responder(auth.getName(), request.pregunta())));
    }
}
