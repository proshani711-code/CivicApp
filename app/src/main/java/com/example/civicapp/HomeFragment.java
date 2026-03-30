package com.example.civicapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HomeFragment extends Fragment {

    private static final String TAG = "HomeFragment";

    private RecyclerView rvRecentActivity;
    private IssuesAdapter issuesAdapter;
    private List<Issue> issueList = new ArrayList<>();

    private TextView tvStatsReported, tvStatsResolved;

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_home, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        tvStatsReported = view.findViewById(R.id.tv_stats_reported);
        tvStatsResolved = view.findViewById(R.id.tv_stats_resolved);

        rvRecentActivity = view.findViewById(R.id.rv_recent_activity);
        rvRecentActivity.setLayoutManager(new LinearLayoutManager(getContext()));

        issuesAdapter = new IssuesAdapter(issueList);
        rvRecentActivity.setAdapter(issuesAdapter);

        MaterialButton btnReport = view.findViewById(R.id.btn_report_home);
        btnReport.setOnClickListener(v ->
                startActivity(new Intent(getActivity(), ReportIssueActivity.class))
        );

        fetchUserStats();
        fetchGlobalRecentIssues();

        return view;
    }

    private void fetchUserStats() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getUid();

        db.collection("issues")
                .whereEqualTo("uid", uid)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null) {
                        int reported = value.size();
                        int resolved = 0;
                        for (QueryDocumentSnapshot doc : value) {
                            String status = doc.getString("status");
                            if ("resolved".equalsIgnoreCase(status)) {
                                resolved++;
                            }
                        }
                        tvStatsReported.setText(String.valueOf(reported));
                        tvStatsResolved.setText(String.valueOf(resolved));
                    }
                });
    }

    private void fetchGlobalRecentIssues() {
        // Fetch ALL issues globally for the activity feed (no UID filter)
        db.collection("issues")
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        if (isAdded()) {
                            Toast.makeText(getContext(), "Error syncing global feed", Toast.LENGTH_SHORT).show();
                        }
                        return;
                    }

                    if (value != null) {
                        issueList.clear();
                        for (QueryDocumentSnapshot doc : value) {
                            Issue issue = doc.toObject(Issue.class);
                            if (issue != null) {
                                issue.setId(doc.getId());
                                issueList.add(issue);
                            }
                        }

                        // Sort by timestamp descending locally
                        Collections.sort(issueList, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));

                        // Show top 10 recent activities globally
                        if (issueList.size() > 10) {
                            issueList.subList(10, issueList.size()).clear();
                        }

                        issuesAdapter.notifyDataSetChanged();
                    }
                });
    }
}