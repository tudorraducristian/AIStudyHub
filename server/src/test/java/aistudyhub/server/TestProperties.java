package aistudyhub.server;

import aistudyhub.server.config.AppProperties;

/** Setarile folosite in teste, fara Spring: aceleasi valori ca in application.properties, cu AI-ul fals fara intarziere. */
public final class TestProperties {
    private TestProperties() {
    }

    public static AppProperties defaults() {
        return withMaxChars(12000);
    }

    public static AppProperties withMaxChars(int maxChars) {
        return build("gemma3:1b", maxChars);
    }

    /** Pentru OllamaClientTest: alt model, restul setarilor implicite. */
    public static AppProperties withModel(String model) {
        return build(model, 12000);
    }

    private static AppProperties build(String model, int maxChars) {
        return new AppProperties(
                "uploads",
                "http://localhost:5173",
                new AppProperties.Ai("fake", model, maxChars, 8192, 180, 10, 0, "http://ollama.test"),
                new AppProperties.Auth(7));
    }
}
