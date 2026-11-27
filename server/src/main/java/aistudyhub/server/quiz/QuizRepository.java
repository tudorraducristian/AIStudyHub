package aistudyhub.server.quiz;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    /** Quiz-ul, doar daca documentul lui e intr-un curs al utilizatorului. */
    Optional<Quiz> findByIdAndDocumentCourseUserId(Long id, Long userId);

    /** La pornire (D25): quiz-urile ramase PROCESSING trec pe FAILED. */
    @Modifying
    @Query("update Quiz q set q.status = aistudyhub.server.common.ProcessingStatus.FAILED "
            + "where q.status = aistudyhub.server.common.ProcessingStatus.PROCESSING")
    int failProcessing();

    /** Quiz-urile utilizatorului; filtrele null se ignora, iar search cauta in titlu. Cele mai noi intai. */
    @Query("""
            select q from Quiz q
            where q.document.course.user.id = :userId
              and (:courseId is null or q.document.course.id = :courseId)
              and (:documentId is null or q.document.id = :documentId)
              and (:search is null or lower(q.title) like lower(concat('%', :search, '%')))
            order by q.createdAt desc, q.id desc""")
    List<Quiz> search(@Param("userId") Long userId, @Param("courseId") Long courseId,
                      @Param("documentId") Long documentId, @Param("search") String search);
}
