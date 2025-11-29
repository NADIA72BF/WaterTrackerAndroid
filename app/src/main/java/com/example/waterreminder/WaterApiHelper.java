package com.example.waterreminder;

import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * WaterApiHelper fetches water-related health advice from an API.
 * Uses a health API to get tips about hydration and water consumption.
 */
public class WaterApiHelper {

    // Callback interface for async API calls
    public interface ApiCallback {
        void onSuccess(List<String> advice);
        void onFailure(String error);
    }

    private ExecutorService executor;
    private Handler mainHandler;

    public WaterApiHelper() {
        executor = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Fetches water health advice from API.
     * Since we don't have a specific water advice API, we'll use a health tips API
     * or create our own advice list.
     */
    public void getWaterAdvice(ApiCallback callback) {
        executor.execute(() -> {
            try {
                // For this example, I'll provide built-in advice
                // In production, you would call a real API here
                List<String> adviceList = getBuiltInAdvice();

                // Uncomment below to use a real API instead
                // List<String> adviceList = fetchFromApi();

                mainHandler.post(() -> callback.onSuccess(adviceList));

            } catch (Exception e) {
                mainHandler.post(() -> callback.onFailure(e.getMessage()));
            }
        });
    }

    /**
     * Built-in water advice (used when API is unavailable).
     * This ensures the app always has advice to show.
     */
    private List<String> getBuiltInAdvice() {
        List<String> advice = new ArrayList<>();

        advice.add("💧 Drink water first thing in the morning to kickstart your metabolism.");
        advice.add("🏃 Drink water before, during, and after exercise to stay hydrated.");
        advice.add("🍽️ Have a glass of water before each meal to aid digestion.");
        advice.add("⏰ Set reminders throughout the day to drink water regularly.");
        advice.add("🥤 Carry a reusable water bottle with you wherever you go.");
        advice.add("🌡️ Drink more water in hot weather or when you're sick.");
        advice.add("☕ For every cup of coffee, drink an extra glass of water.");
        advice.add("🎨 Add flavor to your water with lemon, cucumber, or mint.");
        advice.add("📊 Track your water intake to ensure you meet your daily goal.");
        advice.add("😴 Drink water when you feel tired - dehydration causes fatigue.");
        advice.add("🧠 Staying hydrated improves concentration and mental performance.");
        advice.add("💪 Proper hydration helps prevent muscle cramps and joint pain.");
        advice.add("🌊 Your body is 60% water - keep it replenished!");
        advice.add("🍉 Eat water-rich foods like watermelon, cucumber, and oranges.");
        advice.add("⚠️ Dark urine means you need more water - aim for light yellow.");
        advice.add("🏥 Drinking water helps flush toxins from your body.");
        advice.add("❄️ Room temperature water is absorbed faster than cold water.");
        advice.add("🎯 Calculate your needs: Drink 30-35ml per kg of body weight daily.");
        advice.add("🚫 Don't wait until you're thirsty - thirst means you're already dehydrated.");
        advice.add("💆 Proper hydration improves skin health and reduces headaches.");

        return advice;
    }

    /**
     * Example of fetching from a real API (commented out - uncomment to use).
     * You can use any health API that provides hydration tips.
     */
    private List<String> fetchFromApi() throws Exception {
        List<String> adviceList = new ArrayList<>();

        // Example API endpoint (replace with real API)
        String apiUrl = "https://health-tips-api.herokuapp.com/api/tips/hydration";

        URL url = new URL(apiUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);

        int responseCode = connection.getResponseCode();

        if (responseCode == HttpURLConnection.HTTP_OK) {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream())
            );

            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            // Parse JSON response
            JSONObject jsonResponse = new JSONObject(response.toString());
            JSONArray tipsArray = jsonResponse.getJSONArray("tips");

            for (int i = 0; i < tipsArray.length(); i++) {
                adviceList.add(tipsArray.getString(i));
            }
        } else {
            throw new Exception("API request failed with code: " + responseCode);
        }

        connection.disconnect();
        return adviceList;
    }

    /**
     * Clean up executor when done.
     */
    public void shutdown() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }
}