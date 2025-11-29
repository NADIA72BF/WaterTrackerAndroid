package com.example.waterreminder;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;

/**
 * NotificationReceiver handles alarm broadcasts and displays notifications.
 */
public class NotificationReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "water_reminder_channel";
    private static final int NOTIFICATION_ID = 1001;

    @Override
    public void onReceive(Context context, Intent intent) {
        // Create notification channel if needed
        createNotificationChannel(context);

        // Create notification
        showNotification(context);
    }

    /**
     * Creates notification channel for Android 8.0+
     */
    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager notificationManager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

            if (notificationManager != null) {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID,
                        "Water Reminder",
                        NotificationManager.IMPORTANCE_HIGH  // Changed to HIGH for better visibility
                );
                channel.setDescription("Reminders to drink water");
                channel.enableVibration(true);
                channel.enableLights(true);
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * Shows the water reminder notification
     */
    private void showNotification(Context context) {
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (notificationManager == null) return;

        // Create intent to open app when notification is tapped
        Intent notificationIntent = new Intent(context, MainActivity.class);
        notificationIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                notificationIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // Build notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)  // Using system icon
                .setContentTitle("💧 Time to drink water!")
                .setContentText("Stay hydrated! Drink a glass of water.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)  // Dismiss when tapped
                .setContentIntent(pendingIntent)
                .setVibrate(new long[]{0, 500, 200, 500})  // Vibration pattern
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);

        // Show notification
        notificationManager.notify(NOTIFICATION_ID, builder.build());
    }
}