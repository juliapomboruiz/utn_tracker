package com.tuusuario.utntracker.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/** Crea y lee los tokens de sesión, firmados con HS256. */
@Service
public class JwtService {

    public static final Duration DURACION = Duration.ofHours(24);
    private static final String VERSION = "version";

    /** Lo que dice un token con firma válida. Falta comparar la versión con la de la cuenta. */
    public record Sesion(long usuarioId, int version) {}

    private final SecretKey clave;
    private final Clock reloj;

    /** La clave se arma acá para que una JWT_SECRET inválida o corta frene el arranque, y no el primer login. */
    public JwtService(@Value("${jwt.secret}") String secreto, Clock reloj) {
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secreto));
        this.reloj = reloj;
    }

    public String generar(UsuarioAutenticado usuario) {
        Instant ahora = reloj.instant();
        return Jwts.builder()
                // El id y no el email: no se repite nunca, ni aunque alguien borre su cuenta y la vuelva a crear.
                // Además, un JWT va firmado pero no cifrado
                .subject(String.valueOf(usuario.id()))
                .claim(VERSION, usuario.versionSesion())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(DURACION)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    /** Vacío si está vencido, mal formado, firmado con otra clave o no trae cuenta o versión. */
    public Optional<Sesion> leer(String token) {
        try {
            Claims datos = Jwts.parser().verifyWith(clave).clock(() -> Date.from(reloj.instant())).build()
                    .parseSignedClaims(token).getPayload();
            Integer version = datos.get(VERSION, Integer.class);
            if (datos.getSubject() == null || version == null) return Optional.empty();
            return Optional.of(new Sesion(Long.parseLong(datos.getSubject()), version));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
