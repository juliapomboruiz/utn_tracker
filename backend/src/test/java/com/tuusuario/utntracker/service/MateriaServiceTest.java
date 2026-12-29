package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.MateriaEstado;
import com.tuusuario.utntracker.domain.Usuario;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.dto.UpdateEstadoRequest;
import com.tuusuario.utntracker.repository.MateriaEstadoRepository;
import com.tuusuario.utntracker.repository.MateriaRepository;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MateriaServiceTest {

    @Mock MateriaRepository       materiaRepository;
    @Mock MateriaEstadoRepository estadoRepository;
    @Mock UsuarioRepository       usuarioRepository; // FIX: agregado

    @Spy CorrelatividadService    correlatividadService; // la regla real: es pura, no hace falta simularla

    @InjectMocks MateriaService service;

    private static final String EMAIL = "alumno@utn.edu.ar";

    private Usuario usuario;
    private Materia materia;
    private MateriaEstado estadoEntity;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        usuario.setEmail(EMAIL);

        materia = new Materia();
        materia.setId(1);
        materia.setNombre("Análisis Matemático I");
        materia.setAnio(1);
        materia.setCuatrimestre(0);
        materia.setEsLibre(false);
        materia.setEsConfigurable(false);
        materia.setCorrelativasCursar(Set.of());
        materia.setCorrelativasAprobar(Set.of());

        estadoEntity = new MateriaEstado();
        estadoEntity.setMateria(materia);
        estadoEntity.setUsuario(usuario);
        estadoEntity.setEstado(Estado.PENDIENTE);
        // materia.setEstado() eliminado: Materia ya no tiene ese campo
    }

    @Test
    @DisplayName("getAll retorna lista de DTOs mapeada correctamente para el usuario")
    void getAll_retornaListaDTOs() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(materiaRepository.findAllWithCorrelativas()).thenReturn(List.of(materia));
        when(estadoRepository.findByUsuario(usuario)).thenReturn(List.of(estadoEntity));

        var resultado = service.getAll(EMAIL); // FIX: recibe email

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getId()).isEqualTo(1);
        assertThat(resultado.get(0).getNombre()).isEqualTo("Análisis Matemático I");
        assertThat(resultado.get(0).getEstado()).isEqualTo(Estado.PENDIENTE);
    }

    @Test
    @DisplayName("getAll separa las correlativas para cursar de las de rendir")
    void getAll_separaCorrelativasDeRendir() {
        var cursada  = materiaConId(20);
        var aprobada = materiaConId(6);
        var rendir   = materiaConId(23);
        materia.setCorrelativasCursar(Set.of(cursada));
        materia.setCorrelativasAprobar(Set.of(aprobada));
        materia.setCorrelativasRendir(Set.of(rendir));

        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(materiaRepository.findAllWithCorrelativas()).thenReturn(List.of(materia));
        when(estadoRepository.findByUsuario(usuario)).thenReturn(List.of());

        var dto = service.getAll(EMAIL).get(0);

        assertThat(dto.getCorrelativasCursar()).containsExactly(20);
        assertThat(dto.getCorrelativasAprobar()).containsExactly(6);
        assertThat(dto.getCorrelativasRendir()).containsExactly(23);
    }

    @Test
    @DisplayName("getAll informa si una electiva ya no se dicta y conserva lo que registró el alumno")
    void getAll_electivaQueNoSeDicta() {
        materia.setSeDicta(false);
        estadoEntity.setEstado(Estado.APROBADA);

        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(materiaRepository.findAllWithCorrelativas()).thenReturn(List.of(materia));
        when(estadoRepository.findByUsuario(usuario)).thenReturn(List.of(estadoEntity));

        var dto = service.getAll(EMAIL).get(0);

        assertThat(dto.getSeDicta()).isFalse();
        assertThat(dto.getEstado()).isEqualTo(Estado.APROBADA);
    }

    private static Materia materiaConId(int id) {
        var m = new Materia();
        m.setId(id);
        return m;
    }

    @Test
    @DisplayName("updateEstado cambia el estado a APROBADA y guarda la nota")
    void updateEstado_aprobada_guardaNota() {
        var request = new UpdateEstadoRequest();
        request.setEstado(Estado.APROBADA);
        request.setNota(new BigDecimal("8.50"));

        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(materiaRepository.findById(1)).thenReturn(Optional.of(materia));
        when(estadoRepository.findByUsuarioAndMateriaId(usuario, 1)).thenReturn(Optional.of(estadoEntity));
        when(estadoRepository.save(any())).thenReturn(estadoEntity);

        service.updateEstado(1, EMAIL, request); // FIX: recibe email

        assertThat(estadoEntity.getEstado()).isEqualTo(Estado.APROBADA);
        assertThat(estadoEntity.getNota()).isEqualByComparingTo("8.50");
        verify(estadoRepository, times(1)).save(estadoEntity);
    }

    @Test
    @DisplayName("updateEstado limpia la nota cuando el estado es CURSANDO")
    void updateEstado_cursando_limpaNota() {
        estadoEntity.setEstado(Estado.APROBADA);
        estadoEntity.setNota(new BigDecimal("9.00"));

        var request = new UpdateEstadoRequest();
        request.setEstado(Estado.CURSANDO);

        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(materiaRepository.findById(1)).thenReturn(Optional.of(materia));
        when(estadoRepository.findByUsuarioAndMateriaId(usuario, 1)).thenReturn(Optional.of(estadoEntity));
        when(estadoRepository.save(any())).thenReturn(estadoEntity);

        service.updateEstado(1, EMAIL, request); // FIX: recibe email

        assertThat(estadoEntity.getNota()).isNull(); // FIX Bug #6: nota limpiada
    }

    @Test
    @DisplayName("updateEstado lanza EntityNotFoundException si la materia no existe")
    void updateEstado_materiaInexistente_lanzaExcepcion() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(materiaRepository.findById(999)).thenReturn(Optional.empty());

        var request = new UpdateEstadoRequest();
        request.setEstado(Estado.CURSANDO);

        assertThatThrownBy(() -> service.updateEstado(999, EMAIL, request))
            .isInstanceOf(EntityNotFoundException.class)
            .hasMessageContaining("999");
    }

    @Test
    @DisplayName("updateEstado lanza EntityNotFoundException si el usuario no existe")
    void updateEstado_usuarioInexistente_lanzaExcepcion() {
        when(usuarioRepository.findByEmail("noexiste@utn.edu.ar")).thenReturn(Optional.empty());

        var request = new UpdateEstadoRequest();
        request.setEstado(Estado.CURSANDO);

        assertThatThrownBy(() -> service.updateEstado(1, "noexiste@utn.edu.ar", request))
            .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("updateEstado rechaza el cambio y no guarda nada si faltan correlativas")
    void updateEstado_faltanCorrelativas_noGuarda() {
        prepararMateriaConCorrelativaCursando();

        assertThatThrownBy(() -> service.updateEstado(1, EMAIL, pedido(Estado.CURSANDO, false)))
            .isInstanceOfSatisfying(CorrelatividadesPendientesException.class, e ->
                assertThat(e.getFaltantes()).extracting(Faltante::id).containsExactly(3));

        assertThat(estadoEntity.getEstado()).isEqualTo(Estado.PENDIENTE);
        verify(estadoRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateEstado guarda igual si el alumno lo registra como excepción")
    void updateEstado_faltanCorrelativas_conExcepcion() {
        prepararMateriaConCorrelativaCursando();
        when(estadoRepository.findByUsuarioAndMateriaId(usuario, 1)).thenReturn(Optional.of(estadoEntity));

        var dto = service.updateEstado(1, EMAIL, pedido(Estado.CURSANDO, true));

        assertThat(dto.getEstado()).isEqualTo(Estado.CURSANDO);
        assertThat(dto.getExcepcion()).isTrue();
        verify(estadoRepository).save(estadoEntity);
    }

    @Test
    @DisplayName("updateEstado no marca excepción si no falta ninguna correlativa")
    void updateEstado_sinFaltantes_noEsExcepcion() {
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(materiaRepository.findById(1)).thenReturn(Optional.of(materia));
        when(estadoRepository.findByUsuarioAndMateriaId(usuario, 1)).thenReturn(Optional.of(estadoEntity));

        assertThat(service.updateEstado(1, EMAIL, pedido(Estado.CURSANDO, true)).getExcepcion()).isFalse();
    }

    private void prepararMateriaConCorrelativaCursando() {
        var correlativa = materiaConId(3);
        materia.setCorrelativasCursar(Set.of(correlativa));

        var cursando = new MateriaEstado();
        cursando.setMateria(correlativa);
        cursando.setEstado(Estado.CURSANDO);

        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(materiaRepository.findById(1)).thenReturn(Optional.of(materia));
        when(estadoRepository.findByUsuario(usuario)).thenReturn(List.of(estadoEntity, cursando));
    }

    private static UpdateEstadoRequest pedido(Estado estado, boolean excepcion) {
        var request = new UpdateEstadoRequest();
        request.setEstado(estado);
        request.setExcepcion(excepcion);
        return request;
    }
}
