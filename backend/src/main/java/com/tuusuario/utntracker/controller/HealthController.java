package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.service.HealthService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequiredArgsConstructor
public class HealthController {

    private final HealthService healthService;

    /**
     * GET /health (público)
     * 200 si el backend y la base responden; 503 si la base no está disponible.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        if (healthService.baseDeDatosDisponible()) {
            return ResponseEntity.ok(Map.of("status", "UP", "database", "UP"));
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("status", "DOWN", "database", "DOWN"));
    }
}
