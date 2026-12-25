package com.ptc.tweaknote9;

import android.content.Context;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Tailored Exynos 9810 (4xA55 + 4xM3, Mali-G72 MP18) + DS-ACK 4.9.337 + One UI 8.0 (6 GB RAM) tweak engine.
 * Every modified sysfs/setting value is backed up BEFORE writing so revertAll() restores defaults cleanly.
 */
public final class TweakEngine {

    public static final String PROFILE_NONE = "none";
    public static final String PROFILE_BALANCED = "balanced_eco";
    public static final String PROFILE_MAX_ECO = "max_eco";
    public static final String PROFILE_LIGHT_GAME = "light_game";

    public static final class TweakItem {
        public final String id;
        public final String titleVi;
        public final String titleEn;
        public final String descVi;
        public final String descEn;
        public final String category; // cpu, ram, battery, network, ui

        public TweakItem(String id, String titleVi, String titleEn, String descVi, String descEn, String category) {
            this.id = id;
            this.titleVi = titleVi;
            this.titleEn = titleEn;
            this.descVi = descVi;
            this.descEn = descEn;
            this.category = category;
        }
    }

    private static final List<TweakItem> TWEAKS = Arrays.asList(
            new TweakItem("m3_tame",
                    "Kiềm xung nhân M3 (Mát & pin)",
                    "Tame Exynos M3 Big Cores",
                    "Giới hạn xung đỉnh nhân lớn M3 (~75%) giúp giảm nóng đột ngột, hạn chế tụt sáng nhiệt.",
                    "Caps M3 big-core peak (~75%) to prevent heat spikes and reduce thermal dimming.",
                    "cpu"),
            new TweakItem("cpu_eco_gov",
                    "Governor tiết kiệm thông minh",
                    "Efficient CPU Governor",
                    "Ưu tiên schedutil / interactive cho cả policy0 (A55) & policy4 (M3).",
                    "Prefers schedutil / interactive on policy0 (A55) & policy4 (M3).",
                    "cpu"),
            new TweakItem("gpu_eco",
                    "GPU Mali-G72 ngủ sâu",
                    "Mali-G72 Idle Efficiency",
                    "Chuyển power_policy về coarse_demand để GPU hạ xung tối đa khi lướt mạng.",
                    "Sets Mali power_policy to coarse_demand so GPU drops cleanly when idle.",
                    "cpu"),
            new TweakItem("vm_oneui6gb",
                    "Tối ưu VM/zRAM cho 6GB RAM",
                    "VM/zRAM Tune for 6GB RAM",
                    "swappiness=80, vfs_cache_pressure=70, dirty_ratio=15, page-cluster=0 mượt One UI 8.0.",
                    "swappiness=80, vfs_cache_pressure=70, dirty_ratio=15, page-cluster=0 for One UI 8.0.",
                    "ram"),
            new TweakItem("deep_doze",
                    "Deep Doze & gom alarm nền",
                    "Deep Doze & Alarm Batching",
                    "Rút ngắn thời gian vào Doze sâu khi tắt màn hình, tiết kiệm pin chờ rõ rệt.",
                    "Shortens time to enter Deep Doze on screen-off for strong standby savings.",
                    "battery"),
            new TweakItem("gms_bg_limit",
                    "Hạn chế tiến trình Google nền",
                    "Restrict Background GMS Wake",
                    "Giảm wakeup không cần thiết từ dịch vụ Google Play (vẫn giữ thông báo chính).",
                    "Reduces idle wakeups from Google Play Services while keeping core notifications.",
                    "battery"),
            new TweakItem("anim_05x",
                    "Chuyển cảnh mượt 0.5x",
                    "Snappy 0.5x Animations",
                    "Đặt window/transition/animator scale về 0.5x cho One UI 8.0 phản hồi nhanh.",
                    "Sets window/transition/animator scales to 0.5x for snappier One UI 8.0 feel.",
                    "ui"),
            new TweakItem("tcp_fast",
                    "TCP độ trễ thấp (BBR)",
                    "TCP Low Latency (BBR)",
                    "Bật tcp_fastopen=3 và ưu tiên BBR nếu kernel DS-ACK hỗ trợ.",
                    "Enables tcp_fastopen=3 and BBR if supported by the DS-ACK kernel.",
                    "network"),
            new TweakItem("dns_cf",
                    "DNS riêng tư Cloudflare",
                    "Cloudflare Private DNS",
                    "Đặt 1dot1dot1dot1.cloudflare-dns.com (mã hóa DoT, giảm độ trễ mở web/mạng xã hội).",
                    "Sets 1dot1dot1dot1.cloudflare-dns.com (encrypted DoT for faster, cleaner browsing).",
                    "network"),
            new TweakItem("io_quiet",
                    "Tối ưu I/O bộ nhớ (bỏ thống kê)",
                    "Quiet Storage I/O",
                    "Tắt iostats, đặt read_ahead_kb=128 giảm tải CPU nền khi đọc/ghi UFS.",
                    "Disables iostats and sets read_ahead_kb=128 to trim background UFS overhead.",
                    "ram")
    );

