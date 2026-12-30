package com.tuusuario.utntracker.asistente;

import com.google.genai.Client;
import com.tuusuario.utntracker.config.GeminiConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.google.genai.autoconfigure.chat.GoogleGenAiChatAutoConfiguration;
import org.springframework.ai.model.tool.autoconfigure.ToolCallingAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.PropertyPlaceholderAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Arma el cliente de Gemini con la configuración real de la app, sin red ni base.
 * Existe porque una vez se mandó el texto "${spring.ai...}" en lugar de la clave.
 */
class ConfiguracionGeminiTest {

    private final ApplicationContextRunner contexto = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withConfiguration(AutoConfigurations.of(
                    PropertyPlaceholderAutoConfiguration.class,
                    ToolCallingAutoConfiguration.class,
                    GoogleGenAiChatAutoConfiguration.class))
            .withUserConfiguration(GeminiConfig.class);

    @Test
    @DisplayName("el cliente usa la clave de GEMINI_API_KEY")
    void usaLaClaveDelEntorno() {
        contexto.withPropertyValues("GEMINI_API_KEY=clave-de-prueba").run(app -> {
            assertThat(app).hasSingleBean(ChatModel.class);
            assertThat(app.getBean(Client.class).apiKey()).isEqualTo("clave-de-prueba");
        });
    }
}
