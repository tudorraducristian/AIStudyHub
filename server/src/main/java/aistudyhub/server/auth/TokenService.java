package aistudyhub.server.auth;

import aistudyhub.server.config.AppProperties;
import aistudyhub.server.user.User;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

/** Da, verifica si taie bratarile: token-urile din auth_tokens. */
@Service
public class TokenService {
    private final AuthTokenRepository authTokenRepository;
    private final AppProperties appProperties;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public TokenService(AuthTokenRepository authTokenRepository, AppProperties appProperties, Clock clock) {
        this.authTokenRepository = authTokenRepository;
        this.appProperties = appProperties;
        this.clock = clock;
    }

    /** 32 de octeti aleatori, scrisi in Base64 URL fara padding: 43 de caractere. */
    public IssuedToken issue(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        LocalDateTime now = LocalDateTime.now(clock);

        AuthToken token = new AuthToken();
        token.setToken(Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
        token.setUser(user);
        token.setCreatedAt(now);
        token.setExpiresAt(now.plusDays(appProperties.auth().tokenDays()));
        authTokenRepository.save(token);
        return new IssuedToken(token.getToken(), token.getExpiresAt());
    }

    /** Id-ul utilizatorului, daca token-ul exista si n-a expirat. Pe cel expirat il si sterge. */
    public Optional<Long> findUserId(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        Optional<AuthToken> found = authTokenRepository.findByToken(token);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        AuthToken authToken = found.get();
        if (!authToken.getExpiresAt().isAfter(LocalDateTime.now(clock))) {
            authTokenRepository.delete(authToken);
            return Optional.empty();
        }
        return Optional.of(authToken.getUser().getId());
    }

    public void revoke(String token) {
        authTokenRepository.deleteByToken(token);
    }
}
