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

import com.google.android.material.button.MaterialButton;

public class ProfileFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        MaterialButton btnEdit = view.findViewById(R.id.btn_edit_profile);
        MaterialButton btnSettings = view.findViewById(R.id.btn_settings);
        MaterialButton btnLogout = view.findViewById(R.id.btn_logout);

        if (btnEdit != null) {
            btnEdit.setOnClickListener(v -> Toast.makeText(getContext(), "Edit Profile clicked", Toast.LENGTH_SHORT).show());
        }
        if (btnSettings != null) {
            btnSettings.setOnClickListener(v -> Toast.makeText(getContext(), "Settings clicked", Toast.LENGTH_SHORT).show());
        }
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                Toast.makeText(getContext(), "Logging out...", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(getActivity(), LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            });
        }

        return view;
    }
}