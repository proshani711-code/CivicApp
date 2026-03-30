package com.example.civicapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

public class ReportIssueActivity extends AppCompatActivity {

    private static final String TAG = "ReportIssueActivity";

    private ImageView ivPreview;
    private TextView tvMediaStatus, tvLocationStatus, tvVoiceStatus;
    private MaterialButton btnPlayVoice, btnRecordVoice, btnSubmit;
    private ProgressBar progressBar;
    private EditText etDescription;
    private Spinner spinnerCategory;

    private boolean isLocationDetected = false;
    private boolean isRecording = false;

    private Uri mediaUri = null;
    private Bitmap photoBitmap = null;
    private String audioPath = null;

    private double currentLat = 0;
    private double currentLng = 0;
    private String currentAreaName = "Unknown Area";

    private MediaRecorder recorder = null;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private FirebaseAuth mAuth;

    private final ActivityResultLauncher<String[]> requestPermissionsLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    permissions -> {
                        boolean allGranted = true;
                        for (Map.Entry<String, Boolean> entry : permissions.entrySet()) {
                            if (!entry.getValue()) {
                                allGranted = false;
                                break;
                            }
                        }
                        if (!allGranted) {
                            Toast.makeText(this, "Permissions are required for reporting", Toast.LENGTH_SHORT).show();
                        }
                    });

    private final ActivityResultLauncher<Intent> mediaLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            if (result.getData().getExtras() != null && result.getData().getExtras().get("data") != null) {
                                photoBitmap = (Bitmap) result.getData().getExtras().get("data");
                                ivPreview.setImageBitmap(photoBitmap);
                                tvMediaStatus.setText("Photo attached");
                                mediaUri = null;
                            } else if (result.getData().getData() != null) {
                                mediaUri = result.getData().getData();
                                ivPreview.setImageResource(android.R.drawable.presence_video_online);
                                tvMediaStatus.setText("Video attached");
                                photoBitmap = null;
                            }
                        }
                    });

    private final ActivityResultLauncher<Intent> locationPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            currentLat = result.getData().getDoubleExtra("lat", 0);
                            currentLng = result.getData().getDoubleExtra("lng", 0);
                            currentAreaName = result.getData().getStringExtra("areaName");
                            tvLocationStatus.setText(currentAreaName != null ? currentAreaName : "Location Selected");
                            isLocationDetected = true;
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_report_issue);

        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        mAuth = FirebaseAuth.getInstance();

        audioPath = getExternalCacheDir().getAbsolutePath() + "/civic_report_voice.3gp";

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        requestPermissions();
        initViews();
    }

    private void requestPermissions() {
        requestPermissionsLauncher.launch(new String[]{
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.ACCESS_FINE_LOCATION
        });
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) toolbar.setNavigationOnClickListener(v -> finish());

        ivPreview = findViewById(R.id.iv_preview);
        tvMediaStatus = findViewById(R.id.tv_media_status);
        tvLocationStatus = findViewById(R.id.tv_location_status);
        tvVoiceStatus = findViewById(R.id.tv_voice_status);
        btnPlayVoice = findViewById(R.id.btn_play_voice);
        btnRecordVoice = findViewById(R.id.btn_record_voice);
        btnSubmit = findViewById(R.id.btn_submit_report);
        progressBar = findViewById(R.id.progress_bar);
        etDescription = findViewById(R.id.et_description);
        spinnerCategory = findViewById(R.id.spinner_category);

        findViewById(R.id.btn_add_photo).setOnClickListener(v -> showMediaSelectionDialog());
        btnRecordVoice.setOnClickListener(v -> toggleVoiceRecording());
        btnPlayVoice.setOnClickListener(v -> playAudio());
        findViewById(R.id.btn_detect_location).setOnClickListener(v -> launchLocationPicker());
        btnSubmit.setOnClickListener(v -> handleSubmission());
    }

    private void showMediaSelectionDialog() {
        String[] items = {"Take Photo", "Record Video"};
        new AlertDialog.Builder(this).setItems(items, (d, i) -> {
            if (i == 0) mediaLauncher.launch(new Intent(MediaStore.ACTION_IMAGE_CAPTURE));
            else mediaLauncher.launch(new Intent(MediaStore.ACTION_VIDEO_CAPTURE));
        }).show();
    }

    private void toggleVoiceRecording() {
        if (!isRecording) startRecording();
        else stopRecording();
    }

    private void startRecording() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Microphone permission required", Toast.LENGTH_SHORT).show();
            return;
        }
        recorder = new MediaRecorder();
        recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
        recorder.setOutputFile(audioPath);
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
        try {
            recorder.prepare();
            recorder.start();
            isRecording = true;
            tvVoiceStatus.setVisibility(View.VISIBLE);
            tvVoiceStatus.setText("Recording...");
            btnRecordVoice.setText("Stop");
        } catch (IOException e) { Log.e(TAG, "Recording failed", e); }
    }

    private void stopRecording() {
        if (recorder != null) {
            try {
                recorder.stop();
                recorder.release();
            } catch (Exception e) {
                Log.e(TAG, "Stop failed", e);
            }
            recorder = null;
        }
        isRecording = false;
        btnRecordVoice.setText("Record Voice");
        tvVoiceStatus.setText("Voice recorded");
        btnPlayVoice.setVisibility(View.VISIBLE);
    }

    private void playAudio() {
        MediaPlayer player = new MediaPlayer();
        try {
            player.setDataSource(audioPath);
            player.prepare();
            player.start();
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void launchLocationPicker() {
        Intent intent = new Intent(this, LocationPickerActivity.class);
        locationPickerLauncher.launch(intent);
    }

    private void handleSubmission() {
        String description = etDescription.getText().toString().trim();

        if (!isValidDescription(description)) {
            Toast.makeText(this, "Please enter a valid issue description", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!isLocationDetected) {
            Toast.makeText(this, "Please select location", Toast.LENGTH_SHORT).show();
            return;
        }

        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Authentication required", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(false);

        // Security check: Check if user exists in Firestore
        String uid = mAuth.getUid();
        db.collection("users").document(uid).get().addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
            @Override
            public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                    startMediaUpload();
                } else {
                    handleError("Security Error: User profile not verified.");
                }
            }
        });
    }

    private boolean isValidDescription(String text) {
        if (text.length() < 10) return false;

        String lower = text.toLowerCase();
        List<String> spam = Arrays.asList("aaaaa", "test", "demo", "12345", "hello", "hi");
        for (String s : spam) {
            if (lower.contains(s)) return false;
        }

        // Check for repeated characters (e.g., "aaaaaaaaaa")
        return !Pattern.compile("(\\w)\\1{4,}").matcher(text).find();
    }

    private void startMediaUpload() {
        String reportId = UUID.randomUUID().toString();
        if (photoBitmap != null) {
            uploadImage(reportId);
        } else if (mediaUri != null) {
            uploadVideo(reportId);
        } else {
            uploadVoice(new ArrayList<>(), reportId);
        }
    }

    private void uploadImage(String reportId) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        photoBitmap.compress(Bitmap.CompressFormat.JPEG, 100, baos);
        StorageReference ref = storage.getReference().child("issues/images/" + reportId + ".jpg");
        ref.putBytes(baos.toByteArray()).addOnSuccessListener(taskSnapshot ->
            ref.getDownloadUrl().addOnSuccessListener(uri -> {
                List<String> images = new ArrayList<>();
                images.add(uri.toString());
                uploadVoice(images, reportId);
            })
        ).addOnFailureListener(e -> handleError("Image upload failed: " + e.getMessage()));
    }

    private void uploadVideo(String reportId) {
        StorageReference ref = storage.getReference().child("issues/media/" + reportId + ".mp4");
        ref.putFile(mediaUri).addOnSuccessListener(taskSnapshot ->
            ref.getDownloadUrl().addOnSuccessListener(uri -> {
                List<String> images = new ArrayList<>();
                images.add(uri.toString());
                uploadVoice(images, reportId);
            })
        ).addOnFailureListener(e -> handleError("Video upload failed: " + e.getMessage()));
    }

    private void uploadVoice(List<String> images, String reportId) {
        File voiceFile = new File(audioPath);
        if (btnPlayVoice.getVisibility() == View.VISIBLE && voiceFile.exists()) {
            StorageReference ref = storage.getReference().child("issues/voice/" + reportId + ".3gp");
            ref.putFile(Uri.fromFile(voiceFile)).addOnSuccessListener(taskSnapshot ->
                ref.getDownloadUrl().addOnSuccessListener(uri -> saveIssueData(images, uri.toString(), reportId))
            ).addOnFailureListener(e -> handleError("Voice upload failed: " + e.getMessage()));
        } else {
            saveIssueData(images, "", reportId);
        }
    }

    private void saveIssueData(List<String> images, String voiceUrl, String reportId) {
        String category = spinnerCategory.getSelectedItem().toString().toLowerCase();
        String priority = getPriorityForCategory(category);

        Map<String, Object> coords = new HashMap<>();
        coords.put("lat", currentLat);
        coords.put("lng", currentLng);

        Map<String, Object> files = new HashMap<>();
        files.put("images", images);
        files.put("voice", voiceUrl);
        files.put("documents", new ArrayList<>());

        // SLA Calculation
        int slaDays = 7;
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, slaDays);
        Timestamp slaEndDate = new Timestamp(cal.getTime());

        Map<String, Object> analysis = new HashMap<>();
        analysis.put("baseline", priority);
        analysis.put("textUrgency", priority);
        analysis.put("confidence", 0.95);
        analysis.put("reasoning", "Automatic classification based on category selection.");

        Map<String, Object> aiAnalysis = new HashMap<>();
        aiAnalysis.put("analysis", analysis);
        aiAnalysis.put("category", category);

        Map<String, Object> issue = new HashMap<>();
        issue.put("title", category.substring(0, 1).toUpperCase() + category.substring(1) + " report");
        issue.put("description", etDescription.getText().toString().trim());
        issue.put("category", category);
        issue.put("priority", priority);
        issue.put("location", currentAreaName);
        issue.put("coordinates", coords);
        issue.put("files", files);
        issue.put("aiAnalysis", aiAnalysis);
        issue.put("status", "pending");
        issue.put("slaDays", slaDays);
        issue.put("slaEndDate", slaEndDate);
        issue.put("slaStatus", "ON_TRACK");
        issue.put("agrees", new ArrayList<>());
        issue.put("disagrees", new ArrayList<>());
        issue.put("comments", new ArrayList<>());
        issue.put("verifications", 0);
        issue.put("uid", mAuth.getUid());
        issue.put("createdAt", FieldValue.serverTimestamp());
        issue.put("updatedAt", FieldValue.serverTimestamp());

        db.collection("issues").document(reportId).set(issue)
                .addOnSuccessListener(aVoid -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Issue reported successfully!", Toast.LENGTH_LONG).show();
                    finish();
                }).addOnFailureListener(e -> handleError("Final save failed: " + e.getMessage()));
    }

    private String getPriorityForCategory(String category) {
        switch (category) {
            case "pothole":
            case "water":
                return "HIGH";
            case "drainage":
            case "road":
                return "MEDIUM";
            default:
                return "LOW";
        }
    }

    private void handleError(String msg) {
        progressBar.setVisibility(View.GONE);
        btnSubmit.setEnabled(true);
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}