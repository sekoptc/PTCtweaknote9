package com.ptc.tweaknote9;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Dynamically scans installed apps on DuhanROM V5.3 (One UI 8.0),
 * deduplicates strictly by packageName, attaches real app icons,
 * identifies known bloatware, and protects Alarm + Galaxy Store + Good Lock.
 */
public final class AppManager {

    public static final class ScannedApp {
        public final String pkg;
        public final String label;
        public final Drawable icon;
        public final boolean isBloat;
        public final boolean isProtected;
        public final boolean isUserApp;

        public ScannedApp(String pkg, String label, Drawable icon,
                          boolean isBloat, boolean isProtected, boolean isUserApp) {
            this.pkg = pkg;
            this.label = label;
            this.icon = icon;
            this.isBloat = isBloat;
            this.isProtected = isProtected;
            this.isUserApp = isUserApp;
        }
    }

    // STRICTLY PROTECTED per user request: Alarm, Galaxy Store, Good Lock & modules, core System
    private static final Set<String> PROTECTED_PREFIXES = new HashSet<>(Arrays.asList(
            "com.sec.android.app.clockpackage",
            "com.sec.android.app.samsungapps",
            "com.samsung.android.goodlock",
            "com.samsung.android.sidegesturepad",
            "com.samsung.android.qstuner",
            "com.samsung.android.themedesigner",
            "com.samsung.android.soundassistant",
            "com.samsung.android.app.homestar",
            "com.samsung.android.multistar",
            "com.samsung.android.lockstar",
            "com.samsung.android.keysafe",
            "com.samsung.android.keyscafe",
            "com.sec.android.app.camera",
            "com.samsung.android.app.notes"
    ));

    // Known One UI / DuhanROM V5.3 safe bloatware signatures
    private static final Set<String> BLOAT_SIGS = new HashSet<>(Arrays.asList(
            "com.samsung.android.bixby.agent",
            "com.samsung.android.bixby.wakeup",
            "com.samsung.android.bixbyvision.framework",
            "com.samsung.android.app.spage",
            "com.samsung.android.arzone",
            "com.samsung.android.aremoji",
            "com.samsung.android.aremojieditor",
            "com.samsung.android.game.gos",
            "com.samsung.android.game.gametools",
            "com.samsung.android.game.gamehome",
            "com.samsung.android.mateagent",
            "com.samsung.android.app.tips",
            "com.samsung.android.kidsinstaller",
            "com.samsung.android.app.watchmanagerstub",
            "com.samsung.android.svoiceime",
            "com.microsoft.skydrive",
            "com.microsoft.appmanager",
            "com.facebook.services",
            "com.facebook.appmanager",
            "com.facebook.system"
    ));

    private AppManager() {}

    public static boolean isProtected(String pkg) {
        if (pkg == null) return true;
        if (PROTECTED_PREFIXES.contains(pkg)) return true;
        for (String p : PROTECTED_PREFIXES) {
            if (pkg.startsWith(p)) return true;
        }
        return false;
    }

    public static List<ScannedApp> scanBloatAndUserApps(Context ctx) {
        List<ScannedApp> bloat = new ArrayList<>();
        List<ScannedApp> userApps = new ArrayList<>();
        Set<String> seenPkg = new HashSet<>();

        PackageManager pm = ctx.getPackageManager();
        List<ApplicationInfo> installed = pm.getInstalledApplications(0);
        String selfPkg = ctx.getPackageName();

        for (ApplicationInfo ai : installed) {
            if (ai == null || ai.packageName == null) continue;
            String pkg = ai.packageName.trim();
            if (pkg.isEmpty() || pkg.equals(selfPkg)) continue;
            // Strict deduplication by packageName
            if (!seenPkg.add(pkg)) continue;

            boolean prot = isProtected(pkg);
            boolean isUser = (ai.flags & ApplicationInfo.FLAG_SYSTEM) == 0;
            boolean isBloat = !prot && BLOAT_SIGS.contains(pkg);

            if (isBloat) {
                bloat.add(new ScannedApp(pkg, safeLabel(pm, ai), safeIcon(pm, ai), true, false, isUser));
            } else if (isUser && !prot) {
                userApps.add(new ScannedApp(pkg, safeLabel(pm, ai), safeIcon(pm, ai), false, false, true));
            }
        }
        Collections.sort(bloat, (a, b) -> {
            int c = a.label.compareToIgnoreCase(b.label);
            return c != 0 ? c : a.pkg.compareToIgnoreCase(b.pkg);
        });
        Collections.sort(userApps, (a, b) -> {
            int c = a.label.compareToIgnoreCase(b.label);
            return c != 0 ? c : a.pkg.compareToIgnoreCase(b.pkg);
        });

        List<ScannedApp> combined = new ArrayList<>(bloat);
        combined.addAll(userApps);
        return combined;
    }

    private static String safeLabel(PackageManager pm, ApplicationInfo ai) {
        try {
            CharSequence c = pm.getApplicationLabel(ai);
            return c != null ? c.toString() : ai.packageName;
        } catch (Throwable t) {
            return ai.packageName;
        }
    }

    private static Drawable safeIcon(PackageManager pm, ApplicationInfo ai) {
        try {
            return pm.getApplicationIcon(ai);
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean setFrozen(BackupManager backup, String pkg, boolean freeze) {
        if (isProtected(pkg) || !ShellBridge.isAnyAvailable()) return false;
        String q = ShellBridge.shellQuote(pkg);
        if (freeze) {
            ShellBridge.exec("cmd appops set " + q + " RUN_IN_BACKGROUND ignore 2>/dev/null || true");
            ShellBridge.exec("cmd appops set " + q + " RUN_ANY_IN_BACKGROUND ignore 2>/dev/null || true");
            ShellBridge.exec("am set-inactive " + q + " true 2>/dev/null || true");
            ShellBridge.exec("am force-stop " + q + " 2>/dev/null || true");
            backup.addFrozenPackage(pkg);
        } else {
            ShellBridge.exec("cmd appops set " + q + " RUN_IN_BACKGROUND default 2>/dev/null || true");
            ShellBridge.exec("cmd appops set " + q + " RUN_ANY_IN_BACKGROUND default 2>/dev/null || true");
            ShellBridge.exec("am set-inactive " + q + " false 2>/dev/null || true");
            backup.removeFrozenPackage(pkg);
        }
        return true;
    }

    public static boolean setDisabled(BackupManager backup, String pkg, boolean disable) {
        if (isProtected(pkg) || !ShellBridge.isAnyAvailable()) return false;
        ShellBridge.Result r = ShellBridge.exec((disable ? "pm disable-user --user 0 " : "pm enable ")
                + ShellBridge.shellQuote(pkg));
        if (r.ok()) {
            if (disable) backup.addDisabledPackage(pkg);
            else backup.removeDisabledPackage(pkg);
        }
        return r.ok();
    }
}
