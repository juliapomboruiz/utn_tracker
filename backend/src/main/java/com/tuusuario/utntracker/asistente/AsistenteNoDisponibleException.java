package com.tuusuario.utntracker.asistente;

/** El asistente no puede responder ahora: falta la clave, se agotó el cupo gratuito o falló el modelo. */
public class AsistenteNoDisponibleException extends RuntimeException {

    public AsistenteNoDisponibleException(Throwable causa) {
        super("El asistente no está disponible en este momento. Probá de nuevo más tarde.", causa);
    }
}
