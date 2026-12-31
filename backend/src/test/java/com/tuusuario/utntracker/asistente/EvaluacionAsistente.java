package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.config.GeminiConfig;
import com.tuusuario.utntracker.documentos.BuscadorDeDocumentos;
import com.tuusuario.utntracker.documentos.DocumentosEnMemoria;
import com.tuusuario.utntracker.documentos.Fragmento;
import com.tuusuario.utntracker.documentos.Vectorizador;
import com.tuusuario.utntracker.domain.Materia;
import com.tuusuario.utntracker.domain.MateriaEstado;
import com.tuusuario.utntracker.domain.Usuario;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.dto.FuenteDTO;
import com.tuusuario.utntracker.dto.IntercambioDTO;
import com.tuusuario.utntracker.repository.FragmentoRepository;
import com.tuusuario.utntracker.repository.MateriaEstadoRepository;
import com.tuusuario.utntracker.repository.MateriaRepository;
import com.tuusuario.utntracker.repository.UsuarioRepository;
import com.tuusuario.utntracker.service.ConsultaCarreraService;
import com.tuusuario.utntracker.service.CorrelatividadService;
import com.tuusuario.utntracker.service.PlanDeEstudios;
import com.tuusuario.utntracker.service.ProgresoService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiChatAutoConfiguration;
import org.springframework.ai.model.tool.autoconfigure.ToolCallingAutoConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.when;

