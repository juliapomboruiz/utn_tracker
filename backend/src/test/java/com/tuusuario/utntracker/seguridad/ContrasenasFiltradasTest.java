package com.tuusuario.utntracker.seguridad;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Contra un servidor local que imita a Pwned Passwords: el test no depende de internet. */
class ContrasenasFiltradasTest {

    // SHA-1 de "password": el ejemplo que usa la documentación del servicio
    private static final String PREFIJO = "5BAA6";
    private static final String RESTO = "1E4C9B93F3F0682250B6CF8331B7EE68FD8";

    private final List<String> pedidos = new ArrayList<>();
    private HttpServer servidor;
    private String respuesta = "";
    private int estado = 200;

    @BeforeEach
    void levantar() throws Exception {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/", pedido -> {
            pedidos.add(pedido.getRequestURI().toString());
            byte[] cuerpo = respuesta.getBytes();
            pedido.sendResponseHeaders(estado, cuerpo.length);
            pedido.getResponseBody().write(cuerpo);
            pedido.close();
        });
        servidor.start();
    }

    @AfterEach
    void bajar() { servidor.stop(0); }

    @Test
    @DisplayName("la encuentra en la lista, y al servicio solo le llegan 5 caracteres de la huella")
    void filtrada() {
        respuesta = "0000000000000000000000000000000000A:3\r\n" + RESTO + ":9545824\r\n";
        assertThat(consultar()).isTrue();
        assertThat(pedidos).containsExactly("/range/" + PREFIJO);
    }

    @Test
    @DisplayName("no confunde una huella parecida ni una de relleno")
    void noFiltrada() {
        respuesta = "0000000000000000000000000000000000A:3\r\n" + RESTO + ":0\r\n";
        assertThat(consultar()).isFalse();
    }

    @Test
    @DisplayName("si el servicio falla o no responde, deja crear la cuenta")
    void servicioCaido() {
        estado = 503;
        assertThat(consultar()).isFalse();
        servidor.stop(0);
        assertThat(consultar()).isFalse();
    }

    private boolean consultar() {
        return new ContrasenasFiltradas("http://127.0.0.1:" + servidor.getAddress().getPort() + "/range/")
                .contiene("password");
    }
}
