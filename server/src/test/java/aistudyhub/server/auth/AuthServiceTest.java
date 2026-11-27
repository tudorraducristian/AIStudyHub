package aistudyhub.server.auth;

import aistudyhub.server.Fixtures;
import aistudyhub.server.common.ApiException;
import aistudyhub.server.user.User;
import aistudyhub.server.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    Clock clock = Clock.fixed(Instant.parse("2026-11-02T10:00:00Z"), ZoneOffset.UTC);
    UserRepository users = mock(UserRepository.class);
    TokenService tokens = mock(TokenService.class);
    PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    AuthService service = new AuthService(users, tokens, encoder, clock);

    @Test void registerNormalizesEmailAndHashesPassword() {
        when(users.save(any())).thenAnswer(i -> {
            User u = i.getArgument(0);
            u.setId(1L);
            return u;
        });
        UserDto dto = service.register(new RegisterRequest(" Ana@Exemplu.RO ", "parola123", "Ana"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("ana@exemplu.ro");
        assertThat(encoder.matches("parola123", saved.getValue().getPasswordHash())).isTrue();
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 11, 2, 10, 0));
        assertThat(dto).isEqualTo(new UserDto(1L, "ana@exemplu.ro", "Ana"));
    }

    @Test void registerRejectsUsedEmail() {
        when(users.existsByEmail("ana@exemplu.ro")).thenReturn(true);
        assertThatThrownBy(() -> service.register(new RegisterRequest("ana@exemplu.ro", "parola123", "Ana")))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus().value()).isEqualTo(409);
                    assertThat(e.getMessage()).isEqualTo("Emailul e deja folosit");
                });
    }

    @Test void registerRejectsPasswordOver72Bytes() {
        String password = "ă".repeat(37); // 37 de caractere, dar 74 de octeti in UTF-8
        assertThatThrownBy(() -> service.register(new RegisterRequest("ana@exemplu.ro", password, "Ana")))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus().value()).isEqualTo(400);
                    assertThat(e.getMessage()).contains("72");
                });
    }

    @Test void loginReturnsTokenAndName() {
        User ana = ana();
        LocalDateTime expiresAt = LocalDateTime.of(2026, 11, 9, 10, 0);
        when(users.findByEmail("ana@exemplu.ro")).thenReturn(Optional.of(ana));
        when(tokens.issue(ana)).thenReturn(new IssuedToken("tok", expiresAt));

        LoginResponse response = service.login(new LoginRequest(" Ana@Exemplu.RO", "parola123"));

        assertThat(response).isEqualTo(new LoginResponse("tok", "Ana", expiresAt));
    }

    @Test void wrongPasswordAndUnknownEmailGiveSame401() {
        when(users.findByEmail("ana@exemplu.ro")).thenReturn(Optional.of(ana()));
        when(users.findByEmail("bob@exemplu.ro")).thenReturn(Optional.empty());

        assertUnauthorized(new LoginRequest("ana@exemplu.ro", "gresita1"));
        assertUnauthorized(new LoginRequest("bob@exemplu.ro", "parola123"));
    }

    @Test void loginWithOver72BytePasswordGives401() {
        when(users.findByEmail("ana@exemplu.ro")).thenReturn(Optional.of(ana()));
        assertUnauthorized(new LoginRequest("ana@exemplu.ro", "ă".repeat(37)));
    }

    private void assertUnauthorized(LoginRequest request) {
        assertThatThrownBy(() -> service.login(request))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus().value()).isEqualTo(401);
                    assertThat(e.getMessage()).isEqualTo("Email sau parolă greșită");
                });
    }

    private User ana() {
        User ana = Fixtures.user(1L);
        ana.setEmail("ana@exemplu.ro");
        ana.setDisplayName("Ana");
        ana.setPasswordHash(encoder.encode("parola123"));
        return ana;
    }
}
