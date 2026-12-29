package com.tuusuario.utntracker.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

/** SQL directo en vez de JPA: contar y comprobar el límite tiene que ser una sola operación de la base. */
@Repository
@RequiredArgsConstructor
public class UsoAsistenteRepository {

    private final JdbcClient jdbc;

    /**
     * Suma una pregunta si el usuario no llegó al máximo. Devuelve cuántas lleva, o vacío si ya no le quedan.
     * PostgreSQL bloquea la fila mientras la actualiza: dos pedidos a la vez no pueden pasarse del límite.
     */
    public Optional<Integer> sumarPregunta(String email, LocalDate fecha, int maximo) {
        return jdbc.sql("""
                        INSERT INTO uso_asistente (usuario_id, fecha, preguntas)
                        SELECT id, :fecha, 1 FROM usuario WHERE email = :email
                        ON CONFLICT (usuario_id, fecha)
                        DO UPDATE SET preguntas = uso_asistente.preguntas + 1
                        WHERE uso_asistente.preguntas < :maximo
                        RETURNING preguntas
                        """)
                .param("email", email).param("fecha", fecha).param("maximo", maximo)
                .query(Integer.class).optional();
    }

    public int totalDelDia(LocalDate fecha) {
        return jdbc.sql("SELECT COALESCE(SUM(preguntas), 0) FROM uso_asistente WHERE fecha = :fecha")
                .param("fecha", fecha).query(Integer.class).single();
    }
}
