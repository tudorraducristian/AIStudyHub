package aistudyhub.android.live;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.util.concurrent.atomic.AtomicInteger;

import aistudyhub.android.R;
import aistudyhub.android.ui.NotificationsActivity;

/**
 * Notificarile de sistem, cele din bara de sus a telefonului.
 * Un canal e un "sertar" de notificari, cu setarile lui: importanta, sunetul, vibratia.
 * Omul il poate opri separat din setarile aplicatiei.
 */
public final class NotificationHelper {

    public static final String CHANNEL_ID = "aistudyhub_live";
    private static final long[] VIBRATION = {0, 250, 150, 250};
    private static final AtomicInteger NEXT_ID = new AtomicInteger(1);

    private NotificationHelper() {
    }

    public static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                context.getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH);
        channel.enableVibration(true);
        channel.setVibrationPattern(VIBRATION);
        context.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    public static void show(Context context, String message) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return; // fara permisiune nu aratam nimic; lista "Notificari" le are oricum
        }
        Intent open = new Intent(context, NotificationsActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent tap = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVibrate(VIBRATION)
                .setContentIntent(tap)
                .setAutoCancel(true);
        NotificationManagerCompat.from(context).notify(NEXT_ID.getAndIncrement(), builder.build());
    }
}
