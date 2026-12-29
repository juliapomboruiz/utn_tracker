package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.service.Faltante.Requisito;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Regla de correlatividades del Plan 2023. No consulta la base: recibe la materia y los estados
 * del alumno (id de materia → estado), así se prueba sin mocks y la puede usar cualquier servicio.
 * Una materia que no está en el mapa se considera PENDIENTE.
 */
@Service
public class CorrelatividadService {

    // CURSANDO no alcanza: una correlativa cursada cuenta recién cuando pasa a REGULAR
    private static final Set<Estado> CUMPLE_CURSADA  = EnumSet.of(Estado.REGULAR, Estado.APROBADA);
    private static final Set<Estado> CUMPLE_APROBADA = EnumSet.of(Estado.APROBADA);

    /** Correlativas que le faltan al alumno para pasar la materia al estado destino. */
    public List<Faltante> calcularFaltantes(Materia materia, Estado destino, Map<Integer, Estado> estados) {
        if (destino == Estado.PENDIENTE) return List.of();

        // Se agrupan por id porque Materia no define equals: así no depende de que sea el mismo objeto
        Map<Integer, Materia> aprobadas = porId(materia.getCorrelativasAprobar());
        if (destino == Estado.APROBADA) aprobadas.putAll(porId(materia.getCorrelativasRendir()));

        // Si una correlativa se pide cursada y también aprobada, alcanza con informar la más exigente
        Map<Integer, Materia> cursadas = porId(materia.getCorrelativasCursar());
        cursadas.keySet().removeAll(aprobadas.keySet());

        return Stream.concat(
                faltantes(cursadas.values(), Requisito.CURSADA, CUMPLE_CURSADA, estados),
                faltantes(aprobadas.values(), Requisito.APROBADA, CUMPLE_APROBADA, estados)
        ).toList();
    }

    /** true si el alumno la tiene pendiente, se dicta y cumple todo lo que pide para cursarla. */
    public boolean puedeCursar(Materia materia, Map<Integer, Estado> estados) {
        return estadoDe(materia, estados) == Estado.PENDIENTE
                && !Boolean.FALSE.equals(materia.getSeDicta())
                && calcularFaltantes(materia, Estado.CURSANDO, estados).isEmpty();
    }

    private Stream<Faltante> faltantes(Collection<Materia> correlativas, Requisito requisito,
                                       Set<Estado> loCumplen, Map<Integer, Estado> estados) {
        return correlativas.stream()
                .filter(c -> !loCumplen.contains(estadoDe(c, estados)))
                .map(c -> new Faltante(c.getId(), c.getNombre(), requisito, estadoDe(c, estados)));
    }

    /** TreeMap: los faltantes salen siempre en el mismo orden, el del plan. */
    private Map<Integer, Materia> porId(Set<Materia> materias) {
        Map<Integer, Materia> mapa = new TreeMap<>();
        materias.forEach(m -> mapa.put(m.getId(), m));
        return mapa;
    }

    private Estado estadoDe(Materia materia, Map<Integer, Estado> estados) {
        return estados.getOrDefault(materia.getId(), Estado.PENDIENTE);
    }
}
