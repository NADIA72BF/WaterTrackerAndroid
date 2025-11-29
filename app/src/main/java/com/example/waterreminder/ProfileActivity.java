package com.example.waterreminder;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.database.DataSnapshot;

/**
 * ProfileActivity allows users to view and update their profile.
 * Now uses Firebase instead of SQLite.
 */
public class ProfileActivity extends AppCompatActivity {

    // UI Components
    private EditText firstName, lastName, email, age, height, weight, dailyGoal;
    private RadioGroup genderRadioGroup;
    private RadioButton maleRadioButton, femaleRadioButton;
    private Button updateBtn, logoutBtn, backBtn;
    private ProgressBar loadingBar;

    // Helper classes
    private FirebaseHelper firebaseHelper;
    private String userId;
    private boolean isFirstTimeSetup = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        try {
            // Check if this is first time setup from signup
            isFirstTimeSetup = getIntent().getBooleanExtra("first_time_setup", false);

            // Initialize views
            initializeViews();

            // Initialize Firebase
            firebaseHelper = new FirebaseHelper();

            // Get userId from SharedPreferences
            SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
            userId = prefs.getString("user_id", "");

            // Check if userId is valid
            if (userId.isEmpty()) {
                Toast.makeText(this, "No user logged in. Please login again.",
                        Toast.LENGTH_LONG).show();
                navigateToLogin();
                return;
            }

            // Show welcome message for first-time users
            if (isFirstTimeSetup) {
                Toast.makeText(this, "Welcome! Please complete your profile to continue.",
                        Toast.LENGTH_LONG).show();
                updateBtn.setText("Complete Profile");
            }

            // Load profile
            loadUserProfile();

            // Setup buttons
            setupClickListeners();

        } catch (Exception e) {
            Toast.makeText(this, "Error initializing profile: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    /**
     * Initialize all UI components.
     */
    private void initializeViews() {
        firstName = findViewById(R.id.firstName);
        lastName = findViewById(R.id.lastName);
        email = findViewById(R.id.email);
        age = findViewById(R.id.age);
        height = findViewById(R.id.height);
        weight = findViewById(R.id.weight);
        dailyGoal = findViewById(R.id.dailyGoal);
        genderRadioGroup = findViewById(R.id.genderRadioGroup);
        maleRadioButton = findViewById(R.id.maleRadioButton);
        femaleRadioButton = findViewById(R.id.femaleRadioButton);
        updateBtn = findViewById(R.id.updateBtn);
        logoutBtn = findViewById(R.id.logoutBtn);
        backBtn = findViewById(R.id.backBtn);
        loadingBar = findViewById(R.id.loadingBar);

        // Check if all required views exist
        if (firstName == null || lastName == null || email == null ||
                updateBtn == null || logoutBtn == null || backBtn == null) {
            throw new RuntimeException("Missing required views in activity_profile.xml");
        }
    }

    /**
     * Setup all button click listeners.
     */
    private void setupClickListeners() {
        updateBtn.setOnClickListener(v -> updateProfile());
        logoutBtn.setOnClickListener(v -> showLogoutDialog());

        // For first-time setup, disable back button
        if (isFirstTimeSetup) {
            backBtn.setVisibility(View.GONE);
        } else {
            backBtn.setOnClickListener(v -> finish());
        }
    }

    /**
     * Loads user profile from Firebase.
     */
    private void loadUserProfile() {
        showLoading(true);

        firebaseHelper.getUserProfile(userId, new FirebaseHelper.DataCallback() {
            @Override
            public void onSuccess(Object data) {
                try {
                    showLoading(false);

                    if (data instanceof DataSnapshot) {
                        DataSnapshot snapshot = (DataSnapshot) data;

                        // Get values from Firebase with null checks
                        String firstNameStr = snapshot.child("firstName").getValue(String.class);
                        String lastNameStr = snapshot.child("lastName").getValue(String.class);
                        String emailStr = snapshot.child("email").getValue(String.class);
                        Long ageLong = snapshot.child("age").getValue(Long.class);
                        Double heightDbl = snapshot.child("height").getValue(Double.class);
                        Double weightDbl = snapshot.child("weight").getValue(Double.class);
                        Long goalLong = snapshot.child("dailyGoal").getValue(Long.class);
                        String genderStr = snapshot.child("gender").getValue(String.class);

                        // Set values in UI with null checks
                        if (firstNameStr != null && !firstNameStr.isEmpty()) {
                            firstName.setText(firstNameStr);
                        }
                        if (lastNameStr != null && !lastNameStr.isEmpty()) {
                            lastName.setText(lastNameStr);
                        }
                        if (emailStr != null && !emailStr.isEmpty()) {
                            email.setText(emailStr);
                        }

                        if (ageLong != null && ageLong > 0) {
                            age.setText(String.valueOf(ageLong));
                        }
                        if (heightDbl != null && heightDbl > 0) {
                            height.setText(String.valueOf(heightDbl.floatValue()));
                        }
                        if (weightDbl != null && weightDbl > 0) {
                            weight.setText(String.valueOf(weightDbl.floatValue()));
                        }
                        if (goalLong != null && goalLong > 0) {
                            dailyGoal.setText(String.valueOf(goalLong));
                        } else {
                            dailyGoal.setText("2000"); // Default
                        }

                        // Set gender
                        if (genderStr != null) {
                            if (genderStr.equalsIgnoreCase("Male")) {
                                maleRadioButton.setChecked(true);
                            } else if (genderStr.equalsIgnoreCase("Female")) {
                                femaleRadioButton.setChecked(true);
                            }
                        }
                    }
                } catch (Exception e) {
                    Toast.makeText(ProfileActivity.this,
                            "Error loading profile data: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                    e.printStackTrace();
                }
            }

            @Override
            public void onFailure(String error) {
                showLoading(false);
                Toast.makeText(ProfileActivity.this,
                        "Failed to load profile: " + error,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Validates and updates user profile.
     */
    private void updateProfile() {
        try {
            // Get values
            String firstNameStr = firstName.getText().toString().trim();
            String lastNameStr = lastName.getText().toString().trim();
            String emailStr = email.getText().toString().trim();
            String ageStr = age.getText().toString().trim();
            String heightStr = height.getText().toString().trim();
            String weightStr = weight.getText().toString().trim();
            String goalStr = dailyGoal.getText().toString().trim();

            // Validate required fields
            if (firstNameStr.isEmpty() || lastNameStr.isEmpty() || emailStr.isEmpty()) {
                Toast.makeText(this, "Please fill all required fields",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Validate email
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(emailStr).matches()) {
                Toast.makeText(this, "Please enter a valid email", Toast.LENGTH_SHORT).show();
                return;
            }

            // Parse numeric values with defaults
            int ageInt = parseIntOrDefault(ageStr, 0);
            float heightFlt = parseFloatOrDefault(heightStr, 0);
            float weightFlt = parseFloatOrDefault(weightStr, 0);
            int dailyGoalInt = parseIntOrDefault(goalStr, 2000);

            // Validate ranges
            if (ageInt < 0 || ageInt > 150) {
                Toast.makeText(this, "Please enter a valid age (0-150)",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (heightFlt < 0 || heightFlt > 300) {
                Toast.makeText(this, "Please enter a valid height in cm (0-300)",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (weightFlt < 0 || weightFlt > 500) {
                Toast.makeText(this, "Please enter a valid weight in kg (0-500)",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (dailyGoalInt < 500 || dailyGoalInt > 10000) {
                Toast.makeText(this, "Daily goal should be between 500-10000 ml",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            // Get gender
            int selectedGenderId = genderRadioGroup.getCheckedRadioButtonId();
            String genderStr = "";
            if (selectedGenderId == R.id.maleRadioButton) {
                genderStr = "Male";
            } else if (selectedGenderId == R.id.femaleRadioButton) {
                genderStr = "Female";
            }

            // Update in Firebase
            showLoading(true);

            firebaseHelper.updateUserProfile(userId, firstNameStr, lastNameStr, emailStr,
                    ageInt, heightFlt, weightFlt, genderStr, dailyGoalInt,
                    new FirebaseHelper.DataCallback() {
                        @Override
                        public void onSuccess(Object data) {
                            showLoading(false);
                            Toast.makeText(ProfileActivity.this,
                                    "Profile updated successfully!",
                                    Toast.LENGTH_SHORT).show();

                            // If first-time setup, navigate to MainActivity
                            if (isFirstTimeSetup) {
                                navigateToMain();
                            } else {
                                finish();
                            }
                        }

                        @Override
                        public void onFailure(String error) {
                            showLoading(false);
                            Toast.makeText(ProfileActivity.this,
                                    "Failed to update: " + error,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
        } catch (Exception e) {
            Toast.makeText(this, "Error updating profile: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
            e.printStackTrace();
        }
    }

    /**
     * Shows logout confirmation dialog.
     */
    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes", (dialog, which) -> logout())
                .setNegativeButton("No", null)
                .show();
    }

    /**
     * Logs out user and goes to login screen.
     */
    private void logout() {
        try {
            // Clear SharedPreferences
            SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
            prefs.edit().clear().apply();

            // Logout from Firebase
            if (firebaseHelper != null) {
                firebaseHelper.logoutUser();
            }

            // Go to login
            navigateToLogin();
        } catch (Exception e) {
            Toast.makeText(this, "Error during logout: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }

    /**
     * Navigate to MainActivity after completing profile setup.
     */
    private void navigateToMain() {
        Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Navigate to login activity.
     */
    private void navigateToLogin() {
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Shows or hides loading indicator.
     */
    private void showLoading(boolean show) {
        if (loadingBar != null) {
            loadingBar.setVisibility(show ? View.VISIBLE : View.GONE);
        }
        if (updateBtn != null) {
            updateBtn.setEnabled(!show);
        }
    }

    // Prevent back button during first-time setup
    @Override
    public void onBackPressed() {
        if (isFirstTimeSetup) {
            Toast.makeText(this, "Please complete your profile to continue",
                    Toast.LENGTH_SHORT).show();
        } else {
            super.onBackPressed();
        }
    }

    // Helper methods
    private int parseIntOrDefault(String value, int defaultValue) {
        try {
            if (value == null || value.isEmpty()) {
                return defaultValue;
            }
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private float parseFloatOrDefault(String value, float defaultValue) {
        try {
            if (value == null || value.isEmpty()) {
                return defaultValue;
            }
            return Float.parseFloat(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}