package com.example.adminapp.models;

// Usage report model per app
public class UsageReport {
    private String packageName;
    private String appName;
    private long minutes;

    public UsageReport() {}

    public UsageReport(String packageName, String appName, long minutes) {
        this.packageName = packageName;
        this.appName = appName;
        this.minutes = minutes;
    }

    public String getPackageName() { return packageName; }
    public String getAppName() { return appName; }
    public long getMinutes() { return minutes; }
}
