package com.example.civicapp;

import android.content.Intent;
import android.os.Bundle;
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

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class HomeFragment extends Fragment {

    private RecyclerView rvRecentActivity, rvNews;
    private IssuesAdapter issuesAdapter;
    private NewsAdapter newsAdapter;
    private List<Issue> issueList;
    private List<NewsResponse.Article> newsArticles;
    private TextView tvStatsReported, tvStatsResolved;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        
        tvStatsReported = view.findViewById(R.id.tv_stats_reported);
        tvStatsResolved = view.findViewById(R.id.tv_stats_resolved);

        // Setup Recent Activity
        rvRecentActivity = view.findViewById(R.id.rv_recent_activity);
        issueList = new ArrayList<>();
        issuesAdapter = new IssuesAdapter(issueList);
        rvRecentActivity.setLayoutManager(new LinearLayoutManager(getContext()));
        rvRecentActivity.setAdapter(issuesAdapter);

        // Setup News
        rvNews = view.findViewById(R.id.rv_news);
        newsArticles = new ArrayList<>();
        newsAdapter = new NewsAdapter(newsArticles);
        rvNews.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.VERTICAL, false));
        rvNews.setAdapter(newsAdapter);

        MaterialButton btnReport = view.findViewById(R.id.btn_report_home);
        btnReport.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), ReportIssueActivity.class));
        });

        fetchRecentIssues();
        fetchNews();
        fetchUserStats();

        return view;
    }

    private void fetchUserStats() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getUid();

        // Count total reports submitted by this user
        db.collection("issues")
                .whereEqualTo("uid", uid)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null) {
                        tvStatsReported.setText(String.valueOf(value.size()));
                    }
                });

        // Count resolved reports for this user
        db.collection("issues")
                .whereEqualTo("uid", uid)
                .whereEqualTo("status", "resolved")
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null) {
                        tvStatsResolved.setText(String.valueOf(value.size()));
                    }
                });
    }

    private void fetchRecentIssues() {
        db.collection("issues")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(5)
                .addSnapshotListener((value, error) -> {
                    if (error != null) return;
                    if (value != null) {
                        issueList.clear();
                        for (com.google.firebase.firestore.DocumentSnapshot doc : value.getDocuments()) {
                            Issue issue = doc.toObject(Issue.class);
                            if (issue != null) {
                                issue.setId(doc.getId());
                                issueList.add(issue);
                            }
                        }
                        issuesAdapter.notifyDataSetChanged();
                    }
                });
    }

    private void fetchNews() {
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://newsapi.org/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        NewsApiService service = retrofit.create(NewsApiService.class);
        // Using the new API key provided
        Call<NewsResponse> call = service.getTopHeadlines("in", "technology", "a77db488da8de2941560ab37a75b02a3");

        call.enqueue(new Callback<NewsResponse>() {
            @Override
            public void onResponse(Call<NewsResponse> call, Response<NewsResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    newsArticles.clear();
                    newsArticles.addAll(response.body().getArticles());
                    newsAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onFailure(Call<NewsResponse> call, Throwable t) {
                if (isAdded()) {
                    Toast.makeText(getContext(), "Failed to load news", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}