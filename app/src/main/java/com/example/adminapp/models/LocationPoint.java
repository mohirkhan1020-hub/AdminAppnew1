package com.example.adminapp.models;

public class LocationPoint {
    private double lat;
    private double lng;
    private float accuracy;
    private long time;

    public LocationPoint() {}

    public LocationPoint(double lat, double lng, long time) {
        this.lat = lat;
        this.lng = lng;
        this.time = time;
    }

    public double getLat() { return lat; }
    public void setLat(double lat) { this.lat = lat; }

    public double getLng() { return lng; }
    public void setLng(double lng) { this.lng = lng; }

    public float getAccuracy() { return accuracy; }
    public void setAccuracy(float accuracy) { this.accuracy = accuracy; }

    public long getTime() { return time; }
    public void setTime(long time) { this.time = time; }
}