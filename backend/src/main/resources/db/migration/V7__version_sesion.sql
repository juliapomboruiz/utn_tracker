-- Cada sesión lleva el número que tenía la cuenta al iniciarla. Al sumar uno, todas las anteriores dejan de valer.
ALTER TABLE usuario ADD COLUMN version_sesion INTEGER NOT NULL DEFAULT 0;
