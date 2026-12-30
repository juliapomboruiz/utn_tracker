package com.tuusuario.utntracker.documentos;

import com.tuusuario.utntracker.repository.FragmentoRepository;
import com.tuusuario.utntracker.repository.FragmentoRepository.Clave;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;

/**
 * Deja la base igual que los archivos de resources/documentos.
 * Solo le pide a Gemini los vectores de los textos nuevos o cambiados, para no gastar cupo en cada arranque.
 */
@Component
public class CargaDeDocumentos {

    private static final Logger log = LoggerFactory.getLogger(CargaDeDocumentos.class);

    private static final int INTENTOS = 3;

    private final LectorDeDocumentos lector;
    private final Vectorizador vectorizador;
    private final FragmentoRepository repositorio;
    private final boolean habilitado;
    private final Duration pausa;
    private final Duration pausaReintento;

    public CargaDeDocumentos(LectorDeDocumentos lector, Vectorizador vectorizador, FragmentoRepository repositorio,
                             @Value("${app.asistente.habilitado}") boolean habilitado,
                             @Value("${app.asistente.pausa-entre-textos}") Duration pausa,
                             @Value("${app.asistente.pausa-reintento}") Duration pausaReintento) {
        this.lector = lector;
        this.vectorizador = vectorizador;
        this.repositorio = repositorio;
        this.habilitado = habilitado;
        this.pausa = pausa;
        this.pausaReintento = pausaReintento;
    }

    /** En otro hilo y con la app ya lista: la carga no demora el arranque ni lo puede hacer fallar. */
    @EventListener(ApplicationReadyEvent.class)
    void alArrancar() {
        if (!habilitado) return;
        Thread.ofPlatform().daemon().name("carga-documentos").start(this::intentarActualizar);
    }

    /**
     * Lo que se llegó a guardar queda guardado, y cada intento sigue desde ahí. El cupo de Google es por minuto:
     * si se agotó, esperar un poco alcanza. Si no, sigue en el próximo arranque.
     */
    void intentarActualizar() {
        for (int intento = 1; intento <= INTENTOS; intento++) {
            try {
                if (intento > 1) esperar(pausaReintento);
                int cargados = actualizar();
                log.info("Documentos del asistente al día: {} textos nuevos o cambiados", cargados);
                return;
            } catch (RuntimeException e) {
                log.warn("No se pudieron cargar todos los documentos del asistente (intento {} de {})", intento, INTENTOS, e);
            }
        }
    }

    /** Devuelve cuántos textos tuvo que cargar. */
    int actualizar() {
        Map<Clave, String> sobrantes = repositorio.huellas();
        int cargados = 0;
        for (Fragmento fragmento : lector.leerTodos()) {
            String huella = huella(fragmento);
            // Al sacarlo del mapa, lo que queda al final son los textos que ya no están en los archivos
            if (huella.equals(sobrantes.remove(Clave.de(fragmento)))) continue;
            if (cargados > 0) esperar(pausa);
            repositorio.guardar(fragmento, huella, vectorizador.deFragmento(fragmento));
            cargados++;
        }
        sobrantes.keySet().forEach(repositorio::borrar);
        return cargados;
    }

    private static void esperar(Duration tiempo) {
        try {
            Thread.sleep(tiempo);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió la carga", e);
        }
    }

    /** Incluye el modelo: si se cambia, cambian todas las huellas y se recalcula todo. */
    static String huella(Fragmento fragmento) {
        String contenido = Vectorizador.MODELO + Vectorizador.DIMENSIONES + fragmento;
        try {
            byte[] resumen = MessageDigest.getInstance("SHA-256").digest(contenido.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumen);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // Toda JVM trae SHA-256
        }
    }
}
