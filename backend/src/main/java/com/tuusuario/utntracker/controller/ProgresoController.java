package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.dto.ProgresoDTO;
import com.tuusuario.utntracker.service.ProgresoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/progreso")
@RequiredArgsConstructor
public class ProgresoController {

    private final ProgresoService progresoService;

    /**
     * GET /api/progreso
     * Retorna el avance del usuario autenticado.
     */
    @GetMapping
    public ResponseEntity<ProgresoDTO> getProgreso(Authentication auth) {
        return ResponseEntity.ok(progresoService.getProgreso(auth.getName()));
    }
}
