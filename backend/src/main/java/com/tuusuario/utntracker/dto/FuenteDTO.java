package com.tuusuario.utntracker.dto;

import com.tuusuario.utntracker.documentos.Fragmento;

/** De dónde salió una respuesta. El título es para leer: "Ordenanza 1549 (Reglamento de Estudio), punto 8.2.6". */
public record FuenteDTO(String titulo, String url) {

    public static FuenteDTO de(Fragmento f) {
        if (f.punto() == null) return new FuenteDTO(f.norma(), f.url());
        // Los anexos ya vienen con su nombre: "Anexo I"
        String lugar = Character.isDigit(f.punto().charAt(0)) ? "punto " + f.punto() : f.punto();
        return new FuenteDTO(f.norma() + ", " + lugar, f.url());
    }
}
