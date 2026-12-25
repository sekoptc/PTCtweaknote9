package com.ptc.tweaknote9;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/**
 * Re-applies active Exynos 9810 / One UI 8.0 profile and restarts enabled screen guards on boot.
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
                Thread.sleep(6000L);
                if (RootShell.checkRoot(true)) {
                    String profile = backup.getActiveProfile();
                    if (!"none".equals(profile)) {
                        TweakEngine.applyProfile(appCtx, backup, profile);
                    }
                    // Also re-apply any individual toggles saved
                    for (TweakEngine.TweakItem item : TweakEngine.getAllTweaks()) {
                        if (backup.isTweakEnabled(item.id)) {
                            TweakEngine.applySingle(appCtx, backup, item.id, true);
                        }
                    }
                }
                if (backup.isGuardEnabled()) {
                    BrightnessGuardService.start(appCtx);
                }
                if (backup.isDimmerEnabled() && Settings.canDrawOverlays(appCtx)) {
                    DimmerOverlayService.start(appCtx);
                }
            } catch (Throwable ignored) {
            } finally {
                try { pr.finish(); } catch (Throwable ignored) {}
            }
        }).start();
    }
}
