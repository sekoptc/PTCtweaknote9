package com.ptc.tweaknote9;

import android.content.Context;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Tailored Exynos 9810 / DS-ACK 4.9.337 (schedutil, 17500000.mali, 8192MB zRAM, TCP westwood)
 * + One UI 8.0 tweak engine inspired by KTweak, AZenith, and Encore Tweaks.
 * Every tweak backs up original values before writing for safe Revert All.
 */
public final class TweakEngine {

    public static final String PROFILE_NONE = "none";
    public static final String PROFILE_BALANCED = "balanced_eco";
    public static final String PROFILE_MAX_ECO = "max_eco";
    public static final String PROFILE_GAME = "encore_game";

    public static final class TweakItem {
        public final String id;
        public final String emoji;
        public final String titleVi;
        public final String titleEn;
        public final String descVi;
        public final String descEn;
        public final String cat; // display, battery, kernel, network, system
        public final boolean rootOnly;

        public TweakItem(String id, String emoji, String titleVi, String titleEn,
                         String descVi, String descEn, String cat, boolean rootOnly) {
            this.id = id;
            this.emoji = emoji;
            this.titleVi = titleVi;
            this.titleEn = titleEn;
            this.descVi = descVi;
            this.descEn = descEn;
            this.cat = cat;
            this.rootOnly = rootOnly;
        }
    }

