package com.tuusuario.utntracker.documentos;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lee los textos del plan y del reglamento (resources/documentos).
 * Cada archivo empieza con la norma y su link, y cada título "## [punto] tema" es un fragmento.
 */
@Component
public class LectorDeDocumentos {

    private static final Pattern ARCHIVO = Pattern.compile("---\nnorma: (.+)\nurl: (.+)\n---\n(.*)", Pattern.DOTALL);
    private static final Pattern TITULO = Pattern.compile("(?:\\[([^\\]]+)] )?(.+)");

    /** Todos los fragmentos, siempre en el mismo orden. */
    public List<Fragmento> leerTodos() {
        try {
            Resource[] archivos = new PathMatchingResourcePatternResolver().getResources("classpath:documentos/*.md");
            var fragmentos = new ArrayList<Fragmento>();
            for (Resource archivo : Arrays.stream(archivos)
                    .sorted((a, b) -> a.getFilename().compareTo(b.getFilename())).toList()) {
                fragmentos.addAll(leer(archivo.getFilename(), archivo.getContentAsString(StandardCharsets.UTF_8)));
            }
            return fragmentos;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    List<Fragmento> leer(String nombre, String contenido) {
        Matcher archivo = ARCHIVO.matcher(contenido.replace("\r\n", "\n"));
        if (!archivo.matches()) {
            throw new IllegalArgumentException(nombre + ": falta la norma o la url al principio");
        }
        // Lo que hay antes del primer "## " no pertenece a ningún fragmento.
        String[] partes = ("\n" + archivo.group(3)).split("\n## ");
        if (!partes[0].isBlank()) {
            throw new IllegalArgumentException(nombre + ": hay texto antes del primer título");
        }
        return Arrays.stream(partes).skip(1).map(parte -> {
            String[] tituloYTexto = parte.split("\n", 2);
            Matcher titulo = TITULO.matcher(tituloYTexto[0].strip());
            if (!titulo.matches() || tituloYTexto.length < 2 || tituloYTexto[1].isBlank()) {
                throw new IllegalArgumentException(nombre + ": fragmento sin título o sin texto: " + tituloYTexto[0]);
            }
            return new Fragmento(titulo.group(2), titulo.group(1), archivo.group(1), archivo.group(2),
                    tituloYTexto[1].strip());
        }).toList();
    }
}
