package com.tuusuario.utntracker.documentos;

import com.tuusuario.utntracker.repository.FragmentoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** Busca por significado: encuentra el texto que responde aunque use otras palabras. */
@Service
@RequiredArgsConstructor
public class BuscadorDeDocumentos {

    private static final int CANTIDAD = 4;

    /**
     * Distancia máxima para considerar que un texto habla del tema (0 es idéntico).
     * Sale de medir 38 preguntas: el texto correcto quedó siempre a menos de 0,31, y lo que no
     * tiene nada que ver, a más de 0,34. Los casos dudosos pasan a propósito: decide el modelo, que los lee.
     */
    static final double DISTANCIA_MAXIMA = 0.34;

    private final Vectorizador vectorizador;
    private final FragmentoRepository repositorio;

    /** Los textos más parecidos, del más cercano al más lejano. Vacía si ninguno habla del tema. */
    public List<Fragmento> buscar(String consulta) {
        return repositorio.masCercanos(vectorizador.deConsulta(consulta), DISTANCIA_MAXIMA, CANTIDAD);
    }
}
