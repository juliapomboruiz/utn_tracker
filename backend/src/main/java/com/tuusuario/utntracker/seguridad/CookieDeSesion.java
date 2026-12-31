package com.tuusuario.utntracker.seguridad;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseCookie;

import java.time.Duration;
import java.util.Optional;

/**
 * La cookie que lleva el token.
 * - HttpOnly: el JavaScript de la página no la puede leer, así que un script ajeno no se la puede llevar.
 * - Secure: solo viaja por HTTPS (los navegadores hacen una excepción con localhost).
 * - SameSite=Lax: no viaja en los pedidos que dispara otro sitio.
 * - El prefijo __Host- hace que el navegador exija todo eso, y que otro subdominio no la pueda pisar.
 */
public final class CookieDeSesion {

    public static final String NOMBRE = "__Host-sesion";

    private CookieDeSesion() {}

    public static ResponseCookie crear(String token) {
        return armar(token, JwtService.DURACION);
    }

    public static ResponseCookie borrar() {
        return armar("", Duration.ZERO);
    }

    public static Optional<String> leer(HttpServletRequest pedido) {
        if (pedido.getCookies() == null) return Optional.empty();
        for (Cookie c : pedido.getCookies()) {
            if (c.getName().equals(NOMBRE) && !c.getValue().isEmpty()) return Optional.of(c.getValue());
        }
        return Optional.empty();
    }

    private static ResponseCookie armar(String valor, Duration duracion) {
        return ResponseCookie.from(NOMBRE, valor)
                .httpOnly(true).secure(true).sameSite("Lax").path("/").maxAge(duracion).build();
    }
}
