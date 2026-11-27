package aistudyhub.server.ai;

import aistudyhub.server.config.AppProperties;
import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Clientul HTTP spre Ollama (D65): 5 secunde ca sa se lege, app.ai.timeout-seconds ca sa primeasca raspunsul.
 * Exista doar cand app.ai.provider=ollama, ca AI-ul fals sa porneasca fara el.
 */
@Configuration
public class AiConfig {

    @Bean
    @ConditionalOnProperty(name = "app.ai.provider", havingValue = "ollama")
    public RestClient ollamaRestClient(AppProperties appProperties) {
        return buildOllamaRestClient(appProperties);
    }

    /** Static, ca masurarea (OllamaBenchmarkTest) sa construiasca acelasi client fara Spring. */
    public static RestClient buildOllamaRestClient(AppProperties appProperties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(appProperties.ai().timeoutSeconds()));
        return RestClient.builder()
                .baseUrl(appProperties.ai().ollamaUrl())
                .requestFactory(factory)
                .build();
    }
}
