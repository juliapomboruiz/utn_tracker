package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.asistente.AsistenteNoDisponibleException;
import com.tuusuario.utntracker.asistente.LimiteAlcanzadoException;
import com.tuusuario.utntracker.service.CorrelatividadesPendientesException;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(EntityNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(Map.of("error", ex.getMessage()));
    }

    /** 409: el pedido está bien formado, pero choca con el estado actual de la carrera del alumno. */
    @ExceptionHandler(CorrelatividadesPendientesException.class)
    public ResponseEntity<Map<String, Object>> handleCorrelatividades(CorrelatividadesPendientesException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(Map.of("error", ex.getMessage(), "faltantes", ex.getFaltantes()));
    }

    /** 503: el motivo real queda en el log del servidor; el usuario recibe un mensaje que le sirve. */
    @ExceptionHandler(AsistenteNoDisponibleException.class)
    public ResponseEntity<Map<String, String>> handleAsistente(AsistenteNoDisponibleException ex) {
        if (ex.getCause() != null) log.warn("Falló el asistente", ex.getCause());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of("error", ex.getMessage()));
    }

    /** 429: el pedido es válido, pero hoy no quedan preguntas. */
    @ExceptionHandler(LimiteAlcanzadoException.class)
    public ResponseEntity<Map<String, String>> handleLimite(LimiteAlcanzadoException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
            .body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        var errores = ex.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.toMap(
                e -> e.getField(),
                e -> e.getDefaultMessage()
            ));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(Map.of("errores", errores));
    }
}
