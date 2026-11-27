package aistudyhub.android.net;

import java.util.concurrent.TimeUnit;

import aistudyhub.android.data.Session;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Construieste "curierul": Retrofit peste OkHttp, cu adresa din sesiune.
 * Interceptorul e ca un ghiseu prin care trece fiecare cerere: daca avem token, ii pune
 * header-ul Authorization, ca sa nu-l scriem de mana la fiecare metoda din ApiService.
 */
public final class ApiClient {

    private ApiClient() {
    }

    public static ApiService create(Session session) {
        OkHttpClient http = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(chain -> {
                    Request request = chain.request();
                    // Token-ul se citeste la fiecare cerere, deci dupa login nu trebuie refacut clientul.
                    String token = session.getToken();
                    if (token != null) {
                        request = request.newBuilder()
                                .header("Authorization", "Bearer " + token)
                                .build();
                    }
                    return chain.proceed(request);
                })
                .build();

        return new Retrofit.Builder()
                .baseUrl(ServerAddress.parse(session.getServerAddress()).apiBaseUrl())
                .client(http)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
    }
}
