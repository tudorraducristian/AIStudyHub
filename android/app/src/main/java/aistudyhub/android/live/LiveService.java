package aistudyhub.android.live;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import aistudyhub.android.R;
import aistudyhub.android.ui.LoginActivity;

/**
 * Tine aplicatia "in prim-plan" cat omul e logat, ca Android sa nu-i inghete procesul.
 *
 * De la Android 14, o aplicatie iesita de pe ecran e inghetata dupa cateva secunde: firele ei
 * nu mai ruleaza, deci nici WebSocket-ul nu mai primeste nimic. Un serviciu in prim-plan e felul
 * in care o aplicatie spune "lucrez si in fundal", iar pretul e o notificare permanenta.
 *
 * Serviciul nu face nimic altceva: linia ramane in LiveSocket, tinut de App.
 */
public class LiveService extends Service {

    private static final String TAG = "LiveService";
    private static final String CHANNEL_ID = "aistudyhub_service";
    private static final int NOTIFICATION_ID = 1_000_000; // separat de notificarile de evenimente

    /** Din ecranele aplicatiei, cat omul e logat. Pornirea din fundal e interzisa de Android 12+. */
    public static void start(Context context) {
        try {
            ContextCompat.startForegroundService(context, new Intent(context, LiveService.class));
        } catch (IllegalStateException e) {
            // ForegroundServiceStartNotAllowedException: aplicatia nu era pe ecran; incercam la urmatorul ecran.
            Log.w(TAG, "serviciul nu a putut porni: " + e);
        }
    }

    public static void stop(Context context) {
        context.stopService(new Intent(context, LiveService.class));
    }

    public static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.service_channel_name), NotificationManager.IMPORTANCE_MIN);
        channel.enableVibration(false);
        channel.setSound(null, null);
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        PendingIntent open = PendingIntent.getActivity(this, 1, new Intent(this, LoginActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.service_text))
                .setContentIntent(open)
                .setOngoing(true)
                .setSilent(true)
                .build();
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                ? ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING : 0;
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type);
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
