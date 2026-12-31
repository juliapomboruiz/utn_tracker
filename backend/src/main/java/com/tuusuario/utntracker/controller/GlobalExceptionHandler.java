package com.tuusuario.utntracker.controller;

import com.tuusuario.utntracker.asistente.AsistenteNoDisponibleException;
import com.tuusuario.utntracker.asistente.LimiteAlcanzadoException;
import com.tuusuario.utntracker.seguridad.ContrasenaInvalidaException;
import com.tuusuario.utntracker.seguridad.DemasiadosIntentosException;
import com.tuusuario.utntracker.service.ContrasenaActualIncorrectaException;
import com.tuusuario.utntracker.service.CorrelatividadesPendientesException;
import com.tuusuario.utntracker.service.EmailRegistradoException;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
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

    /** 401 con el mismo mensaje si el email no existe o si la contraseña está mal: no revela quién tiene cuenta. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Map<String, String>> handleCredenciales(AuthenticationException ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(Map.of("error", "Email o contraseña incorrectos"));
    }

    @ExceptionHandler(DemasiadosIntentosException.class)
    public ResponseEntity<Map<String, String>> handleIntentos(DemasiadosIntentosException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
            .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getSegundos()))
            .body(Map.of("error", ex.getMessage()));
    }

    /** 403 y no 401: la sesión es válida, lo que falla es la confirmación. */
    @ExceptionHandler(ContrasenaActualIncorrectaException.class)
    public ResponseEntity<Map<String, String>> handleConfirmacion(ContrasenaActualIncorrectaException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler({ContrasenaInvalidaException.class, EmailRegistradoException.class})
    public ResponseEntity<Map<String, String>> handleRegistro(RuntimeException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
    }

    /** JSON mal formado o demasiado grande. El detalle no se devuelve: puede repetir lo que mandaron. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleCuerpo(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(Map.of("error", "El pedido no tiene el formato esperado"));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
        var errores = ex.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.toMap(
                e -> e.getField(),
                e -> e.getDefaultMessage(),
                (primero, otro) -> primero // un campo puede incumplir dos reglas
            ));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(Map.of("errores", errores));
    }
}
