package com.tuusuario.utntracker.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class RelojConfig {

    /** Hora argentina (el servidor está en UTC). Como bean, los tests pueden fijar la fecha. */
    @Bean
    public Clock reloj() {
        return Clock.system(ZoneId.of("America/Argentina/Buenos_Aires"));
    }
}
