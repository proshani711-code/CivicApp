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
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;

public class ProfileFragment extends Fragment {

    private TextView tvName, tvEmail;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        tvName = view.findViewById(R.id.tv_profile_name);
        // Assuming we added a tv_profile_email in the layout or we can just use the name for now
        // If not, let's just update the name
        if (tvName != null) {
            tvName.setText(MockData.currentUserName);
        }

        MaterialButton btnEdit = view.findViewById(R.id.btn_edit_profile);
        MaterialButton btnSettings = view.findViewById(R.id.btn_settings);
        MaterialButton btnLogout = view.findViewById(R.id.btn_logout);

        if (btnEdit != null) {
            btnEdit.setOnClickListener(v -> Toast.makeText(getContext(), "Edit Profile coming soon in Firebase phase!", Toast.LENGTH_SHORT).show());
        }

        if (btnSettings != null) {
            btnSettings.setOnClickListener(v -> showSettingsDialog());
        }

        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                new AlertDialog.Builder(requireContext())
                        .setTitle("Logout")
                        .setMessage("Are you sure you want to exit CivSetu?")
                        .setPositiveButton("Yes, Logout", (dialog, which) -> {
                            MockData.currentUserEmail = "";
                            MockData.currentUserName = "Citizen";
                            Intent intent = new Intent(getActivity(), LoginActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
        }

        return view;
    }

    private void showSettingsDialog() {
        String[] options = {"Change Language", "Privacy Policy"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Settings")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        Toast.makeText(getContext(), "Language options coming soon!", Toast.LENGTH_SHORT).show();
                    } else {
                        showPrivacyPolicy();
                    }
                })
                .show();
    }

    private void showPrivacyPolicy() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Government Privacy Policy")
                .setMessage("As per Digital India guidelines, CivSetu ensures:\n\n" +
                        "1. Your data is encrypted and stored securely.\n" +
                        "2. Location data is used only for civic reporting.\n" +
                        "3. Your identity is protected.\n" +
                        "4. Government officers only see relevant issue details.")
                .setPositiveButton("I Agree", null)
                .show();
    }
}