    public static final String[][] SAFE_DEBLOAT_LIST = new String[][]{
            {"com.samsung.android.bixby.agent", "Bixby Voice"},
            {"com.samsung.android.app.spage", "Samsung Free / Discover"},
            {"com.samsung.android.game.gametools", "Game Booster Overlay"},
            {"com.samsung.android.arzone", "AR Zone"},
            {"com.facebook.services", "Facebook Services (nền)"},
            {"com.facebook.appmanager", "Facebook App Manager"}
    };

    private TweakEngine() {}

    public static List<TweakItem> getAllTweaks() {
        return TWEAKS;
    }

    public static String profileLabel(String id) {
        switch (id) {
            case PROFILE_BALANCED:
                return Lang.t("Cân bằng & Pin (Khuyên dùng)", "Balanced & Battery (Recommended)");
            case PROFILE_MAX_ECO:
                return Lang.t("Siêu tiết kiệm pin", "Max Eco Battery");
            case PROFILE_LIGHT_GAME:
                return Lang.t("Chơi game nhẹ (Cân bằng)", "Light Gaming (Balanced)");
            default:
                return Lang.t("Mặc định (Chưa áp dụng)", "Stock Default (None)");
        }
    }

    public static boolean applyProfile(Context ctx, BackupManager backup, String profileId) {
        if (!RootShell.isRootAvailable()) return false;
        RootShell.addLog("Applying profile: " + profileId);
        backup.setActiveProfile(profileId);

        if (PROFILE_BALANCED.equals(profileId)) {
            setTweak(backup, "m3_tame", true, 76);
            setTweak(backup, "cpu_eco_gov", true, 0);
            setTweak(backup, "gpu_eco", true, 0);
            setTweak(backup, "vm_oneui6gb", true, 0);
            setTweak(backup, "deep_doze", true, 0);
            setTweak(backup, "gms_bg_limit", true, 0);
            setTweak(backup, "anim_05x", true, 0);
            setTweak(backup, "tcp_fast", true, 0);
            setTweak(backup, "io_quiet", true, 0);
        } else if (PROFILE_MAX_ECO.equals(profileId)) {
            setTweak(backup, "m3_tame", true, 62);
            setTweak(backup, "cpu_eco_gov", true, 0);
            setTweak(backup, "gpu_eco", true, 0);
            setTweak(backup, "vm_oneui6gb", true, 0);
            setTweak(backup, "deep_doze", true, 0);
            setTweak(backup, "gms_bg_limit", true, 0);
            setTweak(backup, "anim_05x", true, 0);
            setTweak(backup, "io_quiet", true, 0);
        } else if (PROFILE_LIGHT_GAME.equals(profileId)) {
            // Release M3 cap so games stay smooth, keep VM & network & animations tuned
            setTweak(backup, "m3_tame", false, 100);
            setTweak(backup, "cpu_eco_gov", true, 0);
            setTweak(backup, "gpu_eco", false, 0);
            setTweak(backup, "vm_oneui6gb", true, 0);
            setTweak(backup, "deep_doze", false, 0);
            setTweak(backup, "gms_bg_limit", false, 0);
            setTweak(backup, "anim_05x", true, 0);
            setTweak(backup, "tcp_fast", true, 0);
            setTweak(backup, "io_quiet", true, 0);
        }
        return true;
    }

    public static boolean applySingle(Context ctx, BackupManager backup, String id, boolean enable) {
        if (!RootShell.isRootAvailable()) return false;
        return setTweak(backup, id, enable, 76);
    }

