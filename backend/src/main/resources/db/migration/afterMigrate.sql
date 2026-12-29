-- Flyway corre este archivo cada vez que termina de migrar (no es una migración con versión).
-- La tabla donde anota las migraciones también queda en "public", así que se protege con RLS como las demás.
-- No puede ser una migración V: Flyway tiene esa tabla tomada mientras migra y el ALTER se quedaría esperando.
DO $$
BEGIN
    IF NOT (SELECT relrowsecurity FROM pg_class WHERE oid = 'flyway_schema_history'::regclass) THEN
        ALTER TABLE flyway_schema_history ENABLE ROW LEVEL SECURITY;
    END IF;
END $$;
