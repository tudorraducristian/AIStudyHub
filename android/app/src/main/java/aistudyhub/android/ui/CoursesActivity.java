package aistudyhub.android.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.List;

import aistudyhub.android.App;
import aistudyhub.android.R;
import aistudyhub.android.data.Session;
import aistudyhub.android.live.LiveService;
import aistudyhub.android.net.ApiCallback;
import aistudyhub.android.net.dto.Course;
import aistudyhub.android.net.dto.NotificationItem;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Ecranul de dupa login: salutul, lista cursurilor, meniul cu contorul de notificari.
 * Lista e facuta dupa modelul din NotificationsActivity: cerere -> ArrayAdapter -> ListView.
 */
public class CoursesActivity extends AppCompatActivity {

    private ArrayAdapter<Course> adapter;
    private ListView list;
    private View empty;

    /** Cate notificari necitite are omul; -1 cat nu stim inca. */
    private int unread = -1;

    /** Fereastra de sistem "Permiti notificarile?" si ce facem cu raspunsul. */
    private final ActivityResultLauncher<String> askPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Toast.makeText(this, R.string.notifications_denied, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_courses);
        setSupportActionBar(findViewById(R.id.toolbar));
        TextView welcome = findViewById(R.id.welcomeText);
        welcome.setText(getString(R.string.courses_welcome, App.get(this).session().getDisplayName()));

        list = findViewById(R.id.list);
        empty = findViewById(R.id.empty);
        // Primul rand: numele; al doilea: descrierea, sau nimic daca lipseste.
        adapter = new ArrayAdapter<Course>(this, R.layout.item_row, R.id.rowTitle) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                Course course = getItem(position);
                RowBinder.bind(row, R.drawable.ic_ph_book, course.name, course.description, true);
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> openCourse(adapter.getItem(position)));

        askNotificationPermissionOnce();
        // Ecranul e pe ecran, deci Android ne lasa sa pornim serviciul in prim-plan.
        LiveService.start(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCourses();
        // La fiecare intoarcere pe ecran: cate notificari au venit cat aplicatia a fost inchisa (spec §8.2).
        App.get(this).api().getNotifications(true).enqueue(new ApiCallback<List<NotificationItem>>(this) {
            @Override
            protected void onSuccess(List<NotificationItem> body) {
                unread = body.size();
                invalidateOptionsMenu();
            }
        });
    }

    /** La fiecare intoarcere pe ecran, ca un curs creat pe web intre timp sa apara. Serverul le da in ordinea numelui. */
    private void loadCourses() {
        App.get(this).api().getCourses().enqueue(new ApiCallback<List<Course>>(this) {
            @Override
            protected void onSuccess(List<Course> body) {
                adapter.clear();
                adapter.addAll(body);
                list.setEmptyView(empty);
            }
        });
    }

    private void openCourse(Course course) {
        startActivity(DocumentsActivity.intent(this, course.id, course.name));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.courses_menu, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem item = menu.findItem(R.id.action_notifications);
        item.setTitle(unread < 0 ? getString(R.string.menu_notifications)
                : getString(R.string.menu_notifications_count, unread));
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_logout) {
            logout();
            return true;
        }
        if (item.getItemId() == R.id.action_notifications) {
            startActivity(new Intent(this, NotificationsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * Pe Android 13+ notificarile cer voie. Intrebam o singura data; daca omul refuza,
     * Toast-ul apare tot o singura data, iar lista "Notificari" merge oricum.
     */
    private void askNotificationPermissionOnce() {
        Session session = App.get(this).session();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || session.wasNotificationPermissionAsked()) {
            return;
        }
        session.setNotificationPermissionAsked();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            askPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    /**
     * Anuntam serverul ca token-ul nu mai e bun, apoi plecam oricum: o eroare la iesire
     * nu trebuie sa tina omul inauntru. Token-ul se sterge abia dupa raspuns, fiindca
     * interceptorul il pune pe cerere chiar in momentul plecarii ei.
     */
    private void logout() {
        App.get(this).api().logout().enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                goToLogin();
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                goToLogin();
            }
        });
    }

    private void goToLogin() {
        App.get(this).signOut();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
