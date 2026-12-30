package dev.orbit.home;

import android.content.ComponentName;
import android.service.notification.StatusBarNotification;
import java.util.LinkedHashSet;
import org.json.JSONArray;
import android.content.Context;
import android.os.SystemClock;
import android.service.notification.NotificationListenerService;

public class Listener extends NotificationListenerService {
    private static volatile boolean connected;
    private static long retryAt;
    static volatile String packages = "[]";

    private void refresh() {
        if (!connected) return;
        try {
            StatusBarNotification[] active = getActiveNotifications();
            if (active == null) return;
            LinkedHashSet<String> names = new LinkedHashSet<>();
            for (StatusBarNotification item : active) {
                if (item.isClearable() && !item.isOngoing() && item.getUser().equals(android.os.Process.myUserHandle()))
                    names.add(item.getPackageName());
            }
            packages = new JSONArray(names).toString();
        } catch (SecurityException denied) {
            packages = "[]";
        }
    }

    @Override public void onNotificationPosted(StatusBarNotification item) { refresh(); }
    @Override public void onNotificationRemoved(StatusBarNotification item) { refresh(); }

    @Override public void onListenerConnected() {
        super.onListenerConnected();
        connected = true;
        refresh();
    }

    @Override public void onListenerDisconnected() {
        connected = false;
        packages = "[]";
        super.onListenerDisconnected();
    }

    @Override public void onDestroy() {
        connected = false;
        packages = "[]";
        super.onDestroy();
    }

    static void ensureConnected(Context context) {
        long now = SystemClock.elapsedRealtime();
        if (connected || now < retryAt) return;
        retryAt = now + 30000;
        try {
            requestRebind(new ComponentName(context, Listener.class));
        } catch (SecurityException e) {
            android.util.Log.w("Orbit", "Listener rebind unavailable", e);
        }
    }
}
