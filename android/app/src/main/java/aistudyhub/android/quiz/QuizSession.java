package aistudyhub.android.quiz;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import aistudyhub.android.net.dto.AnswerRequest;
import aistudyhub.android.net.dto.Question;
import aistudyhub.android.net.dto.SubmitAttemptRequest;

/**
 * Logica quiz-ului, fara ecran (D58): la ce intrebare esti, ce ai ales si cand, si cererea de la final.
 * Ca Grader-ul de pe server, se testeaza cu JUnit simplu, fara telefon.
 * Raspunsurile stau in doi vectori, indexati ca intrebarile.
 */
public class QuizSession {

    /** D51: ora locala, fara fus orar. toString() ar taia ":00" de la secunde, deci formatam explicit. */
    private static final DateTimeFormatter WIRE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final List<Question> questions;
    private final LocalDateTime startedAt;
    private final String[] chosen;
    private final LocalDateTime[] answeredAt;
    private int index;

    public QuizSession(List<Question> questions, LocalDateTime startedAt) {
        this.questions = new ArrayList<>(questions);
        this.startedAt = startedAt;
        this.chosen = new String[questions.size()];
        this.answeredAt = new LocalDateTime[questions.size()];
    }

    public Question current() {
        return questions.get(index);
    }

    public int index() {
        return index;
    }

    public int total() {
        return questions.size();
    }

    /** option e "A", "B", "C" sau "D". Schimbarea raspunsului muta si ora lui. */
    public void choose(String option, LocalDateTime now) {
        chosen[index] = option;
        answeredAt[index] = now;
    }

    public String chosen() {
        return chosen[index];
    }

    public boolean canGoNext() {
        return chosen[index] != null;
    }

    public void next() {
        if (!canGoNext()) {
            throw new IllegalStateException("Alege un raspuns intai");
        }
        if (!isLast()) {
            index++;
        }
    }

    public void previous() {
        if (index > 0) {
            index--;
        }
    }

    public boolean isLast() {
        return index == questions.size() - 1;
    }

    public boolean allAnswered() {
        for (String option : chosen) {
            if (option == null) {
                return false;
            }
        }
        return true;
    }

    public SubmitAttemptRequest toRequest() {
        List<AnswerRequest> answers = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            answers.add(new AnswerRequest(questions.get(i).id, chosen[i],
                    answeredAt[i] == null ? null : answeredAt[i].format(WIRE)));
        }
        return new SubmitAttemptRequest(startedAt.format(WIRE), answers);
    }
}
