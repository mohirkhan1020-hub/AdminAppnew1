package com.example.adminapp.models;

public class ChatThread {
    private String threadKey;
    private String chatPartner;
    private String app;
    private String lastMessage;
    private long lastTimestamp;
    private int messageCount;
    private boolean hasDeleted;

    public ChatThread(String threadKey, String chatPartner, String app,
                      String lastMessage, long lastTimestamp, int messageCount, boolean hasDeleted) {
        this.threadKey = threadKey;
        this.chatPartner = chatPartner;
        this.app = app;
        this.lastMessage = lastMessage;
        this.lastTimestamp = lastTimestamp;
        this.messageCount = messageCount;
        this.hasDeleted = hasDeleted;
    }

    public String getThreadKey() { return threadKey; }
    public String getChatPartner() { return chatPartner; }
    public String getApp() { return app; }
    public String getLastMessage() { return lastMessage; }
    public long getLastTimestamp() { return lastTimestamp; }
    public int getMessageCount() { return messageCount; }
    public boolean isHasDeleted() { return hasDeleted; }
}
