package com.example.civicapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class ReportsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_reports, container, false);

        // Make the static reports clickable
        ViewGroup reportContainer = view.findViewById(R.id.ll_reports_list);
        if (reportContainer != null) {
            for (int i = 0; i < reportContainer.getChildCount(); i++) {
                View child = reportContainer.getChildAt(i);
                child.setOnClickListener(v -> {
                    startActivity(new Intent(getActivity(), IssueDetailActivity.class));
                });
            }
        }

        return view;
    }
}