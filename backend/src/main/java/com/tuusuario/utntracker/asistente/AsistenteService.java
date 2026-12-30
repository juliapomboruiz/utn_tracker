package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.domain.enums.Cuatrimestre;
import com.tuusuario.utntracker.dto.RespuestaAsistenteDTO;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;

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

    /** El email solo viaja a las herramientas: nunca forma parte de lo que recibe el modelo. */
    public RespuestaAsistenteDTO responder(String email, String pregunta) {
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
                    .user(pregunta)
                    .tools(herramientas)
                    .toolContext(Map.of(HerramientasCarrera.EMAIL, email, HerramientasCarrera.TEXTOS, textos))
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
}
