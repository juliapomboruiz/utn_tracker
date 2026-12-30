package com.tuusuario.utntracker.documentos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Para la evaluación: los textos reales con sus vectores reales, pero en memoria en vez de PostgreSQL.
 * Guarda los vectores en target/vectores.txt, para no pedirle los mismos a Google en cada corrida.
 */
public final class DocumentosEnMemoria {

    private static final Path GUARDADOS = Path.of("target/vectores.txt");

    private record Comparado(Fragmento fragmento, double distancia) {}

    private final Map<Fragmento, float[]> vectores = new HashMap<>();

    public DocumentosEnMemoria(Vectorizador vectorizador) throws IOException, InterruptedException {
        var guardados = new HashMap<String, float[]>();
        if (Files.exists(GUARDADOS)) {
            for (String linea : Files.readAllLines(GUARDADOS)) {
                String[] partes = linea.split(" ", 2);
                guardados.put(partes[0], leer(partes[1]));
            }
        }
        for (Fragmento fragmento : new LectorDeDocumentos().leerTodos()) {
            String huella = CargaDeDocumentos.huella(fragmento);
            float[] vector = guardados.get(huella);
            if (vector == null) {
                vector = vectorizador.deFragmento(fragmento);
                Files.writeString(GUARDADOS, huella + " " + Arrays.toString(vector) + "\n",
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                Thread.sleep(700); // El cupo es de 100 por minuto
            }
            vectores.put(fragmento, vector);
        }
    }

    /** Lo mismo que FragmentoRepository.masCercanos. */
    public List<Fragmento> masCercanos(float[] vector, double distanciaMaxima, int cantidad) {
        return vectores.entrySet().stream()
                .map(e -> new Comparado(e.getKey(), distancia(vector, e.getValue())))
                .filter(c -> c.distancia() <= distanciaMaxima)
                .sorted(Comparator.comparingDouble(Comparado::distancia)).limit(cantidad)
                .map(Comparado::fragmento).toList();
    }

    /** Distancia coseno. Los vectores de Gemini ya miden 1, así que alcanza con multiplicarlos. */
    private static double distancia(float[] a, float[] b) {
        double producto = 0;
        for (int i = 0; i < a.length; i++) producto += a[i] * b[i];
        return 1 - producto;
    }

    private static float[] leer(String texto) {
        String[] numeros = texto.substring(1, texto.length() - 1).split(", ");
        float[] vector = new float[numeros.length];
        for (int i = 0; i < vector.length; i++) vector[i] = Float.parseFloat(numeros[i]);
        return vector;
    }
}
