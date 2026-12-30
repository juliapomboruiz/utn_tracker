package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * Encuentra materias por como las escribe un alumno: sin tildes, con números comunes o romanos,
 * con las palabras abreviadas o completas ("ingenieria de software" → "Ing. y Calidad de Software"),
 * y por sus siglas ("AM2" → "Análisis Matemático II").
 */
final class BuscadorMaterias {

    private static final Set<String> SIN_PESO = Set.of("de", "del", "y", "e", "en", "la", "las", "los", "el", "para", "a");
    private static final Map<String, String> ROMANOS = Map.of("1", "i", "2", "ii");
    /** Las que no salen de las iniciales del nombre. SyO es del plan 2008. */
    private static final Map<String, String> SIGLAS = Map.of(
            "deso", "Desarrollo de Software",
            "syo",  "Sistemas y Proc. de Negocio",
            "ssl",  "Sintaxis y Semántica");
    private static final int MINIMO_ABREVIATURA = 3;

    private BuscadorMaterias() {}

    /** De más a menos estricto: se queda con el primer criterio que encuentra algo. */
    static List<Materia> buscar(String texto, List<Materia> materias) {
        List<String> buscadas = palabras(SIGLAS.getOrDefault(texto.strip().toLowerCase(Locale.ROOT), texto));
        if (buscadas.isEmpty()) return List.of();

        List<Materia> mismoNombre = materias.stream()
                .filter(m -> palabras(m.getNombre()).equals(buscadas)).toList();
        if (!mismoNombre.isEmpty()) return mismoNombre;

        List<Materia> mismasPalabras = conTodas(buscadas, materias, String::equals);
        if (!mismasPalabras.isEmpty()) return mismasPalabras;

        List<Materia> abreviadas = conTodas(buscadas, materias, BuscadorMaterias::esAbreviatura);
        return abreviadas.isEmpty() ? conLaSigla(String.join("", buscadas), materias) : abreviadas;
    }

    /** Compara con las iniciales del nombre. La "y" puede estar o no: AGA y AyGA son la misma. */
    private static List<Materia> conLaSigla(String sigla, List<Materia> materias) {
        return materias.stream().filter(m -> {
            String nombre = m.getNombre();
            return sigla.equals(iniciales(palabras(nombre)))
                    || sigla.equals(iniciales(palabras(nombre.replace(" y ", " yy "))));
        }).toList();
    }

    /** El número romano va entero: Análisis Matemático II es "amii". */
    private static String iniciales(List<String> palabras) {
        return palabras.stream()
                .map(p -> ROMANOS.containsValue(p) ? p : p.substring(0, 1))
                .collect(Collectors.joining());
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
        return Arrays.stream(limpio.split("[^a-z0-9]+|(?<=[a-z])(?=[0-9])"))
                .filter(p -> !p.isEmpty() && !SIN_PESO.contains(p))
                .map(p -> ROMANOS.getOrDefault(p, p))
                .toList();
    }
}