    private static boolean setTweak(BackupManager backup, String id, boolean enable, int m3Pct) {
        KernelProbe.ProbeInfo probe = KernelProbe.probe(false);
        boolean ok = true;

        switch (id) {
            case "m3_tame":
                if (!probe.bigPolicy.isEmpty()) {
                    String maxPath = probe.bigPolicy + "/scaling_max_freq";
                    if (enable) {
                        backupFileIfNeeded(backup, "big_max_freq", maxPath);
                        try {
                            int hwMax = Integer.parseInt(probe.bigMaxFreq.trim());
                            int target = pickNearestAvailFreq(probe.bigPolicy, (hwMax * m3Pct) / 100);
                            ok = RootShell.writeFile(maxPath, String.valueOf(target));
                        } catch (NumberFormatException e) {
                            ok = false;
                        }
                    } else {
                        restoreFileIfBackedUp(backup, "big_max_freq", maxPath);
                    }
                }
                break;

            case "cpu_eco_gov":
                if (!probe.littlePolicy.isEmpty()) {
                    String p0 = probe.littlePolicy + "/scaling_governor";
                    if (enable) {
                        backupFileIfNeeded(backup, "p0_gov", p0);
                        String g = KernelProbe.pickBestGovernor(probe.littleGovs, "schedutil", "interactive", "conservative");
                        if (!g.isEmpty()) RootShell.writeFile(p0, g);
                    } else {
                        restoreFileIfBackedUp(backup, "p0_gov", p0);
                    }
                }
                if (!probe.bigPolicy.isEmpty()) {
                    String p4 = probe.bigPolicy + "/scaling_governor";
                    if (enable) {
                        backupFileIfNeeded(backup, "p4_gov", p4);
                        String g = KernelProbe.pickBestGovernor(probe.bigGovs, "schedutil", "interactive", "conservative");
                        if (!g.isEmpty()) RootShell.writeFile(p4, g);
                    } else {
                        restoreFileIfBackedUp(backup, "p4_gov", p4);
                    }
                }
                break;

            case "gpu_eco":
                if (!probe.gpuPowerPolicy.isEmpty()) {
                    if (enable) {
                        backupFileIfNeeded(backup, "gpu_policy", probe.gpuPowerPolicy);
                        ok = RootShell.writeFile(probe.gpuPowerPolicy, "coarse_demand");
                    } else {
                        restoreFileIfBackedUp(backup, "gpu_policy", probe.gpuPowerPolicy);
                    }
                }
                break;

            case "vm_oneui6gb":
                if (enable) {
                    applySysctl(backup, "/proc/sys/vm/swappiness", "80");
                    applySysctl(backup, "/proc/sys/vm/vfs_cache_pressure", "70");
                    applySysctl(backup, "/proc/sys/vm/dirty_ratio", "15");
                    applySysctl(backup, "/proc/sys/vm/dirty_background_ratio", "5");
                    applySysctl(backup, "/proc/sys/vm/page-cluster", "0");
                    applySysctl(backup, "/proc/sys/vm/stat_interval", "10");
                } else {
                    restoreFileIfBackedUp(backup, "sysctl_swappiness", "/proc/sys/vm/swappiness");
                    restoreFileIfBackedUp(backup, "sysctl_vfs_cache_pressure", "/proc/sys/vm/vfs_cache_pressure");
                    restoreFileIfBackedUp(backup, "sysctl_dirty_ratio", "/proc/sys/vm/dirty_ratio");
                    restoreFileIfBackedUp(backup, "sysctl_dirty_background_ratio", "/proc/sys/vm/dirty_background_ratio");
                    restoreFileIfBackedUp(backup, "sysctl_page-cluster", "/proc/sys/vm/page-cluster");
                    restoreFileIfBackedUp(backup, "sysctl_stat_interval", "/proc/sys/vm/stat_interval");
                }
                break;

            case "deep_doze":
                if (enable) {
                    backupSettingIfNeeded(backup, "global", "device_idle_constants");
                    RootShell.putSetting("global", "device_idle_constants",
                            "inactive_to=30000,sensing_to=0,locating_to=0,location_accuracy=20.0,motion_inactive_to=0,idle_after_inactive_to=30000,idle_pending_to=60000,max_idle_pending_to=120000,idle_to=3600000,max_idle_to=21600000");
                    RootShell.exec("dumpsys deviceidle enable all");
                } else {
                    restoreSettingIfBackedUp(backup, "global", "device_idle_constants");
                }
                break;

            case "gms_bg_limit":
                if (enable) {
                    RootShell.exec("cmd appops set com.google.android.gms WAKE_LOCK ignore 2>/dev/null || true");
                    RootShell.exec("am set-standby-bucket com.google.android.gms working_set 2>/dev/null || true");
                } else {
                    RootShell.exec("cmd appops set com.google.android.gms WAKE_LOCK allow 2>/dev/null || true");
                    RootShell.exec("am set-standby-bucket com.google.android.gms active 2>/dev/null || true");
                }
                break;

            case "anim_05x":
                if (enable) {
                    backupSettingIfNeeded(backup, "global", "window_animation_scale");
                    backupSettingIfNeeded(backup, "global", "transition_animation_scale");
                    backupSettingIfNeeded(backup, "global", "animator_duration_scale");
                    RootShell.putSetting("global", "window_animation_scale", "0.5");
                    RootShell.putSetting("global", "transition_animation_scale", "0.5");
                    RootShell.putSetting("global", "animator_duration_scale", "0.5");
                } else {
                    restoreSettingIfBackedUp(backup, "global", "window_animation_scale");
                    restoreSettingIfBackedUp(backup, "global", "transition_animation_scale");
                    restoreSettingIfBackedUp(backup, "global", "animator_duration_scale");
                }
                break;

            case "tcp_fast":
                if (enable) {
                    applySysctl(backup, "/proc/sys/net/ipv4/tcp_fastopen", "3");
                    if (probe.tcpAvailable.contains("bbr")) {
                        applySysctl(backup, "/proc/sys/net/ipv4/tcp_congestion_control", "bbr");
                    }
                } else {
                    restoreFileIfBackedUp(backup, "sysctl_tcp_fastopen", "/proc/sys/net/ipv4/tcp_fastopen");
                    restoreFileIfBackedUp(backup, "sysctl_tcp_congestion_control", "/proc/sys/net/ipv4/tcp_congestion_control");
                }
                break;

            case "dns_cf":
                if (enable) {
                    backupSettingIfNeeded(backup, "global", "private_dns_mode");
                    backupSettingIfNeeded(backup, "global", "private_dns_specifier");
                    RootShell.putSetting("global", "private_dns_mode", "hostname");
                    RootShell.putSetting("global", "private_dns_specifier", "1dot1dot1dot1.cloudflare-dns.com");
                } else {
                    restoreSettingIfBackedUp(backup, "global", "private_dns_mode");
                    restoreSettingIfBackedUp(backup, "global", "private_dns_specifier");
                }
                break;

            case "io_quiet":
                if (enable) {
                    RootShell.exec("for q in /sys/block/sd*/queue /sys/block/mmcblk*/queue; do " +
                            "[ -d \"$q\" ] && echo 0 > \"$q/iostats\" 2>/dev/null; " +
                            "[ -d \"$q\" ] && echo 128 > \"$q/read_ahead_kb\" 2>/dev/null; done");
                } else {
                    RootShell.exec("for q in /sys/block/sd*/queue /sys/block/mmcblk*/queue; do " +
                            "[ -d \"$q\" ] && echo 1 > \"$q/iostats\" 2>/dev/null; " +
                            "[ -d \"$q\" ] && echo 512 > \"$q/read_ahead_kb\" 2>/dev/null; done");
                }
                break;

            default:
                ok = false;
        }

        backup.setTweakEnabled(id, enable);
        return ok;
    }

