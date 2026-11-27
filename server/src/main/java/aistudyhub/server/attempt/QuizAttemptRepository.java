package aistudyhub.server.attempt;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    List<QuizAttempt> findByUserIdOrderByFinishedAtDescIdDesc(Long userId);

    List<QuizAttempt> findByUserIdAndQuizIdOrderByFinishedAtDescIdDesc(Long userId, Long quizId);
}
