package com.example.waterreminder;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

/**
 * HistoryActivity displays user's water consumption history with statistics.
 * Now includes summary stats and clearer visualization.
 */
public class HistoryActivity extends AppCompatActivity {

    private RecyclerView historyRecyclerView;
    private HistoryAdapter historyAdapter;
    private ProgressBar loadingBar;
    private LinearLayout emptyLayout;
    private TextView emptyText;
    private CardView summaryCard;
    private TextView totalDaysText, goalsMetText, avgConsumptionText;
    private ImageButton backButton;
    private FirebaseHelper firebaseHelper;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // Initialize views
        initializeViews();

        // Setup RecyclerView
        historyRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        historyAdapter = new HistoryAdapter(new ArrayList<>());
        historyRecyclerView.setAdapter(historyAdapter);

        // Initialize Firebase
        firebaseHelper = new FirebaseHelper();

        // Get userId from SharedPreferences
        SharedPreferences sharedPreferences = getSharedPreferences("user_prefs", MODE_PRIVATE);
        userId = sharedPreferences.getString("user_id", "");

        // Setup back button
        backButton.setOnClickListener(v -> finish());

        // Load history
        if (!userId.isEmpty()) {
            loadConsumptionHistory();
        } else {
            showEmpty("User not found");
        }
    }

    /**
     * Initialize all views.
     */
    private void initializeViews() {
        historyRecyclerView = findViewById(R.id.historyRecyclerView);
        loadingBar = findViewById(R.id.loadingBar);
        emptyLayout = findViewById(R.id.emptyLayout);
        emptyText = findViewById(R.id.emptyText);
        summaryCard = findViewById(R.id.summaryCard);
        totalDaysText = findViewById(R.id.totalDaysText);
        goalsMetText = findViewById(R.id.goalsMetText);
        avgConsumptionText = findViewById(R.id.avgConsumptionText);
        backButton = findViewById(R.id.backButton);
    }

    /**
     * Loads consumption history from Firebase.
     */
    private void loadConsumptionHistory() {
        // Show loading
        showLoading(true);

        firebaseHelper.getConsumptionHistory(userId, new FirebaseHelper.DataCallback() {
            @Override
            public void onSuccess(Object data) {
                showLoading(false);

                if (data instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<ConsumptionEntry> historyList = (List<ConsumptionEntry>) data;

                    if (historyList.isEmpty()) {
                        showEmpty("No consumption history yet");
                    } else {
                        showHistory(historyList);
                        calculateAndShowStats(historyList);
                    }
                }
            }

            @Override
            public void onFailure(String error) {
                showLoading(false);
                showEmpty("Failed to load history");
                Toast.makeText(HistoryActivity.this, "Error: " + error,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Shows loading state.
     */
    private void showLoading(boolean loading) {
        loadingBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        historyRecyclerView.setVisibility(View.GONE);
        emptyLayout.setVisibility(View.GONE);
        summaryCard.setVisibility(View.GONE);
    }

    /**
     * Shows empty state.
     */
    private void showEmpty(String message) {
        emptyText.setText(message);
        emptyLayout.setVisibility(View.VISIBLE);
        historyRecyclerView.setVisibility(View.GONE);
        summaryCard.setVisibility(View.GONE);
    }

    /**
     * Shows history list.
     */
    private void showHistory(List<ConsumptionEntry> historyList) {
        historyRecyclerView.setVisibility(View.VISIBLE);
        summaryCard.setVisibility(View.VISIBLE);
        emptyLayout.setVisibility(View.GONE);
        historyAdapter.updateHistory(historyList);
    }

    /**
     * Calculates and displays statistics.
     */
    private void calculateAndShowStats(List<ConsumptionEntry> historyList) {
        if (historyList.isEmpty()) return;

        int totalDays = historyList.size();
        int goalsMet = 0;
        int totalConsumption = 0;
        int goal = 2000; // Default goal

        // Calculate stats
        for (ConsumptionEntry entry : historyList) {
            int consumption = entry.getConsumption();
            totalConsumption += consumption;

            if (consumption >= goal) {
                goalsMet++;
            }
        }

        int avgConsumption = totalConsumption / totalDays;

        // Display stats
        totalDaysText.setText(String.valueOf(totalDays));
        goalsMetText.setText(String.valueOf(goalsMet));
        avgConsumptionText.setText(String.valueOf(avgConsumption));
    }
}