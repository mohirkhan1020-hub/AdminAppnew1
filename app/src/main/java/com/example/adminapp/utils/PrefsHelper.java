package com.example.adminapp.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

// Local SharedPreferences helper
public class PrefsHelper {

    private static final String PREF_NAME = "parent_guard_prefs";
    private static final String KEY_PARENT_NAME = "parent_name";
    private static final String KEY_DEFAULT_PIN = "default_pin";
    private static final String KEY_LAST_DEVICE_ID = "last_device_id";

    private final SharedPreferences prefs;

    public PrefsHelper(@NonNull Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void setParentName(String name) {
        prefs.edit().putString(KEY_PARENT_NAME, name).apply();
    }

    public String getParentName() {
        return prefs.getString(KEY_PARENT_NAME, "Parent");
    }

    public void setDefaultPin(String pin) {
        prefs.edit().putString(KEY_DEFAULT_PIN, pin).apply();
    }

    public String getDefaultPin() {
        return prefs.getString(KEY_DEFAULT_PIN, "1234");
    }

    public void setLastDeviceId(String deviceId) {
        prefs.edit().putString(KEY_LAST_DEVICE_ID, deviceId).apply();
    }

    public String getLastDeviceId() {
        return prefs.getString(KEY_LAST_DEVICE_ID, "");
    }

    public void clearAll() {
        prefs.edit().clear().apply();
    }
}
