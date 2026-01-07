package com.example.civicapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class ReportIssueActivity extends AppCompatActivity {

    private ImageView ivPreview;
    private TextView tvMediaStatus;
    private TextView tvLocationStatus;
    private ImageView ivLocationIcon;
    private TextView tvVoiceStatus;
    private boolean isLocationDetected = false;
    private boolean isVoiceRecorded = false;

    private final ActivityResultLauncher<Intent> mediaLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    if (result.getData() != null && result.getData().getExtras() != null && result.getData().getExtras().get("data") != null) {
                        Bitmap photo = (Bitmap) result.getData().getExtras().get("data");
                        ivPreview.setImageBitmap(photo);
                        ivPreview.setPadding(0, 0, 0, 0);
                        tvMediaStatus.setText("Photo attached");
                    } else {
                        ivPreview.setImageResource(android.R.drawable.presence_video_online);
                        ivPreview.setPadding(32, 32, 32, 32);
                        tvMediaStatus.setText("Video attached");
                    }
                }
            }
    );

    private final ActivityResultLauncher<String[]> multiPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            permissions -> {
                if (Boolean.TRUE.equals(permissions.get(Manifest.permission.CAMERA))) {
                    showMediaSelectionDialog();
                } else {
                    Toast.makeText(this, "Camera permission is required", Toast.LENGTH_SHORT).show();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_report_issue);

        View mainView = findViewById(android.R.id.content);
        ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        ivPreview = findViewById(R.id.iv_preview);
        tvMediaStatus = findViewById(R.id.tv_media_status);
        tvLocationStatus = findViewById(R.id.tv_location_status);
        ivLocationIcon = findViewById(R.id.iv_location_icon);
        tvVoiceStatus = findViewById(R.id.tv_voice_status);

        MaterialCardView btnAddMedia = findViewById(R.id.btn_add_photo);
        btnAddMedia.setOnClickListener(v -> checkPermissionsAndShowMediaOptions());

        MaterialButton btnVoice = findViewById(R.id.btn_record_voice);
        btnVoice.setOnClickListener(v -> toggleVoiceRecording());

        MaterialCardView btnDetectLocation = findViewById(R.id.btn_detect_location);
        btnDetectLocation.setOnClickListener(v -> openMapsAndDetectLocation());

        MaterialButton btnSubmit = findViewById(R.id.btn_submit_report);
        btnSubmit.setOnClickListener(v -> submitReport());
    }

    private void checkPermissionsAndShowMediaOptions() {
        String[] permissions = {Manifest.permission.CAMERA};
        multiPermissionLauncher.launch(permissions);
    }

    private void showMediaSelectionDialog() {
        String[] items = {"Take Photo", "Record Video"};
        new AlertDialog.Builder(this)
                .setTitle("Select Media")
                .setItems(items, (dialog, i) -> {
                    if (i == 0) openCamera();
                    else openVideo();
                })
                .show();
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        mediaLauncher.launch(intent);
    }

    private void openVideo() {
        Intent intent = new Intent(MediaStore.ACTION_VIDEO_CAPTURE);
        mediaLauncher.launch(intent);
    }

    private void toggleVoiceRecording() {
        if (!isVoiceRecorded) {
            tvVoiceStatus.setVisibility(View.VISIBLE);
            tvVoiceStatus.setText("Recording...");
            tvVoiceStatus.setTextColor(ContextCompat.getColor(this, R.color.error_red));
            
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                isVoiceRecorded = true;
                tvVoiceStatus.setText("Voice note added (0:12)");
                tvVoiceStatus.setTextColor(ContextCompat.getColor(this, R.color.success_green));
                Toast.makeText(this, "Voice recorded statically", Toast.LENGTH_SHORT).show();
            }, 3000);
        } else {
            isVoiceRecorded = false;
            tvVoiceStatus.setVisibility(View.GONE);
        }
    }

    private void openMapsAndDetectLocation() {
        tvLocationStatus.setText("Opening Maps...");
        
        // Open Google Maps via Intent
        Uri gmmIntentUri = Uri.parse("geo:18.5204,73.8567?q=Pune");
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");
        
        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            // Fallback if maps not installed
            Toast.makeText(this, "Google Maps not found, fetching location directly...", Toast.LENGTH_SHORT).show();
        }

        // Simulate fetching location after user comes back
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            isLocationDetected = true;
            tvLocationStatus.setText("FC Road, Pune, Maharashtra 411004");
            ivLocationIcon.setImageResource(android.R.drawable.checkbox_on_background);
            Toast.makeText(this, "Location detected from Pune!", Toast.LENGTH_LONG).show();
        }, 4000);
    }

    private void submitReport() {
        if (!isLocationDetected) {
            Toast.makeText(this, "Please tag your location first", Toast.LENGTH_SHORT).show();
            return;
        }

        MockData.addReport("New Civic Issue", tvLocationStatus.getText().toString());

        new AlertDialog.Builder(this)
                .setTitle("Report Submitted")
                .setMessage("Your issue from Pune has been recorded statically.\n\nCheck 'My Reports' tab to see it!")
                .setPositiveButton("Awesome", (dialog, which) -> finish())
                .setCancelable(false)
                .show();
    }
}