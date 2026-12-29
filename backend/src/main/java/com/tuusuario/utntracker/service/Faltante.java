package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.enums.Estado;

/** Una correlativa que todavía no se cumple: qué se pide de ella y cómo está hoy. */
public record Faltante(Integer id, String nombre, Requisito requiere, Estado actual) {

    public enum Requisito { CURSADA, APROBADA }
}
