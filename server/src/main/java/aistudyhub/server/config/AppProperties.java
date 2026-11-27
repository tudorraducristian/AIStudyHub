package aistudyhub.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Setarile app.* din application.properties, citite o singura data, la pornire. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(String uploadsDir, String corsOrigin, Ai ai, Auth auth) {

    public record Ai(String provider, String model, int maxChars, int numCtx, int timeoutSeconds,
                     int chatHistory, int fakeDelayMs, String ollamaUrl) {
    }

    public record Auth(int tokenDays) {
    }
}
