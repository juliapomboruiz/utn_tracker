package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.documentos.Fragmento;
import com.tuusuario.utntracker.dto.FuenteDTO;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Los textos que recibió el modelo durante una pregunta, numerados.
 * El modelo termina su respuesta con los números que usó, y las fuentes las arma Java:
 * un número que no existe se descarta, así que no puede inventar una cita.
 */
class TextosConsultados {

    private static final Pattern MARCA = Pattern.compile("(?i)\\n?[ \\t*]*TEXTOS USADOS[ \\t*]*:([^\\n]*)");
    private static final Pattern NUMERO = Pattern.compile("\\d{1,3}");

    private final List<Fragmento> textos = new ArrayList<>();

    /** Devuelve el número del texto. Si ya se había consultado, el mismo de antes. */
    synchronized int numerar(Fragmento fragmento) {
        if (!textos.contains(fragmento)) textos.add(fragmento);
        return textos.indexOf(fragmento) + 1;
    }

    /** Las fuentes de los textos que el modelo dijo haber usado, sin repetir. */
    synchronized List<FuenteDTO> fuentes(String respuesta) {
        return MARCA.matcher(respuesta).results()
                .flatMap(marca -> NUMERO.matcher(marca.group(1)).results())
                .map(numero -> Integer.parseInt(numero.group()))
                .filter(numero -> numero >= 1 && numero <= textos.size())
                .map(numero -> FuenteDTO.de(textos.get(numero - 1)))
                .distinct().toList();
    }

    /** La respuesta sin la línea de los números, que es para Java y no para el alumno. */
    static String sinMarca(String respuesta) {
        return MARCA.matcher(respuesta).replaceAll("").strip();
    }
}
