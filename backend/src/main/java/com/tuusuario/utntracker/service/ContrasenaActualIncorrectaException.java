package com.tuusuario.utntracker.service;

public class ContrasenaActualIncorrectaException extends RuntimeException {
    public ContrasenaActualIncorrectaException() {
        super("La contraseña actual no es correcta");
    }
}
