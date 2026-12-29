package com.tuusuario.utntracker.asistente;

/** No quedan preguntas por hoy: ni al usuario, ni a la app entera. */
public class LimiteAlcanzadoException extends RuntimeException {

    public LimiteAlcanzadoException(String mensaje) {
        super(mensaje);
    }
}
