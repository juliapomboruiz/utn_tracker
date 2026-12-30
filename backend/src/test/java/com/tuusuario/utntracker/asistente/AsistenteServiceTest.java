package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.documentos.BuscadorDeDocumentos;
import com.tuusuario.utntracker.documentos.Fragmento;
import com.tuusuario.utntracker.domain.enums.Cuatrimestre;
import com.tuusuario.utntracker.domain.enums.Estado;
import com.tuusuario.utntracker.dto.FuenteDTO;
import com.tuusuario.utntracker.dto.IntercambioDTO;
import com.tuusuario.utntracker.dto.MateriaResumenDTO;
import com.tuusuario.utntracker.dto.MateriasDisponiblesDTO;
import com.tuusuario.utntracker.dto.RespuestaAsistenteDTO;
import com.tuusuario.utntracker.service.ConsultaCarreraService;
import com.tuusuario.utntracker.service.ProgresoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.core.io.ClassPathResource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** El modelo está simulado: se prueba lo que hace nuestro código alrededor, sin internet ni gastar cupo. */
@ExtendWith(MockitoExtension.class)
class AsistenteServiceTest {

    private static final String EMAIL = "alumno@utn.edu.ar";
    private static final Clock DICIEMBRE = Clock.fixed(Instant.parse("2026-12-29T15:00:00Z"), ZoneOffset.UTC);

    @Mock ChatModel              modelo;
    @Mock ConsultaCarreraService consultas;
    @Mock ProgresoService        progreso;
    @Mock LimiteDeUso            limite;
    @Mock BuscadorDeDocumentos   buscador;

