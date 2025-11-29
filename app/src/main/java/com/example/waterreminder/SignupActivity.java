package com.example.waterreminder;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;

/**
 * SignupActivity handles user registration with Firebase Authentication.
 * After signup, users are taken directly to ProfileActivity to complete their profile.
 */
public class SignupActivity extends AppCompatActivity {

    private TextInputEditText firstNameInput, lastNameInput, emailInput, passwordInput;
    private Button signupButton;
    private TextView loginLink;
    private ProgressBar loadingBar;
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        // Initialize Firebase
        firebaseHelper = new FirebaseHelper();

        // Initialize views
        firstNameInput = findViewById(R.id.firstName);
        lastNameInput = findViewById(R.id.lastName);
        emailInput = findViewById(R.id.email);
        passwordInput = findViewById(R.id.password);
        signupButton = findViewById(R.id.signupBtn);
        loginLink = findViewById(R.id.loginLink);
        loadingBar = findViewById(R.id.loadingBar);

        // Setup click listeners
        signupButton.setOnClickListener(v -> registerUser());
        loginLink.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    /**
     * Validates input and registers new user.
     */
    private void registerUser() {
        String firstName = firstNameInput.getText().toString().trim();
        String lastName = lastNameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        // Validate inputs
        if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Please enter a valid email address",
                    Toast.LENGTH_SHORT).show();
            emailInput.requestFocus();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters",
                    Toast.LENGTH_SHORT).show();
            passwordInput.requestFocus();
            return;
        }

        // Show loading
        showLoading(true);

        // Register with Firebase
        firebaseHelper.registerUser(firstName, lastName, email, password,
                new FirebaseHelper.AuthCallback() {
                    @Override
                    public void onSuccess(String userId) {
                        showLoading(false);
                        Toast.makeText(SignupActivity.this,
                                "Account created! Please complete your profile.",
                                Toast.LENGTH_LONG).show();

                        // Save userId to SharedPreferences
                        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
                        prefs.edit().putString("user_id", userId).apply();

                        // Navigate directly to ProfileActivity to complete profile
                        navigateToProfile();
                    }

                    @Override
                    public void onFailure(String error) {
                        showLoading(false);

                        // Show user-friendly error messages
                        String message = error;
                        if (error.contains("email address is already in use")) {
                            message = "Email already exists! Please login.";
                        } else if (error.contains("network error")) {
                            message = "Network error. Please check your connection.";
                        }

                        Toast.makeText(SignupActivity.this, "Registration failed: " + message,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    /**
     * Navigates to ProfileActivity to complete profile setup.
     */
    private void navigateToProfile() {
        Intent intent = new Intent(SignupActivity.this, ProfileActivity.class);
        // Add flag to indicate this is first time setup
        intent.putExtra("first_time_setup", true);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Shows or hides loading indicator.
     */
    private void showLoading(boolean show) {
        loadingBar.setVisibility(show ? View.VISIBLE : View.GONE);
        signupButton.setEnabled(!show);
    }
}