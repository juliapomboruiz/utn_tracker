package com.tuusuario.utntracker.seguridad;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Qué contraseñas se aceptan al crearlas. Sigue a OWASP y NIST: importa el largo, no obligar a usar
 * mayúsculas y símbolos, que lleva a "Contraseña1!". Sin un segundo factor recomiendan 15 caracteres.
 * Las cuentas anteriores siguen entrando con la suya: esto no se revisa al iniciar sesión.
 */
@Component
@RequiredArgsConstructor
public class PoliticaDeContrasenas {

    static final int MINIMO = 15;
    /** BCrypt usa solo los primeros 72 bytes: aceptar más haría creer que el resto cuenta. */
    static final int MAXIMO_BYTES = 72;

    private final ContrasenasFiltradas filtradas;

    public void validar(String contrasena, String email) {
        if (contrasena.codePointCount(0, contrasena.length()) < MINIMO) {
            throw new ContrasenaInvalidaException(
                    "La contraseña tiene que tener al menos %d caracteres. Puede ser una frase.".formatted(MINIMO));
        }
        if (contrasena.getBytes(StandardCharsets.UTF_8).length > MAXIMO_BYTES) {
            throw new ContrasenaInvalidaException("La contraseña es demasiado larga. Usá hasta 70 caracteres.");
        }
        if (contrasena.toLowerCase(Locale.ROOT).contains(email)) {
            throw new ContrasenaInvalidaException("La contraseña no puede incluir tu email.");
        }
        if (filtradas.contiene(contrasena)) {
            throw new ContrasenaInvalidaException(
                    "Esa contraseña ya apareció en filtraciones de otros sitios. Elegí otra.");
        }
    }
}