    @BeforeEach
    void opciones() {
        lenient().when(modelo.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
    }

    @Test
    @DisplayName("ejecuta en Java la consulta que pide el modelo y le devuelve el resultado")
    void idaYVuelta() {
        var fisica2 = new MateriaResumenDTO("Física II", 2, "anual", false, 0, Estado.PENDIENTE);
        when(consultas.materiasDisponibles(EMAIL, Cuatrimestre.PRIMERO))
                .thenReturn(new MateriasDisponiblesDTO(List.of(fisica2), List.of()));
        when(modelo.call(any(Prompt.class))).thenReturn(
                pideConsulta("materiasDisponibles", "{\"cuatrimestre\":\"PRIMERO\"}"),
                responde("Podés cursar Física II."));

        when(limite.registrarPregunta(EMAIL)).thenReturn(19);

        var respuesta = asistente(true).responder(EMAIL, "¿Qué puedo cursar?", List.of());

        assertThat(respuesta).isEqualTo(new RespuestaAsistenteDTO("Podés cursar Física II.", List.of(), 19));
        var resultado = (ToolResponseMessage) promptsEnviados(2).getLast().getInstructions().getLast();
        assertThat(resultado.getResponses().getFirst().responseData()).contains("Física II", "PENDIENTE");
    }

    @Test
    @DisplayName("el email del alumno nunca llega al modelo, ni en los mensajes ni en las herramientas")
    void sinDatosPersonales() {
        when(modelo.call(any(Prompt.class))).thenReturn(
                pideConsulta("materiasPorEstado", "{\"estado\":\"CURSANDO\"}"), responde("Ninguna."));

        asistente(true).responder(EMAIL, "¿Qué estoy cursando?", List.of());

        verify(consultas).materiasEnEstado(EMAIL, Estado.CURSANDO);
        assertThat(promptsEnviados(2)).allSatisfy(prompt -> {
            assertThat(prompt.getInstructions().toString()).doesNotContain(EMAIL);
            var herramientas = ((ToolCallingChatOptions) prompt.getOptions()).getToolCallbacks();
            assertThat(herramientas).hasSize(6).allSatisfy(h ->
                    assertThat(h.getToolDefinition().inputSchema()).doesNotContainIgnoringCase("email", "contexto"));
        });
    }

    @Test
    @DisplayName("la fuente la arma Java con el texto que usó el modelo, y el alumno no ve la marca")
    void fuentes() {
        when(buscador.buscar("¿Cuánto puedo faltar?", "faltas permitidas")).thenReturn(List.of(
                new Fragmento("Notas", "8.2.3", "Ord. 1549", "https://a", "Se aprueba con 6."),
                new Fragmento("Faltas", "7.1.1", "Ord. 1549", "https://a", "Hasta el 25 %.")));
        when(modelo.call(any(Prompt.class))).thenReturn(
                pideConsulta("buscarEnDocumentos", "{\"consulta\":\"faltas permitidas\"}"),
                responde("Podés faltar hasta el 25 %.\n\nTEXTOS USADOS: 2"));

        var respuesta = asistente(true).responder(EMAIL, "¿Cuánto puedo faltar?", List.of());

        assertThat(respuesta.respuesta()).isEqualTo("Podés faltar hasta el 25 %.");
        assertThat(respuesta.fuentes()).containsExactly(new FuenteDTO("Ord. 1549, punto 7.1.1", "https://a"));
        var resultado = (ToolResponseMessage) promptsEnviados(2).getLast().getInstructions().getLast();
        assertThat(resultado.getResponses().getFirst().responseData())
                .contains("Hasta el 25 %.", "\"numero\":2").doesNotContain("https://a");
    }

    @Test
    @DisplayName("si ningún documento habla del tema, se lo dice al modelo y no hay fuentes")
    void sinTextos() {
        when(buscador.buscar(any(), any())).thenReturn(List.of());
        when(modelo.call(any(Prompt.class))).thenReturn(
                pideConsulta("buscarEnDocumentos", "{\"consulta\":\"comedor\"}"),
                responde("No tengo esa información.\nTEXTOS USADOS: 1"));

        var respuesta = asistente(true).responder(EMAIL, "¿Cuánto sale el comedor?", List.of());

        assertThat(respuesta.respuesta()).isEqualTo("No tengo esa información.");
        assertThat(respuesta.fuentes()).isEmpty();
        var resultado = (ToolResponseMessage) promptsEnviados(2).getLast().getInstructions().getLast();
        assertThat(resultado.getResponses().getFirst().responseData()).contains("no tienen información");
    }

    @Test
    @DisplayName("las instrucciones llevan la fecha y el próximo cuatrimestre calculados en Java")
    void instrucciones() {
        when(modelo.call(any(Prompt.class))).thenReturn(responde("Hola"));

        asistente(true).responder(EMAIL, "Hola {llaves}", List.of());

        Prompt prompt = promptsEnviados(1).getFirst();
        assertThat(prompt.getSystemMessage().getText()).contains("Hoy es 2026-12-29", "PRIMERO de 2027");
        assertThat(prompt.getUserMessage().getText()).isEqualTo("Hola {llaves}");
    }

    @Test
    @DisplayName("el modelo recibe la conversación en orden: instrucciones, lo anterior y la pregunta nueva")
    void conversacion() {
        when(modelo.call(any(Prompt.class))).thenReturn(responde("Que apruebes Física I."));

        asistente(true).responder(EMAIL, "¿y para rendirla?", List.of(
                new IntercambioDTO("¿Puedo cursar Física II?", "No, te falta {Física I}.")));

        var mensajes = promptsEnviados(1).getFirst().getInstructions();
        assertThat(mensajes).extracting(Message::getMessageType).containsExactly(
                MessageType.SYSTEM, MessageType.USER, MessageType.ASSISTANT, MessageType.USER);
        assertThat(mensajes.subList(1, 4)).extracting(Message::getText).containsExactly(
                "¿Puedo cursar Física II?", "No, te falta {Física I}.", "¿y para rendirla?");
    }

    @Test
    @DisplayName("si el modelo falla o no contesta, avisa que no está disponible")
    void modeloCaido() {
        when(modelo.call(any(Prompt.class)))
                .thenThrow(new IllegalStateException("429 cupo agotado")).thenReturn(responde(""));
        var asistente = asistente(true);

        assertThatThrownBy(() -> asistente.responder(EMAIL, "Hola", List.of()))
                .isInstanceOf(AsistenteNoDisponibleException.class).hasMessageNotContaining("429");
        assertThatThrownBy(() -> asistente.responder(EMAIL, "Hola", List.of()))
                .isInstanceOf(AsistenteNoDisponibleException.class);
    }

    @Test
    @DisplayName("si no quedan preguntas no llama al modelo")
    void sinPreguntas() {
        when(limite.registrarPregunta(EMAIL)).thenThrow(new LimiteAlcanzadoException("Ya usaste las de hoy"));

        assertThatThrownBy(() -> asistente(true).responder(EMAIL, "Hola", List.of()))
                .isInstanceOf(LimiteAlcanzadoException.class);
        verify(modelo, never()).call(any(Prompt.class));
    }

    @Test
    @DisplayName("sin clave configurada no llama al modelo ni descuenta preguntas")
    void sinClave() {
        assertThatThrownBy(() -> asistente(false).responder(EMAIL, "Hola", List.of()))
                .isInstanceOf(AsistenteNoDisponibleException.class);
        verifyNoInteractions(limite);
        verify(modelo, never()).call(any(Prompt.class));
    }

    private AsistenteService asistente(boolean habilitado) {
        return new AsistenteService(ChatClient.builder(modelo), new HerramientasCarrera(consultas, progreso, buscador), limite,
                new ClassPathResource("prompts/asistente.st"), habilitado, DICIEMBRE);
    }

    private List<Prompt> promptsEnviados(int cantidad) {
        var captor = ArgumentCaptor.forClass(Prompt.class);
        verify(modelo, times(cantidad)).call(captor.capture());
        return captor.getAllValues();
    }

    private static ChatResponse responde(String texto) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(texto))));
    }

    private static ChatResponse pideConsulta(String herramienta, String argumentos) {
        return new ChatResponse(List.of(new Generation(AssistantMessage.builder()
                .toolCalls(List.of(new AssistantMessage.ToolCall("1", "function", herramienta, argumentos)))
                .build())));
    }
}
