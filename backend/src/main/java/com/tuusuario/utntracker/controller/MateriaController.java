package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.dto.MateriaDTO;
import com.tuusuario.utntracker.dto.UpdateEstadoRequest;
import com.tuusuario.utntracker.service.MateriaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Solo traduce HTTP: las reglas están en MateriaService. */
@RestController
@RequestMapping("/api/materias")
@RequiredArgsConstructor
public class MateriaController {

    private final MateriaService materiaService;

    @GetMapping
    public ResponseEntity<List<MateriaDTO>> getAll() {
        String email = getEmailAutenticado();
        return ResponseEntity.ok(materiaService.getAll(email));
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<MateriaDTO> actualizarEstado(
            @PathVariable Integer id,
            @RequestBody @Valid UpdateEstadoRequest dto
    ) {
        String email = getEmailAutenticado();
        MateriaDTO updated = materiaService.updateEstado(id, email, dto);
        return ResponseEntity.ok(updated);
    }

    // ── helper ───────────────────────────────────────────────────────────────

    private String getEmailAutenticado() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}