package com.example.adminapp.models;

public class EventItem {
    private String id;
    private String category;
    private String title;
    private String details;
    private long timestamp;

    public EventItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getCategory() { return category != null ? category : "EVENT"; }
    public void setCategory(String category) { this.category = category; }

    public String getTitle() { return title != null && !title.isEmpty() ? title : getCategory(); }
    public void setTitle(String title) { this.title = title; }

    public String getDetails() { return details != null ? details : ""; }
    public void setDetails(String details) { this.details = details; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