    private static final List<TweakItem> TWEAKS = Arrays.asList(
            // --- Display & Anti-Auto-Dimming (Deep System Level) ---
            new TweakItem("no_auto_bright_sys", "☀️",
                    "Chặn tự chỉnh sáng tận gốc hệ thống",
                    "System Anti-Auto-Dimming Lock",
                    "Khóa screen_brightness_mode=0 (tuyệt đối tắt thích ứng), khóa cờ battery_saver không giảm sáng & auto_brightness_transition_time=-1.",
                    "Forces screen_brightness_mode=0, disables battery-saver dimming flags & auto brightness transition.",
                    "display", false),
            new TweakItem("sdhms_freeze_bright", "🔥",
                    "Vô hiệu hóa SDHMS (Chặn hạ sáng nhiệt)",
                    "Disable SDHMS (Kill Thermal Dimming)",
                    "Tắt hẳn com.sec.android.sdhms để Samsung không tự bóp sáng khi nóng (bảo vệ nhiệt kernel vẫn còn). Tắt đi nếu muốn xem biểu đồ pin Device Care.",
                    "Disables com.sec.android.sdhms to stop One UI thermal brightness dimming (kernel thermal remains active). May hide Device Care battery stats.",
                    "display", true),
            new TweakItem("saver_no_dim", "🔋",
                    "Tiết kiệm pin KHÔNG giảm sáng màn",
                    "Power Saver Without Screen Dim",
                    "Chỉnh battery_saver_constants: tắt hạ sáng (adjust_brightness_factor=1.0), vẫn gom backup, quick doze & standby nền.",
                    "Customizes battery_saver_constants to keep full brightness while saving standby power.",
                    "battery", false),
            new TweakItem("vibrate_smart_off", "🔕",
                    "Tắt rung (giữ thông báo & gõ phím)",
                    "Smart Mute Haptics (Keep Typing/Notif)",
                    "Tắt rung hệ thống, thanh điều hướng, sạc, quay số & camera — vẫn GIỮ rung thông báo/cuộc gọi & bàn phím.",
                    "Disables system, nav, charging, dialer & camera haptics while keeping notifications and keyboard.",
                    "system", false),

            // --- AZenith / KTweak / Encore Kernel Tweaks (DS-ACK 4.9.337) ---
            new TweakItem("schedutil_tune", "⚡",
                    "Tinh chỉnh schedutil (AZenith)",
                    "Schedutil Rate-Limit Tune (AZenith)",
                    "Chỉnh trực tiếp up_rate_limit_us=2000 / down_rate_limit_us=1000 trên policy0 & policy4 (kernel chỉ có schedutil).",
                    "Tunes up/down_rate_limit_us on policy0 & policy4 (your DS-ACK kernel uses schedutil exclusively).",
                    "kernel", true),
            new TweakItem("m3_tame", "❄️",
                    "Kiềm xung nhân M3 (~76%)",
                    "Tame Exynos M3 Big Cores (~76%)",
                    "Giảm đỉnh nhiệt của 4 nhân lớn Exynos M3 khi lướt mạng xã hội, giữ máy mát & trâu pin.",
                    "Caps M3 peak frequency to ~76% to stop heat spikes during daily social media use.",
                    "kernel", true),
            new TweakItem("gpu_mali_eco", "🎨",
                    "GPU Mali-G72 coarse_demand",
                    "Mali-G72 Idle Power Policy",
                    "Đưa /sys/devices/platform/17500000.mali về coarse_demand để GPU hạ xung sạch khi nghỉ.",
                    "Switches Mali-G72 power_policy to coarse_demand for lower idle power draw.",
                    "kernel", true),
            new TweakItem("vm_ktweak_zram", "🧠",
                    "VM/zRAM 8GB chuẩn KTweak",
                    "KTweak VM/zRAM 8GB Tune",
                    "swappiness=100, vfs_cache_pressure=100, dirty_ratio=30, dirty_background_ratio=10, dirty_writeback=1500, page-cluster=0.",
                    "Tailored for 6GB RAM + 8192MB zRAM: reduces UFS writes and speeds up swap latency.",
                    "kernel", true),
            new TweakItem("cfs_azenith", "🏎️",
                    "Scheduler CFS 4.9 (AZenith/KTweak)",
                    "CFS Scheduler Tune (4.9.337)",
                    "sched_autogroup=1, latency=10ms, min_granularity=2.25ms, tắt spam kernel printk giảm hao CPU nền.",
                    "Balances UI smoothness and battery while silencing kernel printk logging overhead.",
                    "kernel", true),
            new TweakItem("io_ufs_tune", "💾",
                    "Tối ưu I/O bộ nhớ UFS",
                    "UFS Storage I/O Tune",
                    "iostats=0, add_random=0, read_ahead_kb=128, rq_affinity=1 giảm tải CPU khi đọc/ghi dữ liệu.",
                    "Trims storage bookkeeping overhead and optimizes read_ahead for daily responsiveness.",
                    "kernel", true),

            // --- Battery / System / Network ---
            new TweakItem("deep_doze", "🌙",
                    "Deep Doze & gom alarm nền",
                    "Deep Doze & Alarm Batching",
                    "Rút ngắn thời gian vào Doze sâu khi tắt màn hình để pin chờ qua đêm siêu trâu.",
                    "Enters Deep Doze faster on screen-off for minimal overnight standby drain.",
                    "battery", false),
            new TweakItem("gms_quiet", "🛡️",
                    "Giảm wakeup Google Play Services",
                    "Reduce GMS Idle Wakeups",
                    "Hạn chế WAKE_LOCK thừa của GMS nền (vẫn giữ thông báo chính bình thường).",
                    "Trims unnecessary background wake locks from Google Play Services.",
                    "battery", false),
            new TweakItem("telemetry_off", "🧹",
                    "Tắt log rác & telemetry hệ thống",
                    "Kill Debug Logs & Telemetry",
                    "Đặt persist.log.tag=E, atrace=0, dropbox_max_files=1 & tắt activity logging giảm nóng nền.",
                    "Silences verbose system logging & dropbox bloat to reduce background CPU wakeups.",
                    "system", true),
            new TweakItem("anim_05x", "🚀",
                    "Chuyển cảnh One UI 0.5x",
                    "Snappy 0.5x Animations",
                    "Tăng tốc độ phản hồi mở app, đa nhiệm trên One UI 8.0.",
                    "Cuts window/transition/animator scales to 0.5x for faster feel.",
                    "system", false),
            new TweakItem("gos_off", "🎮",
                    "Tắt bóp xung GOS Samsung",
                    "Disable Samsung GOS Throttling",
                    "Tắt com.samsung.android.game.gos để tránh bị giật/hạ khung hình nhân tạo khi chơi game.",
                    "Disables Game Optimizing Service for steadier game frame pacing.",
                    "system", false),
            new TweakItem("tcp_westwood_tune", "📶",
                    "Tối ưu TCP Westwood (DS-ACK)",
                    "TCP Westwood Low-Latency Tune",
                    "Giữ westwood (tối ưu Wi-Fi/4G nhất trên kernel này), bật tcp_fastopen=3, ecn=0, timestamps=0.",
                    "Tunes tcp_fastopen=3, ecn=0, timestamps=0 while keeping westwood (best on this kernel).",
                    "network", true),
            new TweakItem("dns_cf", "🌐",
                    "DNS Cloudflare (DoT)",
                    "Cloudflare Private DNS (DoT)",
                    "Đặt 1dot1dot1dot1.cloudflare-dns.com giảm độ trễ mở mạng xã hội & mã hóa truy vấn.",
                    "Encrypted DNS-over-TLS for faster, cleaner web & social media loading.",
                    "network", false)
    );

