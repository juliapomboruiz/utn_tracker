package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.domain.enums.Cuatrimestre;
import com.tuusuario.utntracker.dto.IntercambioDTO;
import com.tuusuario.utntracker.dto.RespuestaAsistenteDTO;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Lleva la pregunta al modelo y devuelve su respuesta. El modelo interpreta y redacta;
 * los datos los calculan las herramientas en Java, y ChatClient se encarga del ida y vuelta.
 */
@Service
public class AsistenteService {

    private final ChatClient chatClient;
    private final HerramientasCarrera herramientas;
    private final LimiteDeUso limite;
    private final Resource instrucciones;
    private final boolean habilitado;
    private final Clock reloj;

    public AsistenteService(ChatClient.Builder builder,
                            HerramientasCarrera herramientas,
                            LimiteDeUso limite,
                            @Value("classpath:prompts/asistente.st") Resource instrucciones,
                            @Value("${app.asistente.habilitado}") boolean habilitado,
                            Clock reloj) {
        this.chatClient = builder.build();
        this.herramientas = herramientas;
        this.limite = limite;
        this.instrucciones = instrucciones;
        this.habilitado = habilitado;
        this.reloj = reloj;
    }

    /**
     * El email solo viaja a las herramientas: nunca forma parte de lo que recibe el modelo.
     * Los anteriores vienen del navegador, así que podrían estar alterados. No es un riesgo: sirven para
     * entender la pregunta, y las herramientas siguen leyendo solo los datos de la sesión.
     */
    public RespuestaAsistenteDTO responder(String email, String pregunta, List<IntercambioDTO> anteriores) {
        if (!habilitado) throw new AsistenteNoDisponibleException(null);
        int restantes = limite.registrarPregunta(email);

        LocalDate hoy = LocalDate.now(reloj);
        var textos = new TextosConsultados();
        String respuesta;
        try {
            respuesta = chatClient.prompt()
                    .system(s -> s.text(instrucciones).params(Map.of(
                            "hoy", hoy,
                            "proximoCuatrimestre", Cuatrimestre.proximo(hoy),
                            "anio", Cuatrimestre.anioDelProximo(hoy))))
                    .messages(comoMensajes(anteriores))
                    .user(pregunta)
                    .tools(herramientas)
                    .toolContext(Map.of(HerramientasCarrera.EMAIL, email, HerramientasCarrera.TEXTOS, textos,
                            HerramientasCarrera.PREGUNTA, pregunta))
                    .call()
                    .content();
        } catch (RuntimeException e) {
            throw new AsistenteNoDisponibleException(e);
        }
        if (respuesta == null) throw new AsistenteNoDisponibleException(null);
        String limpia = TextosConsultados.sinMarca(respuesta);
        if (limpia.isEmpty()) throw new AsistenteNoDisponibleException(null);
        return new RespuestaAsistenteDTO(limpia, textos.fuentes(respuesta), restantes);
    }

    private static List<Message> comoMensajes(List<IntercambioDTO> anteriores) {
        return anteriores.stream()
                .flatMap(a -> Stream.<Message>of(new UserMessage(a.pregunta()), new AssistantMessage(a.respuesta())))
                .toList();
    }
}
