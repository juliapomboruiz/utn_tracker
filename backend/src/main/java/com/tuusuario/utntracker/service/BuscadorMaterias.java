package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * Encuentra materias por como las escribe un alumno: sin tildes, con números comunes o romanos,
 * y con las palabras abreviadas o completas ("ingenieria de software" → "Ing. y Calidad de Software").
 */
final class BuscadorMaterias {

    private static final Set<String> SIN_PESO = Set.of("de", "del", "y", "e", "en", "la", "las", "los", "el", "para", "a");
    private static final Map<String, String> ROMANOS = Map.of("1", "i", "2", "ii");
    private static final int MINIMO_ABREVIATURA = 3;

    private BuscadorMaterias() {}

    /** De más a menos estricto: se queda con el primer criterio que encuentra algo. */
    static List<Materia> buscar(String texto, List<Materia> materias) {
        List<String> buscadas = palabras(texto);
        if (buscadas.isEmpty()) return List.of();

        List<Materia> mismoNombre = materias.stream()
                .filter(m -> palabras(m.getNombre()).equals(buscadas)).toList();
        if (!mismoNombre.isEmpty()) return mismoNombre;

        List<Materia> mismasPalabras = conTodas(buscadas, materias, String::equals);
        return mismasPalabras.isEmpty()
                ? conTodas(buscadas, materias, BuscadorMaterias::esAbreviatura)
                : mismasPalabras;
    }

    private static List<Materia> conTodas(List<String> buscadas, List<Materia> materias,
                                          BiPredicate<String, String> coincide) {
        return materias.stream().filter(m -> {
            List<String> delNombre = palabras(m.getNombre());
            return buscadas.stream().allMatch(b -> delNombre.stream().anyMatch(n -> coincide.test(b, n)));
        }).toList();
    }

    private static boolean esAbreviatura(String a, String b) {
        if (a.equals(b)) return true;
        return Math.min(a.length(), b.length()) >= MINIMO_ABREVIATURA && (a.startsWith(b) || b.startsWith(a));
    }

    private static List<String> palabras(String texto) {
        String limpio = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        return Arrays.stream(limpio.split("[^a-z0-9]+"))
                .filter(p -> !p.isEmpty() && !SIN_PESO.contains(p))
                .map(p -> ROMANOS.getOrDefault(p, p))
                .toList();
    }
}