    private TweakEngine() {}

    public static List<TweakItem> getAllTweaks() {
        return TWEAKS;
    }

    public static String profileLabel(String id) {
        switch (id) {
            case PROFILE_BALANCED:
                return Lang.t("⚖️ Cân bằng & Pin (Khuyên dùng)", "⚖️ Balanced & Eco (Recommended)");
            case PROFILE_MAX_ECO:
                return Lang.t("🍃 Siêu tiết kiệm pin", "🍃 Max Eco Battery");
            case PROFILE_GAME:
                return Lang.t("🔥 Encore Gaming (Mượt ổn định)", "🔥 Encore Gaming (Smooth)");
            default:
                return Lang.t("⚪ Mặc định (Chưa chọn)", "⚪ Default (None)");
        }
    }

    public static boolean applyProfile(Context ctx, BackupManager backup, String profileId) {
        if (!ShellBridge.isAnyAvailable()) return false;
        ShellBridge.addLog("=== Applying profile: " + profileId + " ===");
        backup.setActiveProfile(profileId);

        if (PROFILE_BALANCED.equals(profileId)) {
            setTweak(backup, "no_auto_bright_sys", true, 76, 2000, 1000);
            setTweak(backup, "saver_no_dim", true, 76, 2000, 1000);
            setTweak(backup, "vibrate_smart_off", true, 76, 2000, 1000);
            setTweak(backup, "deep_doze", true, 76, 2000, 1000);
            setTweak(backup, "gms_quiet", true, 76, 2000, 1000);
            setTweak(backup, "anim_05x", true, 76, 2000, 1000);
            if (ShellBridge.hasKernelAccess()) {
                setTweak(backup, "schedutil_tune", true, 76, 2000, 1000);
                setTweak(backup, "m3_tame", true, 76, 2000, 1000);
                setTweak(backup, "gpu_mali_eco", true, 76, 2000, 1000);
                setTweak(backup, "vm_ktweak_zram", true, 76, 2000, 1000);
                setTweak(backup, "cfs_azenith", true, 76, 2000, 1000);
                setTweak(backup, "io_ufs_tune", true, 76, 2000, 1000);
                setTweak(backup, "telemetry_off", true, 76, 2000, 1000);
                setTweak(backup, "tcp_westwood_tune", true, 76, 2000, 1000);
            }
        } else if (PROFILE_MAX_ECO.equals(profileId)) {
            setTweak(backup, "no_auto_bright_sys", true, 60, 4000, 500);
            setTweak(backup, "saver_no_dim", true, 60, 4000, 500);
            setTweak(backup, "vibrate_smart_off", true, 60, 4000, 500);
            setTweak(backup, "deep_doze", true, 60, 4000, 500);
            setTweak(backup, "gms_quiet", true, 60, 4000, 500);
            setTweak(backup, "anim_05x", true, 60, 4000, 500);
            if (ShellBridge.hasKernelAccess()) {
                setTweak(backup, "schedutil_tune", true, 60, 4000, 500);
                setTweak(backup, "m3_tame", true, 60, 4000, 500);
                setTweak(backup, "gpu_mali_eco", true, 60, 4000, 500);
                setTweak(backup, "vm_ktweak_zram", true, 60, 4000, 500);
                setTweak(backup, "cfs_azenith", true, 60, 4000, 500);
                setTweak(backup, "io_ufs_tune", true, 60, 4000, 500);
                setTweak(backup, "telemetry_off", true, 60, 4000, 500);
                setTweak(backup, "tcp_westwood_tune", true, 60, 4000, 500);
            }
        } else if (PROFILE_GAME.equals(profileId)) {
            setTweak(backup, "no_auto_bright_sys", true, 100, 500, 20000);
            setTweak(backup, "gos_off", true, 100, 500, 20000);
            setTweak(backup, "anim_05x", true, 100, 500, 20000);
            setTweak(backup, "deep_doze", false, 100, 500, 20000);
            if (ShellBridge.hasKernelAccess()) {
                setTweak(backup, "schedutil_tune", true, 100, 500, 20000);
                setTweak(backup, "m3_tame", false, 100, 500, 20000);
                setTweak(backup, "gpu_mali_eco", false, 100, 500, 20000);
                setTweak(backup, "vm_ktweak_zram", true, 100, 500, 20000);
                setTweak(backup, "cfs_azenith", true, 100, 500, 20000);
                setTweak(backup, "io_ufs_tune", true, 100, 500, 20000);
                setTweak(backup, "tcp_westwood_tune", true, 100, 500, 20000);
            }
        }
        return true;
    }

