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

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;

public class ReportIssueActivity extends AppCompatActivity {

    private static final String TAG = "ReportIssueActivity";
    private ImageView ivPreview;
    private TextView tvMediaStatus, tvLocationStatus, tvVoiceStatus;
    private MaterialButton btnPlayVoice, btnRecordVoice, btnSubmit;
    private ProgressBar progressBar;
    private EditText etDescription;
    
    private boolean isLocationDetected = false;
    private boolean isRecording = false;
    private Uri mediaUri = null;
    private Bitmap photoBitmap = null;
    private String audioPath = null;
    
    private double currentLat = 18.5590; 
    private double currentLng = 73.8050;
    private String currentAreaName = "Unknown Area";
    
    private MediaRecorder recorder = null;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private FirebaseAuth mAuth;

    private final ActivityResultLauncher<String[]> requestPermissionsLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            permissions -> {
                boolean allGranted = true;
                for (boolean granted : permissions.values()) {
                    if (!granted) allGranted = false;
                }
                if (!allGranted) {
                    Toast.makeText(this, "Permissions are required for reporting", Toast.LENGTH_SHORT).show();
                }
            }
    );

    private final ActivityResultLauncher<Intent> mediaLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Bundle extras = result.getData().getExtras();
                    if (extras != null && extras.get("data") != null) {
                        photoBitmap = (Bitmap) extras.get("data");
                        ivPreview.setImageBitmap(photoBitmap);
                        ivPreview.setPadding(0, 0, 0, 0);
                        tvMediaStatus.setText("Photo attached");
                        mediaUri = null;
                    } else if (result.getData().getData() != null) {
                        mediaUri = result.getData().getData();
                        ivPreview.setImageResource(android.R.drawable.presence_video_online);
                        ivPreview.setPadding(32, 32, 32, 32);
                        tvMediaStatus.setText("Video attached");
                        photoBitmap = null;
                    }
                }
            }
    );

    private final ActivityResultLauncher<Intent> locationPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    currentLat = result.getData().getDoubleExtra("lat", currentLat);
                    currentLng = result.getData().getDoubleExtra("lng", currentLng);
                    currentAreaName = result.getData().getStringExtra("areaName");
                    
                    tvLocationStatus.setText(currentAreaName + " (" + String.format(Locale.US, "%.4f, %.4f", currentLat, currentLng) + ")");
                    isLocationDetected = true;
                    ImageView icon = findViewById(R.id.iv_location_icon);
                    if (icon != null) icon.setImageResource(android.R.drawable.checkbox_on_background);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_report_issue);

        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        mAuth = FirebaseAuth.getInstance();

        audioPath = getExternalCacheDir().getAbsolutePath() + "/civic_report_voice.3gp";
        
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
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        ivPreview = findViewById(R.id.iv_preview);
        tvMediaStatus = findViewById(R.id.tv_media_status);
        tvLocationStatus = findViewById(R.id.tv_location_status);
        tvVoiceStatus = findViewById(R.id.tv_voice_status);
        btnPlayVoice = findViewById(R.id.btn_play_voice);
        btnRecordVoice = findViewById(R.id.btn_record_voice);
        btnSubmit = findViewById(R.id.btn_submit_report);
        progressBar = findViewById(R.id.progress_bar);
        etDescription = findViewById(R.id.et_description);

        findViewById(R.id.btn_add_photo).setOnClickListener(v -> showMediaSelectionDialog());
        btnRecordVoice.setOnClickListener(v -> toggleVoiceRecording());
        btnPlayVoice.setOnClickListener(v -> playAudio());
        findViewById(R.id.btn_detect_location).setOnClickListener(v -> launchLocationPicker());
        btnSubmit.setOnClickListener(v -> startSubmission());
    }

    private void launchLocationPicker() {
        Intent intent = new Intent(this, LocationPickerActivity.class);
        locationPickerLauncher.launch(intent);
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
            if (tvVoiceStatus != null) {
                tvVoiceStatus.setVisibility(View.VISIBLE);
                tvVoiceStatus.setText("Recording...");
            }
            if (btnRecordVoice != null) btnRecordVoice.setText("Stop");
        } catch (IOException e) { 
            Log.e(TAG, "Recording failed", e);
        }
    }

    private void stopRecording() {
        if (recorder != null) {
            try {
                recorder.stop();
            } catch (RuntimeException e) {
                Log.e(TAG, "Stop failed", e);
            }
            recorder.release();
            recorder = null;
        }
        isRecording = false;
        if (btnRecordVoice != null) btnRecordVoice.setText("Record Voice");
        if (tvVoiceStatus != null) tvVoiceStatus.setText("Voice recorded");
        if (btnPlayVoice != null) btnPlayVoice.setVisibility(View.VISIBLE);
    }

    private void playAudio() {
        MediaPlayer player = new MediaPlayer();
        try {
            player.setDataSource(audioPath);
            player.prepare();
            player.start();
            player.setOnCompletionListener(MediaPlayer::release);
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void startSubmission() {
        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_LONG).show();
            return;
        }

        if (!isLocationDetected) {
            Toast.makeText(this, "Please select location first", Toast.LENGTH_SHORT).show();
            return;
        }

        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(false);

        String issueId = UUID.randomUUID().toString();
        
        if (photoBitmap != null) {
            uploadBitmap(photoBitmap, issueId);
        } else if (mediaUri != null) {
            uploadFile(mediaUri, issueId);
        } else {
            uploadVoiceIfAvailable(new ArrayList<>(), issueId);
        }
    }

    private void uploadBitmap(Bitmap bitmap, String issueId) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, baos);
        byte[] data = baos.toByteArray();
        StorageReference ref = storage.getReference().child("issues/images/" + issueId + ".jpg");
        ref.putBytes(data).addOnSuccessListener(taskSnapshot -> 
            ref.getDownloadUrl().addOnSuccessListener(uri -> {
                ArrayList<String> images = new ArrayList<>();
                images.add(uri.toString());
                uploadVoiceIfAvailable(images, issueId);
            })
        ).addOnFailureListener(e -> handleError("Image Upload Failed: " + e.getMessage()));
    }

    private void uploadFile(Uri uri, String issueId) {
        StorageReference ref = storage.getReference().child("issues/media/" + issueId);
        ref.putFile(uri).addOnSuccessListener(taskSnapshot -> 
            ref.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                ArrayList<String> images = new ArrayList<>();
                images.add(downloadUri.toString());
                uploadVoiceIfAvailable(images, issueId);
            })
        ).addOnFailureListener(e -> handleError("Media Upload Failed: " + e.getMessage()));
    }

    private void uploadVoiceIfAvailable(ArrayList<String> images, String issueId) {
        File voiceFile = new File(audioPath);
        if (voiceFile.exists() && voiceFile.length() > 0 && btnPlayVoice.getVisibility() == View.VISIBLE) {
            StorageReference ref = storage.getReference().child("issues/voice/" + issueId + ".3gp");
            ref.putFile(Uri.fromFile(voiceFile)).addOnSuccessListener(taskSnapshot -> 
                ref.getDownloadUrl().addOnSuccessListener(voiceUri -> saveIssueToFirestore(images, voiceUri.toString(), issueId))
            ).addOnFailureListener(e -> handleError("Voice Upload Failed: " + e.getMessage()));
        } else {
            saveIssueToFirestore(images, "", issueId);
        }
    }

    private void saveIssueToFirestore(ArrayList<String> images, String voiceUrl, String issueId) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        String now = sdf.format(new Date());

        Map<String, Object> issue = new HashMap<>();
        issue.put("uid", mAuth.getUid());
        issue.put("title", currentAreaName);
        issue.put("description", etDescription.getText().toString());
        issue.put("location", currentAreaName);
        issue.put("status", "pending");
        issue.put("priority", "medium");
        issue.put("createdAt", now);
        issue.put("updatedAt", now);
        issue.put("resolvedAt", "");
        issue.put("resolutionRemarks", "");
        issue.put("isValid", true);
        issue.put("verifications", 0);
        issue.put("timestamp", System.currentTimeMillis());
        
        Map<String, Object> coords = new HashMap<>();
        coords.put("lat", currentLat);
        coords.put("lng", currentLng);
        issue.put("coordinates", coords);

        Map<String, Object> files = new HashMap<>();
        files.put("images", images);
        files.put("voice", voiceUrl);
        issue.put("files", files);

        issue.put("agrees", new ArrayList<String>());
        issue.put("disagrees", new ArrayList<String>());
        issue.put("comments", new ArrayList<Map<String, Object>>());
        
        Map<String, Object> aiAnalysis = new HashMap<>();
        aiAnalysis.put("category", "general");
        Map<String, Object> analysis = new HashMap<>();
        analysis.put("baseline", "MEDIUM");
        analysis.put("textUrgency", "MEDIUM");
        analysis.put("confidence", 0.0);
        analysis.put("reasoning", "Pending analysis");
        aiAnalysis.put("analysis", analysis);
        issue.put("aiAnalysis", aiAnalysis);

        issue.put("resolutionProofs", new ArrayList<String>());

        db.collection("issues").document(issueId).set(issue)
                .addOnSuccessListener(aVoid -> {
                    if (progressBar != null) progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Issue submitted successfully!", Toast.LENGTH_LONG).show();
                    finish();
                }).addOnFailureListener(e -> handleError("Firestore Save Failed: " + e.getMessage()));
    }

    private void handleError(String message) {
        if (progressBar != null) progressBar.setVisibility(View.GONE);
        if (btnSubmit != null) btnSubmit.setEnabled(true);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        Log.e(TAG, message);
    }
}