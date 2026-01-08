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

import com.bumptech.glide.Glide;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    private TextView tvHeaderTitle;
    private ImageView ivProfileHeader;
    private View appBarLayout;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvHeaderTitle = findViewById(R.id.tv_header_title);
        ivProfileHeader = findViewById(R.id.iv_profile_header);
        appBarLayout = findViewById(R.id.app_bar);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        listenToUserData();

        FloatingActionButton fabGemini = findViewById(R.id.fab_gemini);
        fabGemini.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, GeminiChatbotActivity.class));
        });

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
                if (appBarLayout != null) appBarLayout.setVisibility(View.VISIBLE);
            } else if (itemId == R.id.nav_reports) {
                selectedFragment = new ReportsFragment();
                if (appBarLayout != null) appBarLayout.setVisibility(View.VISIBLE);
                if (tvHeaderTitle != null) tvHeaderTitle.setText("My Reports");
            } else if (itemId == R.id.nav_map) {
                openGoogleMaps();
                return false;
            } else if (itemId == R.id.nav_profile) {
                selectedFragment = new ProfileFragment();
                if (appBarLayout != null) appBarLayout.setVisibility(View.VISIBLE);
                if (tvHeaderTitle != null) tvHeaderTitle.setText("Profile");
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

    private void listenToUserData() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            db.collection("users").document(user.getUid())
                    .addSnapshotListener((snapshot, e) -> {
                        if (e != null) return;

                        if (snapshot != null && snapshot.exists()) {
                            String name = snapshot.getString("name");
                            String profileUrl = snapshot.getString("profileUrl");

                            if (tvHeaderTitle != null && (tvHeaderTitle.getText().toString().startsWith("Hi,") || tvHeaderTitle.getText().toString().isEmpty() || tvHeaderTitle.getText().toString().equals("CivSetu"))) {
                                tvHeaderTitle.setText("Hi, " + (name != null ? name : "Citizen") + "!");
                            }

                            if (ivProfileHeader != null && profileUrl != null && !profileUrl.isEmpty()) {
                                Glide.with(this).load(profileUrl).circleCrop().into(ivProfileHeader);
                            }
                        }
                    });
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