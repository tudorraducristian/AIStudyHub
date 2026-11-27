package aistudyhub.android.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.time.LocalDateTime;

import aistudyhub.android.App;
import aistudyhub.android.R;
import aistudyhub.android.net.ApiCallback;
import aistudyhub.android.net.dto.AnswerResult;
import aistudyhub.android.net.dto.AttemptResult;
import aistudyhub.android.net.dto.Question;
import aistudyhub.android.net.dto.QuizDetail;
import aistudyhub.android.quiz.AnswerLabel;
import aistudyhub.android.quiz.QuizSession;

/**
 * Quiz-ul pe telefon (operatia 2, "send data"): o intrebare pe ecran, apoi raspunsurile trimise
 * intr-o singura cerere. Toata logica sta in QuizSession; ecranul doar o arata.
 *
 * In manifest are configChanges (D58): la rotire, Android nu mai distruge si recreeaza ecranul,
 * deci sesiunea, cu raspunsurile din ea, ramane in memorie.
 */
public class QuizActivity extends AppCompatActivity {

    public static final String EXTRA_QUIZ_ID = "quizId";
    private static final String[] LETTERS = {"A", "B", "C", "D"};

    private long quizId;
    private QuizSession session;
    private boolean binding; // true cat bifam noi butonul, ca sa nu para o alegere a omului

    private View questionArea;
    private View resultArea;
    private TextView progressText;
    private LinearProgressIndicator progressBar;
    private TextView questionText;
    private RadioGroup options;
    private RadioButton[] optionButtons;
    private Button backButton;
    private Button nextButton;

    public static Intent intent(Context context, long quizId) {
        return new Intent(context, QuizActivity.class).putExtra(EXTRA_QUIZ_ID, quizId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);
        setSupportActionBar(findViewById(R.id.toolbar));
        quizId = getIntent().getLongExtra(EXTRA_QUIZ_ID, -1);

        questionArea = findViewById(R.id.questionArea);
        resultArea = findViewById(R.id.resultArea);
        progressText = findViewById(R.id.progressText);
        progressBar = findViewById(R.id.progressBar);
        questionText = findViewById(R.id.questionText);
        options = findViewById(R.id.options);
        optionButtons = new RadioButton[]{findViewById(R.id.optionA), findViewById(R.id.optionB),
                findViewById(R.id.optionC), findViewById(R.id.optionD)};
        backButton = findViewById(R.id.backButton);
        nextButton = findViewById(R.id.nextButton);

        options.setOnCheckedChangeListener((group, checkedId) -> {
            if (binding || checkedId == -1) {
                return;
            }
            for (int i = 0; i < optionButtons.length; i++) {
                if (optionButtons[i].getId() == checkedId) {
                    session.choose(LETTERS[i], LocalDateTime.now());
                }
            }
            updateButtons();
        });
        backButton.setOnClickListener(v -> {
            session.previous();
            showQuestion();
        });
        nextButton.setOnClickListener(v -> {
            if (session.isLast()) {
                submit();
            } else {
                session.next();
                showQuestion();
            }
        });
        findViewById(R.id.doneButton).setOnClickListener(v -> finish());

        load();
    }

    private void load() {
        App.get(this).api().getQuiz(quizId).enqueue(new ApiCallback<QuizDetail>(this) {
            @Override
            protected void onSuccess(QuizDetail body) {
                setTitle(body.title);
                // Ceasul porneste cand omul vede prima intrebare.
                session = new QuizSession(body.questions, LocalDateTime.now());
                questionArea.setVisibility(View.VISIBLE);
                showQuestion();
            }
        });
    }

    private void showQuestion() {
        Question q = session.current();
        progressText.setText(getString(R.string.quiz_progress, session.index() + 1, session.total()));
        progressBar.setProgress(100 * (session.index() + 1) / session.total());
        questionText.setText(q.text);
        String[] texts = {q.optionA, q.optionB, q.optionC, q.optionD};
        binding = true;
        options.clearCheck();
        for (int i = 0; i < optionButtons.length; i++) {
            optionButtons[i].setText(getString(R.string.quiz_option, LETTERS[i], texts[i]));
            optionButtons[i].setChecked(LETTERS[i].equals(session.chosen()));
        }
        binding = false;
        updateButtons();
    }

    private void updateButtons() {
        backButton.setEnabled(session.index() > 0);
        nextButton.setText(session.isLast() ? R.string.quiz_submit : R.string.quiz_next);
        nextButton.setEnabled(session.canGoNext());
    }

    /** Butonul se opreste inainte sa plece cererea, deci o dubla atingere trimite o singura incercare. */
    private void submit() {
        nextButton.setEnabled(false);
        backButton.setEnabled(false);
        App.get(this).api().submitAttempt(quizId, session.toRequest()).enqueue(new ApiCallback<AttemptResult>(this) {
            @Override
            protected void onSuccess(AttemptResult body) {
                showResult(body);
            }

            @Override
            protected void onDone() {
                if (resultArea.getVisibility() != View.VISIBLE) {
                    updateButtons(); // a esuat: omul poate incerca din nou
                }
            }
        });
    }

    private void showResult(AttemptResult result) {
        questionArea.setVisibility(View.GONE);
        resultArea.setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.scoreText))
                .setText(getString(R.string.quiz_score, result.score, result.totalQuestions));

        int green = ContextCompat.getColor(this, R.color.answer_correct);
        int red = ContextCompat.getColor(this, R.color.answer_wrong);
        Typeface semibold = ResourcesCompat.getFont(this, R.font.geist_semibold);
        ((TextView) findViewById(R.id.scoreText)).setTypeface(semibold);
        ListView list = findViewById(R.id.resultList);
        list.setAdapter(new ArrayAdapter<AnswerResult>(this, android.R.layout.simple_list_item_2,
                android.R.id.text1, result.answers) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                AnswerResult a = getItem(position);
                ((TextView) row.findViewById(android.R.id.text1)).setText(a.text);
                TextView detail = row.findViewById(android.R.id.text2);
                String chosen = a.chosenOption == null ? getString(R.string.quiz_skipped) : a.chosenOption;
                String line = getString(R.string.quiz_answer, chosen, a.correctOption);
                String label = AnswerLabel.of(a.correct);
                String rest = a.explanation == null ? line : line + "\n" + a.explanation;
                // Verdictul in fata, colorat; restul randului ramane in ph_text.
                SpannableStringBuilder text = new SpannableStringBuilder(label).append('\n').append(rest);
                text.setSpan(new ForegroundColorSpan(a.correct ? green : red), 0, label.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                detail.setText(text);
                detail.setTextColor(ContextCompat.getColor(getContext(), R.color.ph_text));
                return row;
            }
        });
    }
}
