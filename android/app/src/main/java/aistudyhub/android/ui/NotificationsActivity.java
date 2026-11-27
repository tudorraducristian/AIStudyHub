package aistudyhub.android.ui;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;

import java.util.List;
import java.util.function.Consumer;

import aistudyhub.android.App;
import aistudyhub.android.R;
import aistudyhub.android.net.ApiCallback;
import aistudyhub.android.net.dto.NotificationItem;
import aistudyhub.android.net.dto.SocketEvent;
import aistudyhub.android.util.Dates;

/**
 * Lista notificarilor necitite (operatia 3, partea de "send data" inapoi: marcarea ca citita).
 * E primul ecran cu lista si modelul pentru ecranele din Task 4 si 5:
 * cerere la deschidere -> ArrayAdapter -> ListView; atingere -> cerere -> lista se schimba.
 */
public class NotificationsActivity extends AppCompatActivity {

    private ArrayAdapter<NotificationItem> adapter;
    private ListView list;
    private View empty;

    /** Orice eveniment salvat (cu notificationId) inseamna o notificare noua: reincarcam lista. */
    private final Consumer<SocketEvent> onLive = event -> {
        if (event.notificationId != null) {
            load();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);
        setSupportActionBar(findViewById(R.id.toolbar));
        setTitle(R.string.notifications_title);

        list = findViewById(R.id.list);
        empty = findViewById(R.id.empty);

        // item_row: titlul e mesajul, subtitlul e data; necititele au titlul mai gros.
        adapter = new ArrayAdapter<NotificationItem>(this, R.layout.item_row, R.id.rowTitle) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                NotificationItem item = getItem(position);
                RowBinder.bind(row, R.drawable.ic_ph_bell, item.message, Dates.format(item.createdAt), false);
                TextView title = row.findViewById(R.id.rowTitle);
                title.setTypeface(ResourcesCompat.getFont(getContext(),
                        item.read ? R.font.geist_medium : R.font.geist_semibold));
                return row;
            }
        };
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> markRead(adapter.getItem(position)));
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
        App.get(this).api().getNotifications(true).enqueue(new ApiCallback<List<NotificationItem>>(this) {
            @Override
            protected void onSuccess(List<NotificationItem> body) {
                adapter.clear();
                adapter.addAll(body);
                // Lista goala se arata abia dupa raspuns, ca sa nu clipeasca "Nicio notificare" la deschidere.
                list.setEmptyView(empty);
            }
        });
    }

    private void markRead(NotificationItem item) {
        App.get(this).api().markRead(item.id).enqueue(new ApiCallback<Void>(this) {
            @Override
            protected void onSuccess(Void body) {
                adapter.remove(item);
            }
        });
    }
}
