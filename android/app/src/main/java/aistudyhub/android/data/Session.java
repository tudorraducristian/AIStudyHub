package aistudyhub.android.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Ce tine minte telefonul intre doua porniri: adresa serverului, token-ul si numele.
 * SharedPreferences e un mic fisier cheie-valoare, privat aplicatiei.
 */
public class Session {

    public static final String DEFAULT_SERVER = "192.168.137.1:8083";

    private static final String FILE = "aistudyhub";
    private static final String KEY_SERVER = "server";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_NAME = "displayName";
    private static final String KEY_ASKED = "notificationPermissionAsked";

    private final SharedPreferences prefs;

    public Session(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public String getServerAddress() {
        return prefs.getString(KEY_SERVER, DEFAULT_SERVER);
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public String getDisplayName() {
        return prefs.getString(KEY_NAME, "");
    }

    public boolean hasToken() {
        return getToken() != null;
    }

    public void save(String server, String token, String name) {
        prefs.edit()
                .putString(KEY_SERVER, server)
                .putString(KEY_TOKEN, token)
                .putString(KEY_NAME, name)
                .apply();
    }

    /** Permisiunea de notificari se cere o singura data (Task 3); nu se sterge la iesire. */
    public boolean wasNotificationPermissionAsked() {
        return prefs.getBoolean(KEY_ASKED, false);
    }

    public void setNotificationPermissionAsked() {
        prefs.edit().putBoolean(KEY_ASKED, true).apply();
    }

    /** Inainte de login, cand omul a scris alta adresa decat cea tinuta minte. */
    public void setServerAddress(String server) {
        prefs.edit().putString(KEY_SERVER, server).apply();
    }

    /** La iesire sau la 401: token-ul pleaca, adresa serverului ramane. */
    public void clearToken() {
        prefs.edit().remove(KEY_TOKEN).remove(KEY_NAME).apply();
    }
}
