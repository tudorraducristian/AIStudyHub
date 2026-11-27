package aistudyhub.android.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;
import java.util.function.Consumer;

import aistudyhub.android.App;
import aistudyhub.android.R;
import aistudyhub.android.net.ApiCallback;
import aistudyhub.android.net.dto.DocumentItem;
import aistudyhub.android.net.dto.SocketEvent;

/**
 * Documentele unui curs, filtrate dupa stare: view-ul filtrat cerut de profesor (operatia 1).
 * Fiecare schimbare a filtrului pleaca la server ca GET /api/documents?courseId=..&status=..
 */
public class DocumentsActivity extends AppCompatActivity {

    public static final String EXTRA_COURSE_ID = "courseId";
    public static final String EXTRA_COURSE_NAME = "courseName";

    /** Valorile filtrului, in ordinea din Spinner. null = toate. */
    private static final String[] STATUSES = {null, "READY", "PROCESSING", "FAILED"};

    private long courseId;
    private String status;
    private ArrayAdapter<DocumentItem> adapter;
    private ListView list;
    private View empty;

    /** Un document al acestui curs s-a terminat de procesat: lista se schimba. */
    private final Consumer<SocketEvent> onLive = event -> {
        boolean documentDone = "DOCUMENT_READY".equals(event.type) || "DOCUMENT_FAILED".equals(event.type);
        Long eventCourse = event.dataId("courseId");
        if (documentDone && eventCourse != null && eventCourse == courseId) {
            load();
        }
    };

    public static Intent intent(Context context, long courseId, String courseName) {
        return new Intent(context, DocumentsActivity.class)
                .putExtra(EXTRA_COURSE_ID, courseId)
                .putExtra(EXTRA_COURSE_NAME, courseName);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_documents);
        setSupportActionBar(findViewById(R.id.toolbar));
        courseId = getIntent().getLongExtra(EXTRA_COURSE_ID, -1);
        setTitle(getIntent().getStringExtra(EXTRA_COURSE_NAME));

        list = findViewById(R.id.list);
        empty = findViewById(R.id.empty);
        adapter = new ArrayAdapter<DocumentItem>(this, R.layout.item_row, R.id.rowTitle) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                DocumentItem doc = getItem(position);
                RowBinder.bind(row, R.drawable.ic_ph_file_text, doc.title, secondLine(doc), true);
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> open(adapter.getItem(position)));

        Spinner spinner = findViewById(R.id.statusSpinner);
        ArrayAdapter<String> choices = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new String[]{
                getString(R.string.status_all), getString(R.string.status_ready),
                getString(R.string.status_processing), getString(R.string.status_failed)});
        choices.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(choices);
        // Spinner-ul cheama onItemSelected si la prima afisare, cu "Toate": de acolo vine prima incarcare.
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                status = STATUSES[position];
                load();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        App.get(this).liveSocket().addListener(onLive);
    }

    @Override
    protected void onStop() {
        App.get(this).liveSocket().removeListener(onLive);
        super.onStop();
    }

    private void load() {
        App.get(this).api().getDocuments(courseId, status).enqueue(new ApiCallback<List<DocumentItem>>(this) {
            @Override
            protected void onSuccess(List<DocumentItem> body) {
                adapter.clear();
                adapter.addAll(body);
                list.setEmptyView(empty);
            }
        });
    }

    /** "<stare> · <n> pagini"; la FAILED, mesajul de eroare. */
    private String secondLine(DocumentItem doc) {
        if ("FAILED".equals(doc.status)) {
            return getString(R.string.status_failed) + (doc.errorMessage == null ? "" : ": " + doc.errorMessage);
        }
        String state = getString("READY".equals(doc.status) ? R.string.status_ready : R.string.status_processing);
        return doc.pageCount == null ? state : getString(R.string.document_pages, state,
                getResources().getQuantityString(R.plurals.pages, doc.pageCount, doc.pageCount));
    }

    private void open(DocumentItem doc) {
        if (!"READY".equals(doc.status)) {
            Toast.makeText(this, R.string.document_not_ready, Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(DocumentActivity.intent(this, doc.id, doc.title));
    }
}
