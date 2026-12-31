package com.tuusuario.utntracker.seguridad;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Frena a quien prueba contraseñas hasta acertar. Al llegar al máximo hay que esperar un minuto, y
 * cada intento nuevo duplica la espera, hasta 15 minutos: quien se equivocó no queda afuera de su
 * cuenta para siempre, pero un programa pasa de miles de intentos por hora a unos cuatro.
 *
 * Cuenta por cuenta y por conexión. La cuenta es el límite que vale: la dirección IP llega en un
 * encabezado que se puede falsificar, y solo suma una traba contra quien prueba muchas cuentas.
 *
 * Vive en memoria porque hay una sola instancia y así no suma consultas a la base. Si el servidor se
 * reinicia, los contadores vuelven a cero; con varias instancias habría que llevarlos a la base o a Redis.
 */
@Component
public class LimiteDeIntentos {

    static final int POR_CUENTA = 5;
    static final int POR_CONEXION = 30;     // alto a propósito: toda la facultad puede salir por la misma IP
    static final int REGISTROS_POR_CONEXION = 20;
    static final Duration ESPERA_INICIAL = Duration.ofMinutes(1);
    static final Duration ESPERA_MAXIMA = Duration.ofMinutes(15);
    static final Duration OLVIDO = Duration.ofHours(1);
    /** Tope de memoria: si alguien inventa claves para llenarla, se descartan las más viejas. */
    static final int CLAVES_MAXIMAS = 10_000;

    private record Cuenta(int intentos, Instant ultimo, Instant bloqueadaHasta) {}

    private final Clock reloj;
    private final Map<String, Cuenta> cuentas = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Cuenta> masVieja) {
            return size() > CLAVES_MAXIMAS;
        }
    };

    public LimiteDeIntentos(Clock reloj) {
        this.reloj = reloj;
    }

    /**
     * Se llama antes de revisar la contraseña, y cuenta el intento como fallido. Si se contara
     * después, muchos pedidos simultáneos pasarían todos antes de que el contador se entere.
     */
    public synchronized void antesDeEntrar(String email, String ip) {
        revisar(cuenta(email));
        revisar(conexion(ip));
        sumar(cuenta(email), POR_CUENTA);
        sumar(conexion(ip), POR_CONEXION);
    }

    /** La contraseña era correcta: la cuenta vuelve a cero y a la conexión se le devuelve ese intento. */
    public synchronized void entro(String email, String ip) {
        cuentas.remove(cuenta(email));
        cuentas.computeIfPresent(conexion(ip), (clave, c) ->
                c.intentos() <= 1 ? null : new Cuenta(c.intentos() - 1, c.ultimo(), null));
    }

    public synchronized void antesDeRegistrar(String ip) {
        revisar("registro:" + ip);
        sumar("registro:" + ip, REGISTROS_POR_CONEXION);
    }

    private void revisar(String clave) {
        Cuenta c = cuentas.get(clave);
        Instant ahora = reloj.instant();
        if (c != null && c.bloqueadaHasta() != null && ahora.isBefore(c.bloqueadaHasta())) {
            throw new DemasiadosIntentosException(Duration.between(ahora, c.bloqueadaHasta()));
        }
    }

    private void sumar(String clave, int maximo) {
        Instant ahora = reloj.instant();
        Cuenta c = cuentas.get(clave);
        boolean vieja = c == null || c.ultimo().plus(OLVIDO).isBefore(ahora);
        int intentos = vieja ? 1 : c.intentos() + 1;
        cuentas.put(clave, new Cuenta(intentos, ahora, intentos < maximo ? null : ahora.plus(espera(intentos - maximo))));
    }

    private static Duration espera(int deMas) {
        Duration espera = ESPERA_INICIAL.multipliedBy(1L << Math.min(deMas, 10));
        return espera.compareTo(ESPERA_MAXIMA) > 0 ? ESPERA_MAXIMA : espera;
    }

    private static String cuenta(String email) { return "cuenta:" + email; }
    private static String conexion(String ip) { return "conexion:" + ip; }
}
