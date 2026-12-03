package com.example.adminapp.models;

public class SocialAlertItem {
    private String id;
    private String app;
    private String partner;
    private String content;
    private String keyword;
    private String source;
    private long timestamp;

    public SocialAlertItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getApp() { return app != null ? app : "Social"; }
    public void setApp(String app) { this.app = app; }

    public String getPartner() { return partner != null ? partner : ""; }
    public void setPartner(String partner) { this.partner = partner; }

    public String getContent() { return content != null ? content : ""; }
    public void setContent(String content) { this.content = content; }

    public String getKeyword() { return keyword != null ? keyword : ""; }
    public void setKeyword(String keyword) { this.keyword = keyword; }

    public String getSource() { return source != null ? source : ""; }
    public void setSource(String source) { this.source = source; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
