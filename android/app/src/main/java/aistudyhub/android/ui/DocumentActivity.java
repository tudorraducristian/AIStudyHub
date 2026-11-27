package aistudyhub.android.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;
import java.util.function.Consumer;

import aistudyhub.android.App;
import aistudyhub.android.R;
import aistudyhub.android.net.ApiCallback;
import aistudyhub.android.net.dto.QuizItem;
import aistudyhub.android.net.dto.SocketEvent;
import aistudyhub.android.net.dto.Summary;

/**
 * Un document: rezumatul sus, apoi quiz-urile gata. O singura lista, cu rezumatul ca "cap" (header),
 * ca tot ecranul sa se deruleze impreuna cand rezumatul e lung.
 */
public class DocumentActivity extends AppCompatActivity {

    public static final String EXTRA_DOCUMENT_ID = "documentId";
    public static final String EXTRA_DOCUMENT_TITLE = "documentTitle";

    private long documentId;
    private ArrayAdapter<QuizItem> adapter;
    private TextView summaryText;
    private TextView quizzesEmpty;

    /** Un rezumat sau un quiz nou pentru acest document: reincarcam ecranul. */
    private final Consumer<SocketEvent> onLive = event -> {
        boolean ours = "SUMMARY_READY".equals(event.type) || "QUIZ_READY".equals(event.type);
        Long eventDocument = event.dataId("documentId");
        if (ours && eventDocument != null && eventDocument == documentId) {
            load();
        }
    };

    public static Intent intent(Context context, long documentId, String title) {
        return new Intent(context, DocumentActivity.class)
                .putExtra(EXTRA_DOCUMENT_ID, documentId)
                .putExtra(EXTRA_DOCUMENT_TITLE, title);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_document);
        setSupportActionBar(findViewById(R.id.toolbar));
        documentId = getIntent().getLongExtra(EXTRA_DOCUMENT_ID, -1);
        setTitle(getIntent().getStringExtra(EXTRA_DOCUMENT_TITLE));

        ListView list = findViewById(R.id.list);
        View header = getLayoutInflater().inflate(R.layout.document_header, list, false);
        summaryText = header.findViewById(R.id.summaryText);
        quizzesEmpty = header.findViewById(R.id.quizzesEmpty);
        list.addHeaderView(header, null, false); // false: capul nu se poate atinge ca un rand

        adapter = new ArrayAdapter<QuizItem>(this, R.layout.item_row, R.id.rowTitle) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                QuizItem quiz = getItem(position);
                RowBinder.bind(row, R.drawable.ic_ph_list_checks, quiz.title,
                        getString(R.string.quiz_questions, (int) quiz.questionCount), true);
                return row;
            }
        };
        list.setAdapter(adapter);
        // Cu un header, pozitia 0 e capul; quiz-urile incep de la 1.
        list.setOnItemClickListener((parent, view, position, id) ->
                openQuiz((QuizItem) parent.getItemAtPosition(position)));
    }

    @Override
    protected void onStart() {
        super.onStart();
        App.get(this).liveSocket().addListener(onLive);
        load();
    }

    @Override
    protected void onStop() {
        App.get(this).liveSocket().removeListener(onLive);
        super.onStop();
    }

    private void load() {
        App.get(this).api().getSummaries(documentId).enqueue(new ApiCallback<List<Summary>>(this) {
            @Override
            protected void onSuccess(List<Summary> body) {
                // Serverul le da pe cele mai noi primele; luam primul rezumat gata.
                String text = getString(R.string.summary_none);
                for (Summary summary : body) {
                    if ("READY".equals(summary.status)) {
                        text = summary.content;
                        break;
                    }
                }
                summaryText.setText(text);
            }
        });
        App.get(this).api().getQuizzes(documentId).enqueue(new ApiCallback<List<QuizItem>>(this) {
            @Override
            protected void onSuccess(List<QuizItem> body) {
                adapter.clear();
                for (QuizItem quiz : body) {
                    if ("READY".equals(quiz.status)) {
                        adapter.add(quiz);
                    }
                }
                quizzesEmpty.setVisibility(adapter.isEmpty() ? View.VISIBLE : View.GONE);
            }
        });
    }

    private void openQuiz(QuizItem quiz) {
        startActivity(QuizActivity.intent(this, quiz.id));
    }
}
