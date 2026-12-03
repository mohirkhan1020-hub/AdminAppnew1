package com.example.adminapp.utils;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.adminapp.models.AppInfo;
import com.example.adminapp.models.ChildDevice;
import com.example.adminapp.models.UsageReport;

import java.util.List;
import java.util.Map;

// Shared MVVM ViewModel for DeviceList & Child Dashboard Fragments
public class AdminViewModel extends AndroidViewModel {

    private final FirebaseHelper firebaseHelper;
    private final MutableLiveData<List<ChildDevice>> devicesLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<AppInfo>> appsLiveData = new MutableLiveData<>();
    private final MutableLiveData<List<UsageReport>> usageLiveData = new MutableLiveData<>();
    private final MutableLiveData<Map<String, Long>> weeklyUsageLiveData = new MutableLiveData<>();

    public AdminViewModel(@NonNull Application application) {
        super(application);
        firebaseHelper = new FirebaseHelper(application);
    }

    public LiveData<List<ChildDevice>> getDevices() { return devicesLiveData; }
    public LiveData<List<AppInfo>> getApps() { return appsLiveData; }
    public LiveData<List<UsageReport>> getUsage() { return usageLiveData; }
    public LiveData<Map<String, Long>> getWeeklyUsage() { return weeklyUsageLiveData; }

    public void refreshDevices() {
        firebaseHelper.loadMyChildren(new FirebaseHelper.ChildrenCallback() {
            @Override
            public void onLoaded(List<ChildDevice> devices) {
                devicesLiveData.postValue(devices);
            }

            @Override
            public void onError(String message) {
                devicesLiveData.postValue(null);
            }
        });
    }

    public void loadApps(String deviceId) {
        firebaseHelper.fetchInstalledApps(deviceId, new FirebaseHelper.AppsCallback() {
            @Override
            public void onLoaded(List<AppInfo> apps) {
                appsLiveData.postValue(apps);
            }

            @Override
            public void onError(String message) {
                appsLiveData.postValue(null);
            }
        });
    }

    public void loadUsageForDate(String deviceId, String date) {
        firebaseHelper.fetchUsageForDate(deviceId, date, usageLiveData::postValue);
    }

    public void loadWeeklyTotals(String deviceId, List<String> dates) {
        firebaseHelper.fetchWeeklyUsageTotals(deviceId, dates, weeklyUsageLiveData::postValue);
    }
}