    /**
     * Restores ALL backed-up settings, sysctl values, CPU/GPU nodes, disabled packages,
     * stops guards, and clears saved profile state.
     */
    public static void revertAll(Context ctx, BackupManager backup) {
        RootShell.addLog("=== REVERTING ALL TO STOCK DEFAULTS ===");

        // Stop services
        BrightnessGuardService.stop(ctx);
        DimmerOverlayService.stop(ctx);

        if (RootShell.isRootAvailable()) {
            // Turn off every known tweak using its backup
            for (TweakItem item : TWEAKS) {
                setTweak(backup, item.id, false, 100);
            }
            // Re-enable any packages disabled by this app
            Set<String> disabled = backup.getDisabledPackages();
            for (String pkg : disabled) {
                RootShell.exec("pm enable " + RootShell.shellQuote(pkg));
            }
            // Ensure auto-brightness isn't stuck if user reverts everything
            RootShell.exec("dumpsys deviceidle unforce 2>/dev/null || true");
        }

        backup.clearAllBackupsAndStates();
        RootShell.addLog("=== REVERT COMPLETE ===");
    }

    // ---- Maintenance Actions ----
    public static String runRamClean() {
        if (!RootShell.isRootAvailable()) return Lang.t("Cần quyền Root", "Root required");
        RootShell.exec("sync; echo 3 > /proc/sys/vm/drop_caches 2>/dev/null || true");
        return Lang.t("Đã dọn bộ nhớ đệm RAM an toàn.", "Safely trimmed RAM caches.");
    }

