package com.tuusuario.utntracker.seguridad;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;

/**
 * Consulta Pwned Passwords, la lista pública de contraseñas filtradas (gratis y sin clave).
 *
 * La contraseña no sale del servidor: se mandan los primeros 5 caracteres de su huella SHA-1, el
 * servicio devuelve todas las huellas que empiezan así (cientos) y la comparación se hace acá.
 */
@Slf4j
@Component
public class ContrasenasFiltradas {

    private static final int PREFIJO = 5;
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(3);

    private final String url;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIEMPO_MAXIMO).build();

    public ContrasenasFiltradas(@Value("${app.contrasenas.filtradas-url}") String url) {
        this.url = url;
    }

    /** Si el servicio no responde devuelve false: que esté caído no puede impedir crear una cuenta. */
    public boolean contiene(String contrasena) {
        String huella = sha1(contrasena);
        try {
            var pedido = HttpRequest.newBuilder(URI.create(url + huella.substring(0, PREFIJO)))
                    .header("Add-Padding", "true") // rellena la respuesta para que su tamaño no dé pistas
                    .timeout(TIEMPO_MAXIMO).build();
            var respuesta = http.send(pedido, HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() != 200) {
                log.warn("Pwned Passwords respondió {}", respuesta.statusCode());
                return false;
            }
            String resto = huella.substring(PREFIJO) + ":";
            // Cada línea es "RESTO:VECES". Las de relleno vienen con 0 veces
            return respuesta.body().lines().anyMatch(l -> l.startsWith(resto) && !l.equals(resto + "0"));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            log.warn("No se pudo consultar Pwned Passwords: {}", e.toString());
            return false;
        }
    }

    /** SHA-1 no sirve para guardar contraseñas. Acá es solo el formato en que está publicada la lista. */
    private static String sha1(String texto) {
        try {
            byte[] huella = MessageDigest.getInstance("SHA-1").digest(texto.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().withUpperCase().formatHex(huella);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // todas las JVM lo traen
        }
    }
}
