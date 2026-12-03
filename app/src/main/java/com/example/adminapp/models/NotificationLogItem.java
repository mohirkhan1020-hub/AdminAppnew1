package com.example.adminapp.models;

public class NotificationLogItem {
    private String id;
    private String appName;
    private String title;
    private String text;
    private long timestamp;

    public NotificationLogItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getAppName() { return appName != null && !appName.isEmpty() ? appName : "App"; }
    public void setAppName(String appName) { this.appName = appName; }

    public String getTitle() { return title != null ? title : ""; }
    public void setTitle(String title) { this.title = title; }

    public String getText() { return text != null ? text : ""; }
    public void setText(String text) { this.text = text; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
