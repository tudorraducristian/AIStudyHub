package aistudyhub.android;

import android.app.Application;
import android.content.Context;

import aistudyhub.android.data.Session;
import aistudyhub.android.live.LiveService;
import aistudyhub.android.live.LiveSocket;
import aistudyhub.android.live.NotificationHelper;
import aistudyhub.android.net.ApiClient;
import aistudyhub.android.net.ApiService;

/**
 * Obiectul aplicatiei: traieste cat traieste procesul, deci peste toate ecranele.
 * Tine lucrurile pe care ecranele le impart: sesiunea, curierul (ApiService) si linia live.
 */
public class App extends Application {

    private Session session;
    private ApiService api;
    private LiveSocket liveSocket;

    public static App get(Context context) {
        return (App) context.getApplicationContext();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        session = new Session(this);
        NotificationHelper.createChannel(this);
        LiveService.createChannel(this);
        liveSocket = new LiveSocket(this, session);
        if (session.hasToken()) {
            liveSocket.connect();
        }
    }

    public Session session() {
        return session;
    }

    public ApiService api() {
        if (api == null) {
            api = ApiClient.create(session);
        }
        return api;
    }

    public LiveSocket liveSocket() {
        return liveSocket;
    }

    /** Dupa ce se schimba adresa serverului: urmatoarea cerere construieste un client nou. */
    public void resetApi() {
        api = null;
    }

    /** Iesire sau 401: serviciul se opreste, linia live se inchide, token-ul pleaca, adresa ramane. */
    public void signOut() {
        LiveService.stop(this);
        liveSocket.disconnect();
        session.clearToken();
    }
}
