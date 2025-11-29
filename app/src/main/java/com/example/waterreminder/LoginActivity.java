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
 * LoginActivity handles user login with Firebase Authentication.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputEditText emailInput, passwordInput;
    private Button loginButton;
    private TextView signupLink;
    private ProgressBar loadingBar;
    private FirebaseHelper firebaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize Firebase
        firebaseHelper = new FirebaseHelper();

        // Check if user is already logged in
        if (firebaseHelper.isUserLoggedIn()) {
            String userId = firebaseHelper.getCurrentUserId();
            navigateToMain(userId);
            return;
        }

        // Initialize views
        emailInput = findViewById(R.id.email);
        passwordInput = findViewById(R.id.password);
        loginButton = findViewById(R.id.loginBtn);
        signupLink = findViewById(R.id.signupLink);
        loadingBar = findViewById(R.id.loadingBar);

        // Setup click listeners
        loginButton.setOnClickListener(v -> loginUser());
        signupLink.setOnClickListener(v -> {
            startActivity(new Intent(this, SignupActivity.class));
        });
    }

    /**
     * Validates input and logs in user.
     */
    private void loginUser() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        // Validate inputs
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter both email and password",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Please enter a valid email", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show loading
        showLoading(true);

        // Login with Firebase
        firebaseHelper.loginUser(email, password, new FirebaseHelper.AuthCallback() {
            @Override
            public void onSuccess(String userId) {
                showLoading(false);
                Toast.makeText(LoginActivity.this, "Login successful!",
                        Toast.LENGTH_SHORT).show();
                navigateToMain(userId);
            }

            @Override
            public void onFailure(String error) {
                showLoading(false);
                Toast.makeText(LoginActivity.this, "Login failed: " + error,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * Navigates to main activity and saves userId.
     */
    private void navigateToMain(String userId) {
        // Save userId to SharedPreferences
        SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        prefs.edit().putString("user_id", userId).apply();

        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Shows or hides loading indicator.
     */
    private void showLoading(boolean show) {
        loadingBar.setVisibility(show ? View.VISIBLE : View.GONE);
        loginButton.setEnabled(!show);
    }
}