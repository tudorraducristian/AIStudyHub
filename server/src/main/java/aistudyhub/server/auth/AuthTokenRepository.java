package aistudyhub.server.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {
    Optional<AuthToken> findByToken(String token);

    /** O metoda derivata care sterge are nevoie de tranzactie; findBy... nu. */
    @Transactional
    void deleteByToken(String token);
}
