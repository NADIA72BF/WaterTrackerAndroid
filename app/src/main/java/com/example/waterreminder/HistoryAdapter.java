package com.example.waterreminder;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * HistoryAdapter displays consumption history in a clear, visual format.
 * Shows date, consumption amount, progress bar, and percentage.
 */
public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    private List<ConsumptionEntry> consumptionHistory;
    private static final int DEFAULT_GOAL = 2000; // Default daily goal in ml

    public HistoryAdapter(List<ConsumptionEntry> consumptionHistory) {
        this.consumptionHistory = consumptionHistory;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ConsumptionEntry entry = consumptionHistory.get(position);
        int consumption = entry.getConsumption();

        // Format and display date
        String formattedDate = formatDate(entry.getDate());
        holder.dateTextView.setText(formattedDate);

        // Show day label (Today, Yesterday, etc.)
        holder.dayLabelTextView.setText(getDayLabel(entry.getDate()));

        // Display consumption amount
        holder.consumptionTextView.setText(consumption + " ml");

        // Calculate percentage
        int percentage = (consumption * 100) / DEFAULT_GOAL;
        holder.percentageTextView.setText(percentage + "%");

        // Set progress bar
        holder.progressBar.setMax(DEFAULT_GOAL);
        holder.progressBar.setProgress(consumption);

        // Color coding based on achievement
        if (consumption >= DEFAULT_GOAL) {
            // Goal achieved - Green
            holder.consumptionTextView.setTextColor(Color.parseColor("#4CAF50"));
            holder.percentageTextView.setTextColor(Color.parseColor("#4CAF50"));
            holder.statusTextView.setText("✓ Goal Reached");
            holder.statusTextView.setTextColor(Color.parseColor("#4CAF50"));
            holder.progressBar.getProgressDrawable().setColorFilter(
                    Color.parseColor("#4CAF50"),
                    android.graphics.PorterDuff.Mode.SRC_IN
            );
        } else if (consumption >= DEFAULT_GOAL * 0.7) {
            // 70-99% - Orange (Good effort)
            holder.consumptionTextView.setTextColor(Color.parseColor("#FF9800"));
            holder.percentageTextView.setTextColor(Color.parseColor("#FF9800"));
            holder.statusTextView.setText("○ Almost There");
            holder.statusTextView.setTextColor(Color.parseColor("#FF9800"));
            holder.progressBar.getProgressDrawable().setColorFilter(
                    Color.parseColor("#FF9800"),
                    android.graphics.PorterDuff.Mode.SRC_IN
            );
        } else if (consumption >= DEFAULT_GOAL * 0.4) {
            // 40-69% - Yellow (Needs improvement)
            holder.consumptionTextView.setTextColor(Color.parseColor("#FFC107"));
            holder.percentageTextView.setTextColor(Color.parseColor("#FFC107"));
            holder.statusTextView.setText("○ Keep Going");
            holder.statusTextView.setTextColor(Color.parseColor("#FFC107"));
            holder.progressBar.getProgressDrawable().setColorFilter(
                    Color.parseColor("#FFC107"),
                    android.graphics.PorterDuff.Mode.SRC_IN
            );
        } else {
            // Below 40% - Red (Low)
            holder.consumptionTextView.setTextColor(Color.parseColor("#F44336"));
            holder.percentageTextView.setTextColor(Color.parseColor("#F44336"));
            holder.statusTextView.setText("✗ Too Low");
            holder.statusTextView.setTextColor(Color.parseColor("#F44336"));
            holder.progressBar.getProgressDrawable().setColorFilter(
                    Color.parseColor("#F44336"),
                    android.graphics.PorterDuff.Mode.SRC_IN
            );
        }

        // Show remaining amount if goal not reached
        if (consumption < DEFAULT_GOAL) {
            int remaining = DEFAULT_GOAL - consumption;
            holder.remainingTextView.setText("Need " + remaining + " ml more");
            holder.remainingTextView.setVisibility(View.VISIBLE);
        } else {
            holder.remainingTextView.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return consumptionHistory.size();
    }

    /**
     * Updates the history list and refreshes the display.
     */
    public void updateHistory(List<ConsumptionEntry> newHistory) {
        this.consumptionHistory = newHistory;
        notifyDataSetChanged();
    }

    /**
     * Formats date from yyyy-MM-dd to a readable format.
     */
    private String formatDate(String dateString) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat outputFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            Date date = inputFormat.parse(dateString);

            if (date != null) {
                return outputFormat.format(date);
            }
        } catch (ParseException e) {
            e.printStackTrace();
        }
        return dateString;
    }

    /**
     * Gets day label (Today, Yesterday, or day of week).
     */
    private String getDayLabel(String dateString) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = sdf.parse(dateString);

            if (date == null) return "";

            Calendar entryCalendar = Calendar.getInstance();
            entryCalendar.setTime(date);

            Calendar today = Calendar.getInstance();
            Calendar yesterday = Calendar.getInstance();
            yesterday.add(Calendar.DAY_OF_YEAR, -1);

            // Check if it's today
            if (isSameDay(entryCalendar, today)) {
                return "Today";
            }
            // Check if it's yesterday
            else if (isSameDay(entryCalendar, yesterday)) {
                return "Yesterday";
            }
            // Return day of week
            else {
                SimpleDateFormat dayFormat = new SimpleDateFormat("EEEE", Locale.getDefault());
                return dayFormat.format(date);
            }
        } catch (ParseException e) {
            e.printStackTrace();
            return "";
        }
    }

    /**
     * Checks if two calendars represent the same day.
     */
    private boolean isSameDay(Calendar cal1, Calendar cal2) {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public TextView dayLabelTextView;
        public TextView dateTextView;
        public TextView consumptionTextView;
        public TextView percentageTextView;
        public TextView statusTextView;
        public TextView remainingTextView;
        public ProgressBar progressBar;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            dayLabelTextView = itemView.findViewById(R.id.dayLabelTextView);
            dateTextView = itemView.findViewById(R.id.dateTextView);
            consumptionTextView = itemView.findViewById(R.id.consumptionTextView);
            percentageTextView = itemView.findViewById(R.id.percentageTextView);
            statusTextView = itemView.findViewById(R.id.statusTextView);
            remainingTextView = itemView.findViewById(R.id.remainingTextView);
            progressBar = itemView.findViewById(R.id.progressBar);
        }
    }
}