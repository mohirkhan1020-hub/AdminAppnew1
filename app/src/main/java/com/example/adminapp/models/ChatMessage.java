package com.example.adminapp.models;

public class ChatMessage {
    private String id;
    private String app;
    private String chatPartner;
    private String sender;
    private String message;
    private String direction; // "INCOMING" or "OUTGOING"
    private String mediaType; // "TEXT", "IMAGE", "VOICE"
    private String mediaData; // Base64 String for Photo or Voice Note
    private boolean wasDeleted;
    private long timestamp;

    public ChatMessage() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getApp() { return app != null && !app.isEmpty() ? app : "Chat"; }
    public void setApp(String app) { this.app = app; }

    public String getChatPartner() {
        if (chatPartner != null && !chatPartner.trim().isEmpty()) {
            return chatPartner.trim();
        }
        return getSender();
    }
    public void setChatPartner(String chatPartner) { this.chatPartner = chatPartner; }

    public String getSender() { return sender != null && !sender.isEmpty() ? sender : "Unknown"; }
    public void setSender(String sender) { this.sender = sender; }

    public String getMessage() { return message != null ? message : ""; }
    public void setMessage(String message) { this.message = message; }

    public String getDirection() { return direction != null ? direction : "INCOMING"; }
    public void setDirection(String direction) { this.direction = direction; }

    public String getMediaType() { return mediaType != null ? mediaType : "TEXT"; }
    public void setMediaType(String mediaType) { this.mediaType = mediaType; }

    public String getMediaData() { return mediaData; }
    public void setMediaData(String mediaData) { this.mediaData = mediaData; }

    public boolean isWasDeleted() { return wasDeleted; }
    public void setWasDeleted(boolean wasDeleted) { this.wasDeleted = wasDeleted; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public boolean isOutgoing() {
        return "OUTGOING".equalsIgnoreCase(direction);
    }

    public boolean isImage() {
        return "IMAGE".equalsIgnoreCase(mediaType) && mediaData != null && !mediaData.isEmpty();
    }

    public boolean isVoice() {
        return "VOICE".equalsIgnoreCase(mediaType) && mediaData != null && !mediaData.isEmpty();
    }
}