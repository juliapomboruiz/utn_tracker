package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.documentos.BuscadorDeDocumentos;
import com.tuusuario.utntracker.domain.enums.Cuatrimestre;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.dto.MateriaResumenDTO;
import com.tuusuario.utntracker.dto.MateriasDisponiblesDTO;
import com.tuusuario.utntracker.dto.RequisitosMateriaDTO;
import com.tuusuario.utntracker.dto.RequisitosPracticaDTO;
import com.tuusuario.utntracker.service.ConsultaCarreraService;
import com.tuusuario.utntracker.service.ProgresoService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Las consultas que el modelo puede pedir. Las descripciones las lee el modelo para elegir cuál usar.
 * Todas leen y ninguna modifica. El alumno sale del ToolContext, que completa el backend con la sesión:
 * el modelo no lo ve ni lo puede elegir, así que no puede consultar datos de otra persona.
 */
@Component
@RequiredArgsConstructor
public class HerramientasCarrera {

    static final String EMAIL  = "email";
    static final String TEXTOS = "textos";
    static final String PREGUNTA = "pregunta";

    private final ConsultaCarreraService consultaCarreraService;
    private final ProgresoService        progresoService;
    private final BuscadorDeDocumentos   buscador;

    @Tool(description = """
            Materias que el alumno puede empezar a cursar, con las correlatividades ya verificadas. \
            puedeCursar: las que tiene habilitadas hoy. siRegularizaLasQueCursa: las que se le habilitarían \
            si regulariza todas las materias que está cursando ahora.""")
    public MateriasDisponiblesDTO materiasDisponibles(
            @ToolParam(required = false, description = "Cuatrimestre en que empezaría. Omitir para ver todas.")
            Cuatrimestre cuatrimestre,
            ToolContext contexto) {
        return consultaCarreraService.materiasDisponibles(email(contexto), cuatrimestre);
    }

    @Tool(description = """
            Estado de una materia, cuántas horas suma si es electiva, y qué correlativas le faltan al alumno \
            para cursarla y para aprobarla. \
            puedeCursar es la respuesta definitiva a si puede empezar a cursarla. Si es false y no le faltan \
            correlativas, el motivo está en materia: ya no se dicta, o el alumno ya la cursa, regularizó o aprobó. \
            Si materia es null, el nombre era ambiguo o no existe: \
            elegí uno de coincidencias y volvé a consultar, o preguntale al alumno a cuál se refiere.""")
    public RequisitosMateriaDTO requisitosDeMateria(
            @ToolParam(description = "La materia, tal como la nombró el alumno. Si usó una sigla, pasá la sigla sin interpretarla")
            String nombre,
            ToolContext contexto) {
        return consultaCarreraService.requisitos(email(contexto), nombre);
    }

    @Tool(description = """
            Si el alumno ya puede empezar la Práctica Profesional Supervisada (PPS o práctica supervisada) \
            y qué materias le faltan. No es una materia: no la busques en las otras consultas.""")
    public RequisitosPracticaDTO requisitosPracticaSupervisada(ToolContext contexto) {
        return consultaCarreraService.requisitosPracticaSupervisada(email(contexto));
    }

    @Tool(description = "Materias del alumno que están en un estado determinado.")
    public List<MateriaResumenDTO> materiasPorEstado(
            @ToolParam(description = "Estado buscado") Estado estado,
            ToolContext contexto) {
        return consultaCarreraService.materiasEnEstado(email(contexto), estado);
    }

    @Tool(description = """
            Avance del alumno: obligatorias aprobadas y totales, porcentaje de la carrera, cantidad de materias \
            en curso y regulares, horas de electivas aprobadas y requeridas, y promedio de notas.""")
    public AvanceParaModelo progreso(ToolContext contexto) {
        return AvanceParaModelo.from(progresoService.getProgreso(email(contexto)));
    }

    @Tool(description = """
            Busca en el reglamento de estudios, el plan de estudios y los trámites de la facultad. Usala para \
            reglas (finales, notas, faltas, promoción, regularidad, equivalencias, mesas especiales, licencias), \
            contenidos de una materia, títulos, duración y horas de la carrera, y trámites. \
            No la uses para saber qué puede cursar el alumno, cómo va ni cuántas horas suma una electiva: para eso están las otras consultas.""")
    public ResultadoBusqueda buscarEnDocumentos(
            @ToolParam(description = """
                    La pregunta del alumno, completa y sin siglas. Si sigue un tema anterior, agregá ese tema. No la resumas en palabras sueltas: \
                    se busca por significado, y una oración completa encuentra mejor el texto.""")
            String consulta,
            ToolContext contexto) {
        var textos = (TextosConsultados) contexto.getContext().get(TEXTOS);
        var pregunta = (String) contexto.getContext().get(PREGUNTA);
        return ResultadoBusqueda.de(buscador.buscar(pregunta, consulta), textos);
    }

    private String email(ToolContext contexto) {
        return (String) contexto.getContext().get(EMAIL);
    }
}
