package com.example.adminapp.utils;

import android.content.Context;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.adminapp.models.AppInfo;
import com.example.adminapp.models.ChildDevice;
import com.example.adminapp.models.LocationPoint;
import com.example.adminapp.models.ScheduleRule;
import com.example.adminapp.models.UsageReport;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class FirebaseHelper {

    private final FirebaseAuth auth;
    private final DatabaseReference rootRef;

    public static class EmailChildOption {
        public final String email;
        public final String deviceId;
        public final String deviceName;

        public EmailChildOption(String email, String deviceId, String deviceName) {
            this.email = email;
            this.deviceId = deviceId;
            this.deviceName = deviceName;
        }
    }

    public interface SimpleCallback { void onComplete(boolean success, @Nullable String message); }
    public interface LinkCodeCallback { void onCodeGenerated(String code, String deviceId); void onError(String message); }
    public interface EmailOptionsCallback { void onLoaded(List<EmailChildOption> options); }
    public interface ChildrenCallback { void onLoaded(List<ChildDevice> devices); void onError(String message); }
    public interface AppsCallback { void onLoaded(List<AppInfo> apps); void onError(String message); }
    public interface SettingsCallback { void onLoaded(int dailyLimitMin, String sleepStart, String sleepEnd, String pin); }
    public interface ProSettingsCallback {
        void onLoaded(List<ScheduleRule> schedules, boolean guardSettings, boolean guardPlayStore, boolean autoLockNew);
    }
    public interface MonitorPrefsCallback {
        void onLoaded(boolean monitorAllNotifs, List<String> alertKeywords);
    }
    public interface UsageCallback { void onLoaded(List<UsageReport> reports); }
    public interface WeeklyUsageCallback { void onLoaded(Map<String, Long> dateTotals); }
    public interface LocationHistoryCallback { void onLoaded(List<LocationPoint> points); }

    public FirebaseHelper(@NonNull Context context) {
        auth = FirebaseAuth.getInstance();
        rootRef = FirebaseDatabase.getInstance().getReference();
    }

    @Nullable public FirebaseUser getCurrentUser() { return auth.getCurrentUser(); }
    @Nullable public String getCurrentUid() { return auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null; }

    public void login(String email, String password, SimpleCallback callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(r -> callback.onComplete(true, null))
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    public void signup(String name, String email, String password, SimpleCallback callback) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    if (result.getUser() != null) {
                        Map<String, Object> profile = new HashMap<>();
                        profile.put("name", name);
                        profile.put("email", email);
                        rootRef.child("users").child(result.getUser().getUid()).updateChildren(profile);
                    }
                    callback.onComplete(true, null);
                })
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    public void sendPasswordReset(String email, SimpleCallback callback) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(u -> callback.onComplete(true, null))
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    public void logout() { auth.signOut(); }

    public void saveFcmToken(String token) {
        String uid = getCurrentUid();
        if (!TextUtils.isEmpty(uid) && !TextUtils.isEmpty(token)) {
            rootRef.child("users").child(uid).child("fcmToken").setValue(token);
        }
    }

    public void generateLinkCode(LinkCodeCallback callback) {
        String uid = getCurrentUid();
        if (TextUtils.isEmpty(uid)) { callback.onError("Not logged in"); return; }

        String code = String.valueOf(100000 + new Random().nextInt(900000));
        String deviceId = rootRef.child("devices").push().getKey();
        if (deviceId == null) deviceId = "dev_" + code;
        long expiresAt = System.currentTimeMillis() + 120_000L;

        Map<String, Object> codeData = new HashMap<>();
        codeData.put("deviceId", deviceId);
        codeData.put("expiresAt", expiresAt);
        codeData.put("parentId", uid);
        codeData.put("used", false);

        rootRef.child("linkCodes").child(code).setValue(codeData);
        rootRef.child("link_codes").child(code).setValue(codeData);

        Map<String, Object> initDevice = new HashMap<>();
        initDevice.put("parentId", uid);
        initDevice.put("linked", false);

        final String finalDeviceId = deviceId;
        rootRef.child("devices").child(deviceId).updateChildren(initDevice)
                .addOnSuccessListener(u -> {
                    rootRef.child("users").child(uid).child("children").child(finalDeviceId).setValue(true);
                    callback.onCodeGenerated(code, finalDeviceId);
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void listenForDeviceLinked(String deviceId, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("linked").addValueEventListener(listener);
    }

    public void removeDeviceLinkedListener(String deviceId, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("linked").removeEventListener(listener);
    }

    public void loadMyChildren(ChildrenCallback callback) {
        String uid = getCurrentUid();
        if (TextUtils.isEmpty(uid)) { callback.onError("Not authenticated"); return; }

        rootRef.child("users").child(uid).child("children")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!snapshot.exists() || snapshot.getChildrenCount() == 0) {
                            callback.onLoaded(new ArrayList<>());
                            return;
                        }
                        List<String> deviceIds = new ArrayList<>();
                        for (DataSnapshot child : snapshot.getChildren()) {
                            if (child.getKey() != null) deviceIds.add(child.getKey());
                        }
                        fetchDevicesByIds(deviceIds, callback);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) { callback.onError(error.getMessage()); }
                });
    }

    private void fetchDevicesByIds(List<String> ids, ChildrenCallback callback) {
        List<ChildDevice> result = new ArrayList<>();
        final int[] remaining = {ids.size()};
        for (String id : ids) {
            rootRef.child("devices").child(id).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override public void onDataChange(@NonNull DataSnapshot snap) {
                    Boolean linked = snap.child("linked").getValue(Boolean.class);
                    if (Boolean.TRUE.equals(linked)) {
                        String name = snap.child("deviceName").getValue(String.class);
                        Long lastSeen = snap.child("lastSeen").getValue(Long.class);
                        result.add(new ChildDevice(id, name != null ? name : "Child Phone",
                                lastSeen != null ? lastSeen : 0L, true));
                    }
                    remaining[0]--;
                    if (remaining[0] == 0) callback.onLoaded(result);
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {
                    remaining[0]--;
                    if (remaining[0] == 0) callback.onLoaded(result);
                }
            });
        }
    }

    public void listenToDevice(String deviceId, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).addValueEventListener(listener);
    }

    public void removeDeviceListener(String deviceId, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).removeEventListener(listener);
    }

    public void fetchInstalledApps(String deviceId, AppsCallback callback) {
        rootRef.child("devices").child(deviceId).child("apps")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot appsSnap) {
                        rootRef.child("settings").child(deviceId)
                                .addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override public void onDataChange(@NonNull DataSnapshot settingsSnap) {
                                        Set<String> blockedSet = parseStringSet(settingsSnap.child("blockedApps"));
                                        Set<String> studySet = parseStringSet(settingsSnap.child("studyApps"));

                                        Map<String, Integer> limitMap = new HashMap<>();
                                        for (DataSnapshot l : settingsSnap.child("perAppLimits").getChildren()) {
                                            if (l.getKey() != null && l.getValue() instanceof Number) {
                                                limitMap.put(unsanitizePackageKey(l.getKey()),
                                                        ((Number) l.getValue()).intValue());
                                            }
                                        }

                                        List<AppInfo> list = new ArrayList<>();
                                        for (DataSnapshot appChild : appsSnap.getChildren()) {
                                            if (appChild.getKey() == null) continue;
                                            String pkg = unsanitizePackageKey(appChild.getKey());
                                            String name = appChild.getValue(String.class);
                                            AppInfo info = new AppInfo(pkg, name != null ? name : pkg, blockedSet.contains(pkg));
                                            info.setStudyApp(studySet.contains(pkg));
                                            Integer lim = limitMap.get(pkg);
                                            info.setDailyLimitMin(lim != null ? lim : 0);
                                            list.add(info);
                                        }
                                        Collections.sort(list, (a, b) -> a.getAppName().compareToIgnoreCase(b.getAppName()));
                                        callback.onLoaded(list);
                                    }
                                    @Override public void onCancelled(@NonNull DatabaseError error) { callback.onError(error.getMessage()); }
                                });
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) { callback.onError(error.getMessage()); }
                });
    }

    public static Set<String> parseStringSet(DataSnapshot snap) {
        Set<String> set = new HashSet<>();
        if (snap == null) return set;
        for (DataSnapshot b : snap.getChildren()) {
            Object v = b.getValue();
            if (v instanceof String) set.add((String) v);
            else if (v instanceof Boolean && Boolean.TRUE.equals(v) && b.getKey() != null) {
                set.add(unsanitizePackageKey(b.getKey()));
            }
        }
        return set;
    }

    public void saveBlockedApps(String deviceId, List<String> blockedPackages, SimpleCallback callback) {
        rootRef.child("settings").child(deviceId).child("blockedApps").setValue(blockedPackages)
                .addOnSuccessListener(u -> callback.onComplete(true, null))
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    public void saveAppControlSettings(String deviceId, List<AppInfo> allApps, SimpleCallback callback) {
        List<String> blocked = new ArrayList<>();
        List<String> studyApps = new ArrayList<>();
        Map<String, Object> perAppLimits = new HashMap<>();
        for (AppInfo app : allApps) {
            if (app.isBlocked()) blocked.add(app.getPackageName());
            if (app.isStudyApp()) studyApps.add(app.getPackageName());
            if (app.getDailyLimitMin() > 0) {
                perAppLimits.put(sanitizePackageKey(app.getPackageName()), app.getDailyLimitMin());
            }
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("blockedApps", blocked);
        updates.put("studyApps", studyApps);
        updates.put("perAppLimits", perAppLimits);
        rootRef.child("settings").child(deviceId).updateChildren(updates)
                .addOnSuccessListener(u -> callback.onComplete(true, null))
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    public void fetchSettings(String deviceId, SettingsCallback callback) {
        rootRef.child("settings").child(deviceId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot s) {
                Integer limit = s.child("dailyLimitMin").getValue(Integer.class);
                String start = s.child("sleepStart").getValue(String.class);
                String end = s.child("sleepEnd").getValue(String.class);
                String pin = s.child("pin").getValue(String.class);
                callback.onLoaded(limit != null ? limit : 120, start != null ? start : "22:00",
                        end != null ? end : "07:00", pin != null ? pin : "1234");
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                callback.onLoaded(120, "22:00", "07:00", "1234");
            }
        });
    }

    public void fetchProScheduleAndTamper(String deviceId, ProSettingsCallback callback) {
        rootRef.child("settings").child(deviceId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot s) {
                List<ScheduleRule> schedules = new ArrayList<>();
                for (DataSnapshot c : s.child("schedules").getChildren()) {
                    ScheduleRule r = c.getValue(ScheduleRule.class);
                    if (r != null) schedules.add(r);
                }
                DataSnapshot t = s.child("antiTamper");
                boolean gs = Boolean.TRUE.equals(t.child("guardSettings").getValue(Boolean.class));
                boolean gp = Boolean.TRUE.equals(t.child("guardPlayStore").getValue(Boolean.class));
                boolean al = Boolean.TRUE.equals(t.child("autoLockNewApps").getValue(Boolean.class));
                callback.onLoaded(schedules, gs, gp, al);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                callback.onLoaded(new ArrayList<>(), false, false, false);
            }
        });
    }

    public void fetchMonitorPrefs(String deviceId, MonitorPrefsCallback callback) {
        rootRef.child("settings").child(deviceId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot s) {
                Boolean monAll = s.child("monitorAllNotifications").getValue(Boolean.class);
                List<String> kws = new ArrayList<>();
                for (DataSnapshot c : s.child("alertKeywords").getChildren()) {
                    Object v = c.getValue();
                    if (v instanceof String) kws.add((String) v);
                }
                callback.onLoaded(monAll == null || monAll, kws);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {
                callback.onLoaded(true, new ArrayList<>());
            }
        });
    }

    public void saveMonitorPrefs(String deviceId, boolean monitorAllNotifs,
                                 List<String> alertKeywords, SimpleCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("monitorAllNotifications", monitorAllNotifs);
        updates.put("alertKeywords", alertKeywords);
        rootRef.child("settings").child(deviceId).updateChildren(updates)
                .addOnSuccessListener(u -> callback.onComplete(true, null))
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    public void saveTimeLimitAndSchedule(String deviceId, int dailyLimitMin,
                                         String sleepStart, String sleepEnd, SimpleCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("dailyLimitMin", dailyLimitMin);
        updates.put("sleepStart", sleepStart);
        updates.put("sleepEnd", sleepEnd);
        rootRef.child("settings").child(deviceId).updateChildren(updates)
                .addOnSuccessListener(u -> callback.onComplete(true, null))
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    public void saveSchedulesAndTamper(String deviceId, List<ScheduleRule> schedules,
                                       boolean guardSettings, boolean guardPlayStore,
                                       boolean autoLockNew, SimpleCallback callback) {
        Map<String, Object> tamper = new HashMap<>();
        tamper.put("guardSettings", guardSettings);
        tamper.put("guardPlayStore", guardPlayStore);
        tamper.put("autoLockNewApps", autoLockNew);
        Map<String, Object> updates = new HashMap<>();
        updates.put("schedules", schedules);
        updates.put("antiTamper", tamper);
        rootRef.child("settings").child(deviceId).updateChildren(updates)
                .addOnSuccessListener(u -> callback.onComplete(true, null))
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }
    public void listenToTimeRequests(String deviceId, ValueEventListener listener) {
        rootRef.child("requests").child(deviceId).addValueEventListener(listener);
    }

    public void removeTimeRequestsListener(String deviceId, ValueEventListener listener) {
        rootRef.child("requests").child(deviceId).removeEventListener(listener);
    }

    public void respondToTimeRequest(String deviceId, String requestId, boolean approve, SimpleCallback callback) {
        rootRef.child("requests").child(deviceId).child(requestId).child("status")
                .setValue(approve ? "APPROVED" : "REJECTED")
                .addOnSuccessListener(u -> callback.onComplete(true, null))
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    public void savePin(String deviceId, String pin, SimpleCallback callback) {
        if (!TextUtils.isEmpty(deviceId)) {
            rootRef.child("settings").child(deviceId).child("pin").setValue(pin)
                    .addOnSuccessListener(u -> callback.onComplete(true, null))
                    .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
        } else {
            loadMyChildren(new ChildrenCallback() {
                @Override public void onLoaded(List<ChildDevice> devices) {
                    for (ChildDevice d : devices) {
                        rootRef.child("settings").child(d.getDeviceId()).child("pin").setValue(pin);
                    }
                    callback.onComplete(true, null);
                }
                @Override public void onError(String message) { callback.onComplete(false, message); }
            });
        }
    }

    public void sendRemoteLock(String deviceId, SimpleCallback callback) {
        Map<String, Object> cmd = new HashMap<>();
        cmd.put("lock", true);
        cmd.put("lockTime", ServerValue.TIMESTAMP);
        rootRef.child("commands").child(deviceId).updateChildren(cmd)
                .addOnSuccessListener(u -> {
                    Map<String, Object> alert = new HashMap<>();
                    alert.put("type", "REMOTE_LOCK");
                    alert.put("message", "Device locked remotely");
                    alert.put("time", ServerValue.TIMESTAMP);
                    rootRef.child("devices").child(deviceId).child("alerts").push().setValue(alert);
                    callback.onComplete(true, null);
                })
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    public void sendInstantBlock(String deviceId, boolean enabled, SimpleCallback callback) {
        rootRef.child("commands").child(deviceId).child("instantBlock").setValue(enabled)
                .addOnSuccessListener(u -> callback.onComplete(true, null))
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    public void listenToInstantBlock(String deviceId, ValueEventListener listener) {
        rootRef.child("commands").child(deviceId).child("instantBlock").addValueEventListener(listener);
    }

    public void removeInstantBlockListener(String deviceId, ValueEventListener listener) {
        rootRef.child("commands").child(deviceId).child("instantBlock").removeEventListener(listener);
    }

    public void sendRemoteSiren(String deviceId, SimpleCallback callback) {
        rootRef.child("commands").child(deviceId).child("siren").setValue(true)
                .addOnSuccessListener(u -> {
                    Map<String, Object> alert = new HashMap<>();
                    alert.put("type", "REMOTE_SIREN");
                    alert.put("message", "Loud siren played on child phone");
                    alert.put("time", ServerValue.TIMESTAMP);
                    rootRef.child("devices").child(deviceId).child("alerts").push().setValue(alert);
                    callback.onComplete(true, null);
                })
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    // ==================== LIVE STREAM COMMANDS & LISTENERS ====================

    public void sendCameraCommand(String deviceId, boolean active, String facing, @Nullable SimpleCallback cb) {
        Map<String, Object> map = new HashMap<>();
        map.put("active", active);
        map.put("facing", facing != null ? facing : "BACK");
        map.put("time", ServerValue.TIMESTAMP);
        rootRef.child("commands").child(deviceId).child("camera").setValue(map)
                .addOnCompleteListener(t -> { if (cb != null) cb.onComplete(t.isSuccessful(), t.getException() != null ? t.getException().getMessage() : null); });
    }

    public void sendAudioCommand(String deviceId, boolean active, @Nullable SimpleCallback cb) {
        Map<String, Object> map = new HashMap<>();
        map.put("active", active);
        map.put("time", ServerValue.TIMESTAMP);
        rootRef.child("commands").child(deviceId).child("audio").setValue(map)
                .addOnCompleteListener(t -> { if (cb != null) cb.onComplete(t.isSuccessful(), t.getException() != null ? t.getException().getMessage() : null); });
    }

    public void sendScreenMirrorCommand(String deviceId, boolean active, String mode, @Nullable SimpleCallback cb) {
        Map<String, Object> map = new HashMap<>();
        map.put("active", active);
        map.put("mode", mode != null ? mode : "AUTO");
        map.put("time", ServerValue.TIMESTAMP);
        rootRef.child("commands").child(deviceId).child("screenMirror").setValue(map)
                .addOnCompleteListener(t -> { if (cb != null) cb.onComplete(t.isSuccessful(), t.getException() != null ? t.getException().getMessage() : null); });
    }

    public void listenToLiveStream(String deviceId, String channel, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("liveStream").child(channel).addValueEventListener(listener);
    }

    public void removeLiveStreamListener(String deviceId, String channel, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("liveStream").child(channel).removeEventListener(listener);
    }

    public void listenToLiveStatus(String deviceId, String channel, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("liveStream").child(channel + "_status").addValueEventListener(listener);
    }

    public void removeLiveStatusListener(String deviceId, String channel, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("liveStream").child(channel + "_status").removeEventListener(listener);
    }

    // ==================== LOCATION & GEOFENCE ====================

    public void listenToLocation(String deviceId, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("location").addValueEventListener(listener);
    }

    public void removeLocationListener(String deviceId, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("location").removeEventListener(listener);
    }

    public void fetchLocationHistory(String deviceId, String dateKey, LocationHistoryCallback callback) {
        rootRef.child("devices").child(deviceId).child("locationHistory").child(dateKey)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<LocationPoint> points = new ArrayList<>();
                        for (DataSnapshot c : snapshot.getChildren()) {
                            LocationPoint p = c.getValue(LocationPoint.class);
                            if (p != null && (p.getLat() != 0 || p.getLng() != 0)) points.add(p);
                        }
                        callback.onLoaded(points);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) { callback.onLoaded(new ArrayList<>()); }
                });
    }

    public void saveSafeZone(String deviceId, String name, double lat, double lng,
                             float radiusMeters, boolean enabled, SimpleCallback callback) {
        Map<String, Object> zone = new HashMap<>();
        zone.put("name", name);
        zone.put("lat", lat);
        zone.put("lng", lng);
        zone.put("radiusMeters", radiusMeters);
        zone.put("enabled", enabled);
        rootRef.child("settings").child(deviceId).child("safeZone").setValue(zone)
                .addOnSuccessListener(u -> callback.onComplete(true, null))
                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
    }

    public void listenToSafeZone(String deviceId, ValueEventListener listener) {
        rootRef.child("settings").child(deviceId).child("safeZone").addValueEventListener(listener);
    }

    public void removeSafeZoneListener(String deviceId, ValueEventListener listener) {
        rootRef.child("settings").child(deviceId).child("safeZone").removeEventListener(listener);
    }

    // ==================== USAGE & MONITORING ====================

    public void fetchUsageForDate(String deviceId, String date, UsageCallback callback) {
        rootRef.child("devices").child(deviceId).child("apps")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot appsSnap) {
                        Map<String, String> nameMap = new HashMap<>();
                        for (DataSnapshot c : appsSnap.getChildren()) {
                            if (c.getKey() != null) nameMap.put(c.getKey(), c.getValue(String.class));
                        }
                        rootRef.child("devices").child(deviceId).child("usage").child(date)
                                .addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override public void onDataChange(@NonNull DataSnapshot usageSnap) {
                                        List<UsageReport> list = new ArrayList<>();
                                        for (DataSnapshot u : usageSnap.getChildren()) {
                                            if (u.getKey() == null) continue;
                                            Long mins = u.getValue(Long.class);
                                            if (mins != null && mins > 0) {
                                                String pkg = unsanitizePackageKey(u.getKey());
                                                String appName = nameMap.containsKey(u.getKey()) ? nameMap.get(u.getKey()) : pkg;
                                                list.add(new UsageReport(pkg, appName, mins));
                                            }
                                        }
                                        Collections.sort(list, (a, b) -> Long.compare(b.getMinutes(), a.getMinutes()));
                                        callback.onLoaded(list);
                                    }
                                    @Override public void onCancelled(@NonNull DatabaseError error) { callback.onLoaded(new ArrayList<>()); }
                                });
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) { callback.onLoaded(new ArrayList<>()); }
                });
    }

    public void fetchWeeklyUsageTotals(String deviceId, List<String> dates, WeeklyUsageCallback callback) {
        rootRef.child("devices").child(deviceId).child("usage")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Map<String, Long> totals = new HashMap<>();
                        for (String date : dates) {
                            long sum = 0L;
                            for (DataSnapshot app : snapshot.child(date).getChildren()) {
                                Long m = app.getValue(Long.class);
                                if (m != null) sum += m;
                            }
                            totals.put(date, sum);
                        }
                        callback.onLoaded(totals);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) { callback.onLoaded(new HashMap<>()); }
                });
    }

    public void listenToAlerts(String deviceId, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("alerts").addValueEventListener(listener);
    }

    public void removeAlertsListener(String deviceId, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("alerts").removeEventListener(listener);
    }

    public void dismissAlert(String deviceId, String alertId) {
        rootRef.child("devices").child(deviceId).child("alerts").child(alertId).removeValue();
    }

    public void listenToEvents(String deviceId, String date, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("events").child(date).addValueEventListener(listener);
    }

    public void removeEventsListener(String deviceId, String date, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("events").child(date).removeEventListener(listener);
    }

    public void listenToNotifications(String deviceId, String date, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("notifications").child(date).addValueEventListener(listener);
    }

    public void removeNotificationsListener(String deviceId, String date, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("notifications").child(date).removeEventListener(listener);
    }

    public void listenToSocialAlerts(String deviceId, String date, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("socialAlerts").child(date).addValueEventListener(listener);
    }

    public void removeSocialAlertsListener(String deviceId, String date, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("socialAlerts").child(date).removeEventListener(listener);
    }

    public void listenToFlaggedImages(String deviceId, String date, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("flaggedImages").child(date).addValueEventListener(listener);
    }

    public void removeFlaggedImagesListener(String deviceId, String date, ValueEventListener listener) {
        rootRef.child("devices").child(deviceId).child("flaggedImages").child(date).removeEventListener(listener);
    }

    public void deleteFlaggedImage(String deviceId, String date, String itemId) {
        rootRef.child("devices").child(deviceId).child("flaggedImages").child(date).child(itemId).removeValue();
    }

    // ==================== CONNECT CHILD BY EMAIL ====================

    public void fetchAvailableEmailAccounts(EmailOptionsCallback callback) {
        rootRef.child("linkCodes").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<EmailChildOption> list = new ArrayList<>();
                for (DataSnapshot c : snapshot.getChildren()) {
                    String key = c.getKey();
                    if (key != null && key.startsWith("email_")) {
                        String email = c.child("email").getValue(String.class);
                        String devId = c.child("deviceId").getValue(String.class);
                        String devName = c.child("deviceName").getValue(String.class);
                        if (!TextUtils.isEmpty(email) && !TextUtils.isEmpty(devId)) {
                            list.add(new EmailChildOption(
                                    email, devId, devName != null ? devName : "Child Phone"));
                        }
                    }
                }
                callback.onLoaded(list);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onLoaded(new ArrayList<>());
            }
        });
    }

    public void connectChildByEmail(String rawEmail, SimpleCallback callback) {
        String uid = getCurrentUid();
        if (TextUtils.isEmpty(uid)) {
            callback.onComplete(false, "Parent account not logged in");
            return;
        }
        String email = rawEmail != null ? rawEmail.trim().toLowerCase(Locale.US) : "";
        if (TextUtils.isEmpty(email)) {
            callback.onComplete(false, "Please enter child email");
            return;
        }

        String lookupKey = "email_" + sanitizePackageKey(email);
        rootRef.child("linkCodes").child(lookupKey)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!snapshot.exists()) {
                            callback.onComplete(false, "No ChildApp account found with: " + email);
                            return;
                        }
                        String deviceId = snapshot.child("deviceId").getValue(String.class);
                        String deviceName = snapshot.child("deviceName").getValue(String.class);
                        if (TextUtils.isEmpty(deviceId)) {
                            callback.onComplete(false, "Invalid child device record");
                            return;
                        }

                        Map<String, Object> devUpdates = new HashMap<>();
                        devUpdates.put("parentId", uid);
                        devUpdates.put("linked", true);
                        devUpdates.put("childEmail", email);
                        if (!TextUtils.isEmpty(deviceName)) {
                            devUpdates.put("deviceName", deviceName);
                        }

                        rootRef.child("devices").child(deviceId).updateChildren(devUpdates)
                                .addOnSuccessListener(u -> {
                                    rootRef.child("users").child(uid).child("children").child(deviceId).setValue(true);
                                    rootRef.child("linkCodes").child(lookupKey).child("parentId").setValue(uid);
                                    callback.onComplete(true, deviceId);
                                })
                                .addOnFailureListener(e -> callback.onComplete(false, e.getMessage()));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onComplete(false, error.getMessage());
                    }
                });
    }

    public static String sanitizePackageKey(String packageName) {
        return packageName.replace(".", "_dot_")
                .replace("#", "_")
                .replace("$", "_")
                .replace("[", "_")
                .replace("]", "_");
    }

    public static String unsanitizePackageKey(String key) {
        if (key == null) return "";
        if (key.contains("_dot_")) return key.replace("_dot_", ".");
        if (key.contains(",")) return key.replace(",", ".");
        if (!key.contains(".")) return key.replace("_", ".");
        return key;
    }
}
