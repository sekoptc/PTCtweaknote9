package com.ptc.tweaknote9;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Re-applies active Exynos 9810 / One UI 8.0 profile & enabled tweaks automatically on reboot.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)) {
            return;
        }
        final Context appCtx = context.getApplicationContext();
        final BackupManager backup = new BackupManager(appCtx);
        if (!backup.isApplyOnBoot()) return;

        Lang.set(backup.getLanguage());
        final PendingResult pr = goAsync();
        new Thread(() -> {
            try {
                Thread.sleep(7000L);
                if (ShellBridge.checkRoot(true) || ShellBridge.isShizukuGranted()) {
                    String prof = backup.getActiveProfile();
                    if (!TweakEngine.PROFILE_NONE.equals(prof)) {
                        TweakEngine.applyProfile(appCtx, backup, prof);
                    }
                    for (TweakEngine.TweakItem t : TweakEngine.getAllTweaks()) {
                        if (backup.isTweakEnabled(t.id)) {
                            TweakEngine.applySingle(backup, t.id, true);
                        }
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                try { pr.finish(); } catch (Throwable ignored) {}
            }
        }).start();
    }
}
