package com.ptc.tweaknote9;

import java.util.Locale;

/**
 * Progress-reporting deep RAM cleaner, deep system junk scanner/cleaner,
 * ART dexopt optimizer, and UFS TRIM engine. Always protects Alarm!
 */
public final class CleanerEngine {

    public interface ProgressCallback {
        void onProgress(int pct, String step);
    }

    private CleanerEngine() {}

    public static String cleanRamDeep(ProgressCallback cb) {
        if (!ShellBridge.isAnyAvailable()) return Lang.t("Cần Root hoặc Shizuku!", "Root or Shizuku required!");
        long before = readAvailRamKb();
        if (cb != null) cb.onProgress(20, Lang.t("Đang bảo vệ app Báo thức...", "Protecting Alarm app..."));
        TweakEngine.ensureAlarmWhitelisted();

        if (cb != null) cb.onProgress(45, Lang.t("Đang giải phóng tiến trình nền...", "Killing idle background apps..."));
        ShellBridge.exec("am kill-all 2>/dev/null || true");

        if (ShellBridge.hasKernelAccess()) {
            if (cb != null) cb.onProgress(70, Lang.t("Đang xả page/slab cache kernel...", "Dropping kernel caches..."));
            ShellBridge.exec("sync; echo 3 > /proc/sys/vm/drop_caches 2>/dev/null || true");
            if (cb != null) cb.onProgress(88, Lang.t("Đang gom mảnh bộ nhớ RAM/zRAM...", "Compacting RAM/zRAM..."));
            ShellBridge.exec("echo 1 > /proc/sys/vm/compact_memory 2>/dev/null || true");
        }
        try { Thread.sleep(400L); } catch (InterruptedException ignored) {}
        long after = readAvailRamKb();
        long freedMb = Math.max(0L, (after - before) / 1024L);
        if (cb != null) cb.onProgress(100, Lang.t("Hoàn tất dọn RAM sâu!", "Deep RAM clean done!"));
        return freedMb > 0
                ? Lang.t("🧹 Đã dọn RAM sâu — giải phóng +" + freedMb + " MB!", "🧹 Deep RAM clean — freed +" + freedMb + " MB!")
                : Lang.t("🧹 Đã dọn RAM sâu & gom bộ nhớ an toàn!", "🧹 Deep RAM clean & compaction complete!");
    }

    public static String scanAndCleanJunk(ProgressCallback cb) {
        if (!ShellBridge.isAnyAvailable()) return Lang.t("Cần Root hoặc Shizuku!", "Root or Shizuku required!");
        long totalKb = 0;
        if (cb != null) cb.onProgress(18, Lang.t("Đang quét tombstones, ANR & dropbox...", "Scanning crash logs..."));
        totalKb += dirSizeKb("/data/tombstones");
        totalKb += dirSizeKb("/data/anr");
        totalKb += dirSizeKb("/data/system/dropbox");

        if (cb != null) cb.onProgress(40, Lang.t("Đang quét cache app & thumbnails...", "Scanning app caches..."));
        totalKb += dirSizeKb("/sdcard/Android/data/*/cache");
        totalKb += dirSizeKb("/sdcard/DCIM/.thumbnails");

        if (cb != null) cb.onProgress(65, Lang.t("Đang xóa cache hệ thống (pm trim-caches)...", "Trimming system caches..."));
        ShellBridge.exec("pm trim-caches 999G 2>/dev/null || true");

        if (ShellBridge.hasKernelAccess()) {
            if (cb != null) cb.onProgress(82, Lang.t("Đang dọn sâu log & cache ẩn...", "Deep cleaning hidden caches..."));
            ShellBridge.exec("rm -rf /data/tombstones/* /data/anr/* /data/system/dropbox/* 2>/dev/null || true");
            ShellBridge.exec("rm -rf /data/data/*/cache/* /data/user_de/0/*/cache/* /data/data/*/code_cache/* 2>/dev/null || true");
        }
        ShellBridge.exec("rm -rf /sdcard/Android/data/*/cache/* /sdcard/DCIM/.thumbnails/* 2>/dev/null || true");

        if (cb != null) cb.onProgress(100, Lang.t("Đã dọn sạch rác hệ thống!", "System junk cleaned!"));
        return totalKb > 512
                ? String.format(Locale.US,
                Lang.t("🗑️ Đã quét & dọn sạch ~%.1f MB rác hệ thống!", "🗑️ Scanned & cleaned ~%.1f MB junk!"),
                totalKb / 1024f)
                : Lang.t("🗑️ Đã dọn sạch cache app, log rác & thumbnails!", "🗑️ Cleaned app caches, logs & thumbnails!");
    }

    public static String runArtOptimize(ProgressCallback cb) {
        if (!ShellBridge.isAnyAvailable()) return Lang.t("Cần Root hoặc Shizuku!", "Root or Shizuku required!");
        if (cb != null) cb.onProgress(20, Lang.t("Đang biên dịch ART (bg-dexopt-job)...", "Compiling ART profiles..."));
        ShellBridge.Result r = ShellBridge.exec("cmd package bg-dexopt-job");
        if (cb != null) cb.onProgress(100, r.ok() ? Lang.t("ART hoàn tất!", "ART done!") : Lang.t("ART bị hủy.", "ART incomplete."));
        return r.ok()
                ? Lang.t("⚡ Đã biên dịch tối ưu ART xong!", "⚡ ART optimization complete!")
                : Lang.t("Chưa hoàn tất ART hoặc bị hệ thống dừng.", "ART incomplete or canceled.");
    }

    public static String runFstrim(ProgressCallback cb) {
        if (!ShellBridge.isAnyAvailable()) return Lang.t("Cần Root hoặc Shizuku!", "Root or Shizuku required!");
        if (cb != null) cb.onProgress(40, Lang.t("Đang chạy TRIM bộ nhớ UFS...", "Running UFS TRIM..."));
        ShellBridge.exec("sm fstrim 2>/dev/null || fstrim -v /data 2>/dev/null || true");
        if (cb != null) cb.onProgress(100, Lang.t("TRIM hoàn tất!", "TRIM complete!"));
        return Lang.t("💾 Đã chạy TRIM tối ưu bộ nhớ UFS!", "💾 Storage TRIM completed!");
    }

    private static long readAvailRamKb() {
        String out = ShellBridge.execQuiet("grep -m1 MemAvailable /proc/meminfo | awk '{print $2}'").stdout;
        try { return Long.parseLong(out.trim()); } catch (NumberFormatException e) { return 0L; }
    }

    private static long dirSizeKb(String glob) {
        String out = ShellBridge.execQuiet("du -sk " + glob + " 2>/dev/null | awk '{s+=$1} END {print s+0}'").stdout;
        try { return Long.parseLong(out.trim()); } catch (NumberFormatException e) { return 0L; }
    }
}
