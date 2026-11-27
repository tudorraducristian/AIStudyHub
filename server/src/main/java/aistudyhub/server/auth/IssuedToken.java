package aistudyhub.server.auth;

import java.time.LocalDateTime;

/** Ce intoarce TokenService la login: token-ul si cand expira. */
public record IssuedToken(String token, LocalDateTime expiresAt) {
}
