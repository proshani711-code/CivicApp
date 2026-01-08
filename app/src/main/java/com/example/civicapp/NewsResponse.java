package com.example.civicapp;

import java.util.List;

public class NewsResponse {
    private String status;
    private int totalResults;
    private List<Article> articles;

    public List<Article> getArticles() { return articles; }

    public static class Article {
        private String title;
        private String description;
        private String urlToImage;
        private String publishedAt;

        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getUrlToImage() { return urlToImage; }
        public String getPublishedAt() { return publishedAt; }
    }
}