-- Supabase crea tres roles para su API pública y, por defecto, les da permiso sobre todo lo que se cree en
-- "public". Esta app no usa esa API: entra directo a la base, como postgres. RLS ya les impide leer filas a
-- los dos primeros; sin permisos, además, hacen falta dos errores y no uno para que se exponga algo.
-- service_role es distinto: se saltea RLS, así que para ese rol esta es la única barrera.
DO $$
DECLARE
    rol TEXT;
BEGIN
    -- En una base que no es de Supabase (local, tests) estos roles no existen
    FOR rol IN SELECT rolname FROM pg_roles WHERE rolname IN ('anon', 'authenticated', 'service_role') LOOP
        EXECUTE format('REVOKE ALL ON ALL TABLES IN SCHEMA public FROM %I', rol);
        EXECUTE format('REVOKE ALL ON ALL SEQUENCES IN SCHEMA public FROM %I', rol);
        EXECUTE format('REVOKE ALL ON ALL FUNCTIONS IN SCHEMA public FROM %I', rol);
        -- Y para las tablas que se creen más adelante
        EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA public REVOKE ALL ON TABLES FROM %I', rol);
        EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA public REVOKE ALL ON SEQUENCES FROM %I', rol);
        EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA public REVOKE ALL ON FUNCTIONS FROM %I', rol);
    END LOOP;
END $$;
