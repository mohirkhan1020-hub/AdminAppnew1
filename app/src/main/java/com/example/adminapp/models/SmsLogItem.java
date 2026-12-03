package com.example.adminapp.models;

public class SmsLogItem {
    private String id;
    private String number;
    private String name;
    private String body;
    private String direction; // "INCOMING" or "OUTGOING"
    private long timestamp;

    public SmsLogItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getNumber() { return number != null ? number : ""; }
    public void setNumber(String number) { this.number = number; }

    public String getName() { return name != null && !name.isEmpty() ? name : getNumber(); }
    public void setName(String name) { this.name = name; }

    public String getBody() { return body != null ? body : ""; }
    public void setBody(String body) { this.body = body; }

    public String getDirection() { return direction != null ? direction : "INCOMING"; }
    public void setDirection(String direction) { this.direction = direction; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
