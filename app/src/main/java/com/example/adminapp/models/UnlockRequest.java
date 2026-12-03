package com.example.adminapp.models;

public class UnlockRequest {
    private String requestId;
    private String packageName;
    private String appName;
    private String reason;
    private int minutes;
    private String status;
    private long time;

    public UnlockRequest() {}

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getPackageName() { return packageName != null ? packageName : ""; }
    public void setPackageName(String packageName) { this.packageName = packageName; }

    public String getAppName() { return appName != null && !appName.isEmpty() ? appName : "Device"; }
    public void setAppName(String appName) { this.appName = appName; }

    public String getReason() { return reason != null ? reason : ""; }
    public void setReason(String reason) { this.reason = reason; }

    public int getMinutes() { return minutes > 0 ? minutes : 15; }
    public void setMinutes(int minutes) { this.minutes = minutes; }

    public String getStatus() { return status != null ? status : ""; }
    public void setStatus(String status) { this.status = status; }

    public long getTime() { return time; }
    public void setTime(long time) { this.time = time; }
}
