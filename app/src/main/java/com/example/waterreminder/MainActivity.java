package com.example.waterreminder;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.Manifest;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.firebase.database.DataSnapshot;
import java.util.Calendar;

/**
 * MainActivity - Main screen with water tracking using Firebase.
 */
public class MainActivity extends AppCompatActivity {

    // UI Components
    private TextView greeting, consumedAmount, goalAmount;
    private ProgressBar waterProgress, loadingBar;
    private Button add250ml, add500ml, resetBtn, profileBtn, historyBtn,
            adviceBtn, notificationBtn;

    // Data variables
    private int dailyGoal = 2000;
    private int currentConsumption = 0;
    private String userId;

    // Helper classes
    private FirebaseHelper firebaseHelper;

    // Constants
    private static final int NOTIFICATION_PERMISSION_CODE = 101;
    private static final String CHANNEL_ID = "water_reminder_channel";
    private static final String PREFS_NAME = "user_prefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize views
        initializeViews();

        // Initialize Firebase
        firebaseHelper = new FirebaseHelper();

        // Get userId
        userId = getUserId();

        // Load data
        loadUserData();
        loadWaterIntake();

        // Request notification permission
        requestNotificationPermission();

        // Setup notifications
        createNotificationChannel();

        // Schedule notifications from Firebase times
        scheduleNotificationsFromFirebase();

