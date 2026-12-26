package com.ptc.tweaknote9;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)) return;
        final Context app = context.getApplicationContext();
        final BackupManager b = new BackupManager(app);
        if (!b.isApplyOnBoot()) return;
        Lang.set(b.getLanguage());
        final PendingResult pr = goAsync();
        new Thread(() -> {
            try {
                Thread.sleep(7000L);
                if (ShellBridge.checkRoot(true) || ShellBridge.isShizukuGranted()) {
                    String prof = b.getActiveProfile();
                    if (!TweakEngine.PROFILE_NONE.equals(prof)) {
                        TweakEngine.applyProfile(app, b, prof, null);
                    }
                    for (TweakEngine.TweakItem t : TweakEngine.getAllTweaks()) {
                        if (!b.isTweakEnabled(t.id)) continue;
                        if ("auto_sync_boot_only".equals(t.id)) {
                            ShellBridge.exec("cmd content set-master-sync-automatically true 2>/dev/null || true");
                            Thread.sleep(15000L);
                        }
                        TweakEngine.applySingle(b, t.id, true);
                    }
                    for (String p : b.getScaledPackages()) {
                        TweakEngine.setAppDownscale(b, p, b.getAppScale(p));
                    }
                    TweakEngine.ensureAlarmWhitelisted();
                }
            } catch (Throwable ignored) {
            } finally {
                try { pr.finish(); } catch (Throwable ignored) {}
            }
        }).start();
    }
}
