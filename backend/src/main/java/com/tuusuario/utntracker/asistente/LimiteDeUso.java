package com.tuusuario.utntracker.asistente;

import com.tuusuario.utntracker.repository.UsoAsistenteRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Cuida el cupo gratuito de Gemini, que es uno solo para toda la app: un tope por usuario para que
 * nadie lo gaste solo, y un tope total para no llegar al de Google.
 */
@Component
public class LimiteDeUso {

    private final UsoAsistenteRepository repository;
    private final int maximoPorUsuario;
    private final int maximoTotal;
    private final Clock reloj;

    public LimiteDeUso(UsoAsistenteRepository repository,
                       @Value("${app.asistente.preguntas-por-usuario}") int maximoPorUsuario,
                       @Value("${app.asistente.preguntas-totales}") int maximoTotal,
                       Clock reloj) {
        this.repository = repository;
        this.maximoPorUsuario = maximoPorUsuario;
        this.maximoTotal = maximoTotal;
        this.reloj = reloj;
    }

    /**
     * Cuenta la pregunta antes de hacerla y devuelve cuántas le quedan hoy al usuario.
     * Si después el modelo falla, igual queda contada: el pedido pudo haber gastado cupo.
     */
    public int registrarPregunta(String email) {
        LocalDate hoy = LocalDate.now(reloj);
        if (repository.totalDelDia(hoy) >= maximoTotal) {
            throw new LimiteAlcanzadoException(
                    "El asistente llegó al máximo de preguntas por hoy. Probá de nuevo mañana.");
        }
        int usadas = repository.sumarPregunta(email, hoy, maximoPorUsuario)
                .orElseThrow(() -> new LimiteAlcanzadoException(
                        "Ya usaste tus %d preguntas de hoy. Mañana podés seguir preguntando.".formatted(maximoPorUsuario)));
        return maximoPorUsuario - usadas;
    }
}
