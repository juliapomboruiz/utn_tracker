package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.Usuario;
import com.tuusuario.utntracker.domain.enums.Cuatrimestre;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.dto.MateriaResumenDTO;
import com.tuusuario.utntracker.dto.MateriasDisponiblesDTO;
import com.tuusuario.utntracker.dto.RequisitosMateriaDTO;
import com.tuusuario.utntracker.dto.RequisitosPracticaDTO;
import com.tuusuario.utntracker.repository.MateriaEstadoRepository;
import com.tuusuario.utntracker.repository.MateriaRepository;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Preguntas sobre la carrera de un alumno, ya resueltas. Solo lee: no puede cambiar nada. */
@Service
@RequiredArgsConstructor
public class ConsultaCarreraService {

    static final int PROYECTO_FINAL = 36;

    private final MateriaRepository       materiaRepository;
    private final MateriaEstadoRepository estadoRepository;
    private final UsuarioRepository       usuarioRepository;
    private final CorrelatividadService   correlatividadService;

    /** Lo que puede cursar. Con cuatrimestre null no filtra por cuándo se dicta. */
    @Transactional(readOnly = true)
    public MateriasDisponiblesDTO materiasDisponibles(String email, Cuatrimestre cuatrimestre) {
        Map<Integer, Estado> hoy = estadosDe(email);
        Map<Integer, Estado> regularizando = hoy.entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey,
                e -> e.getValue() == Estado.CURSANDO ? Estado.REGULAR : e.getValue()));

        List<Materia> candidatas = materiaRepository.findAllWithCorrelativas().stream()
                .filter(m -> cuatrimestre == null || cuatrimestre.seEmpieza(m.getCuatrimestre()))
                .toList();

        return new MateriasDisponiblesDTO(
                candidatas.stream()
                        .filter(m -> correlatividadService.puedeCursar(m, hoy))
                        .map(m -> resumen(m, hoy)).toList(),
                candidatas.stream()
                        .filter(m -> !correlatividadService.puedeCursar(m, hoy))
                        .filter(m -> correlatividadService.puedeCursar(m, regularizando))
                        .map(m -> resumen(m, hoy)).toList());
    }

    /** Qué le falta para cursar y para aprobar la materia que se llama así (o parecido). */
    @Transactional(readOnly = true)
    public RequisitosMateriaDTO requisitos(String email, String nombre) {
        Map<Integer, Estado> estados = estadosDe(email);
        List<Materia> materias = materiaRepository.findAllWithCorrelativas();
        List<Materia> encontradas = BuscadorMaterias.buscar(nombre, materias);

        if (encontradas.size() != 1) {
            // Sin coincidencias van todas: con la lista a la vista, quien pregunta puede elegir la correcta
            List<Materia> posibles = encontradas.isEmpty() ? materias : encontradas;
            return new RequisitosMateriaDTO(null, false, List.of(), List.of(),
                    posibles.stream().map(Materia::getNombre).toList());
        }
        Materia materia = encontradas.getFirst();
        return new RequisitosMateriaDTO(
                resumen(materia, estados),
                correlatividadService.puedeCursar(materia, estados),
                correlatividadService.calcularFaltantes(materia, Estado.CURSANDO, estados),
                faltaParaAprobar(materia, materias, estados),
                List.of());
    }

    /**
     * Proyecto Final se rinde con todo lo demás aprobado (Ordenanza 1878, Anexo I), también las electivas.
     * No son correlativas porque se eligen: lo que se pide es un total de créditos. Van en la misma lista
     * que las materias porque, en un campo aparte, el modelo a veces no los nombraba.
     */
    private List<Faltante> faltaParaAprobar(Materia materia, List<Materia> materias, Map<Integer, Estado> estados) {
        List<Faltante> correlativas = correlatividadService.calcularFaltantes(materia, Estado.APROBADA, estados);
        if (materia.getId() != PROYECTO_FINAL) return correlativas;

        int faltan = ProgresoService.CREDITOS_REQUERIDOS - ProgresoService.creditosElectivas(
                materias.stream().filter(m -> estados.get(m.getId()) == Estado.APROBADA));
        if (faltan <= 0) return correlativas;
        var electivas = new Faltante(null, "%d créditos de materias electivas".formatted(faltan),
                Faltante.Requisito.APROBADA, Estado.PENDIENTE);
        return Stream.concat(correlativas.stream(), Stream.of(electivas)).toList();
    }

    /**
     * La PPS no es una materia de la grilla. Para empezarla se pide lo mismo que para inscribirse
     * a cursar Proyecto Final (Ordenanza 1878, Anexo I), así que se usa esa regla sin copiarla.
     */
    @Transactional(readOnly = true)
    public RequisitosPracticaDTO requisitosPracticaSupervisada(String email) {
        Materia proyectoFinal = materiaRepository.findAllWithCorrelativas().stream()
                .filter(m -> m.getId() == PROYECTO_FINAL).findFirst()
                .orElseThrow(() -> new EntityNotFoundException("Falta Proyecto Final en el plan"));
        List<Faltante> falta = correlatividadService.calcularFaltantes(
                proyectoFinal, Estado.CURSANDO, estadosDe(email));
        return new RequisitosPracticaDTO(falta.isEmpty(), falta);
    }

    @Transactional(readOnly = true)
    public List<MateriaResumenDTO> materiasEnEstado(String email, Estado estado) {
        Map<Integer, Estado> estados = estadosDe(email);
        return materiaRepository.findAllWithCorrelativas().stream()
                .map(m -> resumen(m, estados))
                .filter(m -> m.estado() == estado)
                .toList();
    }

    private MateriaResumenDTO resumen(Materia materia, Map<Integer, Estado> estados) {
        return MateriaResumenDTO.from(materia, estados.getOrDefault(materia.getId(), Estado.PENDIENTE));
    }

    private Map<Integer, Estado> estadosDe(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Usuario con email %s no encontrado".formatted(email)));
        return estadoRepository.findByUsuario(usuario).stream()
                .collect(Collectors.toMap(me -> me.getMateria().getId(), me -> me.getEstado()));
    }
}
