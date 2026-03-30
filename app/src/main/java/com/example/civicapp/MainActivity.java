package com.example.civicapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextView tvHeaderTitle;
    private View btnNotifications;
    private View notificationBadge;
    private View appBarLayout;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private List<Notification> notificationList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvHeaderTitle = findViewById(R.id.tv_header_title);
        btnNotifications = findViewById(R.id.btn_notifications);
        notificationBadge = findViewById(R.id.notification_badge);
        appBarLayout = findViewById(R.id.app_bar);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });

        fetchUserDataSimple();
        listenToNotifications();

        btnNotifications.setOnClickListener(v -> showNotificationsDialog());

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
                selectedFragment = new ExploreFragment();
                if (appBarLayout != null) appBarLayout.setVisibility(View.GONE);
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

    private void fetchUserDataSimple() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            db.collection("users").document(user.getUid()).get()
                    .addOnSuccessListener(snapshot -> {
                        if (snapshot.exists()) {
                            String name = snapshot.getString("name");
                            tvHeaderTitle.setText("Hi, " + (name != null ? name : "Citizen") + "!");
                        }
                    });
        }
    }

    private void listenToNotifications() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("users").document(user.getUid()).collection("notifications")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) return;

                    notificationList.clear();
                    boolean hasUnread = false;
                    for (QueryDocumentSnapshot doc : value) {
                        Notification n = doc.toObject(Notification.class);
                        n.setId(doc.getId());
                        notificationList.add(n);
                        if (!n.isRead()) hasUnread = true;
                    }
                    notificationBadge.setVisibility(hasUnread ? View.VISIBLE : View.GONE);
                });
    }

    private void showNotificationsDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_notifications, null);
        RecyclerView rv = dialogView.findViewById(R.id.rv_notifications);
        TextView tvNoNotif = dialogView.findViewById(R.id.tv_no_notifications);

        if (notificationList.isEmpty()) {
            tvNoNotif.setVisibility(View.VISIBLE);
            rv.setVisibility(View.GONE);
        } else {
            tvNoNotif.setVisibility(View.GONE);
            rv.setVisibility(View.VISIBLE);
            rv.setLayoutManager(new LinearLayoutManager(this));
            rv.setAdapter(new NotificationAdapter(notificationList));
        }

        new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Close", (dialog, which) -> markAllAsRead())
                .show();
    }

    private void markAllAsRead() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        for (Notification n : notificationList) {
            if (!n.isRead()) {
                db.collection("users").document(user.getUid())
                        .collection("notifications").document(n.getId())
                        .update("read", true);
            }
        }
    }

    private class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {
        private List<Notification> list;
        NotificationAdapter(List<Notification> list) { this.list = list; }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Notification n = list.get(position);
            holder.tvTitle.setText(n.getTitle());
            holder.tvMsg.setText(n.getMessage());
            holder.unreadDot.setVisibility(n.isRead() ? View.GONE : View.VISIBLE);
            
            if ("resolved".equals(n.getType())) {
                holder.ivIcon.setImageResource(android.R.drawable.checkbox_on_background);
                holder.ivIcon.setColorFilter(getColor(R.color.success_green));
            } else if ("rejected".equals(n.getType())) {
                holder.ivIcon.setImageResource(android.R.drawable.ic_delete);
                holder.ivIcon.setColorFilter(getColor(R.color.error_red));
            }
        }

        @Override
        public int getItemCount() { return list.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTitle, tvMsg;
            ImageView ivIcon;
            View unreadDot;
            ViewHolder(View v) {
                super(v);
                tvTitle = v.findViewById(R.id.tv_notif_title);
                tvMsg = v.findViewById(R.id.tv_notif_message);
                ivIcon = v.findViewById(R.id.iv_notif_icon);
                unreadDot = v.findViewById(R.id.unread_dot);
            }
        }
    }
}