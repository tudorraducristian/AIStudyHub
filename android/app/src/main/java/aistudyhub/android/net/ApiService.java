package aistudyhub.android.net;

import java.util.List;

import aistudyhub.android.net.dto.AttemptResult;
import aistudyhub.android.net.dto.Course;
import aistudyhub.android.net.dto.DocumentItem;
import aistudyhub.android.net.dto.LoginRequest;
import aistudyhub.android.net.dto.LoginResponse;
import aistudyhub.android.net.dto.NotificationItem;
import aistudyhub.android.net.dto.QuizDetail;
import aistudyhub.android.net.dto.QuizItem;
import aistudyhub.android.net.dto.SubmitAttemptRequest;
import aistudyhub.android.net.dto.Summary;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Cererile pe care le face telefonul. Retrofit scrie singur clasa din spatele interfetei.
 * Caile sint relative la baza ".../api/", deci fara "/" in fata.
 */
public interface ApiService {

    @POST("auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    @POST("auth/logout")
    Call<Void> logout();

    @GET("courses")
    Call<List<Course>> getCourses();

    @GET("documents")
    Call<List<DocumentItem>> getDocuments(@Query("courseId") Long courseId, @Query("status") String status);

    @GET("documents/{id}/summaries")
    Call<List<Summary>> getSummaries(@Path("id") long documentId);

    @GET("quizzes")
    Call<List<QuizItem>> getQuizzes(@Query("documentId") Long documentId);

    @GET("quizzes/{id}")
    Call<QuizDetail> getQuiz(@Path("id") long quizId);

    @POST("quizzes/{id}/attempts")
    Call<AttemptResult> submitAttempt(@Path("id") long quizId, @Body SubmitAttemptRequest request);

    @GET("notifications")
    Call<List<NotificationItem>> getNotifications(@Query("unread") Boolean unread);

    @PUT("notifications/{id}/read")
    Call<Void> markRead(@Path("id") long notificationId);
}
