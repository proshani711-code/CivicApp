package com.example.civicapp;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ReportsAdapter extends RecyclerView.Adapter<ReportsAdapter.ReportViewHolder> {

    private List<MockData.Report> reportList;

    public ReportsAdapter(List<MockData.Report> reportList) {
        this.reportList = reportList;
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_issue_summary, parent, false);
        return new ReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder, int position) {
        MockData.Report report = reportList.get(position);
        holder.tvTitle.setText(report.title);
        holder.tvSubtitle.setText(report.location);
        holder.tvStatus.setText(report.status);

        if ("Resolved".equals(report.status)) {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_resolved);
            holder.tvStatus.setTextColor(holder.itemView.getContext().getColor(R.color.success_green));
        } else {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_pending);
            holder.tvStatus.setTextColor(holder.itemView.getContext().getColor(R.color.accent_blue));
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), IssueDetailActivity.class);
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return reportList.size();
    }

    static class ReportViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSubtitle, tvStatus;
        ImageView ivIcon;

        public ReportViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_issue_title);
            tvSubtitle = itemView.findViewById(R.id.tv_issue_subtitle);
            tvStatus = itemView.findViewById(R.id.tv_status);
            ivIcon = itemView.findViewById(R.id.iv_issue_type);
        }
    }
}