package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.MateriaEstado;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.domain.Usuario;
import com.tuusuario.utntracker.dto.MateriaDTO;
import com.tuusuario.utntracker.dto.UpdateEstadoRequest;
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

@Service
@RequiredArgsConstructor
public class MateriaService {

    private final MateriaRepository       materiaRepository;
    private final MateriaEstadoRepository estadoRepository;
    private final UsuarioRepository       usuarioRepository;
    private final CorrelatividadService   correlatividadService;

    /**
     * Todas las materias del plan con el estado del usuario. Las materias son las mismas para todos;
     * los estados se traen en una segunda consulta y se cruzan en memoria.
     */
    @Transactional(readOnly = true)
    public List<MateriaDTO> getAll(String email) {
        Usuario usuario = resolverUsuario(email);

        List<Materia> materias = materiaRepository.findAllWithCorrelativas();

        // Un Map<materiaId, MateriaEstado> para O(1) lookup
        Map<Integer, MateriaEstado> estadoMap = estadoRepository.findByUsuario(usuario)
                .stream()
                .collect(Collectors.toMap(
                        me -> me.getMateria().getId(),
                        me -> me
                ));

        return materias.stream()
                .map(m -> MateriaDTO.from(m, estadoMap.get(m.getId())))
                .toList();
    }

    /**
     * Actualiza el estado de una materia para el usuario autenticado.
     *
     * Si faltan correlativas y el alumno no lo marcó como excepción, no guarda nada.
     */
    @Transactional
    public MateriaDTO updateEstado(Integer materiaId, String email, UpdateEstadoRequest request) {
        Usuario usuario = resolverUsuario(email);

        Materia materia = materiaRepository.findById(materiaId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Materia con id %d no encontrada".formatted(materiaId)
                ));

        List<Faltante> faltantes = correlatividadService.calcularFaltantes(
                materia, request.getEstado(), estadosDe(usuario));
        boolean porExcepcion = Boolean.TRUE.equals(request.getExcepcion());
        if (!faltantes.isEmpty() && !porExcepcion) {
            throw new CorrelatividadesPendientesException(materia.getNombre(), faltantes);
        }

        MateriaEstado estado = estadoRepository.findByUsuarioAndMateriaId(usuario, materiaId)
                .orElseGet(() -> {
                    // Caso edge: el registro no existe (no debería pasar si el register funciona bien)
                    var nuevo = new MateriaEstado();
                    nuevo.setMateria(materia);
                    nuevo.setUsuario(usuario);
                    return nuevo;
                });

        estado.setEstado(request.getEstado());

        // Una materia pendiente o en curso no tiene nota
        switch (request.getEstado()) {
            case REGULAR, APROBADA -> estado.setNota(request.getNota());
            default                -> estado.setNota(null);
        }

        // Solo es excepción si de verdad falta algo (una materia PENDIENTE nunca tiene faltantes)
        estado.setExcepcion(!faltantes.isEmpty());

        estadoRepository.save(estado);

        return MateriaDTO.from(materia, estado);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Map<Integer, Estado> estadosDe(Usuario usuario) {
        return estadoRepository.findByUsuario(usuario).stream()
                .collect(Collectors.toMap(me -> me.getMateria().getId(), MateriaEstado::getEstado));
    }

    private Usuario resolverUsuario(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Usuario con email %s no encontrado".formatted(email)
                ));
    }
}