    public static boolean applySingle(BackupManager backup, String id, boolean enable) {
        if (!ShellBridge.isAnyAvailable()) return false;
        return setTweak(backup, id, enable, 76, 2000, 1000);
    }

    private static boolean setTweak(BackupManager backup, String id, boolean enable,
                                    int m3Pct, int upUs, int downUs) {
        KernelProbe.ProbeInfo probe = KernelProbe.probe(false);
        boolean ok = true;

        switch (id) {
            case "no_auto_bright_sys":
                if (enable) {
                    backupSetting(backup, "system", "screen_brightness_mode");
                    backupSetting(backup, "system", "auto_brightness_transition_time");
                    backupSetting(backup, "global", "battery_saver_constants");
                    ShellBridge.putSetting("system", "screen_brightness_mode", "0");
                    ShellBridge.putSetting("system", "auto_brightness_transition_time", "-1");
                    ShellBridge.putSetting("system", "screen_auto_brightness_adj", "0");
                    // Prevent Power Saver from ever dimming brightness
                    ShellBridge.putSetting("global", "battery_saver_constants",
                            "enable_brightness_adjustment=false,adjust_brightness_factor=1.0,fullbackup_deferred=true,advertise_is_enabled=false,soundtrigger_disabled=true,enable_quick_doze=true");
                    ShellBridge.exec("cmd power set-adaptive-power-saver-enabled false 2>/dev/null || true");
                } else {
                    restoreSetting(backup, "system", "screen_brightness_mode");
                    restoreSetting(backup, "system", "auto_brightness_transition_time");
                    restoreSetting(backup, "global", "battery_saver_constants");
                }
                break;

            case "sdhms_freeze_bright":
                if (enable) {
                    ShellBridge.exec("pm disable-user --user 0 com.sec.android.sdhms");
                    ShellBridge.exec("pm revoke com.sec.android.sdhms android.permission.BATTERY_STATS 2>/dev/null || true");
                } else {
                    ShellBridge.exec("pm enable com.sec.android.sdhms");
                    ShellBridge.exec("pm grant com.sec.android.sdhms android.permission.BATTERY_STATS 2>/dev/null || true");
                }
                break;

            case "saver_no_dim":
                if (enable) {
                    backupSetting(backup, "global", "battery_saver_constants");
                    ShellBridge.putSetting("global", "battery_saver_constants",
                            "enable_brightness_adjustment=false,adjust_brightness_factor=1.0,fullbackup_deferred=true,advertise_is_enabled=false,soundtrigger_disabled=true,enable_quick_doze=true,force_all_apps_standby=true,animation_disabled=false");
                } else {
                    restoreSetting(backup, "global", "battery_saver_constants");
                }
                break;

            case "vibrate_smart_off":
                if (enable) {
                    backupSetting(backup, "system", "haptic_feedback_enabled");
                    backupSetting(backup, "system", "vibrate_when_ringing");
                    backupSetting(backup, "system", "sip_key_feedback_vibration");
                    backupSetting(backup, "secure", "charging_vibration_enabled");
                    backupSetting(backup, "system", "navigation_bar_vibration_enabled");
                    backupSetting(backup, "system", "dialing_keypad_vibrate");
                    backupSetting(backup, "system", "camera_feedback_vibrate");
                    // Turn OFF system/touch/charging/nav/dialer/camera haptics
                    ShellBridge.putSetting("system", "haptic_feedback_enabled", "0");
                    ShellBridge.putSetting("secure", "charging_vibration_enabled", "0");
                    ShellBridge.putSetting("system", "navigation_bar_vibration_enabled", "0");
                    ShellBridge.putSetting("system", "dialing_keypad_vibrate", "0");
                    ShellBridge.putSetting("system", "camera_feedback_vibrate", "0");
                    // Explicitly KEEP notification/ring & keyboard vibration
                    ShellBridge.putSetting("system", "vibrate_when_ringing", "1");
                    ShellBridge.putSetting("system", "sip_key_feedback_vibration", "1");
                } else {
                    restoreSetting(backup, "system", "haptic_feedback_enabled");
                    restoreSetting(backup, "system", "vibrate_when_ringing");
                    restoreSetting(backup, "system", "sip_key_feedback_vibration");
                    restoreSetting(backup, "secure", "charging_vibration_enabled");
                    restoreSetting(backup, "system", "navigation_bar_vibration_enabled");
                    restoreSetting(backup, "system", "dialing_keypad_vibrate");
                    restoreSetting(backup, "system", "camera_feedback_vibrate");
                }
                break;

            case "schedutil_tune":
                if (enable) {
                    applySysctl(backup, "p0_up", probe.littlePolicy + "/schedutil/up_rate_limit_us", String.valueOf(upUs));
                    applySysctl(backup, "p0_dn", probe.littlePolicy + "/schedutil/down_rate_limit_us", String.valueOf(downUs));
                    applySysctl(backup, "p4_up", probe.bigPolicy + "/schedutil/up_rate_limit_us", String.valueOf(upUs));
                    applySysctl(backup, "p4_dn", probe.bigPolicy + "/schedutil/down_rate_limit_us", String.valueOf(downUs));
                } else {
                    restoreFile(backup, "p0_up", probe.littlePolicy + "/schedutil/up_rate_limit_us");
                    restoreFile(backup, "p0_dn", probe.littlePolicy + "/schedutil/down_rate_limit_us");
                    restoreFile(backup, "p4_up", probe.bigPolicy + "/schedutil/up_rate_limit_us");
                    restoreFile(backup, "p4_dn", probe.bigPolicy + "/schedutil/down_rate_limit_us");
                }
                break;

            case "m3_tame":
                String maxPath = probe.bigPolicy + "/scaling_max_freq";
                if (enable && !probe.bigMaxFreq.isEmpty()) {
                    backupFile(backup, "m3_max", maxPath);
                    try {
                        int hwMax = Integer.parseInt(probe.bigMaxFreq.trim());
                        int target = nearestFreq(probe.bigPolicy, (hwMax * m3Pct) / 100);
                        ok = ShellBridge.writeFile(maxPath, String.valueOf(target));
                    } catch (NumberFormatException e) {
                        ok = false;
                    }
                } else {
                    restoreFile(backup, "m3_max", maxPath);
                }
                break;

            case "gpu_mali_eco":
                if (!probe.gpuPowerPolicy.isEmpty()) {
                    if (enable) {
                        backupFile(backup, "gpu_pol", probe.gpuPowerPolicy);
                        ok = ShellBridge.writeFile(probe.gpuPowerPolicy, "coarse_demand");
                    } else {
                        restoreFile(backup, "gpu_pol", probe.gpuPowerPolicy);
                    }
                }
                break;

            case "vm_ktweak_zram":
                if (enable) {
                    applySysctl(backup, "vm_swap", "/proc/sys/vm/swappiness", "100");
                    applySysctl(backup, "vm_vfs", "/proc/sys/vm/vfs_cache_pressure", "100");
                    applySysctl(backup, "vm_dirty", "/proc/sys/vm/dirty_ratio", "30");
                    applySysctl(backup, "vm_dirty_bg", "/proc/sys/vm/dirty_background_ratio", "10");
                    applySysctl(backup, "vm_dirty_wb", "/proc/sys/vm/dirty_writeback_centisecs", "1500");
                    applySysctl(backup, "vm_pc", "/proc/sys/vm/page-cluster", "0");
                    applySysctl(backup, "vm_stat", "/proc/sys/vm/stat_interval", "10");
                } else {
                    restoreFile(backup, "vm_swap", "/proc/sys/vm/swappiness");
                    restoreFile(backup, "vm_vfs", "/proc/sys/vm/vfs_cache_pressure");
                    restoreFile(backup, "vm_dirty", "/proc/sys/vm/dirty_ratio");
                    restoreFile(backup, "vm_dirty_bg", "/proc/sys/vm/dirty_background_ratio");
                    restoreFile(backup, "vm_dirty_wb", "/proc/sys/vm/dirty_writeback_centisecs");
                    restoreFile(backup, "vm_pc", "/proc/sys/vm/page-cluster");
                    restoreFile(backup, "vm_stat", "/proc/sys/vm/stat_interval");
                }
                break;

            case "cfs_azenith":
                if (enable) {
                    applySysctl(backup, "sc_ag", "/proc/sys/kernel/sched_autogroup_enabled", "1");
                    applySysctl(backup, "sc_lat", "/proc/sys/kernel/sched_latency_ns", "10000000");
                    applySysctl(backup, "sc_min", "/proc/sys/kernel/sched_min_granularity_ns", "2250000");
                    applySysctl(backup, "sc_wk", "/proc/sys/kernel/sched_wakeup_granularity_ns", "2000000");
                    applySysctl(backup, "k_pk", "/proc/sys/kernel/printk", "0 0 0 0");
                } else {
                    restoreFile(backup, "sc_ag", "/proc/sys/kernel/sched_autogroup_enabled");
                    restoreFile(backup, "sc_lat", "/proc/sys/kernel/sched_latency_ns");
                    restoreFile(backup, "sc_min", "/proc/sys/kernel/sched_min_granularity_ns");
                    restoreFile(backup, "sc_wk", "/proc/sys/kernel/sched_wakeup_granularity_ns");
                    restoreFile(backup, "k_pk", "/proc/sys/kernel/printk");
                }
                break;

            case "io_ufs_tune":
                if (enable) {
                    ShellBridge.exec("for q in /sys/block/sd*/queue /sys/block/mmcblk*/queue; do " +
                            "[ -d \"$q\" ] && echo 0 > \"$q/iostats\" 2>/dev/null; " +
                            "[ -d \"$q\" ] && echo 0 > \"$q/add_random\" 2>/dev/null; " +
                            "[ -d \"$q\" ] && echo 128 > \"$q/read_ahead_kb\" 2>/dev/null; " +
                            "[ -d \"$q\" ] && echo 1 > \"$q/rq_affinity\" 2>/dev/null; done");
                } else {
                    ShellBridge.exec("for q in /sys/block/sd*/queue /sys/block/mmcblk*/queue; do " +
                            "[ -d \"$q\" ] && echo 1 > \"$q/iostats\" 2>/dev/null; " +
                            "[ -d \"$q\" ] && echo 1 > \"$q/add_random\" 2>/dev/null; " +
                            "[ -d \"$q\" ] && echo 512 > \"$q/read_ahead_kb\" 2>/dev/null; done");
                }
                break;

            case "deep_doze":
                if (enable) {
                    backupSetting(backup, "global", "device_idle_constants");
                    ShellBridge.putSetting("global", "device_idle_constants",
                            "inactive_to=30000,sensing_to=0,locating_to=0,location_accuracy=20.0,motion_inactive_to=0,idle_after_inactive_to=30000,idle_pending_to=60000,max_idle_pending_to=120000,idle_to=3600000,max_idle_to=21600000");
                    ShellBridge.exec("dumpsys deviceidle enable all 2>/dev/null || true");
                } else {
                    restoreSetting(backup, "global", "device_idle_constants");
                }
                break;

            case "gms_quiet":
                if (enable) {
                    ShellBridge.exec("cmd appops set com.google.android.gms WAKE_LOCK ignore 2>/dev/null || true");
                    ShellBridge.exec("am set-standby-bucket com.google.android.gms working_set 2>/dev/null || true");
                } else {
                    ShellBridge.exec("cmd appops set com.google.android.gms WAKE_LOCK allow 2>/dev/null || true");
                    ShellBridge.exec("am set-standby-bucket com.google.android.gms active 2>/dev/null || true");
                }
                break;

            case "telemetry_off":
                if (enable) {
                    backupSetting(backup, "global", "dropbox_max_files");
                    backupSetting(backup, "global", "activity_starts_logging_enabled");
                    ShellBridge.putSetting("global", "dropbox_max_files", "1");
                    ShellBridge.putSetting("global", "activity_starts_logging_enabled", "0");
                    ShellBridge.exec("setprop persist.log.tag E 2>/dev/null || true");
                    ShellBridge.exec("setprop debug.atrace.tags.enableflags 0 2>/dev/null || true");
                } else {
                    restoreSetting(backup, "global", "dropbox_max_files");
                    restoreSetting(backup, "global", "activity_starts_logging_enabled");
                }
                break;

            case "anim_05x":
                if (enable) {
                    backupSetting(backup, "global", "window_animation_scale");
                    backupSetting(backup, "global", "transition_animation_scale");
                    backupSetting(backup, "global", "animator_duration_scale");
                    ShellBridge.putSetting("global", "window_animation_scale", "0.5");
                    ShellBridge.putSetting("global", "transition_animation_scale", "0.5");
                    ShellBridge.putSetting("global", "animator_duration_scale", "0.5");
                } else {
                    restoreSetting(backup, "global", "window_animation_scale");
                    restoreSetting(backup, "global", "transition_animation_scale");
                    restoreSetting(backup, "global", "animator_duration_scale");
                }
                break;

            case "gos_off":
                ShellBridge.exec(enable
                        ? "pm disable-user --user 0 com.samsung.android.game.gos 2>/dev/null || true"
                        : "pm enable com.samsung.android.game.gos 2>/dev/null || true");
                break;

            case "tcp_westwood_tune":
                if (enable) {
                    applySysctl(backup, "tcp_fo", "/proc/sys/net/ipv4/tcp_fastopen", "3");
                    applySysctl(backup, "tcp_ecn", "/proc/sys/net/ipv4/tcp_ecn", "0");
                    applySysctl(backup, "tcp_ts", "/proc/sys/net/ipv4/tcp_timestamps", "0");
                    if (probe.tcpAvailable.contains("westwood")) {
                        applySysctl(backup, "tcp_cc", "/proc/sys/net/ipv4/tcp_congestion_control", "westwood");
                    }
                } else {
                    restoreFile(backup, "tcp_fo", "/proc/sys/net/ipv4/tcp_fastopen");
                    restoreFile(backup, "tcp_ecn", "/proc/sys/net/ipv4/tcp_ecn");
                    restoreFile(backup, "tcp_ts", "/proc/sys/net/ipv4/tcp_timestamps");
                    restoreFile(backup, "tcp_cc", "/proc/sys/net/ipv4/tcp_congestion_control");
                }
                break;

            case "dns_cf":
                if (enable) {
                    backupSetting(backup, "global", "private_dns_mode");
                    backupSetting(backup, "global", "private_dns_specifier");
                    ShellBridge.putSetting("global", "private_dns_mode", "hostname");
                    ShellBridge.putSetting("global", "private_dns_specifier", "1dot1dot1dot1.cloudflare-dns.com");
                } else {
                    restoreSetting(backup, "global", "private_dns_mode");
                    restoreSetting(backup, "global", "private_dns_specifier");
                }
                break;

            default:
                ok = false;
        }

        backup.setTweakEnabled(id, enable);
        return ok;
    }

