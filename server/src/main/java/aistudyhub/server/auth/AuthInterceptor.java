package aistudyhub.server.auth;

import aistudyhub.server.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Paznicul de la fiecare scena: verifica bratara inainte ca cererea sa ajunga la controller.
 * Pune id-ul utilizatorului si token-ul in cerere, de unde le iau controller-ele.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {
    public static final String USER_ID = "userId";
    public static final String TOKEN = "token";
    private static final String BEARER = "Bearer ";

    private final TokenService tokenService;

    public AuthInterceptor(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // Pre-verificarea CORS a browserului vine fara token; daca ar primi 401, browserul ar bloca cererea.
        if ("OPTIONS".equals(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        String token = header != null && header.startsWith(BEARER) ? header.substring(BEARER.length()).strip() : null;
        Long userId = tokenService.findUserId(token)
                .orElseThrow(() -> ApiException.unauthorized("Trebuie să fii autentificat"));
        request.setAttribute(USER_ID, userId);
        request.setAttribute(TOKEN, token);
        return true;
    }
}