        // Setup click listeners
        setupClickListeners();
    }

    /**
     * Initialize all UI components.
     */
    private void initializeViews() {
        greeting = findViewById(R.id.greeting);
        consumedAmount = findViewById(R.id.consumedAmount);
        goalAmount = findViewById(R.id.goalAmount);
        waterProgress = findViewById(R.id.waterProgress);
        loadingBar = findViewById(R.id.loadingBar);
        add250ml = findViewById(R.id.add250ml);
        add500ml = findViewById(R.id.add500ml);
        resetBtn = findViewById(R.id.resetBtn);
        profileBtn = findViewById(R.id.profileBtn);
        historyBtn = findViewById(R.id.historyBtn);
        adviceBtn = findViewById(R.id.adviceBtn);
        notificationBtn = findViewById(R.id.notificationBtn);
    }

    /**
     * Gets userId from SharedPreferences.
     */
    private String getUserId() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String id = prefs.getString("user_id", "");

        // If no userId, go to login
        if (id.isEmpty()) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }

        return id;
    }

    /**
     * Setup all button click listeners.
     */
    private void setupClickListeners() {
        add250ml.setOnClickListener(v -> addWater(250));
        add500ml.setOnClickListener(v -> addWater(500));

        // Only set reset button listener if it exists
        if (resetBtn != null) {
            resetBtn.setOnClickListener(v -> showResetDialog());
        }

        profileBtn.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
            startActivity(intent);
        });

        historyBtn.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
            startActivity(intent);
        });

        adviceBtn.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AdviceActivity.class);
            startActivity(intent);
        });

        notificationBtn.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, NotificationSettingsActivity.class);
            startActivity(intent);
        });
    }

    /**
     * Request notification permission for Android 13+.
     */
    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        NOTIFICATION_PERMISSION_CODE);
            }
        }
    }

    /**
     * Creates notification channel for Android 8.0+.
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Water Reminder";
            String description = "Channel for water reminder notifications";
            int importance = NotificationManager.IMPORTANCE_DEFAULT;

            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * Schedules notifications based on times saved in Firebase.
     * Called automatically on app start.
     */
    private void scheduleNotificationsFromFirebase() {
        firebaseHelper.getNotificationTimes(userId, new FirebaseHelper.DataCallback() {
            @Override
            public void onSuccess(Object data) {
                if (data instanceof String[]) {
                    String[] times = (String[]) data;
                    scheduleNotifications(times[0], times[1]);
                }
            }

            @Override
            public void onFailure(String error) {
                // Use default times if Firebase fails
                scheduleNotifications("10:00", "16:00");
            }
        });
    }

    /**
     * Schedules daily notifications at specified times.
     * This is PUBLIC so NotificationSettingsActivity can call it.
     */
    public void scheduleNotifications(String time1, String time2) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(ALARM_SERVICE);
        if (alarmManager == null) {
            return;
        }

        // Check if we can schedule exact alarms on Android 12+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!alarmManager.canScheduleExactAlarms()) {
                Toast.makeText(this, "Please enable exact alarm permission in settings",
                        Toast.LENGTH_LONG).show();
                return;
            }
        }

        try {
            // Parse times
            String[] time1Parts = time1.split(":");
            int hour1 = Integer.parseInt(time1Parts[0]);
            int minute1 = Integer.parseInt(time1Parts[1]);

            String[] time2Parts = time2.split(":");
            int hour2 = Integer.parseInt(time2Parts[0]);
            int minute2 = Integer.parseInt(time2Parts[1]);

            // Schedule first notification
            Calendar calendar1 = Calendar.getInstance();
            calendar1.set(Calendar.HOUR_OF_DAY, hour1);
            calendar1.set(Calendar.MINUTE, minute1);
            calendar1.set(Calendar.SECOND, 0);
            calendar1.set(Calendar.MILLISECOND, 0);

            // If time has passed today, schedule for tomorrow
            if (calendar1.getTimeInMillis() <= System.currentTimeMillis()) {
                calendar1.add(Calendar.DAY_OF_MONTH, 1);
            }

            Intent intent1 = new Intent(this, NotificationReceiver.class);
            PendingIntent pendingIntent1 = PendingIntent.getBroadcast(
                    this,
                    100,  // Changed request code to avoid conflicts
                    intent1,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            // Use setInexactRepeating for better battery life
            alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar1.getTimeInMillis(),
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent1
            );

            // Schedule second notification
            Calendar calendar2 = Calendar.getInstance();
            calendar2.set(Calendar.HOUR_OF_DAY, hour2);
            calendar2.set(Calendar.MINUTE, minute2);
            calendar2.set(Calendar.SECOND, 0);
            calendar2.set(Calendar.MILLISECOND, 0);

            // If time has passed today, schedule for tomorrow
            if (calendar2.getTimeInMillis() <= System.currentTimeMillis()) {
                calendar2.add(Calendar.DAY_OF_MONTH, 1);
            }

            Intent intent2 = new Intent(this, NotificationReceiver.class);
            PendingIntent pendingIntent2 = PendingIntent.getBroadcast(
                    this,
                    200,  // Changed request code to avoid conflicts
                    intent2,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar2.getTimeInMillis(),
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent2
            );

        } catch (Exception e) {
            Toast.makeText(this, "Failed to schedule notifications", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserData();
        loadWaterIntake();
    }

    /**
     * Loads user profile data from Firebase.
     */
    private void loadUserData() {
        firebaseHelper.getUserProfile(userId, new FirebaseHelper.DataCallback() {
            @Override
            public void onSuccess(Object data) {
                if (data instanceof DataSnapshot) {
                    DataSnapshot snapshot = (DataSnapshot) data;
                    String firstName = snapshot.child("firstName").getValue(String.class);
                    Integer goal = snapshot.child("dailyGoal").getValue(Integer.class);

                    if (firstName != null) {
                        greeting.setText("Hello, " + firstName + "!");
                    }
                    if (goal != null) {
                        dailyGoal = goal;
                    }

                    updateUI();
                }
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(MainActivity.this, "Failed to load user data",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Loads today's water intake from Firebase.
     */
    private void loadWaterIntake() {
        String today = firebaseHelper.getTodayDate();

        firebaseHelper.getWaterIntake(userId, today, new FirebaseHelper.DataCallback() {
            @Override
            public void onSuccess(Object data) {
                if (data instanceof Integer) {
                    currentConsumption = (Integer) data;
                    updateUI();
                }
            }

            @Override
            public void onFailure(String error) {
                currentConsumption = 0;
                updateUI();
            }
        });
    }

    /**
     * Adds water intake amount to Firebase.
     */
    private void addWater(int amount) {
        String today = firebaseHelper.getTodayDate();

        firebaseHelper.addWaterIntake(userId, today, amount, new FirebaseHelper.DataCallback() {
            @Override
            public void onSuccess(Object data) {
                if (data instanceof Integer) {
                    currentConsumption = (Integer) data;
                    updateUI();

                    // Show congratulations if goal reached
                    if (currentConsumption >= dailyGoal) {
                        showGoalReachedDialog();
                    }
                }
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(MainActivity.this, "Failed to add water intake",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Shows dialog to confirm reset.
     */
    private void showResetDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Reset Today's Intake")
                .setMessage("Are you sure you want to reset today's water consumption?")
                .setPositiveButton("Yes", (dialog, which) -> resetWaterIntake())
                .setNegativeButton("No", null)
                .show();
    }

    /**
     * Resets today's water intake.
     */
    private void resetWaterIntake() {
        String today = firebaseHelper.getTodayDate();

        firebaseHelper.resetWaterIntake(userId, today, new FirebaseHelper.DataCallback() {
            @Override
            public void onSuccess(Object data) {
                currentConsumption = 0;
                updateUI();
                Toast.makeText(MainActivity.this, "Water intake reset",
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(String error) {
                Toast.makeText(MainActivity.this, "Reset failed",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Shows congratulations dialog when goal is reached.
     */
    private void showGoalReachedDialog() {
        new AlertDialog.Builder(this)
                .setTitle("🎉 Congratulations!")
                .setMessage("You've reached your daily water goal! Keep it up!")
                .setPositiveButton("OK", null)
                .show();
    }

    /**
     * Updates UI with current consumption and progress.
     */
    private void updateUI() {
        consumedAmount.setText("Today: " + currentConsumption + " ml");

        // Only update goalAmount if it exists
        if (goalAmount != null) {
            goalAmount.setText("Goal: " + dailyGoal + " ml");
        }

        waterProgress.setMax(dailyGoal);
        waterProgress.setProgress(currentConsumption);

        // Calculate percentage
        int percentage = (dailyGoal > 0) ? (currentConsumption * 100 / dailyGoal) : 0;

        // Change progress bar color when goal is reached
        if (percentage >= 100) {
            waterProgress.getProgressDrawable().setColorFilter(
                    getResources().getColor(android.R.color.holo_green_dark),
                    android.graphics.PorterDuff.Mode.SRC_IN);
        } else {
            // Reset to default color if not at goal
            waterProgress.getProgressDrawable().setColorFilter(
                    getResources().getColor(android.R.color.holo_blue_dark),
                    android.graphics.PorterDuff.Mode.SRC_IN);
        }
    }
}