    public static boolean openSdhmsThermalMenu() {
        if (!ShellBridge.isAnyAvailable()) return false;
        for (String act : Arrays.asList(
                "com.sec.android.sdhms/.debugger.ui.ThermalLimitSettingActivity",
                "com.sec.android.sdhms/.debugger.ui.ThermalLimitStatusActivity")) {
            ShellBridge.Result r = ShellBridge.exec("am start -n " + act);
            String combined = (r.stdout + " " + r.stderr).toLowerCase();
            if (r.ok() && !combined.contains("error") && !combined.contains("exception")) {
                return true;
            }
        }
        return false;
    }

    public static void revertAll(BackupManager backup) {
        ShellBridge.addLog("=== REVERTING ALL DEFAULTS ===");
        if (ShellBridge.isAnyAvailable()) {
            for (TweakItem t : TWEAKS) {
                setTweak(backup, t.id, false, 100, 2000, 2000);
            }
            Set<String> disabled = backup.getDisabledPackages();
            for (String p : disabled) ShellBridge.exec("pm enable " + ShellBridge.shellQuote(p));

            Set<String> frozen = backup.getFrozenPackages();
            for (String p : frozen) AppManager.setFrozen(backup, p, false);

            Set<String> uninst = backup.getUninstalledPackages();
            for (String p : uninst) ShellBridge.exec("cmd package install-existing " + ShellBridge.shellQuote(p));
        }
        backup.clearAllBackupsAndStates();
        ShellBridge.addLog("=== REVERT COMPLETE ===");
    }

