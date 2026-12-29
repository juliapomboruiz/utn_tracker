package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.domain.enums.Cuatrimestre;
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
    private final Resource instrucciones;
    private final boolean habilitado;
    private final Clock reloj;

    public AsistenteService(ChatClient.Builder builder,
                            HerramientasCarrera herramientas,
                            @Value("classpath:prompts/asistente.st") Resource instrucciones,
                            @Value("${app.asistente.habilitado}") boolean habilitado,
                            Clock reloj) {
        this.chatClient = builder.build();
        this.herramientas = herramientas;
        this.instrucciones = instrucciones;
        this.habilitado = habilitado;
        this.reloj = reloj;
    }

    /** El email solo viaja a las herramientas: nunca forma parte de lo que recibe el modelo. */
    public String responder(String email, String pregunta) {
        if (!habilitado) throw new AsistenteNoDisponibleException(null);

        LocalDate hoy = LocalDate.now(reloj);
        String respuesta;
        try {
            respuesta = chatClient.prompt()
                    .system(s -> s.text(instrucciones).params(Map.of(
                            "hoy", hoy,
                            "proximoCuatrimestre", Cuatrimestre.proximo(hoy),
                            "anio", Cuatrimestre.anioDelProximo(hoy))))
                    .user(pregunta)
                    .tools(herramientas)
                    .toolContext(Map.of(HerramientasCarrera.EMAIL, email))
                    .call()
                    .content();
        } catch (RuntimeException e) {
            throw new AsistenteNoDisponibleException(e);
        }
        if (respuesta == null || respuesta.isBlank()) throw new AsistenteNoDisponibleException(null);
        return respuesta;
    }
}
