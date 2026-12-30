package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.documentos.Fragmento;

import java.util.List;

/** Lo que ve el modelo de una búsqueda. No incluye norma ni link: esos los agrega Java a la respuesta. */
public record ResultadoBusqueda(String aviso, List<Texto> textos) {

    public record Texto(int numero, String titulo, String texto) {}

    /** El aviso va escrito porque con una lista vacía el modelo tiende a responder de memoria. */
    static ResultadoBusqueda de(List<Fragmento> encontrados, TextosConsultados consultados) {
        if (encontrados.isEmpty()) {
            return new ResultadoBusqueda("Los documentos no tienen información sobre esto. Decíselo al alumno.", List.of());
        }
        return new ResultadoBusqueda("Son los textos más parecidos. Puede que ninguno responda la pregunta.",
                encontrados.stream().map(f -> new Texto(consultados.numerar(f), f.titulo(), f.texto())).toList());
    }
}
