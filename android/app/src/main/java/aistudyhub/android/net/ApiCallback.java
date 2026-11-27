package aistudyhub.android.net;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import com.google.gson.Gson;

import aistudyhub.android.App;
import aistudyhub.android.R;
import aistudyhub.android.net.dto.ErrorBody;
import aistudyhub.android.ui.LoginActivity;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Locul unic prin care trec raspunsurile (D61). Retrofit cheama metodele de aici pe firul
 * ecranului, deci aici avem voie sa atingem butoane si sa aratam Toast-uri.
 *
 * - 2xx: onSuccess(corpul);
 * - 401: sesiunea s-a terminat, deci golim token-ul si ducem omul la login
 *        (cu exceptia login-ului insusi, unde 401 inseamna doar "parola gresita", ca pe web);
 * - alt cod: mesajul serverului din {status, message};
 * - fara raspuns: "Serverul nu răspunde.";
 * - la final, mereu: onDone().
 */
public abstract class ApiCallback<T> implements Callback<T> {

    private static final Gson GSON = new Gson();

    private final Activity activity;

    protected ApiCallback(Activity activity) {
        this.activity = activity;
    }

    protected abstract void onSuccess(T body);

    /** Chemata mereu la final, de exemplu ca sa reactiveze un buton. */
    protected void onDone() {
    }

    @Override
    public final void onResponse(Call<T> call, Response<T> response) {
        if (gone()) {
            return;
        }
        try {
            if (response.isSuccessful()) {
                onSuccess(response.body());
            } else if (response.code() == 401 && !isLogin(call)) {
                sessionExpired(activity);
            } else {
                Toast.makeText(activity, messageOf(response), Toast.LENGTH_LONG).show();
            }
        } finally {
            onDone();
        }
    }

    @Override
    public final void onFailure(Call<T> call, Throwable t) {
        if (gone()) {
            return;
        }
        try {
            Toast.makeText(activity, R.string.server_unreachable, Toast.LENGTH_LONG).show();
        } finally {
            onDone();
        }
    }

    /** 401 oriunde: golim sesiunea, oprim WebSocket-ul si deschidem login-ul peste tot. */
    public static void sessionExpired(Activity activity) {
        App.get(activity).signOut();
        Intent intent = new Intent(activity, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
    }

    private boolean gone() {
        // Daca ecranul s-a inchis cat a fost curierul pe drum, raspunsul nu mai are unde ajunge.
        return activity.isFinishing() || activity.isDestroyed();
    }

    private static boolean isLogin(Call<?> call) {
        return call.request().url().encodedPath().endsWith("/auth/login");
    }

    private String messageOf(Response<T> response) {
        try (ResponseBody body = response.errorBody()) {
            if (body != null) {
                ErrorBody error = GSON.fromJson(body.charStream(), ErrorBody.class);
                if (error != null && error.message != null && !error.message.isEmpty()) {
                    return error.message;
                }
            }
        } catch (RuntimeException ignored) {
            // Corpul nu e JSON-ul nostru; cadem pe mesajul generic de mai jos.
        }
        return activity.getString(R.string.error_generic, response.code());
    }
}