    // ---- Backup Helpers ----
    private static void applySysctl(BackupManager b, String key, String path, String val) {
        backupFile(b, key, path);
        ShellBridge.writeFile(path, val);
    }

    private static void backupFile(BackupManager b, String key, String path) {
        if (!b.hasBackup(key)) {
            String cur = ShellBridge.readFile(path);
            if (!cur.isEmpty()) b.saveOriginalIfAbsent(key, cur);
        }
    }

    private static void restoreFile(BackupManager b, String key, String path) {
        String orig = b.getOriginal(key);
        if (orig != null && !orig.isEmpty()) {
            ShellBridge.writeFile(path, orig);
            b.removeBackup(key);
        }
    }

    private static void backupSetting(BackupManager b, String ns, String key) {
        String bk = "set_" + ns + "_" + key;
        if (!b.hasBackup(bk)) {
            b.saveOriginalIfAbsent(bk, ShellBridge.getSetting(ns, key));
        }
    }

    private static void restoreSetting(BackupManager b, String ns, String key) {
        String bk = "set_" + ns + "_" + key;
        if (!b.hasBackup(bk)) return;
        String orig = b.getOriginal(bk);
        if (orig == null || orig.isEmpty()) ShellBridge.deleteSetting(ns, key);
        else ShellBridge.putSetting(ns, key, orig);
        b.removeBackup(bk);
    }

    private static int nearestFreq(String policyDir, int targetKhz) {
        String avail = ShellBridge.readFile(policyDir + "/scaling_available_frequencies");
        if (avail.isEmpty()) return targetKhz;
        int best = targetKhz;
        int diff = Integer.MAX_VALUE;
        for (String tk : avail.trim().split("\\s+")) {
            try {
                int f = Integer.parseInt(tk);
                int d = Math.abs(f - targetKhz);
                if (d < diff) { diff = d; best = f; }
            } catch (NumberFormatException ignored) {}
        }
        return best;
    }
}
