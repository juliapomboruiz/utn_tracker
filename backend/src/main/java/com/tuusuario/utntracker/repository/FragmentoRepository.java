package com.tuusuario.utntracker.repository;

import com.tuusuario.utntracker.documentos.Fragmento;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** SQL directo en vez de JPA: Hibernate no conoce el tipo vector sin sumar otra dependencia. */
@Repository
@RequiredArgsConstructor
public class FragmentoRepository {

    /** Lo que identifica a un fragmento: el título no se repite dentro de una norma. */
    public record Clave(String norma, String titulo) {
        public static Clave de(Fragmento f) {
            return new Clave(f.norma(), f.titulo());
        }
    }

    private final JdbcClient jdbc;

    /** La huella de cada fragmento guardado, para saber cuáles cambiaron. */
    public Map<Clave, String> huellas() {
        var huellas = new HashMap<Clave, String>();
        jdbc.sql("SELECT norma, titulo, huella FROM documento_fragmento").query(fila -> {
            huellas.put(new Clave(fila.getString("norma"), fila.getString("titulo")), fila.getString("huella"));
        });
        return huellas;
    }

    /** Agrega el fragmento o reemplaza el que había con la misma clave. */
    public void guardar(Fragmento f, String huella, float[] vector) {
        jdbc.sql("""
                        INSERT INTO documento_fragmento (norma, titulo, punto, url, texto, huella, embedding)
                        VALUES (:norma, :titulo, :punto, :url, :texto, :huella, CAST(:vector AS extensions.vector))
                        ON CONFLICT (norma, titulo) DO UPDATE SET
                            punto = EXCLUDED.punto, url = EXCLUDED.url, texto = EXCLUDED.texto,
                            huella = EXCLUDED.huella, embedding = EXCLUDED.embedding
                        """)
                .param("norma", f.norma()).param("titulo", f.titulo()).param("punto", f.punto())
                .param("url", f.url()).param("texto", f.texto()).param("huella", huella)
                .param("vector", Arrays.toString(vector))
                .update();
    }

    public void borrar(Clave clave) {
        jdbc.sql("DELETE FROM documento_fragmento WHERE norma = :norma AND titulo = :titulo")
                .param("norma", clave.norma()).param("titulo", clave.titulo()).update();
    }
}
