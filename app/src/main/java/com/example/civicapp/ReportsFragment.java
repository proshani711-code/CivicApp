package com.example.civicapp;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ReportsFragment extends Fragment {

    private static final String TAG = "ReportsFragment";
    private RecyclerView rvReports;
    private IssuesAdapter adapter;
    private List<Issue> issueList;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_reports, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        
        rvReports = view.findViewById(R.id.rv_reports);
        issueList = new ArrayList<>();
        adapter = new IssuesAdapter(issueList);

        if (rvReports != null) {
            rvReports.setLayoutManager(new LinearLayoutManager(getContext()));
            rvReports.setAdapter(adapter);
        }

        fetchUserReports();

        return view;
    }

    private void fetchUserReports() {
        if (mAuth.getCurrentUser() == null) return;

        String currentUid = mAuth.getUid();

        db.collection("issues")
                .whereEqualTo("uid", currentUid)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        if (isAdded()) {
                            Toast.makeText(getContext(), "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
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
                        
                        // Sort by createdAt descending locally
                        Collections.sort(issueList, (a, b) -> {
                            String d1 = a.getFormattedCreatedAt();
                            String d2 = b.getFormattedCreatedAt();
                            if (d1 != null && d2 != null) return d2.compareTo(d1);
                            return 0;
                        });
                        
                        adapter.notifyDataSetChanged();
                    }
                });
    }
}