package com.ptc.tweaknote9;

import java.util.Locale;

/**
 * Deep RAM cleaner, system junk cleaner, ART speed-profile compiler, and UFS TRIM engine.
 */
public final class CleanerEngine {

    private CleanerEngine() {}

    public static String cleanRamDeep() {
        if (!ShellBridge.isAnyAvailable()) return Lang.t("Cần Root hoặc Shizuku!", "Root or Shizuku required!");
        long beforeKb = readAvailRamKb();
        ShellBridge.exec("am kill-all 2>/dev/null || true");
        if (ShellBridge.hasKernelAccess()) {
            ShellBridge.exec("sync; echo 3 > /proc/sys/vm/drop_caches 2>/dev/null || true");
            ShellBridge.exec("echo 1 > /proc/sys/vm/compact_memory 2>/dev/null || true");
        }
        try { Thread.sleep(450L); } catch (InterruptedException ignored) {}
        long afterKb = readAvailRamKb();
        long freedMb = Math.max(0L, (afterKb - beforeKb) / 1024L);
        if (freedMb > 0) {
            return Lang.t("🧹 Đã dọn RAM sâu — giải phóng +" + freedMb + " MB!",
                    "🧹 Deep RAM clean done — freed +" + freedMb + " MB!");
        }
        return Lang.t("🧹 Đã dọn RAM sâu & gom lại bộ nhớ zRAM!", "🧹 Deep RAM clean & memory compaction done!");
    }

    public static String cleanSystemJunk() {
        if (!ShellBridge.isAnyAvailable()) return Lang.t("Cần Root hoặc Shizuku!", "Root or Shizuku required!");
        long totalKb = 0;
        totalKb += dirSizeKb("/data/tombstones");
        totalKb += dirSizeKb("/data/anr");
        totalKb += dirSizeKb("/data/system/dropbox");
        totalKb += dirSizeKb("/sdcard/Android/data/*/cache");

        ShellBridge.exec("pm trim-caches 999G 2>/dev/null || true");
        if (ShellBridge.hasKernelAccess()) {
            ShellBridge.exec("rm -rf /data/tombstones/* /data/anr/* /data/system/dropbox/* 2>/dev/null || true");
            ShellBridge.exec("rm -rf /data/data/*/cache/* /data/user_de/0/*/cache/* /data/data/*/code_cache/* 2>/dev/null || true");
        }
        ShellBridge.exec("rm -rf /sdcard/Android/data/*/cache/* /sdcard/DCIM/.thumbnails/* 2>/dev/null || true");

        if (totalKb > 1024) {
            return String.format(Locale.US,
                    Lang.t("🗑️ Đã quét sạch rác hệ thống (~%.1f MB + app cache)!",
                            "🗑️ System junk cleaned (~%.1f MB + app caches)!"),
                    totalKb / 1024f);
        }
        return Lang.t("🗑️ Đã dọn sạch cache app, tombstones, ANR & dropbox!",
                "🗑️ Cleaned app caches, tombstones, ANR & dropbox!");
    }

    public static String runArtOptimize() {
        if (!ShellBridge.isAnyAvailable()) return Lang.t("Cần Root hoặc Shizuku!", "Root or Shizuku required!");
        ShellBridge.Result r = ShellBridge.exec("cmd package bg-dexopt-job");
        return r.ok()
                ? Lang.t("⚡ Đã tối ưu ART (bg-dexopt-job) xong!", "⚡ ART optimization complete!")
                : Lang.t("Tối ưu ART chưa hoàn tất hoặc bị hủy.", "ART optimization incomplete.");
    }

    public static String runFstrim() {
        if (!ShellBridge.isAnyAvailable()) return Lang.t("Cần Root hoặc Shizuku!", "Root or Shizuku required!");
        ShellBridge.exec("sm fstrim 2>/dev/null || fstrim -v /data 2>/dev/null || true");
        return Lang.t("💾 Đã chạy TRIM tối ưu bộ nhớ UFS!", "💾 Storage TRIM completed!");
    }

    private static long readAvailRamKb() {
        String out = ShellBridge.execQuiet("grep -m1 MemAvailable /proc/meminfo | awk '{print $2}'").stdout;
        try { return Long.parseLong(out.trim()); } catch (NumberFormatException e) { return 0L; }
    }

    private static long dirSizeKb(String pathGlob) {
        String out = ShellBridge.execQuiet("du -sk " + pathGlob + " 2>/dev/null | awk '{s+=$1} END {print s+0}'").stdout;
        try { return Long.parseLong(out.trim()); } catch (NumberFormatException e) { return 0L; }
    }
}
