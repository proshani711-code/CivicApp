package com.example.civicapp;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private TextView tvHeaderTitle;
    private View appBarLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        tvHeaderTitle = findViewById(R.id.tv_header_title);
        appBarLayout = findViewById(R.id.app_bar);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        updateHeaderName();

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
        }

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                selectedFragment = new HomeFragment();
                appBarLayout.setVisibility(View.VISIBLE);
                updateHeaderName();
            } else if (itemId == R.id.nav_reports) {
                selectedFragment = new ReportsFragment();
                appBarLayout.setVisibility(View.VISIBLE);
                tvHeaderTitle.setText("My Reports");
            } else if (itemId == R.id.nav_map) {
                openGoogleMaps();
                return false; // Don't switch fragment, just open Maps
            } else if (itemId == R.id.nav_profile) {
                selectedFragment = new ProfileFragment();
                appBarLayout.setVisibility(View.VISIBLE);
                tvHeaderTitle.setText("Profile");
            }

            if (selectedFragment != null) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.fragment_container, selectedFragment)
                        .commit();
                return true;
            }
            return false;
        });
    }

    private void updateHeaderName() {
        if (tvHeaderTitle != null) {
            tvHeaderTitle.setText("Hi, " + MockData.currentUserName + "!");
        }
    }

    private void openGoogleMaps() {
        Uri gmmIntentUri = Uri.parse("geo:18.5204,73.8567?q=Pune Civic Issues");
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
        mapIntent.setPackage("com.google.android.apps.maps");
        if (mapIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            Toast.makeText(this, "Google Maps app not found", Toast.LENGTH_SHORT).show();
        }
    }
}