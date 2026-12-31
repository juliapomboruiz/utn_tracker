package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.MateriaEstado;
import com.tuusuario.utntracker.domain.Usuario;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.repository.MateriaEstadoRepository;
import com.tuusuario.utntracker.repository.MateriaRepository;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static com.tuusuario.utntracker.domain.enums.Estado.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgresoServiceTest {

    private static final String EMAIL = "alumno@utn.edu.ar";

    @Mock MateriaRepository       materiaRepository;
    @Mock MateriaEstadoRepository estadoRepository;
    @Mock UsuarioRepository       usuarioRepository;

    @InjectMocks ProgresoService service;

    @Test
    @DisplayName("el avance cuenta obligatorias y las electivas aprobadas suman horas")
    void avanceYHoras() {
        conEstados(
                obligatoria(APROBADA, "8"), obligatoria(APROBADA, "9"), obligatoria(REGULAR, null),
                obligatoria(CURSANDO, null), obligatoria(PENDIENTE, null),
                electiva(APROBADA, "10", 3), electiva(CURSANDO, null, 2));

        var progreso = service.getProgreso(EMAIL);

        assertThat(progreso.obligatorias()).isEqualTo(36);
        assertThat(progreso.obligatoriasAprobadas()).isEqualTo(2);
        assertThat(progreso.porcentaje()).isEqualTo(6); // 2 de 36 = 5,6 %
        assertThat(progreso.regulares()).isEqualTo(1);
        assertThat(progreso.cursando()).isEqualTo(2);
        assertThat(progreso.horasElectivas()).isEqualTo(3);   // la que está cursando no suma
        assertThat(progreso.horasRequeridas()).isEqualTo(20);
        assertThat(progreso.promedio()).isEqualByComparingTo("9.00");
    }

    @Test
    @DisplayName("una aprobada sin nota no baja el promedio")
    void promedio_ignoraLasSinNota() {
        conEstados(obligatoria(APROBADA, "7"), obligatoria(APROBADA, "8"), obligatoria(APROBADA, "8"),
                obligatoria(APROBADA, null));

        assertThat(service.getProgreso(EMAIL).promedio()).isEqualByComparingTo("7.67");
    }

    @Test
    @DisplayName("sin materias aprobadas no hay promedio")
    void promedio_sinAprobadas() {
        conEstados(obligatoria(CURSANDO, null));

        assertThat(service.getProgreso(EMAIL).promedio()).isNull();
    }

    @Test
    @DisplayName("si el usuario no existe, no consulta estados")
    void usuarioInexistente() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getProgreso(EMAIL)).isInstanceOf(EntityNotFoundException.class);
        verifyNoInteractions(estadoRepository);
    }

    // El mock responde solo para este usuario: si el servicio pidiera los de otro, el test falla
    private void conEstados(MateriaEstado... estados) {
        var usuario = new Usuario();
        usuario.setEmail(EMAIL);
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(estadoRepository.findByUsuario(usuario)).thenReturn(List.of(estados));
        when(materiaRepository.countByEsElectivaFalse()).thenReturn(36L);
    }

    private static MateriaEstado obligatoria(Estado estado, String nota) {
        var e = new MateriaEstado();
        e.setMateria(new Materia());
        e.setEstado(estado);
        e.setNota(nota == null ? null : new BigDecimal(nota));
        return e;
    }

    private static MateriaEstado electiva(Estado estado, String nota, int horas) {
        var e = obligatoria(estado, nota);
        e.getMateria().setEsElectiva(true);
        e.getMateria().setCreditos(horas * 2);
        return e;
    }
}
