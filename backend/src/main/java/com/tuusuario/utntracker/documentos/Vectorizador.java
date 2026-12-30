package com.tuusuario.utntracker.documentos;

import com.google.genai.Client;
import com.google.genai.types.EmbedContentConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Convierte un texto en un vector: una lista de números que representa su significado.
 * Usa el mismo cliente de Gemini que el chat, así que comparte la clave, el tiempo máximo y los reintentos.
 */
@Component
@RequiredArgsConstructor
public class Vectorizador {

    /** Cambiar el modelo o el tamaño obliga a recalcular todo: los vectores de dos modelos no se pueden comparar. */
    static final String MODELO = "gemini-embedding-2";
    static final int DIMENSIONES = 768;

    private final Client gemini;

    /** El modelo pide este formato para los textos en los que se va a buscar. */
    public float[] deFragmento(Fragmento fragmento) {
        return vectorizar("title: %s | text: %s".formatted(fragmento.titulo(), fragmento.texto()));
    }

    /** Y este para lo que se busca: así acerca una pregunta al texto que la responde, aunque no se parezcan. */
    public float[] deConsulta(String consulta) {
        return vectorizar("task: search result | query: " + consulta);
    }

    private float[] vectorizar(String texto) {
        List<Float> valores = gemini.models
                .embedContent(MODELO, texto, EmbedContentConfig.builder().outputDimensionality(DIMENSIONES).build())
                .embeddings().filter(lista -> !lista.isEmpty())
                .flatMap(lista -> lista.getFirst().values())
                .orElseThrow(() -> new IllegalStateException("Gemini no devolvió el vector"));

        float[] vector = new float[valores.size()];
        for (int i = 0; i < vector.length; i++) vector[i] = valores.get(i);
        return vector;
    }
}
