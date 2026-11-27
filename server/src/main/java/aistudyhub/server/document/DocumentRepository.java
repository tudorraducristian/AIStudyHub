package aistudyhub.server.document;

import aistudyhub.server.common.ProcessingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    /** Documentul, doar daca e intr-un curs al utilizatorului: course.user.id = userId. */
    Optional<Document> findByIdAndCourseUserId(Long id, Long userId);

    /**
     * Documentele utilizatorului, cu filtrele combinate cu SI. Un filtru null se ignora:
     * (:courseId is null or ...) e adevarat cand filtrul lipseste. Cele mai noi intai.
     */
    @Query("""
            select d from Document d
            where d.course.user.id = :userId
              and (:courseId is null or d.course.id = :courseId)
              and (:status is null or d.status = :status)
              and (:search is null or lower(d.title) like lower(concat('%', :search, '%')))
            order by d.uploadedAt desc, d.id desc""")
    List<Document> search(@Param("userId") Long userId, @Param("courseId") Long courseId,
                          @Param("status") ProcessingStatus status, @Param("search") String search);

    /** La pornire (D25): documentele ramase PROCESSING dupa o oprire trec pe FAILED, cu motivul. */
    @Modifying
    @Query("update Document d set d.status = aistudyhub.server.common.ProcessingStatus.FAILED, "
            + "d.errorMessage = :message where d.status = aistudyhub.server.common.ProcessingStatus.PROCESSING")
    int failProcessing(@Param("message") String message);

    /** Fisierele de sters de pe disc cand se sterge cursul; randurile le sterge MySQL, prin cascada. */
    @Query("select d.storedPath from Document d where d.course.id = :courseId")
    List<String> findStoredPathsByCourseId(@Param("courseId") Long courseId);
}
