package com.example.waterreminder;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

/**
 * AdviceAdapter displays water advice items in a RecyclerView.
 */
public class AdviceAdapter extends RecyclerView.Adapter<AdviceAdapter.ViewHolder> {

    private List<String> adviceList;

    public AdviceAdapter(List<String> adviceList) {
        this.adviceList = adviceList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_advice, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String advice = adviceList.get(position);
        holder.adviceText.setText(advice);
        holder.numberText.setText(String.valueOf(position + 1));
    }

    @Override
    public int getItemCount() {
        return adviceList.size();
    }

    /**
     * Updates the advice list and refreshes the display.
     */
    public void updateAdvice(List<String> newAdvice) {
        this.adviceList = newAdvice;
        notifyDataSetChanged();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView adviceText;
        TextView numberText;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            adviceText = itemView.findViewById(R.id.adviceText);
            numberText = itemView.findViewById(R.id.numberText);
        }
    }
}