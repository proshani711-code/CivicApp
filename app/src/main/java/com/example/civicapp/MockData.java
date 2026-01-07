package com.example.civicapp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MockData {
    public static Map<String, String> users = new HashMap<>();
    public static String currentUserName = "Citizen";
    public static String currentUserEmail = "";

    public static class Report {
        public String id;
        public String title;
        public String location;
        public String status;
        public long timestamp;

        public Report(String id, String title, String location, String status) {
            this.id = id;
            this.title = title;
            this.location = location;
            this.status = status;
            this.timestamp = System.currentTimeMillis();
        }
    }

    public static List<Report> reports = new ArrayList<>();

    static {
        users.put("test@example.com", "password123");
        reports.add(new Report("1", "Pothole Reported", "FC Road, Pune", "Pending"));
        reports.add(new Report("2", "Garbage Cleared", "Pune Station", "Resolved"));
    }

    public static void addReport(String title, String location) {
        reports.add(0, new Report(String.valueOf(reports.size() + 1), title, location, "Pending"));
    }
}