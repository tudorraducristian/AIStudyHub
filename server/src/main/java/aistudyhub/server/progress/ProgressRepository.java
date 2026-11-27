package aistudyhub.server.progress;

import aistudyhub.server.attempt.QuizAttempt;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Cele doua query-uri custom (tiparul 5). Sunt JPQL, nu SQL: numele sunt ale entitatilor si campurilor Java,
 * iar Hibernate le traduce si pentru MySQL, si pentru H2-ul din teste (D37).
 */
public interface ProgressRepository extends Repository<QuizAttempt, Long> {

    /**
     * Media pe fiecare curs al utilizatorului. LEFT JOIN pastreaza si cursurile fara incercari:
     * pentru ele count da 0, iar avg da null. Conditia pe a.user sta in ON, nu in WHERE,
     * altfel cursurile fara incercari ar disparea.
     */
    @Query("""
            select new aistudyhub.server.progress.CourseProgressDto(
                c.id, c.name, count(a.id), avg(a.score * 100.0 / a.totalQuestions))
            from Course c
                left join Document d on d.course = c
                left join Quiz q on q.document = d
                left join QuizAttempt a on a.quiz = q and a.user.id = :userId
            where c.user.id = :userId
            group by c.id, c.name
            order by c.name""")
    List<CourseProgressDto> courseProgress(@Param("userId") Long userId);

    /**
     * Intrebarile la care utilizatorul a gresit, cele mai gresite intai. GROUP BY strange raspunsurile
     * pe intrebare; HAVING pastreaza doar grupurile cu cel putin o greseala. Pageable pune LIMIT.
     */
    @Query("""
            select new aistudyhub.server.progress.WeakQuestionDto(
                q.id, q.text, z.id, z.title, count(aa.id),
                sum(case when aa.correct = false then 1L else 0L end))
            from AttemptAnswer aa
                join aa.question q
                join q.quiz z
                join aa.attempt a
            where a.user.id = :userId
            group by q.id, q.text, z.id, z.title
            having sum(case when aa.correct = false then 1L else 0L end) > 0
            order by sum(case when aa.correct = false then 1L else 0L end) desc, q.id""")
    List<WeakQuestionDto> weakQuestions(@Param("userId") Long userId, Pageable page);
}
