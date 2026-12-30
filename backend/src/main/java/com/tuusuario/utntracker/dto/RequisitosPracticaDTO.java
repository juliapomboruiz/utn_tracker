package com.tuusuario.utntracker.dto;

import com.tuusuario.utntracker.service.Faltante;

import java.util.List;

/** Si el alumno ya puede empezar la Práctica Profesional Supervisada y, si no, qué le falta. */
public record RequisitosPracticaDTO(boolean puedeIniciar, List<Faltante> falta) {}
