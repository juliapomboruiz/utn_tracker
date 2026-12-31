package com.tuusuario.utntracker.seguridad;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LimiteDeIntentosTest {

    private static final String ANA = "ana@example.com";

    /** Reloj que el test adelanta a mano: así se prueban las esperas sin esperar. */
    private Instant ahora = Instant.parse("2027-01-15T12:00:00Z");
    private final LimiteDeIntentos limite = new LimiteDeIntentos(new Clock() {
        @Override public Instant instant() { return ahora; }
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zona) { return this; }
    });

    @Test
    @DisplayName("al quinto intento fallido hay que esperar un minuto, y cada intento nuevo duplica la espera")
    void esperaCreciente() {
        fallar(ANA, 5);
        assertThat(esperaDe(ANA)).isEqualTo(60);

        pasar(Duration.ofMinutes(1));
        fallar(ANA, 1);
        assertThat(esperaDe(ANA)).isEqualTo(120);

        for (int i = 0; i < 6; i++) {
            pasar(Duration.ofMinutes(15));
            fallar(ANA, 1);
        }
        assertThat(esperaDe(ANA)).as("nunca pasa de 15 minutos").isEqualTo(900);
    }

    @Test
    @DisplayName("bloquear una cuenta no molesta a otra que entra desde la misma conexión")
    void otraCuenta() {
        fallar(ANA, 5);
        assertThatCode(() -> limite.antesDeEntrar("leo@example.com", "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("cambiar de conexión no evita el límite de la cuenta")
    void otraConexion() {
        fallar(ANA, 5);
        assertThatThrownBy(() -> limite.antesDeEntrar(ANA, "2.2.2.2"))
                .isInstanceOf(DemasiadosIntentosException.class)
                .hasMessage("Hubo demasiados intentos. Probá de nuevo en 1 minuto.");
    }

    @Test
    @DisplayName("entrar bien vuelve la cuenta a cero")
    void entrarReinicia() {
        fallar(ANA, 4);
        limite.antesDeEntrar(ANA, "1.1.1.1");
        limite.entro(ANA, "1.1.1.1");
        fallar(ANA, 4);
        assertThatCode(() -> limite.antesDeEntrar(ANA, "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("una conexión que prueba muchas cuentas también se frena, aunque entre bien a la suya en el medio")
    void muchasCuentas() {
        for (int i = 0; i < 29; i++) limite.antesDeEntrar("cuenta" + i + "@example.com", "1.1.1.1");
        limite.antesDeEntrar(ANA, "1.1.1.1");
        limite.entro(ANA, "1.1.1.1");
        limite.antesDeEntrar("cuenta30@example.com", "1.1.1.1");

        assertThatThrownBy(() -> limite.antesDeEntrar("cuenta31@example.com", "1.1.1.1"))
                .isInstanceOf(DemasiadosIntentosException.class);
    }

    @Test
    @DisplayName("los fallos viejos se olvidan después de una hora")
    void olvido() {
        fallar(ANA, 4);
        pasar(Duration.ofMinutes(61));
        fallar(ANA, 4);
        assertThatCode(() -> limite.antesDeEntrar(ANA, "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("con 100 intentos a la vez, pasan solo 5")
    void simultaneos() {
        var pasaron = new AtomicInteger();
        IntStream.range(0, 100).parallel().forEach(i -> {
            try {
                limite.antesDeEntrar(ANA, "1.1.1." + i);
                pasaron.incrementAndGet();
            } catch (DemasiadosIntentosException esperado) { /* es lo que tiene que pasar */ }
        });
        assertThat(pasaron).hasValue(5);
    }

    @Test
    @DisplayName("limita las cuentas creadas desde una misma conexión")
    void registros() {
        for (int i = 0; i < 20; i++) limite.antesDeRegistrar("1.1.1.1");
        assertThatThrownBy(() -> limite.antesDeRegistrar("1.1.1.1")).isInstanceOf(DemasiadosIntentosException.class);
        assertThatCode(() -> limite.antesDeRegistrar("2.2.2.2")).doesNotThrowAnyException();
    }

    private void fallar(String email, int veces) {
        for (int i = 0; i < veces; i++) limite.antesDeEntrar(email, "1.1.1.1");
    }

    private void pasar(Duration tiempo) {
        ahora = ahora.plus(tiempo);
    }

    private long esperaDe(String email) {
        try {
            limite.antesDeEntrar(email, "9.9.9.9");
            return 0;
        } catch (DemasiadosIntentosException e) {
            return e.getSegundos();
        }
    }
}
