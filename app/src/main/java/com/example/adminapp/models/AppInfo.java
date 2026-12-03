package com.example.adminapp.models;

public class AppInfo {
    private String packageName;
    private String appName;
    private boolean blocked;
    private int dailyLimitMin;
    private boolean studyApp;

    public AppInfo() {}

    public AppInfo(String packageName, String appName, boolean blocked) {
        this.packageName = packageName;
        this.appName = appName;
        this.blocked = blocked;
    }

    public String getPackageName() { return packageName; }
    public void setPackageName(String packageName) { this.packageName = packageName; }

    public String getAppName() { return appName; }
    public void setAppName(String appName) { this.appName = appName; }

    public boolean isBlocked() { return blocked; }
    public void setBlocked(boolean blocked) { this.blocked = blocked; }

    public int getDailyLimitMin() { return dailyLimitMin; }
    public void setDailyLimitMin(int dailyLimitMin) { this.dailyLimitMin = dailyLimitMin; }

    public boolean isStudyApp() { return studyApp; }
    public void setStudyApp(boolean studyApp) { this.studyApp = studyApp; }
}