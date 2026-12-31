-- Ana@example.com y ana@example.com pasan a ser la misma cuenta.
-- La app ya guarda los emails en minúsculas; el índice lo garantiza aunque algún código se olvide.
UPDATE usuario SET email = lower(trim(email)) WHERE email <> lower(trim(email));
CREATE UNIQUE INDEX usuario_email_sin_mayusculas ON usuario (lower(email));
