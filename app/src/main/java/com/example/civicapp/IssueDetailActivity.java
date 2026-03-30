package com.example.civicapp;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public class IssueDetailActivity extends AppCompatActivity {

    private TextView tvTitle, tvLocation, tvDesc, tvTimeSubmitted, tvTimeReview, tvTimeResolved;
    private ImageView ivMedia, ivDotSubmitted, ivDotReview, ivDotResolved;
    private View line1, line2;
    private MaterialButton btnPlayVoice;
    private LinearLayout llResolutionSection, llResolutionList;
    private FirebaseFirestore db;
    private String issueId;
    private MediaPlayer mediaPlayer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_issue_detail);

        db = FirebaseFirestore.getInstance();
        issueId = getIntent().getStringExtra("issueId");

        View mainView = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        if (issueId != null) {
            fetchIssueDetails();
        } else {
            Toast.makeText(this, "Issue ID not found", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        tvTitle = findViewById(R.id.tv_detail_title);
        tvLocation = findViewById(R.id.tv_detail_location);
        tvDesc = findViewById(R.id.tv_detail_desc);
        tvTimeSubmitted = findViewById(R.id.tv_time_submitted);
        tvTimeReview = findViewById(R.id.tv_time_review);
        tvTimeResolved = findViewById(R.id.tv_time_resolved);
        ivMedia = findViewById(R.id.iv_detail_media);
        ivDotSubmitted = findViewById(R.id.iv_dot_submitted);
        ivDotReview = findViewById(R.id.iv_dot_review);
        ivDotResolved = findViewById(R.id.iv_dot_resolved);
        line1 = findViewById(R.id.line_1);
        line2 = findViewById(R.id.line_2);
        btnPlayVoice = findViewById(R.id.btn_play_detail_voice);

        llResolutionSection = findViewById(R.id.ll_resolution_docs_section);
        llResolutionList = findViewById(R.id.ll_resolution_docs_list);
    }

    private void fetchIssueDetails() {
        db.collection("issues").document(issueId).addSnapshotListener((snapshot, e) -> {
            if (e != null) {
                Toast.makeText(this, "Error fetching details", Toast.LENGTH_SHORT).show();
                return;
            }

            if (snapshot != null && snapshot.exists()) {
                Issue issue = snapshot.toObject(Issue.class);
                if (issue != null) {
                    displayDetails(issue);
                }
            }
        });
    }

    private void displayDetails(Issue issue) {
        tvTitle.setText(issue.getTitle());
        tvLocation.setText(issue.getLocation());
        tvDesc.setText(issue.getDescription());
        tvTimeSubmitted.setText(issue.getFormattedCreatedAt());

        // Update Timeline based on status
        updateTimeline(issue.getStatus(), issue.getFormattedUpdatedAt(), issue.getFormattedResolvedAt());

        // Load Media
        Map<String, Object> files = issue.getFiles();
        if (files != null) {
            Object imagesObj = files.get("images");
            if (imagesObj instanceof List) {
                List<String> images = (List<String>) imagesObj;
                if (!images.isEmpty()) {
                    Glide.with(this).load(images.get(0)).into(ivMedia);
                    ivMedia.setPadding(0, 0, 0, 0);
                }
            }

            Object voiceUrlObj = files.get("voice");
            if (voiceUrlObj instanceof String) {
                String voiceUrl = (String) voiceUrlObj;
                if (!voiceUrl.isEmpty()) {
                    btnPlayVoice.setVisibility(View.VISIBLE);
                    btnPlayVoice.setOnClickListener(v -> playVoice(voiceUrl));
                }
            }
        }

        // Display Resolution Documents and Proofs if Resolved
        if ("resolved".equalsIgnoreCase(issue.getStatus())) {
            llResolutionSection.setVisibility(View.VISIBLE);
            llResolutionList.removeAllViews();

            // Add Photos (resolutionProofs)
            List<String> proofs = issue.getResolutionProofs();
            if (proofs != null) {
                for (String proofUrl : proofs) {
                    ImageView imageView = new ImageView(this);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, 600);
                    lp.setMargins(0, 0, 0, 16);
                    imageView.setLayoutParams(lp);
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    Glide.with(this).load(proofUrl).into(imageView);
                    llResolutionList.addView(imageView);
                }
            }

            // Add PDF Documents
            if (files != null) {
                Object docsObj = files.get("documents");
                if (docsObj instanceof List) {
                    List<String> docs = (List<String>) docsObj;
                    for (String docUrl : docs) {
                        MaterialButton btnDoc = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        lp.setMargins(0, 0, 0, 8);
                        btnDoc.setLayoutParams(lp);
                        btnDoc.setText("View PDF Document");
                        btnDoc.setIcon(ContextCompat.getDrawable(this, android.R.drawable.ic_menu_save));
                        btnDoc.setOnClickListener(v -> {
                            Intent intent = new Intent(Intent.ACTION_VIEW);
                            intent.setDataAndType(Uri.parse(docUrl), "application/pdf");
                            intent.setFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
                            startActivity(Intent.createChooser(intent, "Open PDF"));
                        });
                        llResolutionList.addView(btnDoc);
                    }
                }
            }

            if (llResolutionList.getChildCount() == 0) {
                TextView tvNoProofs = new TextView(this);
                tvNoProofs.setText("No proofs uploaded yet.");
                tvNoProofs.setPadding(0, 8, 0, 8);
                llResolutionList.addView(tvNoProofs);
            }
        } else {
            llResolutionSection.setVisibility(View.GONE);
        }
    }

    private void updateTimeline(String status, String updatedAt, String resolvedAt) {
        int activeColor = ContextCompat.getColor(this, R.color.primary_blue);
        int successColor = ContextCompat.getColor(this, R.color.success_green);
        int inactiveColor = ContextCompat.getColor(this, R.color.text_hint_blue);

        // Stage 1: Submitted (Always Active)
        ivDotSubmitted.setImageTintList(ColorStateList.valueOf(successColor));

        if ("pending".equalsIgnoreCase(status)) {
            ivDotReview.setImageTintList(ColorStateList.valueOf(inactiveColor));
            ivDotResolved.setImageTintList(ColorStateList.valueOf(inactiveColor));
            line1.setBackgroundColor(ContextCompat.getColor(this, R.color.secondary_blue));
            line2.setBackgroundColor(ContextCompat.getColor(this, R.color.secondary_blue));
        } else if ("under review".equalsIgnoreCase(status) || "in progress".equalsIgnoreCase(status)) {
            ivDotReview.setImageTintList(ColorStateList.valueOf(activeColor));
            tvTimeReview.setText("Verified at " + updatedAt);
            line1.setBackgroundColor(activeColor);
            ivDotResolved.setImageTintList(ColorStateList.valueOf(inactiveColor));
            line2.setBackgroundColor(ContextCompat.getColor(this, R.color.secondary_blue));
        } else if ("resolved".equalsIgnoreCase(status)) {
            ivDotReview.setImageTintList(ColorStateList.valueOf(successColor));
            ivDotResolved.setImageTintList(ColorStateList.valueOf(successColor));
            tvTimeReview.setText("Verified");
            tvTimeResolved.setText("Resolved at " + resolvedAt);
            line1.setBackgroundColor(successColor);
            line2.setBackgroundColor(successColor);
        }
    }

    private void playVoice(String url) {
        if (mediaPlayer != null) {
            mediaPlayer.release();
        }
        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setDataSource(url);
            mediaPlayer.prepareAsync();
            mediaPlayer.setOnPreparedListener(mp -> {
                mp.start();
                Toast.makeText(this, "Playing audio report...", Toast.LENGTH_SHORT).show();
            });
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}