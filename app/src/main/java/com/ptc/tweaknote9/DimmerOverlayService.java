package com.ptc.tweaknote9;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/**
 * Pure black translucent screen dimmer overlay for Galaxy Note9 green-tint workaround.
 * Hard-capped at 85% opacity so the screen can never become completely unreadable.
 */
public class DimmerOverlayService extends Service {

    private static final String CHANNEL_ID = "ptc_dimmer_overlay";
    private static final int NOTIF_ID = 1002;

    public static final String ACTION_START = "com.ptc.tweaknote9.action.DIMMER_START";
    public static final String ACTION_STOP = "com.ptc.tweaknote9.action.DIMMER_STOP";
    public static final String ACTION_UPDATE = "com.ptc.tweaknote9.action.DIMMER_UPDATE";

    private static volatile boolean running = false;

    private WindowManager wm;
    private View overlayView;
    private BackupManager backup;

    public static boolean isRunning() {
        return running;
    }

    public static void start(Context ctx) {
        Intent i = new Intent(ctx, DimmerOverlayService.class);
        i.setAction(ACTION_START);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.startForegroundService(i);
        } else {
            ctx.startService(i);
        }
    }

    public static void stop(Context ctx) {
        Intent i = new Intent(ctx, DimmerOverlayService.class);
        i.setAction(ACTION_STOP);
        ctx.startService(i);
    }

    public static void updateAlpha(Context ctx) {
        if (!running) return;
        Intent i = new Intent(ctx, DimmerOverlayService.class);
        i.setAction(ACTION_UPDATE);
        ctx.startService(i);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        backup = new BackupManager(this);
        Lang.set(backup.getLanguage());
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        ensureChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : ACTION_START;

        if (ACTION_STOP.equals(action)) {
            removeOverlay();
            running = false;
            backup.setDimmerEnabled(false);
            try { stopForeground(true); } catch (Throwable ignored) {}
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!Settings.canDrawOverlays(this)) {
            running = false;
            backup.setDimmerEnabled(false);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_UPDATE.equals(action)) {
            applyColor();
            updateNotification();
            return START_STICKY;
        }

        running = true;
        backup.setDimmerEnabled(true);
        startForeground(NOTIF_ID, buildNotification());
        showOverlay();
        return START_STICKY;
    }

    private void showOverlay() {
        if (wm == null) return;
        if (overlayView == null) {
            overlayView = new View(this);
            int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;

            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.TOP | Gravity.START;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                params.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }
            applyColor();
            try {
                wm.addView(overlayView, params);
            } catch (Throwable t) {
                overlayView = null;
                running = false;
            }
        } else {
            applyColor();
        }
    }

    private void applyColor() {
        if (overlayView == null) return;
        int pct = Math.max(0, Math.min(85, backup.getDimmerAlphaPct()));
        int alpha = Math.round((pct / 100f) * 255f);
        overlayView.setBackgroundColor(Color.argb(alpha, 0, 0, 0));
    }

    private void removeOverlay() {
        if (wm != null && overlayView != null) {
            try { wm.removeView(overlayView); } catch (Throwable ignored) {}
            overlayView = null;
        }
    }

    @Override
    public void onDestroy() {
        removeOverlay();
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
                        "Black Dimmer Overlay",
                        NotificationManager.IMPORTANCE_LOW);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
        }
    }

    private Notification buildNotification() {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 1, openIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        return b.setSmallIcon(R.drawable.ic_tile_dimmer)
                .setContentTitle(Lang.t("Lớp phủ đen đang bật", "Black Dimmer active"))
                .setContentText(Lang.t("Độ phủ: " + backup.getDimmerAlphaPct() + "%",
                        "Opacity: " + backup.getDimmerAlphaPct() + "%"))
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
