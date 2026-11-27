package aistudyhub.android.live;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import aistudyhub.android.data.Session;
import aistudyhub.android.net.ServerAddress;
import aistudyhub.android.net.dto.SocketEvent;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/**
 * Linia deschisa spre server pe care vin evenimentele live (D56). Sta in App, nu intr-un ecran,
 * ca sa ramana deschisa cat treci de la un ecran la altul.
 *
 * OkHttp primeste mesajele pe firul lui. Ecranele le primesc doar prin main.post(...), adica
 * pe firul ecranului, singurul care are voie sa atinga ce se vede.
 */
public class LiveSocket {

    private static final String TAG = "LiveSocket";

    private final Context context;
    private final Session session;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Consumer<SocketEvent>> listeners = new CopyOnWriteArrayList<>();
    private final Gson gson = new Gson();
    private final OkHttpClient http = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .pingInterval(25, TimeUnit.SECONDS) // observa o linie moarta, de exemplu un hotspot oprit
            .build();

    private ReconnectPolicy policy = new ReconnectPolicy();
    /** Linia curenta. Raspunsurile venite pe o linie veche se ignora. */
    private WebSocket current;
    private final Runnable retry = this::open;

    public LiveSocket(Context context, Session session) {
        this.context = context.getApplicationContext();
        this.session = session;
    }

    /** Pornire de la zero: dupa login sau la pornirea aplicatiei, cu token. */
    public void connect() {
        main.removeCallbacks(retry);
        policy = new ReconnectPolicy();
        open();
    }

    /** La iesire sau la 401: linia se inchide si nu se mai reincearca. */
    public void disconnect() {
        policy.stop();
        main.removeCallbacks(retry);
        if (current != null) {
            current.close(1000, "logout");
            current = null;
        }
    }

    public void addListener(Consumer<SocketEvent> listener) {
        listeners.add(listener);
    }

    public void removeListener(Consumer<SocketEvent> listener) {
        listeners.remove(listener);
    }

    private void open() {
        String token = session.getToken();
        if (token == null) {
            return;
        }
        if (current != null) {
            current.cancel();
        }
        String url = ServerAddress.parse(session.getServerAddress()).webSocketUrl() + "?token=" + token;
        current = http.newWebSocket(new Request.Builder().url(url).build(), new Listener());
    }

    private class Listener extends WebSocketListener {

        @Override
        public void onOpen(WebSocket webSocket, Response response) {
            Log.i(TAG, "deschisa");
            main.post(() -> {
                if (webSocket == current) {
                    policy.onOpen();
                }
            });
        }

        @Override
        public void onMessage(WebSocket webSocket, String text) {
            SocketEvent event;
            try {
                event = gson.fromJson(text, SocketEvent.class);
            } catch (JsonParseException e) {
                return; // un mesaj pe care nu-l intelegem nu trebuie sa opreasca linia
            }
            if (event == null) {
                return;
            }
            main.post(() -> {
                if (webSocket != current) {
                    return;
                }
                // D60: notificare de sistem doar pentru evenimentele salvate.
                if (event.notificationId != null) {
                    NotificationHelper.show(context, event.message);
                }
                for (Consumer<SocketEvent> listener : listeners) {
                    listener.accept(event);
                }
            });
        }

        @Override
        public void onClosing(WebSocket webSocket, int code, String reason) {
            webSocket.close(1000, null); // serverul inchide: raspundem, ca sa ajungem in onClosed
        }

        @Override
        public void onClosed(WebSocket webSocket, int code, String reason) {
            Log.i(TAG, "inchisa: " + code + " " + reason);
            main.post(() -> lost(webSocket));
        }

        @Override
        public void onFailure(WebSocket webSocket, Throwable t, Response response) {
            Log.w(TAG, "cazuta: " + t + (response != null ? ", HTTP " + response.code() : ""));
            main.post(() -> lost(webSocket));
        }
    }

    /** Linia s-a rupt: numaram esecul si, daca mai avem voie, reincercam peste 3 secunde. */
    private void lost(WebSocket webSocket) {
        if (webSocket != current) {
            return;
        }
        current = null;
        policy.onFailure();
        Log.i(TAG, "reincerc: " + policy.shouldRetry());
        if (policy.shouldRetry()) {
            main.postDelayed(retry, ReconnectPolicy.DELAY_MS);
        }
    }
}
