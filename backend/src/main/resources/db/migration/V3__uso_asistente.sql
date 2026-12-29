-- Preguntas al asistente por usuario y por día. No guarda qué se preguntó, solo cuántas.
CREATE TABLE uso_asistente (
    usuario_id BIGINT  NOT NULL REFERENCES usuario (id) ON DELETE CASCADE,
    fecha      DATE    NOT NULL,
    preguntas  INTEGER NOT NULL,
    PRIMARY KEY (usuario_id, fecha)
);

-- Para sumar el total del día sin recorrer toda la tabla
CREATE INDEX idx_uso_asistente_fecha ON uso_asistente (fecha);

ALTER TABLE uso_asistente ENABLE ROW LEVEL SECURITY;
