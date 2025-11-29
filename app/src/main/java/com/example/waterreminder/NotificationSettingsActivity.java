package com.example.waterreminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Calendar;

/**
 * NotificationSettingsActivity allows users to customize their notification times.
 * Users can set two different times for daily water reminders.
 */
public class NotificationSettingsActivity extends AppCompatActivity {

    private TextView time1Text, time2Text;
    private Button time1Button, time2Button, saveButton;
    private ImageButton backButton;

    private String selectedTime1 = "10:00";
    private String selectedTime2 = "16:00";
    private String userId;

    private FirebaseHelper firebaseHelper;
    private static final String PREFS_NAME = "user_prefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_settings);

        // Initialize views
        time1Text = findViewById(R.id.time1Text);
        time2Text = findViewById(R.id.time2Text);
        time1Button = findViewById(R.id.time1Button);
        time2Button = findViewById(R.id.time2Button);
        saveButton = findViewById(R.id.saveButton);
        backButton = findViewById(R.id.backButton);

        // Initialize Firebase
        firebaseHelper = new FirebaseHelper();

        // Get userId
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        userId = prefs.getString("user_id", "");

        // Load current notification times
        loadNotificationTimes();

        // Setup click listeners
        setupClickListeners();
    }

    /**
     * Loads current notification times from Firebase.
     */
    private void loadNotificationTimes() {
        firebaseHelper.getNotificationTimes(userId, new FirebaseHelper.DataCallback() {
            @Override
            public void onSuccess(Object data) {
                if (data instanceof String[]) {
                    String[] times = (String[]) data;
                    selectedTime1 = times[0];
                    selectedTime2 = times[1];

                    // Update display
                    time1Text.setText(selectedTime1);
                    time2Text.setText(selectedTime2);
                }
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(NotificationSettingsActivity.this,
                        "Failed to load times: " + error, Toast.LENGTH_SHORT).show();

                // Use default times
                time1Text.setText(selectedTime1);
                time2Text.setText(selectedTime2);
            }
        });
    }

    /**
     * Setup all button click listeners.
     */
    private void setupClickListeners() {
        // First notification time picker
        time1Button.setOnClickListener(v -> showTimePicker(true));

        // Second notification time picker
        time2Button.setOnClickListener(v -> showTimePicker(false));

        // Save button
        saveButton.setOnClickListener(v -> saveNotificationTimes());

        // Back button
        backButton.setOnClickListener(v -> finish());
    }

    /**
     * Shows time picker dialog to select notification time.
     *
     * @param isFirstTime true for first notification, false for second
     */
    private void showTimePicker(boolean isFirstTime) {
        // Get current time or selected time
        String currentTime = isFirstTime ? selectedTime1 : selectedTime2;
        String[] timeParts = currentTime.split(":");
        int hour = Integer.parseInt(timeParts[0]);
        int minute = Integer.parseInt(timeParts[1]);

        // Create and show time picker dialog
        TimePickerDialog timePickerDialog = new TimePickerDialog(
                this,
                (view, selectedHour, selectedMinute) -> {
                    // Format time as HH:mm
                    String formattedTime = String.format("%02d:%02d", selectedHour, selectedMinute);

                    // Update the appropriate time
                    if (isFirstTime) {
                        selectedTime1 = formattedTime;
                        time1Text.setText(selectedTime1);
                    } else {
                        selectedTime2 = formattedTime;
                        time2Text.setText(selectedTime2);
                    }
                },
                hour,
                minute,
                true // 24-hour format
        );

        timePickerDialog.setTitle("Select Time");
        timePickerDialog.show();
    }

    /**
     * Saves notification times to Firebase and schedules new notifications.
     */
    private void saveNotificationTimes() {
        // Validate times are different
        if (selectedTime1.equals(selectedTime2)) {
            Toast.makeText(this, "Please select different times for each notification",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        // Save to Firebase
        firebaseHelper.updateNotificationTimes(userId, selectedTime1, selectedTime2,
                new FirebaseHelper.DataCallback() {
                    @Override
                    public void onSuccess(Object data) {
                        // Cancel old notifications
                        cancelNotifications();

                        // Schedule new notifications
                        scheduleNotifications();

                        Toast.makeText(NotificationSettingsActivity.this,
                                "Notification times updated!", Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onFailure(String error) {
                        Toast.makeText(NotificationSettingsActivity.this,
                                "Failed to save: " + error, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /**
     * Cancels existing scheduled notifications.
     */
    private void cancelNotifications() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        Intent intent = new Intent(this, NotificationReceiver.class);

        // Cancel both notification alarms
        PendingIntent pendingIntent1 = PendingIntent.getBroadcast(this, 0, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_NO_CREATE);
        PendingIntent pendingIntent2 = PendingIntent.getBroadcast(this, 1, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_NO_CREATE);

        if (pendingIntent1 != null) {
            alarmManager.cancel(pendingIntent1);
        }
        if (pendingIntent2 != null) {
            alarmManager.cancel(pendingIntent2);
        }
    }

    /**
     * Schedules notifications with the new times.
     */
    private void scheduleNotifications() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        Intent intent = new Intent(this, NotificationReceiver.class);

        // Parse first time
        String[] time1Parts = selectedTime1.split(":");
        int hour1 = Integer.parseInt(time1Parts[0]);
        int minute1 = Integer.parseInt(time1Parts[1]);

        // Parse second time
        String[] time2Parts = selectedTime2.split(":");
        int hour2 = Integer.parseInt(time2Parts[0]);
        int minute2 = Integer.parseInt(time2Parts[1]);

        // Schedule first notification
        Calendar calendar1 = Calendar.getInstance();
        calendar1.set(Calendar.HOUR_OF_DAY, hour1);
        calendar1.set(Calendar.MINUTE, minute1);
        calendar1.set(Calendar.SECOND, 0);

        // If time has passed today, schedule for tomorrow
        if (calendar1.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar1.add(Calendar.DAY_OF_MONTH, 1);
        }

        PendingIntent pendingIntent1 = PendingIntent.getBroadcast(this, 0, intent,
                PendingIntent.FLAG_IMMUTABLE);
        alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, calendar1.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY, pendingIntent1);

        // Schedule second notification
        Calendar calendar2 = Calendar.getInstance();
        calendar2.set(Calendar.HOUR_OF_DAY, hour2);
        calendar2.set(Calendar.MINUTE, minute2);
        calendar2.set(Calendar.SECOND, 0);

        // If time has passed today, schedule for tomorrow
        if (calendar2.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar2.add(Calendar.DAY_OF_MONTH, 1);
        }

        PendingIntent pendingIntent2 = PendingIntent.getBroadcast(this, 1, intent,
                PendingIntent.FLAG_IMMUTABLE);
        alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, calendar2.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY, pendingIntent2);
    }
}