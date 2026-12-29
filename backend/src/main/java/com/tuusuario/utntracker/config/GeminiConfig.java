package com.tuusuario.utntracker.config;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;
import com.google.genai.types.HttpRetryOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Reemplaza el cliente que arma el starter, que por defecto reintenta cuatro veces: con el cupo
 * agotado, el alumno esperaba 16 segundos para recibir el error. Con un reintento son 2.
 */
@Configuration
public class GeminiConfig {

    private static final int TIEMPO_MAXIMO_MS = 30_000;
    private static final int INTENTOS = 2;

    @Bean
    public Client googleGenAiClient(@Value("${spring.ai.google.genai.api-key}") String clave) {
        return Client.builder()
                .apiKey(clave)
                .httpOptions(HttpOptions.builder()
                        .timeout(TIEMPO_MAXIMO_MS)
                        .retryOptions(HttpRetryOptions.builder().attempts(INTENTOS).build())
                        .build())
                .build();
    }
}
