package com.example.civicapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private RecyclerView rvRecentActivity;
    private IssuesAdapter adapter;
    private List<Issue> issueList;
    private FirebaseFirestore db;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        db = FirebaseFirestore.getInstance();
        rvRecentActivity = view.findViewById(R.id.rv_recent_activity);
        issueList = new ArrayList<>();
        adapter = new IssuesAdapter(issueList);

        rvRecentActivity.setLayoutManager(new LinearLayoutManager(getContext()));
        rvRecentActivity.setAdapter(adapter);

        MaterialButton btnReport = view.findViewById(R.id.btn_report_home);
        btnReport.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), ReportIssueActivity.class));
        });

        fetchRecentIssues();

        return view;
    }

    private void fetchRecentIssues() {
        // Fetch last 5 issues ordered by timestamp for "Recent Activity"
        db.collection("issues")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(5)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Toast.makeText(getContext(), "Error loading activity", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (value != null) {
                        issueList.clear();
                        for (com.google.firebase.firestore.DocumentSnapshot doc : value.getDocuments()) {
                            Issue issue = doc.toObject(Issue.class);
                            if (issue != null) {
                                issue.setId(doc.getId());
                                issueList.add(issue);
                            }
                        }
                        adapter.notifyDataSetChanged();
                    }
                });
    }
}