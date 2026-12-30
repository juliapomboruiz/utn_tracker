package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.MateriaEstado;
import com.tuusuario.utntracker.domain.Usuario;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.dto.ProgresoDTO;
import com.tuusuario.utntracker.repository.MateriaEstadoRepository;
import com.tuusuario.utntracker.repository.MateriaRepository;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class ProgresoService {

    /** El plan pide 20 horas de electivas, que en la app son 40 créditos. */
    static final int CREDITOS_REQUERIDOS = 40;

    private final MateriaRepository       materiaRepository;
    private final MateriaEstadoRepository estadoRepository;
    private final UsuarioRepository       usuarioRepository;

    @Transactional(readOnly = true)
    public ProgresoDTO getProgreso(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Usuario con email %s no encontrado".formatted(email)));

        List<MateriaEstado> estados = estadoRepository.findByUsuario(usuario);
        List<MateriaEstado> aprobadas = estados.stream()
                .filter(e -> e.getEstado() == Estado.APROBADA).toList();

        int obligatorias = (int) materiaRepository.countByEsElectivaFalse();
        int obligatoriasAprobadas = (int) aprobadas.stream()
                .filter(e -> !e.getMateria().getEsElectiva()).count();

        return new ProgresoDTO(
                obligatorias,
                obligatoriasAprobadas,
                obligatorias > 0 ? (int) Math.round(obligatoriasAprobadas * 100.0 / obligatorias) : 0,
                contar(estados, Estado.CURSANDO),
                contar(estados, Estado.REGULAR),
                creditosElectivas(aprobadas.stream().map(MateriaEstado::getMateria)),
                CREDITOS_REQUERIDOS,
                promedio(aprobadas));
    }

    private int contar(List<MateriaEstado> estados, Estado estado) {
        return (int) estados.stream().filter(e -> e.getEstado() == estado).count();
    }

    static int creditosElectivas(Stream<Materia> aprobadas) {
        return aprobadas
                .filter(m -> m.getEsElectiva())
                .mapToInt(m -> m.getCreditos())
                .sum();
    }

    /** Las aprobadas sin nota cargada no bajan el promedio: se ignoran. */
    private BigDecimal promedio(List<MateriaEstado> aprobadas) {
        List<BigDecimal> notas = aprobadas.stream()
                .map(MateriaEstado::getNota).filter(Objects::nonNull).toList();
        if (notas.isEmpty()) return null;
        return notas.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(notas.size()), 2, RoundingMode.HALF_UP);
    }
}
