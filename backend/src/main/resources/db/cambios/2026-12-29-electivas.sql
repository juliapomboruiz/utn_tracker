-- Actualización de electivas (diciembre de 2026) para una base que ya tiene datos.
-- En una base nueva no hace falta: data.sql ya incluye estos cambios.
-- Correr una sola vez. Es una transacción: si algo falla, no cambia nada.
BEGIN;

-- 1. RENDIR: correlativas que tienen que estar aprobadas para rendir (no para cursar)
ALTER TABLE correlatividad DROP CONSTRAINT IF EXISTS correlatividad_tipo_check;
ALTER TABLE correlatividad ADD CONSTRAINT correlatividad_tipo_check
    CHECK (tipo IN ('CURSAR', 'APROBAR', 'RENDIR'));

-- 2. Cambios de nombre, año y créditos. Se conserva el id para no perder el estado de los alumnos
UPDATE materia SET creditos = 6 WHERE id = 102;
UPDATE materia SET creditos = 6 WHERE id = 103;
UPDATE materia SET creditos = 8 WHERE id = 118;
UPDATE materia SET creditos = 8 WHERE id = 123;
UPDATE materia SET nombre = 'Adm. de Proyectos de TI', anio = 4 WHERE id = 104;
UPDATE materia SET nombre = 'Transformación Digital', anio = 4 WHERE id = 107;
UPDATE materia SET nombre = 'Metodologías Ágiles' WHERE id = 114;

-- 3. Electivas nuevas
INSERT INTO materia (id, nombre, anio, cuatrimestre, es_libre, es_configurable, es_electiva, creditos) VALUES
(124, 'Fundamentos de Desarrollo Backend', 4, 2, FALSE, FALSE, TRUE, 4),
(125, 'Representación Gráfica para Ing. en Sist.', 4, 2, FALSE, FALSE, TRUE, 4);

-- 4. Correlatividades de todas las electivas, según la tabla nueva
DELETE FROM correlatividad WHERE materia_id > 100;
INSERT INTO correlatividad (materia_id, correlativa_id, tipo) VALUES
(102, 6, 'CURSAR'),
(103, 102, 'CURSAR'),
(104, 23, 'CURSAR'),
(105, 16, 'CURSAR'), (105, 18, 'CURSAR'),
(106, 19, 'CURSAR'),
(107, 23, 'CURSAR'),
(109, 16, 'CURSAR'),
(111, 17, 'CURSAR'),
(113, 23, 'CURSAR'),
(114, 20, 'CURSAR'), (114, 23, 'CURSAR'),
(115, 14, 'CURSAR'), (115, 15, 'CURSAR'),
(116, 26, 'CURSAR'),
(117, 17, 'CURSAR'), (117, 30, 'CURSAR'),
(118, 25, 'CURSAR'), (118, 26, 'CURSAR'),
(119, 25, 'CURSAR'), (119, 26, 'CURSAR'),
(122, 12, 'CURSAR'), (122, 26, 'CURSAR'),
(123, 16, 'CURSAR'),
(124, 20, 'CURSAR'), (124, 23, 'CURSAR'),
(125, 26, 'CURSAR'),
(103, 102, 'APROBAR'),
(104, 16, 'APROBAR'),
(105, 8, 'APROBAR'),
(106, 5, 'APROBAR'), (106, 6, 'APROBAR'), (106, 8, 'APROBAR'),
(109, 16, 'APROBAR'),
(111, 8, 'APROBAR'), (111, 9, 'APROBAR'),
(113, 23, 'APROBAR'),
(114, 6, 'APROBAR'), (114, 13, 'APROBAR'), (114, 14, 'APROBAR'), (114, 16, 'APROBAR'),
(115, 14, 'APROBAR'), (115, 15, 'APROBAR'),
(116, 21, 'APROBAR'), (116, 26, 'APROBAR'),
(117, 17, 'APROBAR'), (117, 30, 'APROBAR'),
(118, 20, 'APROBAR'), (118, 23, 'APROBAR'),
(119, 16, 'APROBAR'), (119, 23, 'APROBAR'),
(122, 4, 'APROBAR'), (122, 15, 'APROBAR'),
(123, 6, 'APROBAR'), (123, 8, 'APROBAR'), (123, 13, 'APROBAR'), (123, 14, 'APROBAR'),
(124, 14, 'APROBAR'), (124, 16, 'APROBAR'),
(102, 6, 'RENDIR'),
(103, 102, 'RENDIR'),
(104, 23, 'RENDIR'),
(105, 16, 'RENDIR'), (105, 18, 'RENDIR'),
(106, 13, 'RENDIR'), (106, 14, 'RENDIR'), (106, 16, 'RENDIR'),
(107, 23, 'RENDIR'),
(109, 16, 'RENDIR'),
(111, 8, 'RENDIR'), (111, 9, 'RENDIR'),
(113, 23, 'RENDIR'),
(114, 23, 'RENDIR'),
(115, 14, 'RENDIR'), (115, 15, 'RENDIR'),
(116, 21, 'RENDIR'), (116, 26, 'RENDIR'),
(117, 17, 'RENDIR'), (117, 30, 'RENDIR'),
(118, 25, 'RENDIR'),
(119, 16, 'RENDIR'), (119, 23, 'RENDIR'),
(122, 12, 'RENDIR'), (122, 26, 'RENDIR'),
(123, 1, 'RENDIR'), (123, 2, 'RENDIR'), (123, 3, 'RENDIR'), (123, 4, 'RENDIR'), (123, 5, 'RENDIR'), (123, 6, 'RENDIR'),
(123, 7, 'RENDIR'), (123, 8, 'RENDIR'), (123, 9, 'RENDIR'), (123, 10, 'RENDIR'), (123, 11, 'RENDIR'), (123, 12, 'RENDIR'),
(123, 13, 'RENDIR'), (123, 14, 'RENDIR'), (123, 15, 'RENDIR'), (123, 16, 'RENDIR'), (123, 17, 'RENDIR'), (123, 18, 'RENDIR'),
(123, 19, 'RENDIR'), (123, 20, 'RENDIR'), (123, 21, 'RENDIR'), (123, 22, 'RENDIR'), (123, 23, 'RENDIR'),
(124, 14, 'RENDIR'), (124, 16, 'RENDIR');

-- 5. Electivas que ya no se dictan: Apps Móviles, Estadística Aplicada,
--    Inteligencia Computacional e Inteligencia de Negocio.
--    Si algún alumno ya tiene una registrada, el script se corta sin cambiar nada.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM materia_estado
               WHERE materia_id IN (110, 112, 120, 121) AND estado <> 'PENDIENTE') THEN
        RAISE EXCEPTION 'Hay alumnos con una electiva dada de baja registrada';
    END IF;
END $$;
DELETE FROM materia_estado WHERE materia_id IN (110, 112, 120, 121);
DELETE FROM materia WHERE id IN (110, 112, 120, 121);

COMMIT;
