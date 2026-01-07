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
import com.google.firebase.firestore.Query;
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
        if (mAuth.getCurrentUser() == null) {
            Log.e(TAG, "No user logged in");
            return;
        }

        String currentUid = mAuth.getUid();
        Log.d(TAG, "Fetching reports for UID: " + currentUid);

        // Fetching without orderBy to avoid composite index requirement error
        db.collection("issues")
                .whereEqualTo("uid", currentUid)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Firestore error: ", error);
                        if (isAdded()) {
                            Toast.makeText(getContext(), "Error: " + error.getMessage(), Toast.LENGTH_LONG).show();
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
                        
                        // Sort manually by timestamp (descending)
                        Collections.sort(issueList, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                        
                        adapter.notifyDataSetChanged();
                        Log.d(TAG, "Fetched " + issueList.size() + " reports");
                    }
                });
    }
}