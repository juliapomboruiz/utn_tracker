package com.tuusuario.utntracker.documentos;

/**
 * Un tema de un documento oficial, tal como lo va a encontrar el asistente.
 *
 * @param punto dónde está dentro del documento, por ejemplo "7.1.2"; null si el documento no tiene puntos
 */
public record Fragmento(String titulo, String punto, String norma, String url, String texto) {}
