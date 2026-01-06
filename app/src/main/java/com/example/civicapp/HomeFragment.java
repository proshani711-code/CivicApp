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
import com.google.android.material.card.MaterialCardView;

public class HomeFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        MaterialButton btnReport = view.findViewById(R.id.btn_report_home);
        btnReport.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), ReportIssueActivity.class));
        });

        // Make recent activity cards interactive
        setupInteractiveCards(view);

        return view;
    }

    private void setupInteractiveCards(View view) {
        // Since we are using <include>, we need to handle them differently in a real adapter,
        // but for this static demo, we'll find the views by their container if possible or just mock the behavior.
        View card1 = view.findViewById(R.id.card_issue); // This will only find the first one due to duplicate IDs in includes
        if (card1 != null) {
            card1.setOnClickListener(v -> {
                Intent intent = new Intent(getActivity(), IssueDetailActivity.class);
                startActivity(intent);
            });
        }
    }
}