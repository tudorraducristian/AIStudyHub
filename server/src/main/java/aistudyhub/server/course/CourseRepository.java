package aistudyhub.server.course;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Metodele derivate se citesc din nume. Al doilea, de exemplu:
 * find By (UserId) And (Name Containing IgnoreCase) OrderBy (Name Asc), adica
 * WHERE user_id = ? AND LOWER(name) LIKE LOWER('%?%') ORDER BY name ASC.
 */
public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByUserIdAndNameContainingIgnoreCaseOrderByNameAsc(Long userId, String name);

    Optional<Course> findByIdAndUserId(Long id, Long userId);
}
