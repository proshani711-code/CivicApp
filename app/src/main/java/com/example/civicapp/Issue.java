package com.example.civicapp;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.IgnoreExtraProperties;
import com.google.firebase.firestore.PropertyName;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@IgnoreExtraProperties
public class Issue {
    private String id;
    private String uid;
    private String title;
    private String description;
    private String category;
    private String location;
    private String status;
    private String priority;
    
    private Object createdAt;
    private Object updatedAt;
    private Object resolvedAt;
    
    private String resolutionRemarks;
    private long timestamp;
    private boolean isValid;
    private int verifications;
    private Map<String, Double> coordinates;
    private Map<String, Object> files;
    private List<String> agrees;
    private List<String> disagrees;
    private List<Object> comments;
    private List<String> resolutionProofs;
    private Map<String, Object> aiAnalysis;

    public Issue() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public Object getCreatedAt() { return createdAt; }
    public void setCreatedAt(Object createdAt) { this.createdAt = createdAt; }

    public Object getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Object updatedAt) { this.updatedAt = updatedAt; }

    public Object getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Object resolvedAt) { this.resolvedAt = resolvedAt; }

    @Exclude
    public String getFormattedCreatedAt() { return formatTime(createdAt); }
    @Exclude
    public String getFormattedUpdatedAt() { return formatTime(updatedAt); }
    @Exclude
    public String getFormattedResolvedAt() { return formatTime(resolvedAt); }

    @Exclude
    private String formatTime(Object time) {
        if (time == null) return "";
        if (time instanceof Timestamp) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            return sdf.format(((Timestamp) time).toDate());
        }
        return String.valueOf(time);
    }

    public String getResolutionRemarks() { return resolutionRemarks; }
    public void setResolutionRemarks(String resolutionRemarks) { this.resolutionRemarks = resolutionRemarks; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    @PropertyName("isValid")
    public boolean isIsValid() { return isValid; }
    @PropertyName("isValid")
    public void setIsValid(boolean isValid) { this.isValid = isValid; }

    public int getVerifications() { return verifications; }
    public void setVerifications(int verifications) { this.verifications = verifications; }

    public Map<String, Double> getCoordinates() { return coordinates; }
    public void setCoordinates(Map<String, Double> coordinates) { this.coordinates = coordinates; }

    public Map<String, Object> getFiles() { return files; }
    public void setFiles(Map<String, Object> files) { this.files = files; }

    public List<String> getAgrees() { return agrees; }
    public void setAgrees(List<String> agrees) { this.agrees = agrees; }

    public List<String> getDisagrees() { return disagrees; }
    public void setDisagrees(List<String> disagrees) { this.disagrees = disagrees; }

    public List<Object> getComments() { return comments; }
    public void setComments(List<Object> comments) { this.comments = comments; }

    public List<String> getResolutionProofs() { return resolutionProofs; }
    public void setResolutionProofs(List<String> resolutionProofs) { this.resolutionProofs = resolutionProofs; }

    public Map<String, Object> getAiAnalysis() { return aiAnalysis; }
    public void setAiAnalysis(Map<String, Object> aiAnalysis) { this.aiAnalysis = aiAnalysis; }
}