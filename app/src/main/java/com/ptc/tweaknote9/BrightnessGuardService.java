package com.ptc.tweaknote9;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;

/**
 * Anti-Thermal Brightness Guard for Galaxy Note9 OLED green-tint mitigation.
 * Locks hardware screen brightness at the user's manual target regardless of heat,
 * and AUTOMATICALLY pauses/releases the lock when battery <= 5%.
 */
public class BrightnessGuardService extends Service {

    private static final String CHANNEL_ID = "ptc_brightness_guard";
    private static final int NOTIF_ID = 1001;
    private static final long CHECK_INTERVAL_MS = 2500L;

    public static final String ACTION_START = "com.ptc.tweaknote9.action.GUARD_START";
    public static final String ACTION_STOP = "com.ptc.tweaknote9.action.GUARD_STOP";
    public static final String ACTION_REFRESH = "com.ptc.tweaknote9.action.GUARD_REFRESH";

    private static volatile boolean running = false;
    private static volatile boolean pausedLowBattery = false;
    private static volatile int lastBatteryPct = 100;

    private BackupManager backup;
    private Handler handler;
    private boolean receiverRegistered = false;
    private String backlightPath = "";
    private int backlightMax = 255;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (level >= 0 && scale > 0) {
                lastBatteryPct = (level * 100) / scale;
                boolean shouldPause = backup.isAutoReleaseAt5Pct() && lastBatteryPct <= 5;
                if (shouldPause != pausedLowBattery) {
                    pausedLowBattery = shouldPause;
                    RootShell.addLog(pausedLowBattery
                            ? "BrightnessGuard: AUTO-RELEASED (battery " + lastBatteryPct + "% <= 5%)"
                            : "BrightnessGuard: RESUMED (battery " + lastBatteryPct + "%)");
                    updateNotification();
                }
            }
        }
    };

    private final Runnable enforceTask = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            enforceBrightness();
            handler.postDelayed(this, CHECK_INTERVAL_MS);
        }
    };

    public static boolean isRunning() {
        return running;
    }

    public static boolean isPausedLowBattery() {
        return pausedLowBattery;
    }

    public static void start(Context ctx) {
        Intent i = new Intent(ctx, BrightnessGuardService.class);
        i.setAction(ACTION_START);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.startForegroundService(i);
        } else {
            ctx.startService(i);
        }
    }

    public static void stop(Context ctx) {
        Intent i = new Intent(ctx, BrightnessGuardService.class);
        i.setAction(ACTION_STOP);
        ctx.startService(i);
    }

    public static void refresh(Context ctx) {
        if (!running) return;
        Intent i = new Intent(ctx, BrightnessGuardService.class);
        i.setAction(ACTION_REFRESH);
        ctx.startService(i);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        backup = new BackupManager(this);
        Lang.set(backup.getLanguage());
        handler = new Handler(Looper.getMainLooper());
        ensureChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;
        if (ACTION_STOP.equals(action)) {
            stopGuard();
            stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_REFRESH.equals(action)) {
            enforceBrightness();
            updateNotification();
            return START_STICKY;
        }

        running = true;
        backup.setGuardEnabled(true);
        startForeground(NOTIF_ID, buildNotification());

        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            Intent sticky = registerReceiver(batteryReceiver, filter);
            receiverRegistered = true;
            if (sticky != null) {
                int level = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (level >= 0 && scale > 0) {
                    lastBatteryPct = (level * 100) / scale;
                    pausedLowBattery = backup.isAutoReleaseAt5Pct() && lastBatteryPct <= 5;
                }
            }
        }

        // Probe backlight path off main thread
        new Thread(() -> {
            if (RootShell.isRootAvailable()) {
                KernelProbe.ProbeInfo info = KernelProbe.probe(false);
                backlightPath = info.backlightPath;
                backlightMax = info.backlightMax > 0 ? info.backlightMax : 255;
            }
            enforceBrightness();
        }).start();

        handler.removeCallbacks(enforceTask);
        handler.postDelayed(enforceTask, 800L);
        updateNotification();
        return START_STICKY;
    }

    private void enforceBrightness() {
        if (!running) return;
        if (backup.isAutoReleaseAt5Pct() && lastBatteryPct <= 5) {
            pausedLowBattery = true;
            return;
        }
        pausedLowBattery = false;

        final int target = backup.getGuardBrightness();

        // 1. Android Settings.System (fast path if WRITE_SETTINGS granted)
        try {
            if (Settings.System.canWrite(this)) {
                int mode = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
                if (mode != Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL) {
                    Settings.System.putInt(getContentResolver(),
                            Settings.System.SCREEN_BRIGHTNESS_MODE,
                            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                }
                int cur = Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, target);
                if (Math.abs(cur - target) > 2) {
                    Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, target);
                }
            }
        } catch (Throwable ignored) {}

        // 2. Root override (bypasses Samsung thermal dimming when SDHMS forces lower brightness)
        new Thread(() -> {
            if (!RootShell.isRootAvailable()) return;
            String curMode = RootShell.getSetting("system", "screen_brightness_mode");
            if (!"0".equals(curMode)) {
                RootShell.execQuiet("settings put system screen_brightness_mode 0");
            }
            String curStr = RootShell.getSetting("system", "screen_brightness");
            int curVal = -1;
            try { curVal = Integer.parseInt(curStr); } catch (NumberFormatException ignored) {}
            if (curVal < 0 || Math.abs(curVal - target) > 2) {
                RootShell.execQuiet("settings put system screen_brightness " + target);
            }
            if (backlightPath != null && !backlightPath.isEmpty()) {
                int scaled = Math.round((target / 255f) * backlightMax);
                if (scaled < 1) scaled = 1;
                String hwCurStr = RootShell.readFile(backlightPath);
                int hwCur = -1;
                try { hwCur = Integer.parseInt(hwCurStr); } catch (NumberFormatException ignored) {}
                // Only push up if thermal limiter pulled hardware backlight below target threshold
                if (hwCur >= 0 && hwCur + Math.max(2, backlightMax / 50) < scaled) {
                    RootShell.writeFileQuiet(backlightPath, String.valueOf(scaled));
                }
            }
        }).start();
    }

    private void stopGuard() {
        running = false;
        pausedLowBattery = false;
        backup.setGuardEnabled(false);
        handler.removeCallbacks(enforceTask);
        if (receiverRegistered) {
            try { unregisterReceiver(batteryReceiver); } catch (Throwable ignored) {}
            receiverRegistered = false;
        }
        try { stopForeground(true); } catch (Throwable ignored) {}
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(enforceTask);
        if (receiverRegistered) {
            try { unregisterReceiver(batteryReceiver); } catch (Throwable ignored) {}
            receiverRegistered = false;
        }
        running = false;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID,
                        "Brightness Guard",
                        NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
        }
    }

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, openIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        int pct = Math.round((backup.getGuardBrightness() / 255f) * 100f);
        String title = pausedLowBattery
                ? Lang.t("Khóa sáng tạm dừng (Pin ≤ 5%)", "Brightness Guard paused (Battery ≤ 5%)")
                : Lang.t("Đang khóa sáng chống hạ nhiệt", "Anti-Thermal Brightness Guard active");
        String text = pausedLowBattery
                ? Lang.t("Đã nhả khóa tự động để bảo vệ pin.", "Auto-released to conserve battery.")
                : Lang.t("Mức sáng thủ công: " + pct + "% (" + backup.getGuardBrightness() + "/255)",
                        "Manual target: " + pct + "% (" + backup.getGuardBrightness() + "/255)");

        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        return b.setSmallIcon(R.drawable.ic_tile_guard)
                .setContentTitle(title)
                .setContentText(text)
                .setOngoing(true)
                .setContentIntent(pi)
                .build();
    }

    private void updateNotification() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && running) {
                nm.notify(NOTIF_ID, buildNotification());
            }
        } catch (Throwable ignored) {}
    }
}
