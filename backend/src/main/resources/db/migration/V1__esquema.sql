-- Esquema inicial, igual al que ya tenía producción cuando se sumó Flyway.
-- Una migración que ya se aplicó no se edita: cada cambio nuevo va en un archivo V nuevo.

CREATE TABLE usuario (
    id       BIGSERIAL    PRIMARY KEY,
    email    VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL, -- hash de BCrypt
    nombre   VARCHAR(100) NOT NULL,
    rol      VARCHAR(20)  NOT NULL DEFAULT 'USER'
);

CREATE TABLE materia (
    id              INTEGER      PRIMARY KEY,
    nombre          VARCHAR(100) NOT NULL,
    anio            INTEGER      NOT NULL,
    cuatrimestre    INTEGER      NOT NULL, -- 0 = anual, 1 = primero, 2 = segundo
    es_libre        BOOLEAN      NOT NULL DEFAULT FALSE,
    es_configurable BOOLEAN      NOT NULL DEFAULT FALSE,
    es_electiva     BOOLEAN      NOT NULL DEFAULT FALSE,
    creditos        INTEGER      NOT NULL DEFAULT 0,
    se_dicta        BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE correlatividad (
    materia_id     INTEGER     NOT NULL REFERENCES materia (id),
    correlativa_id INTEGER     NOT NULL REFERENCES materia (id),
    tipo           VARCHAR(10) NOT NULL CHECK (tipo IN ('CURSAR', 'APROBAR', 'RENDIR')),
    PRIMARY KEY (materia_id, correlativa_id, tipo)
);

CREATE TABLE materia_estado (
    id                   BIGSERIAL   PRIMARY KEY,
    usuario_id           BIGINT      NOT NULL REFERENCES usuario (id),
    materia_id           INTEGER     NOT NULL REFERENCES materia (id),
    estado               VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE'
                         CHECK (estado IN ('PENDIENTE', 'CURSANDO', 'REGULAR', 'APROBADA')),
    nota                 NUMERIC(4, 2),
    anio_academico       INTEGER,
    cuatrimestre_cursado INTEGER,
    excepcion            BOOLEAN,
    UNIQUE (usuario_id, materia_id)
);

-- Supabase publica las tablas de "public" en una API propia. Con RLS activado y sin políticas,
-- esa API no puede leer ni escribir nada. El backend entra como dueño de las tablas y no se ve afectado.
ALTER TABLE usuario        ENABLE ROW LEVEL SECURITY;
ALTER TABLE materia        ENABLE ROW LEVEL SECURITY;
ALTER TABLE correlatividad ENABLE ROW LEVEL SECURITY;
ALTER TABLE materia_estado ENABLE ROW LEVEL SECURITY;
