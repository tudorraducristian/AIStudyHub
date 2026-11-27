package aistudyhub.server.auth;

import java.time.LocalDateTime;

public record LoginResponse(String token, String displayName, LocalDateTime expiresAt) {
}
