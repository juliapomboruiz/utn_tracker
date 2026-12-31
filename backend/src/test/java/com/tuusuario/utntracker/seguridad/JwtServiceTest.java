package com.tuusuario.utntracker.seguridad;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRETO = "Y2xhdmUtc29sby1wYXJhLXRlc3RzLWNvbi1iYXN0YW50ZS1sYXJnbw==";
    private static final String OTRO = "b3RyYS1jbGF2ZS1zb2xvLXBhcmEtdGVzdHMtYmFzdGFudGUtbGFyZ2E=";
    private static final Instant AHORA = Instant.parse("2027-01-15T12:00:00Z");
    private static final UsuarioAutenticado ANA = new UsuarioAutenticado(1L, "ana@example.com", "Ana", "hash", 3);

    @Test
    @DisplayName("lee el token que creó, con la versión de la cuenta")
    void idaYVuelta() {
        assertThat(jwt(SECRETO, AHORA).leer(jwt(SECRETO, AHORA).generar(ANA)))
                .contains(new JwtService.Sesion(1L, 3));
    }

    @Test
    @DisplayName("no lleva el email: cualquiera que tenga el token puede leer su contenido")
    void sinDatosPersonales() {
        String contenido = new String(Decoders.BASE64URL.decode(jwt(SECRETO, AHORA).generar(ANA).split("\\.")[1]));
        assertThat(contenido).doesNotContain("ana").contains("\"sub\":\"1\"");
    }

    @Test
    @DisplayName("vence a las 24 horas")
    void vencido() {
        String token = jwt(SECRETO, AHORA).generar(ANA);
        assertThat(jwt(SECRETO, AHORA.plusSeconds(86_399)).leer(token)).isPresent();
        assertThat(jwt(SECRETO, AHORA.plusSeconds(86_401)).leer(token)).isEmpty();
    }

    @Test
    @DisplayName("no acepta uno firmado con otra clave, ni sin firma, ni los de antes, que no traían versión o llevaban el email")
    void falsos() {
        var servicio = jwt(SECRETO, AHORA);
        Date vence = Date.from(AHORA.plusSeconds(60));
        assertThat(servicio.leer(jwt(OTRO, AHORA).generar(ANA))).isEmpty();
        assertThat(servicio.leer(Jwts.builder().subject("1").claim("version", 3).expiration(vence).compact())).isEmpty();
        var clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRETO));
        assertThat(servicio.leer(Jwts.builder().subject("1").expiration(vence).signWith(clave).compact())).isEmpty();
        assertThat(servicio.leer(Jwts.builder().subject("ana@example.com").claim("version", 3).expiration(vence)
                .signWith(clave).compact())).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "basura", "a.b.c", "null"})
    @DisplayName("un texto cualquiera no es una sesión, y tampoco hace fallar el pedido")
    void basura(String token) {
        assertThat(jwt(SECRETO, AHORA).leer(token)).isEmpty();
    }

    @Test
    @DisplayName("con una clave corta la app no arranca")
    void claveCorta() {
        assertThatThrownBy(() -> jwt("Y29ydGE=", AHORA)).hasMessageContaining("256");
    }

    private static JwtService jwt(String secreto, Instant ahora) {
        return new JwtService(secreto, Clock.fixed(ahora, ZoneOffset.UTC));
    }
}
