package com.example.civicapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public class ExploreFragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "ExploreFragment";
    private GoogleMap mMap;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private List<Issue> allIssues = new ArrayList<>();
    private LatLng pune = new LatLng(18.5204, 73.8567);
    private FusedLocationProviderClient fusedLocationClient;
    private ListenerRegistration sheetListener;
    private String currentUserName = "Citizen";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_explore, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.map_fragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        fetchCurrentUserName();

        return view;
    }

    private void fetchCurrentUserName() {
        if (mAuth.getCurrentUser() != null) {
            db.collection("users").document(mAuth.getUid()).get().addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists()) {
                    currentUserName = documentSnapshot.getString("name");
                }
            });
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(false);
        mMap.getUiSettings().setMapToolbarEnabled(false);
        mMap.getUiSettings().setMyLocationButtonEnabled(true);
        mMap.setPadding(0, 0, 0, 250); 

        enableMyLocation();
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pune, 12f));

        mMap.setOnMarkerClickListener(marker -> {
            Issue issue = (Issue) marker.getTag();
            if (issue != null) {
                showIssueDetailSheet(issue);
            }
            return true;
        });

        fetchIssues();
    }

    private void showIssueDetailSheet(Issue issue) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View sheetView = getLayoutInflater().inflate(R.layout.bottom_sheet_issue_detail, null);
        dialog.setContentView(sheetView);

        TextView tvTitle = sheetView.findViewById(R.id.tv_sheet_title);
        TextView tvLocation = sheetView.findViewById(R.id.tv_sheet_location);
        TextView tvDesc = sheetView.findViewById(R.id.tv_sheet_desc);
        TextView tvPriority = sheetView.findViewById(R.id.tv_sheet_priority);
        ImageView ivMedia = sheetView.findViewById(R.id.iv_sheet_media);
        MaterialButton btnAgree = sheetView.findViewById(R.id.btn_agree);
        MaterialButton btnDisagree = sheetView.findViewById(R.id.btn_disagree);
        TextView tvCommentsDisplay = sheetView.findViewById(R.id.tv_sheet_comments_display);
        EditText etComment = sheetView.findViewById(R.id.et_sheet_comment);
        ImageButton btnSendComment = sheetView.findViewById(R.id.btn_send_comment);

        tvTitle.setText(issue.getTitle());
        tvLocation.setText(issue.getLocation());
        tvDesc.setText(issue.getDescription());
        tvPriority.setText(issue.getPriority() != null ? issue.getPriority().toUpperCase() : "MEDIUM");

        Map<String, Object> files = issue.getFiles();
        if (files != null && files.containsKey("images")) {
            List<String> images = (List<String>) files.get("images");
            if (images != null && !images.isEmpty()) {
                Glide.with(this).load(images.get(0)).centerCrop().placeholder(R.drawable.civiclogo).into(ivMedia);
            }
        }

        String uid = mAuth.getUid();
        DocumentReference docRef = db.collection("issues").document(issue.getId());

        if (sheetListener != null) sheetListener.remove();
        sheetListener = docRef.addSnapshotListener((snapshot, e) -> {
            if (snapshot != null && snapshot.exists() && isAdded()) {
                List<String> agrees = (List<String>) snapshot.get("agrees");
                List<String> disagrees = (List<String>) snapshot.get("disagrees");
                List<Map<String, Object>> comments = (List<Map<String, Object>>) snapshot.get("comments");

                btnAgree.setText("Agree (" + (agrees != null ? agrees.size() : 0) + ")");
                btnDisagree.setText("Disagree (" + (disagrees != null ? disagrees.size() : 0) + ")");

                if (comments != null && !comments.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    for (Map<String, Object> c : comments) {
                        sb.append("<b>").append(c.get("userName")).append(":</b> ")
                          .append(c.get("text")).append("<br/><br/>");
                    }
                    tvCommentsDisplay.setText(android.text.Html.fromHtml(sb.toString(), android.text.Html.FROM_HTML_MODE_COMPACT));
                } else {
                    tvCommentsDisplay.setText("No comments yet.");
                }
            }
        });

        btnAgree.setOnClickListener(v -> {
            if (uid != null) docRef.update("agrees", FieldValue.arrayUnion(uid));
        });

        btnDisagree.setOnClickListener(v -> {
            if (uid != null) docRef.update("disagrees", FieldValue.arrayUnion(uid));
        });

        btnSendComment.setOnClickListener(v -> {
            String text = etComment.getText().toString().trim();
            if (!text.isEmpty() && uid != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
                sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                
                Map<String, Object> newComment = new HashMap<>();
                newComment.put("uid", uid);
                newComment.put("userName", currentUserName);
                newComment.put("text", text);
                newComment.put("createdAt", sdf.format(new Date()));

                docRef.update("comments", FieldValue.arrayUnion(newComment))
                        .addOnSuccessListener(aVoid -> etComment.setText(""));
            }
        });

        dialog.setOnDismissListener(d -> { if (sheetListener != null) sheetListener.remove(); });
        dialog.show();
    }

    private void enableMyLocation() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            mMap.setMyLocationEnabled(true);
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                if (location != null) {
                    LatLng current = new LatLng(location.getLatitude(), location.getLongitude());
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(current, 14f));
                }
            });
        }
    }

    private void fetchIssues() {
        db.collection("issues").addSnapshotListener((value, error) -> {
            if (error != null) return;
            if (value != null && isAdded()) {
                allIssues.clear();
                mMap.clear();
                for (QueryDocumentSnapshot doc : value) {
                    Issue issue = doc.toObject(Issue.class);
                    if (issue != null) {
                        issue.setId(doc.getId());
                        allIssues.add(issue);
                        addMarker(issue);
                    }
                }
            }
        });
    }

    private void addMarker(Issue issue) {
        Map<String, Double> coords = issue.getCoordinates();
        if (coords != null && coords.containsKey("lat") && coords.containsKey("lng")) {
            LatLng pos = new LatLng(coords.get("lat"), coords.get("lng"));
            float markerColor = BitmapDescriptorFactory.HUE_RED;
            if ("resolved".equalsIgnoreCase(issue.getStatus())) markerColor = BitmapDescriptorFactory.HUE_GREEN;
            else if ("under review".equalsIgnoreCase(issue.getStatus())) markerColor = BitmapDescriptorFactory.HUE_AZURE;

            Marker marker = mMap.addMarker(new MarkerOptions()
                    .position(pos)
                    .title(issue.getTitle())
                    .icon(BitmapDescriptorFactory.defaultMarker(markerColor)));
            if (marker != null) marker.setTag(issue);
        }
    }
}