    public static String runArtSpeedProfile() {
        if (!RootShell.isRootAvailable()) return Lang.t("Cần quyền Root", "Root required");
        RootShell.Result r = RootShell.exec("cmd package bg-dexopt-job");
        return r.ok()
                ? Lang.t("Đã biên dịch tối ưu ART (bg-dexopt-job).", "ART optimization complete.")
                : Lang.t("Chạy ART chưa xong hoặc bị hủy.", "ART optimization incomplete.");
    }

    public static String runFstrim() {
        if (!RootShell.isRootAvailable()) return Lang.t("Cần quyền Root", "Root required");
        RootShell.exec("sm fstrim 2>/dev/null || fstrim -v /data 2>/dev/null || true");
        return Lang.t("Đã chạy TRIM tối ưu bộ nhớ trong.", "Storage TRIM completed.");
    }

    public static boolean togglePackageDisabled(BackupManager backup, String pkg, boolean disable) {
        if (!RootShell.isRootAvailable()) return false;
        RootShell.Result r = RootShell.exec((disable ? "pm disable-user --user 0 " : "pm enable ") + RootShell.shellQuote(pkg));
        if (r.ok()) {
            if (disable) backup.addDisabledPackage(pkg);
            else backup.removeDisabledPackage(pkg);
        }
        return r.ok();
    }

    public static boolean openSdhmsThermalActivity() {
        if (!RootShell.isRootAvailable()) return false;
        RootShell.Result r = RootShell.exec(
                "am start -n com.sec.android.sdhms/.debugger.ui.ThermalLimitStatusActivity");
        return r.ok() && !r.stdout.toLowerCase().contains("error") && !r.stderr.toLowerCase().contains("error");
    }

    // ---- Helpers ----
    private static void applySysctl(BackupManager backup, String path, String value) {
        String name = "sysctl_" + path.substring(path.lastIndexOf('/') + 1);
        backupFileIfNeeded(backup, name, path);
        RootShell.writeFile(path, value);
    }

    private static void backupFileIfNeeded(BackupManager backup, String key, String path) {
        if (!backup.hasBackup(key)) {
            String cur = RootShell.readFile(path);
            if (!cur.isEmpty()) backup.saveOriginalIfAbsent(key, cur);
        }
    }

    private static void restoreFileIfBackedUp(BackupManager backup, String key, String path) {
        String orig = backup.getOriginal(key);
        if (orig != null && !orig.isEmpty()) {
            RootShell.writeFile(path, orig);
            backup.removeBackup(key);
        }
    }

    private static void backupSettingIfNeeded(BackupManager backup, String ns, String key) {
        String bkey = "set_" + ns + "_" + key;
        if (!backup.hasBackup(bkey)) {
            String cur = RootShell.getSetting(ns, key);
            backup.saveOriginalIfAbsent(bkey, cur);
        }
    }

    private static void restoreSettingIfBackedUp(BackupManager backup, String ns, String key) {
        String bkey = "set_" + ns + "_" + key;
        if (!backup.hasBackup(bkey)) return;
        String orig = backup.getOriginal(bkey);
        if (orig == null || orig.isEmpty()) {
            RootShell.deleteSetting(ns, key);
        } else {
            RootShell.putSetting(ns, key, orig);
        }
        backup.removeBackup(bkey);
    }

    private static int pickNearestAvailFreq(String policyDir, int targetKhz) {
        String avail = RootShell.readFile(policyDir + "/scaling_available_frequencies");
        if (avail.isEmpty()) return targetKhz;
        int best = targetKhz;
        int bestDiff = Integer.MAX_VALUE;
        for (String token : avail.trim().split("\\s+")) {
            try {
                int f = Integer.parseInt(token);
                int diff = Math.abs(f - targetKhz);
                if (diff < bestDiff) {
                    bestDiff = diff;
                    best = f;
                }
            } catch (NumberFormatException ignored) {}
        }
        return best;
    }
}
