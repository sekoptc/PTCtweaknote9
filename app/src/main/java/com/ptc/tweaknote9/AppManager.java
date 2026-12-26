package com.ptc.tweaknote9;

import java.util.Arrays;
import java.util.List;

/**
 * Samsung One UI 8.0 bloatware remover & background app freezer (all reversible).
 */
public final class AppManager {

    public static final class AppEntry {
        public final String pkg;
        public final String label;
        public final String noteVi;
        public final String noteEn;

        public AppEntry(String pkg, String label, String noteVi, String noteEn) {
            this.pkg = pkg;
            this.label = label;
            this.noteVi = noteVi;
            this.noteEn = noteEn;
        }
    }

    public static final List<AppEntry> BLOAT_LIST = Arrays.asList(
            new AppEntry("com.samsung.android.bixby.agent", "Bixby Voice", "Trợ lý Bixby chạy nền", "Bixby assistant daemon"),
            new AppEntry("com.samsung.android.bixby.wakeup", "Bixby Wakeup", "Lắng nghe từ khóa nền", "Background wake word"),
            new AppEntry("com.samsung.android.app.spage", "Samsung Free", "Trang tin bên trái màn chính", "Samsung Free feed"),
            new AppEntry("com.samsung.android.arzone", "AR Zone", "Ứng dụng AR ít dùng", "Rarely used AR apps"),
            new AppEntry("com.samsung.android.aremoji", "AR Emoji", "Dịch vụ AR Emoji", "AR Emoji service"),
            new AppEntry("com.samsung.android.game.gos", "Game Optimizing Service", "Thường bóp FPS khi nóng", "Often throttles games"),
            new AppEntry("com.samsung.android.game.gametools", "Game Booster", "Overlay chơi game", "Game overlay service"),
            new AppEntry("com.samsung.android.mateagent", "Galaxy Friends", "Phụ kiện Samsung nền", "Galaxy Friends agent"),
            new AppEntry("com.samsung.android.app.tips", "Samsung Tips", "Mẹo sử dụng Samsung", "Samsung Tips app"),
            new AppEntry("com.microsoft.skydrive", "OneDrive", "Đồng bộ đám mây nền", "Background cloud sync"),
            new AppEntry("com.facebook.services", "Facebook Services", "Tiến trình nền Facebook", "Facebook background"),
            new AppEntry("com.facebook.appmanager", "Facebook App Manager", "Trình cập nhật Facebook", "Facebook updater"),
            new AppEntry("com.facebook.system", "Facebook Installer", "Cài đặt nền Facebook", "Facebook installer")
    );

    public static final List<AppEntry> BG_DRAINERS = Arrays.asList(
            new AppEntry("com.facebook.katana", "Facebook", "Đóng băng ngầm tiết kiệm pin", "Freeze background drain"),
            new AppEntry("com.instagram.android", "Instagram", "Hạn chế chạy ngầm", "Limit background run"),
            new AppEntry("com.zhiliaoapp.musically", "TikTok", "Đóng băng khi không mở", "Freeze when closed"),
            new AppEntry("com.ss.android.ugc.trill", "TikTok (VN/SEA)", "Đóng băng khi không mở", "Freeze when closed"),
            new AppEntry("com.shopee.vn", "Shopee", "Ngăn quảng cáo & chạy ngầm", "Stop background drain"),
            new AppEntry("com.zing.zalo", "Zalo", "Tùy chọn nếu ít dùng nền", "Optional background limit")
    );

    private AppManager() {}

    public static boolean setFrozen(BackupManager backup, String pkg, boolean freeze) {
        if (!ShellBridge.isAnyAvailable()) return false;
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
        if (!ShellBridge.isAnyAvailable()) return false;
        ShellBridge.Result r = ShellBridge.exec((disable ? "pm disable-user --user 0 " : "pm enable ")
                + ShellBridge.shellQuote(pkg));
        if (r.ok()) {
            if (disable) backup.addDisabledPackage(pkg);
            else backup.removeDisabledPackage(pkg);
        }
        return r.ok();
    }

    public static boolean uninstallUser0(BackupManager backup, String pkg) {
        if (!ShellBridge.isAnyAvailable()) return false;
        ShellBridge.Result r = ShellBridge.exec("pm uninstall -k --user 0 " + ShellBridge.shellQuote(pkg));
        if (r.ok()) backup.addUninstalledPackage(pkg);
        return r.ok();
    }

    public static boolean restoreUninstalled(BackupManager backup, String pkg) {
        if (!ShellBridge.isAnyAvailable()) return false;
        ShellBridge.Result r = ShellBridge.exec("cmd package install-existing " + ShellBridge.shellQuote(pkg));
        if (r.ok()) backup.removeUninstalledPackage(pkg);
        return r.ok();
    }
}
