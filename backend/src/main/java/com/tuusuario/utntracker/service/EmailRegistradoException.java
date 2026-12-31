package com.tuusuario.utntracker.service;

public class EmailRegistradoException extends RuntimeException {
    public EmailRegistradoException() {
        super("El email ya está registrado");
    }
}
