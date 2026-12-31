package com.tuusuario.utntracker.seguridad;

import lombok.Getter;

import java.time.Duration;

@Getter
public class DemasiadosIntentosException extends RuntimeException {

    private final long segundos;

    public DemasiadosIntentosException(Duration espera) {
        super(mensaje(espera));
        this.segundos = Math.max(1, espera.toSeconds());
    }

    private static String mensaje(Duration espera) {
        long minutos = Math.max(1, (espera.toSeconds() + 59) / 60);
        return "Hubo demasiados intentos. Probá de nuevo en %d %s."
                .formatted(minutos, minutos == 1 ? "minuto" : "minutos");
    }
}
