-- Textos del plan y del reglamento, con el vector que representa su significado.
-- Los carga la app al arrancar, a partir de los archivos de resources/documentos.
-- pgvector va en el esquema "extensions", el que usa Supabase, para no mezclar sus funciones con las tablas.
CREATE SCHEMA IF NOT EXISTS extensions;
CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA extensions;

CREATE TABLE documento_fragmento (
    norma     TEXT NOT NULL,
    titulo    TEXT NOT NULL,
    punto     TEXT,
    url       TEXT NOT NULL,
    texto     TEXT NOT NULL,
    -- Resumen de todo lo anterior: si cambia, hay que volver a calcular el vector
    huella    TEXT NOT NULL,
    embedding extensions.vector(768) NOT NULL,
    PRIMARY KEY (norma, titulo)
);
-- Sin índice sobre el vector: con unos 100 fragmentos, compararlos todos es inmediato y exacto

ALTER TABLE documento_fragmento ENABLE ROW LEVEL SECURITY;
