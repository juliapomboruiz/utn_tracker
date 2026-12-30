package com.tuusuario.utntracker.service;

import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.MateriaEstado;
import com.tuusuario.utntracker.domain.Usuario;
import com.tuusuario.utntracker.domain.enums.Cuatrimestre;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.dto.MateriaResumenDTO;
import com.tuusuario.utntracker.repository.MateriaEstadoRepository;
import com.tuusuario.utntracker.repository.MateriaRepository;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.tuusuario.utntracker.domain.enums.Estado.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultaCarreraServiceTest {

    private static final String EMAIL = "alumno@utn.edu.ar";

    @Mock MateriaRepository       materiaRepository;
    @Mock MateriaEstadoRepository estadoRepository;
    @Mock UsuarioRepository       usuarioRepository;

    // Un plan chico: Beta y Gama piden Alfa cursada; Delta pide Beta aprobada
    private final Materia alfa  = materia(1, "Alfa", 0);
    private final Materia beta  = materia(2, "Beta", 1);
    private final Materia gama  = materia(3, "Gama", 2);
    private final Materia delta = materia(4, "Delta", 2);

    private ConsultaCarreraService service;

    @BeforeEach
    void preparar() {
        beta.getCorrelativasCursar().add(alfa);
        gama.getCorrelativasCursar().add(alfa);
        delta.getCorrelativasAprobar().add(beta);
        // La regla es pura, así que se usa la verdadera: solo se simula la base
        service = new ConsultaCarreraService(
                materiaRepository, estadoRepository, usuarioRepository, new CorrelatividadService());
        when(materiaRepository.findAllWithCorrelativas()).thenReturn(List.of(alfa, beta, gama, delta));
    }

    @Test
    @DisplayName("separa lo que puede cursar hoy de lo que se habilita si regulariza lo que cursa")
    void disponibles() {
        conEstados(Map.of(alfa, CURSANDO));

        var disponibles = service.materiasDisponibles(EMAIL, null);

        assertThat(disponibles.puedeCursar()).isEmpty();
        assertThat(nombres(disponibles.siRegularizaLasQueCursa())).containsExactly("Beta", "Gama");
    }

    @Test
    @DisplayName("lo que ya puede cursar no se repite como condicional")
    void sinRepetir() {
        conEstados(Map.of(alfa, REGULAR, beta, CURSANDO));

        var disponibles = service.materiasDisponibles(EMAIL, null);

        assertThat(nombres(disponibles.puedeCursar())).containsExactly("Gama");
        assertThat(disponibles.siRegularizaLasQueCursa()).isEmpty();   // Delta pide Beta aprobada, no regular
    }

    @Test
    @DisplayName("filtra por cuatrimestre de inicio, y las anuales empiezan en el primero")
    void porCuatrimestre() {
        conEstados(Map.of());

        assertThat(nombres(service.materiasDisponibles(EMAIL, Cuatrimestre.PRIMERO).puedeCursar()))
                .containsExactly("Alfa");
        assertThat(service.materiasDisponibles(EMAIL, Cuatrimestre.SEGUNDO).puedeCursar()).isEmpty();
    }

    @Test
    @DisplayName("informa qué falta para una materia")
    void requisitos() {
        conEstados(Map.of(alfa, REGULAR, beta, REGULAR));

        var requisitos = service.requisitos(EMAIL, "delta");

        assertThat(requisitos.materia().nombre()).isEqualTo("Delta");
        assertThat(requisitos.puedeCursar()).isFalse();
        assertThat(requisitos.faltaParaCursar())
                .containsExactly(new Faltante(2, "Beta", Faltante.Requisito.APROBADA, REGULAR));
    }

    @Test
    @DisplayName("una materia que ya no se dicta no se puede cursar aunque no le falten correlativas")
    void requisitosDeUnaQueNoSeDicta() {
        alfa.setSeDicta(false);
        conEstados(Map.of());

        var requisitos = service.requisitos(EMAIL, "alfa");

        assertThat(requisitos.faltaParaCursar()).isEmpty();
        assertThat(requisitos.puedeCursar()).isFalse();
        assertThat(requisitos.materia().dictado()).isEqualTo("ya no se dicta");
    }

    @Test
    @DisplayName("si no reconoce el nombre, ofrece la lista completa en vez de adivinar")
    void nombreDesconocido() {
        conEstados(Map.of());

        var requisitos = service.requisitos(EMAIL, "omega");

        assertThat(requisitos.materia()).isNull();
        assertThat(requisitos.coincidencias()).containsExactly("Alfa", "Beta", "Gama", "Delta");
    }

    @Test
    @DisplayName("la PPS pide lo mismo que cursar Proyecto Final, no lo que hace falta para rendirlo")
    void practicaSupervisada() {
        var proyectoFinal = materia(ConsultaCarreraService.PROYECTO_FINAL, "Proyecto Final", 0);
        proyectoFinal.getCorrelativasCursar().add(alfa);
        proyectoFinal.getCorrelativasRendir().add(beta);
        when(materiaRepository.findAllWithCorrelativas()).thenReturn(List.of(alfa, beta, proyectoFinal));

        conEstados(Map.of(alfa, CURSANDO));
        var antes = service.requisitosPracticaSupervisada(EMAIL);
        assertThat(antes.puedeIniciar()).isFalse();
        assertThat(antes.falta()).containsExactly(new Faltante(1, "Alfa", Faltante.Requisito.CURSADA, CURSANDO));

        conEstados(Map.of(alfa, REGULAR, proyectoFinal, CURSANDO));
        assertThat(service.requisitosPracticaSupervisada(EMAIL).puedeIniciar()).isTrue();
    }

    @Test
    @DisplayName("para rendir Proyecto Final también cuentan las horas de electivas que faltan")
    void horasParaProyectoFinal() {
        var proyectoFinal = materia(ConsultaCarreraService.PROYECTO_FINAL, "Proyecto Final", 0);
        var electiva = electiva(101, 6);
        var otra     = electiva(102, 14);
        when(materiaRepository.findAllWithCorrelativas()).thenReturn(List.of(alfa, electiva, otra, proyectoFinal));

        conEstados(Map.of(electiva, APROBADA, otra, REGULAR));   // la regular todavía no suma
        assertThat(service.requisitos(EMAIL, "proyecto final").faltaParaAprobar()).extracting(Faltante::nombre)
                .containsExactly("14 horas de materias electivas");
        assertThat(service.requisitos(EMAIL, "alfa").faltaParaAprobar()).isEmpty();

        conEstados(Map.of(electiva, APROBADA, otra, APROBADA));
        assertThat(service.requisitos(EMAIL, "proyecto final").faltaParaAprobar()).isEmpty();
    }

    @Test
    @DisplayName("las horas se informan solo en las electivas")
    void horasSoloEnElectivas() {
        when(materiaRepository.findAllWithCorrelativas()).thenReturn(List.of(alfa, electiva(101, 3)));
        conEstados(Map.of());

        assertThat(service.materiasEnEstado(EMAIL, PENDIENTE)).extracting(MateriaResumenDTO::horasDeElectiva)
                .containsExactly(null, 3);
    }

    @Test
    @DisplayName("una materia sin estado guardado cuenta como pendiente")
    void porEstado() {
        conEstados(Map.of(alfa, APROBADA));

        assertThat(nombres(service.materiasEnEstado(EMAIL, APROBADA))).containsExactly("Alfa");
        assertThat(nombres(service.materiasEnEstado(EMAIL, PENDIENTE))).containsExactly("Beta", "Gama", "Delta");
    }

    private void conEstados(Map<Materia, Estado> estados) {
        var usuario = new Usuario();
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(usuario));
        when(estadoRepository.findByUsuario(usuario)).thenReturn(estados.entrySet().stream().map(e -> {
            var estado = new MateriaEstado();
            estado.setMateria(e.getKey());
            estado.setEstado(e.getValue());
            return estado;
        }).toList());
    }

    private static List<String> nombres(List<MateriaResumenDTO> materias) {
        return materias.stream().map(MateriaResumenDTO::nombre).toList();
    }

    private static Materia electiva(int id, int horas) {
        var m = materia(id, "Electiva " + id, 1);
        m.setEsElectiva(true);
        m.setCreditos(horas * 2);
        return m;
    }

    private static Materia materia(int id, String nombre, int cuatrimestre) {
        var m = new Materia();
        m.setId(id);
        m.setNombre(nombre);
        m.setAnio(1);
        m.setCuatrimestre(cuatrimestre);
        return m;
    }
}
