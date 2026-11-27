package aistudyhub.server.attempt;

import aistudyhub.server.quiz.Question;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * Raspunsul la o intrebare, intr-o incercare. Indica si spre incercare, si spre intrebare; ambele
 * relatii au cascada in baza, deci ordinea stergerii nu mai depinde de cod (D39, spec §4.3).
 */
@Entity
@Table(name = "attempt_answers")
@Getter
@Setter
@NoArgsConstructor
public class AttemptAnswer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "attempt_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private QuizAttempt attempt;

    @ManyToOne(optional = false)
    @JoinColumn(name = "question_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Question question;

    @Column(name = "chosen_option", nullable = false, length = 1)
    private String chosenOption;

    @Column(nullable = false)
    private boolean correct;

    /** Pe telefon intrebarile vin cate una, deci fiecare raspuns are ora lui. */
    @Column(name = "answered_at", nullable = false)
    private LocalDateTime answeredAt;
}
