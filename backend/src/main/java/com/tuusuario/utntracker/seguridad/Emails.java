package com.tuusuario.utntracker.seguridad;

import java.util.Locale;

public final class Emails {

    private Emails() {}

    /** Ana@Example.com y ana@example.com son la misma cuenta: se guarda y se busca siempre en minúsculas. */
    public static String normalizar(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
