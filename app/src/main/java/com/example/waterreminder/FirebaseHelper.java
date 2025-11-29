package com.example.waterreminder;

import android.util.Log;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import androidx.annotation.NonNull;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * FirebaseHelper manages all Firebase operations for the Water Reminder app.
 * Handles user authentication and data storage in Firebase Realtime Database.
 */
public class FirebaseHelper {

    private static final String TAG = "FirebaseHelper";

    // Firebase instances
    private FirebaseAuth auth;
    private DatabaseReference database;

    // Callback interfaces for async operations
    public interface AuthCallback {
        void onSuccess(String userId);
        void onFailure(String error);
    }

    public interface DataCallback {
        void onSuccess(Object data);
        void onFailure(String error);
    }

    public FirebaseHelper() {
        try {
            // Initialize Firebase Auth and Database
            auth = FirebaseAuth.getInstance();
            database = FirebaseDatabase.getInstance().getReference();

            Log.d(TAG, "FirebaseHelper initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Error initializing Firebase: " + e.getMessage(), e);
        }
    }

    // ============ AUTHENTICATION METHODS ============

    /**
     * Registers a new user with email and password.
     * Also creates user profile in database.
     */
    public void registerUser(String firstName, String lastName, String email,
                             String password, AuthCallback callback) {
        if (auth == null) {
            callback.onFailure("Firebase Auth not initialized");
            return;
        }

        auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null) {
                        FirebaseUser user = task.getResult().getUser();
                        if (user != null) {
                            String userId = user.getUid();

                            // Create user profile in database
                            Map<String, Object> userProfile = new HashMap<>();
                            userProfile.put("firstName", firstName);
                            userProfile.put("lastName", lastName);
                            userProfile.put("email", email);
                            userProfile.put("age", 0);
                            userProfile.put("height", 0.0);
                            userProfile.put("weight", 0.0);
                            userProfile.put("gender", "");
                            userProfile.put("dailyGoal", 2000);
                            userProfile.put("notificationTime1", "10:00");
                            userProfile.put("notificationTime2", "16:00");

                            database.child("users").child(userId).setValue(userProfile)
                                    .addOnSuccessListener(aVoid -> {
                                        Log.d(TAG, "User profile created successfully");
                                        callback.onSuccess(userId);
                                    })
                                    .addOnFailureListener(e -> {
                                        Log.e(TAG, "Failed to create user profile", e);
                                        callback.onFailure(e.getMessage());
                                    });
                        } else {
                            callback.onFailure("User object is null");
                        }
                    } else {
                        String error = task.getException() != null ?
                                task.getException().getMessage() : "Registration failed";
                        Log.e(TAG, "Registration failed: " + error);
                        callback.onFailure(error);
                    }
                });
    }

    /**
     * Logs in existing user with email and password.
     */
    public void loginUser(String email, String password, AuthCallback callback) {
        if (auth == null) {
            callback.onFailure("Firebase Auth not initialized");
            return;
        }

        auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && auth.getCurrentUser() != null) {
                        String userId = auth.getCurrentUser().getUid();
                        Log.d(TAG, "Login successful for user: " + userId);
                        callback.onSuccess(userId);
                    } else {
                        String error = task.getException() != null ?
                                task.getException().getMessage() : "Login failed";
                        Log.e(TAG, "Login failed: " + error);
                        callback.onFailure(error);
                    }
                });
    }

    /**
     * Logs out current user.
     */
    public void logoutUser() {
        if (auth != null) {
            auth.signOut();
            Log.d(TAG, "User logged out");
        }
    }

    /**
     * Gets current logged in user ID.
     */
    public String getCurrentUserId() {
        if (auth != null) {
            FirebaseUser user = auth.getCurrentUser();
            return user != null ? user.getUid() : null;
        }
        return null;
    }

    /**
     * Checks if user is currently logged in.
     */
    public boolean isUserLoggedIn() {
        return auth != null && auth.getCurrentUser() != null;
    }

    // ============ USER PROFILE METHODS ============

    /**
     * Gets user profile data from Firebase.
     */
    public void getUserProfile(String userId, DataCallback callback) {
        if (database == null) {
            callback.onFailure("Database not initialized");
            return;
        }

        if (userId == null || userId.isEmpty()) {
            callback.onFailure("User ID is empty");
            return;
        }

        Log.d(TAG, "Loading profile for user: " + userId);

        database.child("users").child(userId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            Log.d(TAG, "Profile loaded successfully");
                            callback.onSuccess(snapshot);
                        } else {
                            Log.w(TAG, "User profile not found");
                            callback.onFailure("User profile not found");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e(TAG, "Failed to load profile: " + error.getMessage());
                        callback.onFailure(error.getMessage());
                    }
                });
    }

    /**
     * Updates user profile information.
     */
    public void updateUserProfile(String userId, String firstName, String lastName,
                                  String email, int age, float height, float weight,
                                  String gender, int dailyGoal, DataCallback callback) {
        if (database == null) {
            callback.onFailure("Database not initialized");
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("firstName", firstName);
        updates.put("lastName", lastName);
        updates.put("email", email);
        updates.put("age", age);
        updates.put("height", height);
        updates.put("weight", weight);
        updates.put("gender", gender);
        updates.put("dailyGoal", dailyGoal);

        Log.d(TAG, "Updating profile for user: " + userId);

        database.child("users").child(userId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Profile updated successfully");
                    callback.onSuccess(true);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to update profile", e);
                    callback.onFailure(e.getMessage());
                });
    }

    /**
     * Updates notification times for user.
     */
    public void updateNotificationTimes(String userId, String time1, String time2,
                                        DataCallback callback) {
        if (database == null) {
            callback.onFailure("Database not initialized");
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("notificationTime1", time1);
        updates.put("notificationTime2", time2);

        database.child("users").child(userId).updateChildren(updates)
                .addOnSuccessListener(aVoid -> callback.onSuccess(true))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /**
     * Gets notification times for user.
     */
    public void getNotificationTimes(String userId, DataCallback callback) {
        if (database == null) {
            callback.onFailure("Database not initialized");
            return;
        }

        database.child("users").child(userId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            String time1 = snapshot.child("notificationTime1").getValue(String.class);
                            String time2 = snapshot.child("notificationTime2").getValue(String.class);

                            // Default values if not set
                            if (time1 == null) time1 = "10:00";
                            if (time2 == null) time2 = "16:00";

                            String[] times = {time1, time2};
                            callback.onSuccess(times);
                        } else {
                            callback.onFailure("User not found");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onFailure(error.getMessage());
                    }
                });
    }

    // ============ WATER INTAKE METHODS ============

    /**
     * Adds water intake record for specific date.
     */
    public void addWaterIntake(String userId, String date, int amount, DataCallback callback) {
        if (database == null) {
            callback.onFailure("Database not initialized");
            return;
        }

        // Get current total for the day
        database.child("waterIntake").child(userId).child(date)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        int currentTotal = 0;
                        if (snapshot.exists()) {
                            Long value = snapshot.getValue(Long.class);
                            if (value != null) {
                                currentTotal = value.intValue();
                            }
                        }

                        // Add new amount to current total
                        int newTotal = currentTotal + amount;

                        // Update database
                        database.child("waterIntake").child(userId).child(date).setValue(newTotal)
                                .addOnSuccessListener(aVoid -> callback.onSuccess(newTotal))
                                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onFailure(error.getMessage());
                    }
                });
    }

    /**
     * Gets total water intake for specific date.
     */
    public void getWaterIntake(String userId, String date, DataCallback callback) {
        if (database == null) {
            callback.onFailure("Database not initialized");
            return;
        }

        database.child("waterIntake").child(userId).child(date)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        int total = 0;
                        if (snapshot.exists()) {
                            Long value = snapshot.getValue(Long.class);
                            if (value != null) {
                                total = value.intValue();
                            }
                        }
                        callback.onSuccess(total);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onFailure(error.getMessage());
                    }
                });
    }

    /**
     * Resets water intake for specific date.
     */
    public void resetWaterIntake(String userId, String date, DataCallback callback) {
        if (database == null) {
            callback.onFailure("Database not initialized");
            return;
        }

        database.child("waterIntake").child(userId).child(date).setValue(0)
                .addOnSuccessListener(aVoid -> callback.onSuccess(true))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /**
     * Gets consumption history for user (all dates with their totals).
     */
    public void getConsumptionHistory(String userId, DataCallback callback) {
        if (database == null) {
            callback.onFailure("Database not initialized");
            return;
        }

        database.child("waterIntake").child(userId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        ArrayList<ConsumptionEntry> historyList = new ArrayList<>();

                        // Loop through all dates
                        for (DataSnapshot dateSnapshot : snapshot.getChildren()) {
                            String date = dateSnapshot.getKey();
                            Long amount = dateSnapshot.getValue(Long.class);

                            if (date != null && amount != null) {
                                historyList.add(new ConsumptionEntry(date, amount.intValue()));
                            }
                        }

                        // Sort by date (newest first)
                        historyList.sort((a, b) -> b.getDate().compareTo(a.getDate()));

                        callback.onSuccess(historyList);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onFailure(error.getMessage());
                    }
                });
    }

    /**
     * Gets today's date in yyyy-MM-dd format.
     */
    public String getTodayDate() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }
}