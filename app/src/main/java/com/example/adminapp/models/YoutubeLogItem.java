package com.example.adminapp.models;

public class YoutubeLogItem {
    private String id;
    private String title;
    private String channelOrQuery;
    private String type; // "WATCHED" or "SEARCHED"
    private long timestamp;

    public YoutubeLogItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title != null ? title : ""; }
    public void setTitle(String title) { this.title = title; }

    public String getChannelOrQuery() { return channelOrQuery != null ? channelOrQuery : ""; }
    public void setChannelOrQuery(String channelOrQuery) { this.channelOrQuery = channelOrQuery; }

    public String getType() { return type != null ? type : "WATCHED"; }
    public void setType(String type) { this.type = type; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}