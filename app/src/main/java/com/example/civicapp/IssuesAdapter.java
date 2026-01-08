package com.example.civicapp;

import android.content.Intent;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;
import java.util.Map;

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
        holder.tvTitle.setText(issue.getTitle() != null ? issue.getTitle() : "Civic Issue");
        
        String timeAgo = (String) DateUtils.getRelativeTimeSpanString(issue.getTimestamp(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
        holder.tvSubtitle.setText(timeAgo + " • " + issue.getLocation());
        
        holder.tvStatus.setText(issue.getStatus());

        if ("resolved".equalsIgnoreCase(issue.getStatus())) {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_resolved);
            holder.tvStatus.setTextColor(holder.itemView.getContext().getColor(R.color.success_green));
        } else {
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_pending);
            holder.tvStatus.setTextColor(holder.itemView.getContext().getColor(R.color.accent_blue));
        }

        // Load Real Image from Firebase
        Map<String, Object> files = issue.getFiles();
        if (files != null && files.containsKey("images")) {
            Object imagesObj = files.get("images");
            if (imagesObj instanceof List) {
                List<String> images = (List<String>) imagesObj;
                if (!images.isEmpty()) {
                    Glide.with(holder.itemView.getContext())
                            .load(images.get(0))
                            .centerCrop()
                            .placeholder(R.drawable.civiclogo)
                            .into(holder.ivIcon);
                    holder.ivIcon.setPadding(0, 0, 0, 0);
                }
            }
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