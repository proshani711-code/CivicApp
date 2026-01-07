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

public class IssuesAdapter extends RecyclerView.Adapter<IssuesAdapter.IssueViewHolder> {

    private List<Issue> issueList;

    public IssuesAdapter(List<Issue> issueList) {
        this.issueList = issueList;
    }

    @NonNull
    @Override
    public IssueViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_issue_summary, parent, false);
        return new IssueViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull IssueViewHolder holder, int position) {
        Issue issue = issueList.get(position);
        holder.tvTitle.setText(issue.getTitle());
        holder.tvSubtitle.setText(issue.getLocation());
        holder.tvStatus.setText(issue.getStatus());

        if ("resolved".equalsIgnoreCase(issue.getStatus())) {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_resolved);
            holder.tvStatus.setTextColor(holder.itemView.getContext().getColor(R.color.success_green));
        } else {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_pending);
            holder.tvStatus.setTextColor(holder.itemView.getContext().getColor(R.color.accent_blue));
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), IssueDetailActivity.class);
            intent.putExtra("issueId", issue.getId());
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return issueList.size();
    }

    static class IssueViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvSubtitle, tvStatus;
        ImageView ivIcon;

        public IssueViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_issue_title);
            tvSubtitle = itemView.findViewById(R.id.tv_issue_subtitle);
            tvStatus = itemView.findViewById(R.id.tv_status);
            ivIcon = itemView.findViewById(R.id.iv_issue_type);
        }
    }
}