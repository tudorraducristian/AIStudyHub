package aistudyhub.server.config;

import aistudyhub.server.auth.AuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Setarile pentru cererile HTTP: CORS pentru web-ul de pe 5173 (D21) si paznicul pe /api/**. */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AppProperties appProperties;
    private final AuthInterceptor authInterceptor;

    public WebConfig(AppProperties appProperties, AuthInterceptor authInterceptor) {
        this.appProperties = appProperties;
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(appProperties.corsOrigin())
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS");
    }

    /** Toate adresele /api/** cer token, in afara de contul nou si login, unde token-ul inca nu exista. */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/register", "/api/auth/login");
    }
}
