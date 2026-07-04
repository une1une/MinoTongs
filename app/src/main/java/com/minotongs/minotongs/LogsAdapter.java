package com.minotongs.minotongs;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class LogsAdapter extends RecyclerView.Adapter<LogsAdapter.LogViewHolder> {
    private List<MatchSession> logs = new ArrayList<>();
    private final OnLogClickListener listener;

    public interface OnLogClickListener {
        void onLogClick(MatchSession session);
    }

    public LogsAdapter(OnLogClickListener listener) {
        this.listener = listener;
    }

    public void setLogs(List<MatchSession> logs) {
        this.logs = logs;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_log, parent, false);
        return new LogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        MatchSession session = logs.get(position);
        holder.tvDate.setText(session.date);
        holder.tvSummary.setText(session.playersSummary);
        holder.itemView.setOnClickListener(v -> listener.onLogClick(session));
    }

    @Override
    public int getItemCount() {
        return logs.size();
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate, tvSummary;

        public LogViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tv_log_date);
            tvSummary = itemView.findViewById(R.id.tv_log_summary);
        }
    }
}