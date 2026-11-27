package aistudyhub.server.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    /** Ultimele 50: Top50 pune LIMIT 50, iar IdDesc departajeaza notificarile din aceeasi clipa. */
    List<Notification> findTop50ByUserIdOrderByCreatedAtDescIdDesc(Long userId);

    List<Notification> findTop50ByUserIdAndReadFalseOrderByCreatedAtDescIdDesc(Long userId);

    Optional<Notification> findByIdAndUserId(Long id, Long userId);
}
