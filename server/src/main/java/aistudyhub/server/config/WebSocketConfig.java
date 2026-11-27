package aistudyhub.server.config;

import aistudyhub.server.websocket.NotificationSocketHandler;
import aistudyhub.server.websocket.TokenHandshakeInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/** Adresa /ws: handler-ul simplu, fara STOMP, cu paznicul de token si originea web-ului (D21). */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    private final NotificationSocketHandler notificationSocketHandler;
    private final TokenHandshakeInterceptor tokenHandshakeInterceptor;
    private final AppProperties appProperties;

    public WebSocketConfig(NotificationSocketHandler notificationSocketHandler,
                           TokenHandshakeInterceptor tokenHandshakeInterceptor, AppProperties appProperties) {
        this.notificationSocketHandler = notificationSocketHandler;
        this.tokenHandshakeInterceptor = tokenHandshakeInterceptor;
        this.appProperties = appProperties;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(notificationSocketHandler, "/ws")
                .addInterceptors(tokenHandshakeInterceptor)
                .setAllowedOrigins(appProperties.corsOrigin());
    }
}
