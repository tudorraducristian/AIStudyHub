package aistudyhub.server.auth;

import aistudyhub.server.common.ApiException;
import aistudyhub.server.user.User;
import aistudyhub.server.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

/** Contul nou, login-ul si logout-ul. */
@Service
public class AuthService {
    /** BCrypt foloseste doar primii 72 de octeti ai parolei; o litera cu diacritice are 2. */
    private static final int MAX_PASSWORD_BYTES = 72;
    private static final String WRONG_LOGIN = "Email sau parolă greșită";

    private final UserRepository userRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AuthService(UserRepository userRepository, TokenService tokenService,
                       PasswordEncoder passwordEncoder, Clock clock) {
        this.userRepository = userRepository;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    public UserDto register(RegisterRequest request) {
        if (tooLong(request.password())) {
            throw ApiException.badRequest("Parola poate avea cel mult " + MAX_PASSWORD_BYTES
                    + " de octeți; literele cu diacritice ocupă câte doi");
        }
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw ApiException.conflict("Emailul e deja folosit");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName().strip());
        user.setCreatedAt(LocalDateTime.now(clock));
        return UserDto.from(userRepository.save(user));
    }

    /** Emailul necunoscut si parola gresita dau acelasi raspuns, ca sa nu se afle ce conturi exista. */
    public LoginResponse login(LoginRequest request) {
        if (tooLong(request.password())) {
            throw ApiException.unauthorized(WRONG_LOGIN);
        }
        User user = userRepository.findByEmail(normalize(request.email()))
                .orElseThrow(() -> ApiException.unauthorized(WRONG_LOGIN));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized(WRONG_LOGIN);
        }
        IssuedToken token = tokenService.issue(user);
        return new LoginResponse(token.token(), user.getDisplayName(), token.expiresAt());
    }

    public void logout(String token) {
        tokenService.revoke(token);
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static boolean tooLong(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES;
    }
}
