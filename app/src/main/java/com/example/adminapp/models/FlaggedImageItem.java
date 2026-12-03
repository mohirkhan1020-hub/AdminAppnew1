package com.example.adminapp.models;

public class FlaggedImageItem {
    private String id;
    private String fileName;
    private String source;
    private int riskScore;
    private String reason;
    private String imageData;
    private long timestamp;

    public FlaggedImageItem() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFileName() { return fileName != null ? fileName : "Image"; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getSource() { return source != null ? source : "Device"; }
    public void setSource(String source) { this.source = source; }

    public int getRiskScore() { return riskScore; }
    public void setRiskScore(int riskScore) { this.riskScore = riskScore; }

    public String getReason() { return reason != null ? reason : ""; }
    public void setReason(String reason) { this.reason = reason; }

    public String getImageData() { return imageData; }
    public void setImageData(String imageData) { this.imageData = imageData; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
