package com.tuusuario.utntracker.seguridad;

import jakarta.servlet.http.HttpServletRequest;

public final class Conexion {

    private static final int LARGO_MAXIMO = 45; // una IPv6 escrita completa

    private Conexion() {}

    /**
     * Render recibe el pedido y se lo pasa a la app, así que la IP de la persona viene en
     * X-Forwarded-For, en primer lugar. Quien llame directo puede inventarla: sirve para contar, no para confiar.
     */
    public static String ip(HttpServletRequest pedido) {
        String cadena = pedido.getHeader("X-Forwarded-For");
        if (cadena == null || cadena.isBlank()) return pedido.getRemoteAddr();
        String primera = cadena.split(",", 2)[0].trim();
        return primera.length() > LARGO_MAXIMO ? primera.substring(0, LARGO_MAXIMO) : primera;
    }
}
