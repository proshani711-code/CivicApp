package com.example.civicapp;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.IOException;

public class ProfileFragment extends Fragment {

    private ImageView ivProfile;
    private TextView tvName;
    private FloatingActionButton fabEditPhoto;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseStorage storage;

    private final ActivityResultLauncher<Intent> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    uploadProfileImage(imageUri);
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        ivProfile = view.findViewById(R.id.iv_profile_img);
        tvName = view.findViewById(R.id.tv_profile_name);
        fabEditPhoto = view.findViewById(R.id.fab_edit_photo);

        loadUserData();

        if (fabEditPhoto != null) {
            fabEditPhoto.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                pickImageLauncher.launch(intent);
            });
        }

        view.findViewById(R.id.btn_edit_profile).setOnClickListener(v -> showEditNameDialog());
        view.findViewById(R.id.btn_settings).setOnClickListener(v -> showSettingsDialog());
        view.findViewById(R.id.btn_logout).setOnClickListener(v -> logoutUser());

        return view;
    }

    private void loadUserData() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            db.collection("users").document(user.getUid())
                    .addSnapshotListener((snapshot, e) -> {
                        if (e != null) return;
                        if (snapshot != null && snapshot.exists() && isAdded()) {
                            String name = snapshot.getString("name");
                            String profileUrl = snapshot.getString("profileUrl");
                            if (name != null) tvName.setText(name);
                            if (profileUrl != null && !profileUrl.isEmpty()) {
                                Glide.with(this).load(profileUrl).circleCrop()
                                        .placeholder(android.R.drawable.presence_online).into(ivProfile);
                            }
                        }
                    });
        }
    }

    private void uploadProfileImage(Uri uri) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        Toast.makeText(getContext(), "Uploading photo...", Toast.LENGTH_SHORT).show();
        StorageReference ref = storage.getReference().child("profiles/" + user.getUid() + ".jpg");
        ref.putFile(uri).addOnSuccessListener(task -> ref.getDownloadUrl().addOnSuccessListener(downloadUri -> {
            db.collection("users").document(user.getUid()).update("profileUrl", downloadUri.toString())
                    .addOnSuccessListener(aVoid -> Toast.makeText(getContext(), "Profile updated!", Toast.LENGTH_SHORT).show());
        })).addOnFailureListener(e -> Toast.makeText(getContext(), "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void showEditNameDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        builder.setTitle("Update Name");
        final EditText input = new EditText(getContext());
        input.setPadding(50, 40, 50, 40);
        input.setText(tvName.getText().toString());
        builder.setView(input);

        builder.setPositiveButton("Update", (dialog, which) -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty()) {
                db.collection("users").document(mAuth.getUid()).update("name", newName);
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showSettingsDialog() {
        String[] options = {"Dark Mode", "Change Language", "Privacy Policy"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Settings")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            toggleDarkMode();
                            break;
                        case 1:
                            Toast.makeText(getContext(), "Language options coming soon!", Toast.LENGTH_SHORT).show();
                            break;
                        case 2:
                            showPrivacyPolicy();
                            break;
                    }
                }).show();
    }

    private void toggleDarkMode() {
        int nightMode = AppCompatDelegate.getDefaultNightMode();
        if (nightMode == AppCompatDelegate.MODE_NIGHT_YES) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            Toast.makeText(getContext(), "Light Mode enabled", Toast.LENGTH_SHORT).show();
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            Toast.makeText(getContext(), "Dark Mode enabled", Toast.LENGTH_SHORT).show();
        }
    }

    private void showPrivacyPolicy() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Privacy Policy")
                .setMessage("Your data is handled according to Digital India guidelines. We ensure end-to-end encryption for all civic reports.")
                .setPositiveButton("OK", null).show();
    }

    private void logoutUser() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Sign out of CivSetu?")
                .setPositiveButton("Logout", (d, i) -> {
                    mAuth.signOut();
                    Intent intent = new Intent(getActivity(), LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setNegativeButton("Cancel", null).show();
    }
}