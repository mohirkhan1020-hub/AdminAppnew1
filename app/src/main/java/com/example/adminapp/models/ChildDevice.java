package com.example.adminapp.models;

// Child phone model
public class ChildDevice {
    private String deviceId;
    private String deviceName;
    private long lastSeen;
    private boolean linked;

    public ChildDevice() {}

    public ChildDevice(String deviceId, String deviceName, long lastSeen, boolean linked) {
        this.deviceId = deviceId;
        this.deviceName = deviceName;
        this.lastSeen = lastSeen;
        this.linked = linked;
    }

    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    public String getDeviceName() { return deviceName != null ? deviceName : "Child Device"; }
    public void setDeviceName(String deviceName) { this.deviceName = deviceName; }

    public long getLastSeen() { return lastSeen; }
    public void setLastSeen(long lastSeen) { this.lastSeen = lastSeen; }

    public boolean isLinked() { return linked; }
    public void setLinked(boolean linked) { this.linked = linked; }

    // Online if seen within last 5 minutes
    public boolean isOnline() {
        return lastSeen > 0 && (System.currentTimeMillis() - lastSeen) < 5 * 60 * 1000L;
    }
}