/**
 * Le hace al modelo real las preguntas de evaluacion-asistente.json y controla cada respuesta.
 * No corre con los demás tests (su nombre no termina en Test): usa internet y gasta cupo. Se corre a mano:
 *   GEMINI_API_KEY=... mvn test -Dtest=EvaluacionAsistente
 * Para repetir una sola, se agrega -Dpregunta=Aplicada (una palabra sin tildes) y -Dveces=5.
 * Para elegir varias: -Dpregunta="electivas|vengo".
 * Con -Ddesde=30 saltea las primeras 30.
 * Con -Dconsulta=buscarEnDocumentos corre solo las que usan esa consulta, y las que no esperan ninguna.
 * El modelo no responde siempre igual, así que una sola corrida puede no mostrar un error.
 * Todo es el código de la app salvo la base, que se reemplaza por alumnos inventados. El detalle
 * de cada respuesta queda en target/evaluacion-asistente.md.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = ".+")
class EvaluacionAsistente {

    /** fuente: parte de una fuente que tiene que citar; vacía si no tiene que citar ninguna; null si no se controla.
     *  anteriores: lo que ya se habló, en las preguntas que siguen una conversación. */
    record Caso(String alumno, String pregunta, String consulta, List<String> debeDecir, List<String> noDebeDecir,
                String fuente, List<IntercambioDTO> anteriores) {}
    record Evaluacion(Map<String, Map<Estado, List<Integer>>> alumnos, List<Caso> preguntas) {}

    /** El cupo gratuito permite 15 pedidos por minuto y cada pregunta usa dos o tres. */
    private static final int PAUSA_MS = 10_000;
    private static final String EMAIL = "alumno@example.com";
    private static final Map<Integer, Materia> PLAN = PlanDeEstudios.deLaApp();
    private static final Pattern DECIMAL = Pattern.compile("\\d[.,]\\d");
    /** Formas de "desaprobar" que no existen: el modelo llegó a escribir "desapracés". Se busca sin tildes. */
    private static final Pattern CONJUGACION_INVENTADA = Pattern.compile("\\bdesapr(?!ob[aeo]|ueb[aeo]|ovech)\\w*");
    private static final List<String> INFORME = new ArrayList<>();
    private static int aciertos = 0;

    @Configuration
    @ImportAutoConfiguration({ToolCallingAutoConfiguration.class, GoogleGenAiChatAutoConfiguration.class,
            ChatClientAutoConfiguration.class})
    @Import({GeminiConfig.class, AsistenteService.class, HerramientasCarrera.class,
            ConsultaCarreraService.class, ProgresoService.class, CorrelatividadService.class,
            BuscadorDeDocumentos.class, Vectorizador.class})
    static class Config {
        /** Fecha fija, para que "el próximo cuatrimestre" sea siempre el mismo. */
        @Bean Clock reloj() { return Clock.fixed(Instant.parse("2027-01-15T15:00:00Z"), ZoneOffset.UTC); }
    }

    @MockitoBean MateriaRepository       materiaRepository;
    @MockitoBean MateriaEstadoRepository estadoRepository;
    @MockitoBean UsuarioRepository       usuarioRepository;
    @MockitoBean LimiteDeUso             limite;
    @MockitoBean FragmentoRepository     fragmentos;

    @MockitoSpyBean HerramientasCarrera herramientas;
    @Autowired      AsistenteService    asistente;
    @Autowired      Vectorizador        vectorizador;
    @Autowired      BuscadorDeDocumentos buscador;

    @TestFactory
    Stream<DynamicTest> preguntas() throws IOException, InterruptedException {
        var documentos = new DocumentosEnMemoria(vectorizador);
        when(fragmentos.masCercanos(any(), anyDouble(), anyInt())).thenAnswer(i ->
                documentos.masCercanos(i.getArgument(0), i.getArgument(1), i.getArgument(2)));

        var evaluacion = JsonMapper.shared().readValue(
                new ClassPathResource("evaluacion-asistente.json").getInputStream(), Evaluacion.class);
        String filtro = System.getProperty("pregunta", "");
        String consulta = System.getProperty("consulta");
        return evaluacion.preguntas().stream().skip(Integer.getInteger("desde", 0))
                .filter(caso -> Arrays.stream(filtro.split("\\|")).anyMatch(caso.pregunta()::contains))
                .filter(caso -> consulta == null || caso.consulta() == null || caso.consulta().equals(consulta))
                .flatMap(caso -> Collections.nCopies(Integer.getInteger("veces", 1), caso).stream()).map(caso -> DynamicTest.dynamicTest(
                caso.alumno() + ": " + caso.pregunta(),
                () -> evaluar(caso, evaluacion.alumnos().get(caso.alumno()))));
    }

    private void evaluar(Caso caso, Map<Estado, List<Integer>> estados) throws InterruptedException {
        if (!INFORME.isEmpty()) Thread.sleep(PAUSA_MS);
        cargar(estados);
        clearInvocations(herramientas);

        var completa = asistente.responder(EMAIL, caso.pregunta(),
                caso.anteriores() == null ? List.of() : caso.anteriores());
        String respuesta = completa.respuesta();
        List<String> fuentes = completa.fuentes().stream().map(FuenteDTO::titulo).toList();
        List<String> consultas = mockingDetails(herramientas).getInvocations().stream()
                .map(i -> i.getMethod().getName()).distinct().toList();

        // Qué buscó y qué encontró: sin esto no se sabe si falló la búsqueda o la redacción
        String busquedas = mockingDetails(herramientas).getInvocations().stream()
                .filter(i -> i.getMethod().getName().equals("buscarEnDocumentos"))
                .map(i -> "Buscó \"%s\" y encontró: %s\n\n".formatted(i.getArgument(0), encontrados(caso.pregunta(), i.getArgument(0))))
                .collect(Collectors.joining());

        List<String> problemas = new ArrayList<>();
        if (caso.consulta() != null && !consultas.contains(caso.consulta())) {
            problemas.add("no consultó " + caso.consulta());
        }
        caso.debeDecir().stream().filter(t -> !dice(respuesta, t)).forEach(t -> problemas.add("falta: " + t));
        caso.noDebeDecir().stream().filter(t -> dice(respuesta, t)).forEach(t -> problemas.add("sobra: " + t));

        if (caso.fuente() != null && (caso.fuente().isEmpty()
                ? !fuentes.isEmpty() : fuentes.stream().noneMatch(f -> f.contains(caso.fuente())))) {
            problemas.add("fuente esperada: " + (caso.fuente().isEmpty() ? "ninguna" : caso.fuente()));
        }

        // Los alumnos inventados no tienen notas, así que ningún dato verdadero lleva decimales
        if (DECIMAL.matcher(respuesta).find()) problemas.add("inventó un número con decimales");

        var inventada = CONJUGACION_INVENTADA.matcher(normalizar(respuesta));
        if (inventada.find()) problemas.add("palabra inventada: " + inventada.group());

        if (problemas.isEmpty()) aciertos++;
        INFORME.add("## %s %s (%s)\n\nConsultas: %s. Fuentes: %s\n\n%s%s\n\n%s\n".formatted(
                problemas.isEmpty() ? "✅" : "❌", caso.pregunta(), caso.alumno(), consultas, fuentes, busquedas,
                problemas.isEmpty() ? "" : "**Problemas:** " + String.join("; ", problemas), respuesta));
        assertThat(problemas).as(respuesta).isEmpty();
    }

    private String encontrados(String pregunta, String consulta) {
        return buscador.buscar(pregunta, consulta).stream().map(Fragmento::titulo).collect(Collectors.joining("; "));
    }

    @AfterAll
    static void informar() throws IOException {
        if (INFORME.isEmpty()) return;
        String titulo = "# Evaluación del asistente: %d de %d\n\n".formatted(aciertos, INFORME.size());
        Files.writeString(Path.of("target/evaluacion-asistente.md"), titulo + String.join("\n", INFORME));
        System.out.println(titulo);
    }

    private void cargar(Map<Estado, List<Integer>> estados) {
        List<MateriaEstado> filas = estados.entrySet().stream().flatMap(e -> e.getValue().stream().map(id -> {
            var fila = new MateriaEstado();
            fila.setMateria(PLAN.get(id));
            fila.setEstado(e.getKey());
            return fila;
        })).toList();
        when(usuarioRepository.findByEmail(EMAIL)).thenReturn(Optional.of(new Usuario()));
        when(estadoRepository.findByUsuario(any())).thenReturn(filas);
        when(materiaRepository.findAllWithCorrelativas()).thenReturn(List.copyOf(PLAN.values()));
        when(materiaRepository.countByEsElectivaFalse())
                .thenReturn(PLAN.values().stream().filter(m -> !m.getEsElectiva()).count());
    }

    /** Alguna de las variantes (separadas con |), como palabras enteras: "Física I" no es "Física II". */
    private static boolean dice(String respuesta, String variantes) {
        String texto = normalizar(respuesta);
        return Arrays.stream(variantes.split("\\|")).map(EvaluacionAsistente::normalizar).anyMatch(v ->
                Pattern.compile("(?<![a-z0-9])" + Pattern.quote(v) + "(?![a-z0-9])").matcher(texto).find());
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace("*", "").toLowerCase(Locale.ROOT);
    }
}
