package aistudyhub.server.auth;

import aistudyhub.server.Fixtures;
import aistudyhub.server.TestProperties;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TokenServiceTest {
    Clock clock = Clock.fixed(Instant.parse("2026-11-02T10:00:00Z"), ZoneOffset.UTC);
    AuthTokenRepository repo = mock(AuthTokenRepository.class);
    TokenService service = new TokenService(repo, TestProperties.defaults(), clock);

    @Test void issuedTokenHas43UrlSafeCharsAndExpiresIn7Days() {
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        IssuedToken t = service.issue(Fixtures.user(5L));
        assertThat(t.token()).matches("[A-Za-z0-9_-]{43}");
        assertThat(t.expiresAt()).isEqualTo(LocalDateTime.of(2026, 11, 9, 10, 0));
    }

    @Test void twoTokensAreDifferent() {
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        IssuedToken first = service.issue(Fixtures.user(5L));
        IssuedToken second = service.issue(Fixtures.user(5L));
        assertThat(first.token()).isNotEqualTo(second.token());
    }

    @Test void validTokenGivesUserId() {
        when(repo.findByToken("abc")).thenReturn(Optional.of(token("abc", LocalDateTime.of(2026, 11, 9, 10, 0))));
        assertThat(service.findUserId("abc")).contains(5L);
    }

    @Test void expiredTokenIsRejectedAndDeleted() {
        AuthToken expired = token("abc", LocalDateTime.of(2026, 11, 2, 9, 59));
        when(repo.findByToken("abc")).thenReturn(Optional.of(expired));
        assertThat(service.findUserId("abc")).isEmpty();
        verify(repo).delete(expired);
    }

    @Test void unknownOrBlankTokenIsRejected() {
        when(repo.findByToken("nope")).thenReturn(Optional.empty());
        assertThat(service.findUserId(null)).isEmpty();
        assertThat(service.findUserId("")).isEmpty();
        assertThat(service.findUserId("nope")).isEmpty();
        verify(repo, never()).findByToken(null);
        verify(repo, never()).findByToken("");
    }

    @Test void revokeDeletesTheToken() {
        service.revoke("abc");
        verify(repo).deleteByToken("abc");
    }

    private AuthToken token(String value, LocalDateTime expiresAt) {
        AuthToken token = new AuthToken();
        token.setToken(value);
        token.setUser(Fixtures.user(5L));
        token.setCreatedAt(expiresAt.minusDays(7));
        token.setExpiresAt(expiresAt);
        return token;
    }
}
