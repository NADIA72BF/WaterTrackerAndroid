package com.example.waterreminder;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

/**
 * AdviceActivity displays water-related health advice and tips.
 * Fetches advice from API and displays in a scrollable list.
 */
public class AdviceActivity extends AppCompatActivity {

    private RecyclerView adviceRecyclerView;
    private AdviceAdapter adviceAdapter;
    private ProgressBar loadingBar;
    private TextView errorText;
    private Button retryButton;
    private Button getMoreAdvicesBtn;
    private ImageButton backButton;
    private WaterApiHelper apiHelper;

    // URL for "Get more advices" button - UPDATE THIS WITH YOUR URL
    private static final String MORE_ADVICES_URL = "https://www.healthline.com/nutrition/7-health-benefits-of-water";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_advice);

        // Initialize views
        adviceRecyclerView = findViewById(R.id.adviceRecyclerView);
        loadingBar = findViewById(R.id.loadingBar);
        errorText = findViewById(R.id.errorText);
        retryButton = findViewById(R.id.retryButton);
        backButton = findViewById(R.id.backButton);
        getMoreAdvicesBtn = findViewById(R.id.getMoreAdvicesBtn);

        // Setup RecyclerView
        adviceRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        adviceAdapter = new AdviceAdapter(new ArrayList<>());
        adviceRecyclerView.setAdapter(adviceAdapter);

        // Initialize API helper
        apiHelper = new WaterApiHelper();

        // Setup buttons
        backButton.setOnClickListener(v -> finish());
        retryButton.setOnClickListener(v -> loadAdvice());

        // Setup "Get more advices" button
        getMoreAdvicesBtn.setOnClickListener(v -> openMoreAdvicesLink());

        // Load advice
        loadAdvice();
    }

    /**
     * Loads water advice from API.
     */
    private void loadAdvice() {
        // Show loading state
        loadingBar.setVisibility(View.VISIBLE);
        errorText.setVisibility(View.GONE);
        retryButton.setVisibility(View.GONE);
        adviceRecyclerView.setVisibility(View.GONE);

        // Fetch advice from API
        apiHelper.getWaterAdvice(new WaterApiHelper.ApiCallback() {
            @Override
            public void onSuccess(List<String> advice) {
                // Hide loading
                loadingBar.setVisibility(View.GONE);

                if (advice != null && !advice.isEmpty()) {
                    // Show advice list
                    adviceRecyclerView.setVisibility(View.VISIBLE);
                    adviceAdapter.updateAdvice(advice);
                } else {
                    // Show error
                    showError("No advice available");
                }
            }

            @Override
            public void onFailure(String error) {
                // Hide loading and show error
                loadingBar.setVisibility(View.GONE);
                showError("Failed to load advice: " + error);
            }
        });
    }

    /**
     * Opens the "Get more advices" link in browser.
     */
    private void openMoreAdvicesLink() {
        try {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(MORE_ADVICES_URL));
            startActivity(browserIntent);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open link", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Shows error message with retry option.
     */
    private void showError(String message) {
        errorText.setText(message);
        errorText.setVisibility(View.VISIBLE);
        retryButton.setVisibility(View.VISIBLE);
        adviceRecyclerView.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up API helper
        if (apiHelper != null) {
            apiHelper.shutdown();
        }
    }
}