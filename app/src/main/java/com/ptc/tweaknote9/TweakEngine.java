package com.ptc.tweaknote9;

import android.content.Context;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Tailored Exynos 9810 / DS-ACK 4.9.337 + DuhanROM V5.3 (One UI 8.0) deep tweak engine.
 * Moderate default Balanced profile + separate [EXTREME] toggles.
 * ALWAYS whitelists Samsung Clock/Alarm (com.sec.android.app.clockpackage).
 */
public final class TweakEngine {

    public static final String PROFILE_NONE = "none";
    public static final String PROFILE_BALANCED = "balanced_eco";
    public static final String PROFILE_MAX_ECO = "max_eco";
    public static final String PROFILE_GAME = "encore_game";

    public static final String ALARM_PKG = "com.sec.android.app.clockpackage";

    public interface ProgressCallback {
        void onProgress(int pct, String label);
    }

    public static final class TweakItem {
        public final String id;
        public final String emoji;
        public final String titleVi;
        public final String titleEn;
        public final String descVi;
        public final String descEn;
        public final String cat; // display, cpu, battery, system, network
        public final boolean rootOnly;
        public final boolean extreme;

        public TweakItem(String id, String emoji, String titleVi, String titleEn,
                         String descVi, String descEn, String cat, boolean rootOnly, boolean extreme) {
            this.id = id;
            this.emoji = emoji;
            this.titleVi = titleVi;
            this.titleEn = titleEn;
            this.descVi = descVi;
            this.descEn = descEn;
            this.cat = cat;
            this.rootOnly = rootOnly;
            this.extreme = extreme;
        }
    }

    private static final List<TweakItem> TWEAKS = Arrays.asList(
            // --- Display & Charging ---
            new TweakItem("no_auto_bright_sys", "☀️",
                    "Chặn tự chỉnh sáng tận gốc", "System Anti-Auto-Dimming",
                    "Khóa screen_brightness_mode=0 (tuyệt đối tắt thích ứng), transition=-1 & battery_saver không giảm sáng.",
                    "Locks manual brightness mode=0, transition=-1 & disables battery-saver dimming.",
                    "display", false, false),
            new TweakItem("charge_aod_off", "⚡",
                    "Sạc nhanh + Tắt AOD & TT sạc", "Fast Charge + No AOD/Info",
                    "Tắt hẳn AOD, tắt chữ thông báo % sạc trên màn khóa & bật sạc nhanh (vẫn GIỮ Báo thức).",
                    "Disables AOD & lockscreen charging info, enables fast charging (Alarm kept safe).",
                    "display", false, false),
            new TweakItem("sdhms_freeze", "🔥",
                    "Vô hiệu SDHMS (Chặn bóp sáng nhiệt)", "Disable SDHMS (No Thermal Dim)",
                    "Tắt com.sec.android.sdhms ngăn hạ sáng khi nóng (kernel thermal vẫn bảo vệ chip).",
                    "Disables SDHMS thermal brightness dimming (hardware kernel thermal stays active).",
                    "display", true, true),
            new TweakItem("blur_off", "🌫️",
                    "Tắt làm mờ (Blur) One UI", "Disable One UI Window Blurs",
                    "Đặt disable_window_blurs=1 giảm tải GPU Mali-G72 rõ rệt khi kéo thông báo/đa nhiệm.",
                    "Sets disable_window_blurs=1 to noticeably reduce Mali-G72 GPU load.",
                    "display", false, true),

            // --- CPU / GPU / Kernel ---
            new TweakItem("schedutil_tune", "🚀",
                    "Tinh chỉnh schedutil (AZenith)", "Schedutil Rate-Limit (AZenith)",
                    "up_rate_limit_us=2000 / down_rate_limit_us=1000 trên policy0 & policy4.",
                    "Tunes up/down_rate_limit_us on policy0 & policy4 for snappy efficiency.",
                    "cpu", true, false),
            new TweakItem("m3_tame", "❄️",
                    "Kiềm xung M3 vừa (~76%)", "Tame M3 Big Cores (~76%)",
                    "Giữ máy mát khi lướt MXH mà vẫn mượt, không khựng.",
                    "Balanced M3 frequency cap (~76%) keeping social media smooth & cool.",
                    "cpu", true, false),
            new TweakItem("m3_deep_tame", "🧊",
                    "Kiềm sâu M3 (~58%)", "Deep M3 Cap (~58%)",
                    "Hạ sâu trần xung 4 nhân lớn Exynos M3 để pin siêu trâu (có thể hơi giảm tốc mở game).",
                    "Strong M3 cap (~58%) for maximum battery savings & low thermals.",
                    "cpu", true, true),
            new TweakItem("gpu_mali_eco", "🎨",
                    "GPU Mali-G72 coarse_demand", "Mali-G72 Idle Policy",
                    "Cho phép Mali-G72 MP18 hạ xung ngủ sâu khi nghỉ.",
                    "Sets Mali-G72 power_policy to coarse_demand for lower idle draw.",
                    "cpu", true, false),
            new TweakItem("vm_ktweak_zram", "🧠",
                    "VM/zRAM 8GB chuẩn KTweak", "KTweak VM/zRAM 8GB",
                    "swappiness=100, vfs_cache_pressure=100, dirty_ratio=30, page-cluster=0, stat_interval=10.",
                    "Tailored for 6GB RAM + 8192MB zRAM to reduce UFS writes & latency.",
                    "cpu", true, false),
            new TweakItem("cfs_azenith", "🏎️",
                    "CFS Scheduler 4.9 (AZenith)", "CFS Scheduler 4.9",
                    "sched_autogroup=1, latency=10ms, tắt spam kernel printk giảm CPU nền.",
                    "Balances UI latency and battery while silencing kernel log spam.",
                    "cpu", true, false),
            new TweakItem("io_ufs_tune", "💾",
                    "Tối ưu I/O bộ nhớ UFS", "UFS Storage I/O",
                    "iostats=0, add_random=0, read_ahead_kb=128, rq_affinity=1.",
                    "Trims storage bookkeeping overhead for smoother everyday I/O.",
                    "cpu", true, false),

            // --- Battery / Doze ---
            new TweakItem("saver_no_dim", "🔋",
                    "Tiết kiệm pin KHÔNG giảm sáng", "Power Saver No-Dim",
                    "battery_saver_constants: adjust_brightness_factor=1.0, enable_brightness_adjustment=false.",
                    "Keeps full manual brightness even when Power Saving mode is ON.",
                    "battery", false, false),
            new TweakItem("deep_doze", "🌙",
                    "Deep Doze (bảo vệ Báo thức)", "Deep Doze (Alarm Safe)",
                    "Vào Doze sâu nhanh khi tắt màn, luôn whitelist app Báo thức Samsung.",
                    "Enters Deep Doze faster while strictly whitelisting Samsung Clock/Alarm.",
                    "battery", false, false),
            new TweakItem("deep_doze_ext", "🌑",
                    "Deep Doze cực mạnh", "Aggressive Deep Doze",
                    "idle_to rất dài, tắt location/sensing khi tắt màn (vẫn whitelist Báo thức).",
                    "Extended idle intervals & no motion sensing (Alarm always whitelisted).",
                    "battery", false, true),
            new TweakItem("scan_bg_off", "📡",
                    "Tắt quét Wi-Fi & BLE nền", "Stop Wi-Fi/BLE Bg Scan",
                    "Ngăn định vị lén quét Wi-Fi/Bluetooth khi đã tắt công tắc, tiết kiệm pin chờ.",
                    "Stops hidden Wi-Fi/BLE location scanning for big standby gains.",
                    "battery", false, true),
            new TweakItem("gms_quiet", "🛡️",
                    "Hạn chế wakeup Google Play", "Reduce GMS Wakeups",
                    "Giảm WAKE_LOCK nền không cần thiết của GMS (giữ thông báo chính).",
                    "Trims idle GMS wake locks while preserving core notifications.",
                    "battery", false, false),

            // --- System & Haptics & Network ---
            new TweakItem("vibrate_smart_off", "🔕",
                    "Tắt rung (giữ thông báo & phím)", "Smart Mute Haptics",
                    "Tắt rung hệ thống, thanh điều hướng, sạc, quay số, camera — GIỮ rung thông báo & gõ phím.",
                    "Mutes touch/nav/charging/dialer/camera haptics; keeps notifications & typing.",
                    "system", false, false),
            new TweakItem("anim_05x", "✨",
                    "Chuyển cảnh One UI 0.5x", "Snappy 0.5x Animations",
                    "Mở app và chuyển cảnh One UI 8.0 nhanh mượt hơn.",
                    "Cuts animation scales to 0.5x for snappier responsiveness.",
                    "system", false, false),
            new TweakItem("gos_off", "🎮",
                    "Tắt GOS Samsung", "Disable Samsung GOS",
                    "Tắt com.samsung.android.game.gos tránh bị bóp FPS nhân tạo.",
                    "Disables Game Optimizing Service for steadier gaming FPS.",
                    "system", false, false),
            new TweakItem("telemetry_off", "🧹",
                    "Tắt log rác & telemetry", "Kill Telemetry & Logs",
                    "persist.log.tag=E, atrace=0, dropbox_max_files=1, tắt activity logging.",
                    "Silences verbose background debug logging & dropbox bloat.",
                    "system", true, false),
            new TweakItem("tcp_westwood_tune", "📶",
                    "Tối ưu TCP Westwood", "TCP Westwood Tune",
                    "Giữ westwood (DS-ACK), bật tcp_fastopen=3, ecn=0, timestamps=0.",
                    "Tunes TCP Westwood with fastopen=3 & zero timestamp overhead.",
                    "network", true, false),
            new TweakItem("dns_cf", "🌐",
                    "DNS Cloudflare (DoT)", "Cloudflare Private DNS",
                    "1dot1dot1dot1.cloudflare-dns.com — mã hóa & giảm trễ mở MXH.",
                    "Encrypted DNS-over-TLS for faster, cleaner social media loading.",
                    "network", false, false),
            new TweakItem("dns_adguard", "🛡️",
                    "DNS AdGuard (Chặn QC)", "AdGuard Private DNS",
                    "dns.adguard-dns.com — chặn quảng cáo trong app/game & tăng tốc DNS.",
                    "Blocks in-app/game ads system-wide via encrypted DNS-over-TLS.",
                    "network", false, false),
            new TweakItem("tcp_buffer_opt", "🚀",
                    "Tối ưu băng thông TCP (4MB)", "TCP Buffer & Bandwidth (4MB)",
                    "rmem/wmem_max=4MB, tcp_moderate_rcvbuf=1, slow_start_after_idle=0 (mượt MXH & tải nhanh).",
                    "4MB socket buffers + auto-tuning + no slow start after idle.",
                    "network", true, false),
            new TweakItem("mobile_data_bg_off", "📵",
                    "Ngắt 4G chờ nền khi có Wi-Fi", "Disable 4G Always-On",
                    "mobile_data_always_on=0 giúp tiết kiệm pin nền khi đang dùng Wi-Fi.",
                    "Turns off mobile_data_always_on to save standby battery on Wi-Fi.",
                    "network", false, false),
            new TweakItem("wifi_ping_opt", "🎮",
                    "Giảm giật ping Wi-Fi (Game)", "Low-Jitter Wi-Fi Ping",
                    "wifi_sleep_policy=2 & tắt tiết kiệm điện Wi-Fi giúp ping ổn định hơn.",
                    "Keeps Wi-Fi awake & disables Wi-Fi power save for steadier ping.",
                    "network", false, false),
            new TweakItem("cpuset_bg_a55", "🧩",
                    "Khóa tác vụ nền vào A55", "Pin Background to A55 Cores",
                    "Ép background/system-background chạy 4 nhân A55 (0-3), giữ M3 (4-7) sạch cho app đang mở.",
                    "Pins background tasks to A55 cores (0-3), reserving M3 cores for foreground.",
                    "cpu", true, false),
            new TweakItem("sched_deep_tune", "⏱️",
                    "Tối ưu lập lịch Kernel (CFS)", "Deep Kernel Scheduler (AZenith)",
                    "Tinh chỉnh migration_cost, nr_migrate=16, granularity & autogroup giảm trễ CPU.",
                    "Tunes migration_cost, nr_migrate & granularity for smoother scheduling.",
                    "cpu", true, false),
            new TweakItem("ram_plus_off", "🧱",
                    "Tắt RAM Plus ảo", "Disable Samsung RAM Plus",
                    "ram_expand_size=0 vì kernel đã có zRAM 8GB — giảm ghi mòn UFS & đỡ khựng.",
                    "Disables virtual RAM Plus (kernel already has 8GB zRAM).",
                    "cpu", false, false),
            new TweakItem("touch_boost_sens", "👆",
                    "Tối ưu độ nhạy cảm ứng", "Boost Touch Sensitivity",
                    "Tăng tốc phản hồi chạm, giảm long_press_timeout & bật increase_touch_sensitivity.",
                    "Faster touch response, shorter hold delay & higher sensitivity.",
                    "display", false, false),
            new TweakItem("nav_swipe_vibrate_off", "🤫",
                    "Tắt rung vuốt thanh điều hướng", "Mute Nav Gesture Haptics",
                    "navigation_gestures_vibrate=0 — vuốt về/đa nhiệm êm tay, giữ rung gõ phím & thông báo.",
                    "Mutes swipe navigation gesture vibration; keeps typing & notifications.",
                    "system", false, false),
            new TweakItem("nearby_scan_off", "📍",
                    "Tắt quét Quick Share / Lân cận", "Disable Nearby / Quick Share Scan",
                    "Ngăn quét thiết bị lân cận nền khi tắt Bluetooth/Wi-Fi, giảm hao pin chờ.",
                    "Stops background Nearby Device / Quick Share scanning.",
                    "battery", false, false),
            new TweakItem("auto_sync_boot_only", "🔄",
                    "Tắt tự động đồng bộ ngầm", "Disable Auto-Sync (Boot Only)",
                    "Tắt auto-sync nền (chỉ đồng bộ 1 lần lúc mới mở máy) — tiết kiệm pin chờ rất mạnh.",
                    "Disables background auto-sync except one sync at boot.",
                    "battery", false, false),
            new TweakItem("telemetry_nuke", "🧹",
                    "Tắt tuyệt đối Telemetry & Log", "Nuke Telemetry & Diagnostics",
                    "Tắt gửi chẩn đoán Samsung/Google, dropbox=1, log.tag=S, atrace=0 giảm CPU & ghi ổ.",
                    "Disables Samsung/Google diagnostics, log spam & dropbox writes.",
                    "system", true, true)
    );

    private TweakEngine() {}

    public static List<TweakItem> getAllTweaks() { return TWEAKS; }

    public static String profileLabel(String id) {
        switch (id) {
            case PROFILE_BALANCED: return Lang.t("⚖️ Cân bằng & Pin", "⚖️ Balanced & Eco");
            case PROFILE_MAX_ECO: return Lang.t("🍃 Siêu tiết kiệm pin", "🍃 Max Eco Battery");
            case PROFILE_GAME: return Lang.t("🔥 Encore Gaming", "🔥 Encore Gaming");
            default: return Lang.t("⚪ Mặc định", "⚪ Stock Default");
        }
    }

    public static void ensureAlarmWhitelisted() {
        ShellBridge.execQuiet("dumpsys deviceidle whitelist +" + ALARM_PKG + " 2>/dev/null || true");
        ShellBridge.execQuiet("cmd appops set " + ALARM_PKG + " RUN_IN_BACKGROUND allow 2>/dev/null || true");
        ShellBridge.execQuiet("cmd appops set " + ALARM_PKG + " RUN_ANY_IN_BACKGROUND allow 2>/dev/null || true");
    }

    public static boolean applyProfile(Context ctx, BackupManager backup, String profileId, ProgressCallback cb) {
        if (!ShellBridge.isAnyAvailable()) return false;
        backup.setActiveProfile(profileId);
        ensureAlarmWhitelisted();

        String[] steps;
        if (PROFILE_BALANCED.equals(profileId)) {
            steps = new String[]{"no_auto_bright_sys", "charge_aod_off", "saver_no_dim",
                    "vibrate_smart_off", "deep_doze", "gms_quiet", "anim_05x",
                    "schedutil_tune", "m3_tame", "gpu_mali_eco", "vm_ktweak_zram",
                    "cfs_azenith", "io_ufs_tune", "telemetry_off", "tcp_westwood_tune"};
            // Turn off extreme cap if previously on
            setTweak(backup, "m3_deep_tame", false, 76, 2000, 1000);
        } else if (PROFILE_MAX_ECO.equals(profileId)) {
            steps = new String[]{"no_auto_bright_sys", "charge_aod_off", "blur_off",
                    "saver_no_dim", "deep_doze_ext", "scan_bg_off", "gms_quiet",
                    "vibrate_smart_off", "anim_05x", "schedutil_tune", "m3_deep_tame",
                    "gpu_mali_eco", "vm_ktweak_zram", "cfs_azenith", "io_ufs_tune",
                    "telemetry_off", "tcp_westwood_tune"};
        } else {
            steps = new String[]{"no_auto_bright_sys", "gos_off", "anim_05x",
                    "schedutil_tune", "vm_ktweak_zram", "cfs_azenith", "io_ufs_tune", "tcp_westwood_tune"};
            setTweak(backup, "m3_tame", false, 100, 500, 20000);
            setTweak(backup, "m3_deep_tame", false, 100, 500, 20000);
            setTweak(backup, "gpu_mali_eco", false, 100, 500, 20000);
            setTweak(backup, "deep_doze", false, 100, 500, 20000);
        }

        int m3 = PROFILE_MAX_ECO.equals(profileId) ? 58 : (PROFILE_BALANCED.equals(profileId) ? 76 : 100);
        int up = PROFILE_MAX_ECO.equals(profileId) ? 4000 : (PROFILE_GAME.equals(profileId) ? 500 : 2000);
        int dn = PROFILE_MAX_ECO.equals(profileId) ? 500 : (PROFILE_GAME.equals(profileId) ? 20000 : 1000);

        for (int i = 0; i < steps.length; i++) {
            String id = steps[i];
            int pct = ((i + 1) * 100) / steps.length;
            if (cb != null) cb.onProgress(pct, Lang.t("Đang áp dụng: ", "Applying: ") + id);
            setTweak(backup, id, true, m3, up, dn);
        }
        return true;
    }

    public static boolean applySingle(BackupManager backup, String id, boolean enable) {
        if (!ShellBridge.isAnyAvailable()) return false;
        ensureAlarmWhitelisted();
        return setTweak(backup, id, enable, "m3_deep_tame".equals(id) ? 58 : 76, 2000, 1000);
    }

    public static boolean setAppDownscale(BackupManager backup, String pkg, float scale) {
        return setAppDownscaleVerified(backup, pkg, scale) != null;
    }

    public static String setAppDownscaleVerified(BackupManager backup, String pkg, float scale) {
        if (!ShellBridge.isAnyAvailable()) return null;
        String q = ShellBridge.shellQuote(pkg);
        if (scale >= 0.99f) {
            ShellBridge.exec("cmd game reset " + q + " 2>/dev/null || true");
            ShellBridge.exec("cmd game set --mode 1 " + q + " 2>/dev/null || true");
            ShellBridge.exec("device_config delete game_overlay " + q + " 2>/dev/null || true");
            ShellBridge.exec("am force-stop " + q + " 2>/dev/null || true");
            backup.setAppScale(pkg, 1.0f);
            return Lang.t("Đã reset 1.0x & khởi động lại app", "Reset to 1.0x & stopped app");
        }
        String s = String.format(java.util.Locale.US, "%.1f", scale);
        // Method 1: Android 14-16 custom Game Mode
        ShellBridge.exec("cmd game set --mode 2 --downscale " + s + " " + q + " 2>/dev/null || true");
        // Method 2: Legacy/overlay fallback for One UI 8.0
        ShellBridge.exec("device_config put game_overlay " + q + " mode=2,downscaleFactor=" + s + " 2>/dev/null || true");
        ShellBridge.exec("cmd game downscale " + s + " " + q + " 2>/dev/null || true");
        // Force-stop so the game reloads with the new render buffer size!
        ShellBridge.exec("am force-stop " + q + " 2>/dev/null || true");
        backup.setAppScale(pkg, scale);

        // Read back verification
        ShellBridge.Result chk = ShellBridge.execQuiet("cmd game list-configs " + q + " 2>/dev/null");
        String out = (chk.stdout == null ? "" : chk.stdout.trim());
        ShellBridge.Result ov = ShellBridge.execQuiet("device_config get game_overlay " + q + " 2>/dev/null");
        String ovOut = (ov.stdout == null ? "" : ov.stdout.trim());

        boolean confirmed = out.contains("scaling=" + s) || out.contains(s) || ovOut.contains("downscaleFactor=" + s);
        if (confirmed) {
            return Lang.t("✅ Đã áp dụng & xác nhận " + s + "x (đã restart app)",
                    "✅ Confirmed " + s + "x (app restarted)");
        }
        return Lang.t("⚠️ Đã gửi lệnh " + s + "x (app không khai báo Game nên ROM có thể bỏ qua)",
                "⚠️ Sent " + s + "x (non-game app may ignore Game Mode)");
    }

    public static boolean setGlobalResolution(BackupManager backup, int w, int h, int dpi) {
        if (!ShellBridge.isAnyAvailable()) return false;
        if (w <= 0 || h <= 0) {
            ShellBridge.exec("wm size reset 2>/dev/null || true");
            ShellBridge.exec("wm density reset 2>/dev/null || true");
            backup.removeBackup("global_wm_changed");
            return true;
        }
        backup.saveOriginalIfAbsent("global_wm_changed", "1");
        ShellBridge.Result r = ShellBridge.exec("wm size " + w + "x" + h + "; wm density " + dpi);
        return r.ok();
    }

    public static boolean setTcpAlgorithm(BackupManager backup, String algo) {
        if (!ShellBridge.isAnyAvailable() || algo == null || algo.isEmpty()) return false;
        backupFile(backup, "tcp_cc", "/proc/sys/net/ipv4/tcp_congestion_control");
        return ShellBridge.writeFile("/proc/sys/net/ipv4/tcp_congestion_control", algo.trim());
    }

    private static boolean setTweak(BackupManager b, String id, boolean en, int m3Pct, int upUs, int dnUs) {
        KernelProbe.ProbeInfo probe = KernelProbe.probe(false);
        boolean ok = true;

        switch (id) {
            case "no_auto_bright_sys":
                if (en) {
                    backupSetting(b, "system", "screen_brightness_mode");
                    backupSetting(b, "system", "auto_brightness_transition_time");
                    ShellBridge.putSetting("system", "screen_brightness_mode", "0");
                    ShellBridge.putSetting("system", "auto_brightness_transition_time", "-1");
                    ShellBridge.putSetting("system", "screen_auto_brightness_adj", "0");
                    ShellBridge.exec("cmd power set-adaptive-power-saver-enabled false 2>/dev/null || true");
                } else {
                    restoreSetting(b, "system", "screen_brightness_mode");
                    restoreSetting(b, "system", "auto_brightness_transition_time");
                }
                break;

            case "charge_aod_off":
                if (en) {
                    backupSetting(b, "system", "aod_mode");
                    backupSetting(b, "system", "charging_info_always_on");
                    backupSetting(b, "system", "adaptive_fast_charging");
                    backupSetting(b, "system", "super_fast_charging");
                    ShellBridge.putSetting("system", "aod_mode", "0");
                    ShellBridge.putSetting("system", "charging_info_always_on", "0");
                    ShellBridge.putSetting("system", "adaptive_fast_charging", "1");
                    ShellBridge.putSetting("system", "super_fast_charging", "1");
                    ensureAlarmWhitelisted();
                } else {
                    restoreSetting(b, "system", "aod_mode");
                    restoreSetting(b, "system", "charging_info_always_on");
                    restoreSetting(b, "system", "adaptive_fast_charging");
                    restoreSetting(b, "system", "super_fast_charging");
                }
                break;

            case "sdhms_freeze":
                if (en) {
                    ShellBridge.exec("pm disable-user --user 0 com.sec.android.sdhms");
                } else {
                    ShellBridge.exec("pm enable com.sec.android.sdhms");
                }
                break;

            case "blur_off":
                if (en) {
                    backupSetting(b, "global", "disable_window_blurs");
                    ShellBridge.putSetting("global", "disable_window_blurs", "1");
                } else {
                    restoreSetting(b, "global", "disable_window_blurs");
                }
                break;

            case "saver_no_dim":
                if (en) {
                    backupSetting(b, "global", "battery_saver_constants");
                    ShellBridge.putSetting("global", "battery_saver_constants",
                            "enable_brightness_adjustment=false,adjust_brightness_factor=1.0,fullbackup_deferred=true,advertise_is_enabled=false,soundtrigger_disabled=true,enable_quick_doze=true,force_all_apps_standby=true,animation_disabled=false");
                } else {
                    restoreSetting(b, "global", "battery_saver_constants");
                }
                break;

            case "vibrate_smart_off":
                if (en) {
                    backupSetting(b, "system", "haptic_feedback_enabled");
                    backupSetting(b, "secure", "charging_vibration_enabled");
                    backupSetting(b, "system", "navigation_bar_vibration_enabled");
                    backupSetting(b, "system", "dialing_keypad_vibrate");
                    backupSetting(b, "system", "camera_feedback_vibrate");
                    backupSetting(b, "system", "vibrate_when_ringing");
                    backupSetting(b, "system", "sip_key_feedback_vibration");
                    ShellBridge.putSetting("system", "haptic_feedback_enabled", "0");
                    ShellBridge.putSetting("secure", "charging_vibration_enabled", "0");
                    ShellBridge.putSetting("system", "navigation_bar_vibration_enabled", "0");
                    ShellBridge.putSetting("system", "dialing_keypad_vibrate", "0");
                    ShellBridge.putSetting("system", "camera_feedback_vibrate", "0");
                    ShellBridge.putSetting("system", "vibrate_when_ringing", "1");
                    ShellBridge.putSetting("system", "sip_key_feedback_vibration", "1");
                } else {
                    restoreSetting(b, "system", "haptic_feedback_enabled");
                    restoreSetting(b, "secure", "charging_vibration_enabled");
                    restoreSetting(b, "system", "navigation_bar_vibration_enabled");
                    restoreSetting(b, "system", "dialing_keypad_vibrate");
                    restoreSetting(b, "system", "camera_feedback_vibrate");
                    restoreSetting(b, "system", "vibrate_when_ringing");
                    restoreSetting(b, "system", "sip_key_feedback_vibration");
                }
                break;

            case "schedutil_tune":
                if (en) {
                    applySys(b, "p0_up", probe.littlePolicy + "/schedutil/up_rate_limit_us", String.valueOf(upUs));
                    applySys(b, "p0_dn", probe.littlePolicy + "/schedutil/down_rate_limit_us", String.valueOf(dnUs));
                    applySys(b, "p4_up", probe.bigPolicy + "/schedutil/up_rate_limit_us", String.valueOf(upUs));
                    applySys(b, "p4_dn", probe.bigPolicy + "/schedutil/down_rate_limit_us", String.valueOf(dnUs));
                } else {
                    restoreFile(b, "p0_up", probe.littlePolicy + "/schedutil/up_rate_limit_us");
                    restoreFile(b, "p0_dn", probe.littlePolicy + "/schedutil/down_rate_limit_us");
                    restoreFile(b, "p4_up", probe.bigPolicy + "/schedutil/up_rate_limit_us");
                    restoreFile(b, "p4_dn", probe.bigPolicy + "/schedutil/down_rate_limit_us");
                }
                break;

            case "m3_tame":
            case "m3_deep_tame":
                String maxP = probe.bigPolicy + "/scaling_max_freq";
                if (en && !probe.bigMaxFreq.isEmpty()) {
                    backupFile(b, "m3_max", maxP);
                    try {
                        int hw = Integer.parseInt(probe.bigMaxFreq.trim());
                        ok = ShellBridge.writeFile(maxP, String.valueOf(nearestFreq(probe.bigPolicy, (hw * m3Pct) / 100)));
                    } catch (NumberFormatException e) { ok = false; }
                } else {
                    restoreFile(b, "m3_max", maxP);
                }
                break;

            case "gpu_mali_eco":
                if (!probe.gpuPowerPolicy.isEmpty()) {
                    if (en) { backupFile(b, "gpu_pol", probe.gpuPowerPolicy); ok = ShellBridge.writeFile(probe.gpuPowerPolicy, "coarse_demand"); }
                    else restoreFile(b, "gpu_pol", probe.gpuPowerPolicy);
                }
                break;

            case "vm_ktweak_zram":
                if (en) {
                    applySys(b, "vm_sw", "/proc/sys/vm/swappiness", "100");
                    applySys(b, "vm_vf", "/proc/sys/vm/vfs_cache_pressure", "100");
                    applySys(b, "vm_dr", "/proc/sys/vm/dirty_ratio", "30");
                    applySys(b, "vm_db", "/proc/sys/vm/dirty_background_ratio", "10");
                    applySys(b, "vm_dw", "/proc/sys/vm/dirty_writeback_centisecs", "1500");
                    applySys(b, "vm_pc", "/proc/sys/vm/page-cluster", "0");
                    applySys(b, "vm_si", "/proc/sys/vm/stat_interval", "10");
                } else {
                    restoreFile(b, "vm_sw", "/proc/sys/vm/swappiness");
                    restoreFile(b, "vm_vf", "/proc/sys/vm/vfs_cache_pressure");
                    restoreFile(b, "vm_dr", "/proc/sys/vm/dirty_ratio");
                    restoreFile(b, "vm_db", "/proc/sys/vm/dirty_background_ratio");
                    restoreFile(b, "vm_dw", "/proc/sys/vm/dirty_writeback_centisecs");
                    restoreFile(b, "vm_pc", "/proc/sys/vm/page-cluster");
                    restoreFile(b, "vm_si", "/proc/sys/vm/stat_interval");
                }
                break;

            case "cfs_azenith":
                if (en) {
                    applySys(b, "sc_ag", "/proc/sys/kernel/sched_autogroup_enabled", "1");
                    applySys(b, "sc_lt", "/proc/sys/kernel/sched_latency_ns", "10000000");
                    applySys(b, "sc_mn", "/proc/sys/kernel/sched_min_granularity_ns", "2250000");
                    applySys(b, "sc_wk", "/proc/sys/kernel/sched_wakeup_granularity_ns", "2000000");
                    applySys(b, "k_pk", "/proc/sys/kernel/printk", "0 0 0 0");
                } else {
                    restoreFile(b, "sc_ag", "/proc/sys/kernel/sched_autogroup_enabled");
                    restoreFile(b, "sc_lt", "/proc/sys/kernel/sched_latency_ns");
                    restoreFile(b, "sc_mn", "/proc/sys/kernel/sched_min_granularity_ns");
                    restoreFile(b, "sc_wk", "/proc/sys/kernel/sched_wakeup_granularity_ns");
                    restoreFile(b, "k_pk", "/proc/sys/kernel/printk");
                }
                break;

            case "io_ufs_tune":
                ShellBridge.exec(en
                        ? "for q in /sys/block/sd*/queue /sys/block/mmcblk*/queue; do [ -d \"$q\" ] && echo 0 > \"$q/iostats\" 2>/dev/null; [ -d \"$q\" ] && echo 0 > \"$q/add_random\" 2>/dev/null; [ -d \"$q\" ] && echo 128 > \"$q/read_ahead_kb\" 2>/dev/null; [ -d \"$q\" ] && echo 1 > \"$q/rq_affinity\" 2>/dev/null; done"
                        : "for q in /sys/block/sd*/queue /sys/block/mmcblk*/queue; do [ -d \"$q\" ] && echo 1 > \"$q/iostats\" 2>/dev/null; [ -d \"$q\" ] && echo 1 > \"$q/add_random\" 2>/dev/null; [ -d \"$q\" ] && echo 512 > \"$q/read_ahead_kb\" 2>/dev/null; done");
                break;

            case "deep_doze":
                if (en) {
                    backupSetting(b, "global", "device_idle_constants");
                    ShellBridge.putSetting("global", "device_idle_constants",
                            "inactive_to=30000,sensing_to=0,locating_to=0,motion_inactive_to=0,idle_after_inactive_to=30000,idle_pending_to=60000,idle_to=3600000,max_idle_to=21600000");
                    ensureAlarmWhitelisted();
                } else {
                    restoreSetting(b, "global", "device_idle_constants");
                }
                break;

            case "deep_doze_ext":
                if (en) {
                    backupSetting(b, "global", "device_idle_constants");
                    ShellBridge.putSetting("global", "device_idle_constants",
                            "inactive_to=15000,sensing_to=0,locating_to=0,motion_inactive_to=0,idle_after_inactive_to=15000,idle_pending_to=30000,idle_to=7200000,max_idle_to=43200000");
                    ensureAlarmWhitelisted();
                } else {
                    restoreSetting(b, "global", "device_idle_constants");
                }
                break;

            case "scan_bg_off":
                if (en) {
                    backupSetting(b, "global", "wifi_scan_always_enabled");
                    backupSetting(b, "global", "ble_scan_always_enabled");
                    ShellBridge.putSetting("global", "wifi_scan_always_enabled", "0");
                    ShellBridge.putSetting("global", "ble_scan_always_enabled", "0");
                } else {
                    restoreSetting(b, "global", "wifi_scan_always_enabled");
                    restoreSetting(b, "global", "ble_scan_always_enabled");
                }
                break;

            case "gms_quiet":
                ShellBridge.exec(en
                        ? "cmd appops set com.google.android.gms WAKE_LOCK ignore 2>/dev/null || true; am set-standby-bucket com.google.android.gms working_set 2>/dev/null || true"
                        : "cmd appops set com.google.android.gms WAKE_LOCK allow 2>/dev/null || true; am set-standby-bucket com.google.android.gms active 2>/dev/null || true");
                break;

            case "anim_05x":
                if (en) {
                    backupSetting(b, "global", "window_animation_scale");
                    backupSetting(b, "global", "transition_animation_scale");
                    backupSetting(b, "global", "animator_duration_scale");
                    ShellBridge.putSetting("global", "window_animation_scale", "0.5");
                    ShellBridge.putSetting("global", "transition_animation_scale", "0.5");
                    ShellBridge.putSetting("global", "animator_duration_scale", "0.5");
                } else {
                    restoreSetting(b, "global", "window_animation_scale");
                    restoreSetting(b, "global", "transition_animation_scale");
                    restoreSetting(b, "global", "animator_duration_scale");
                }
                break;

            case "gos_off":
                ShellBridge.exec(en
                        ? "pm disable-user --user 0 com.samsung.android.game.gos 2>/dev/null || true"
                        : "pm enable com.samsung.android.game.gos 2>/dev/null || true");
                break;

            case "telemetry_off":
                if (en) {
                    backupSetting(b, "global", "dropbox_max_files");
                    backupSetting(b, "global", "activity_starts_logging_enabled");
                    ShellBridge.putSetting("global", "dropbox_max_files", "1");
                    ShellBridge.putSetting("global", "activity_starts_logging_enabled", "0");
                    ShellBridge.exec("setprop persist.log.tag E 2>/dev/null || true; setprop debug.atrace.tags.enableflags 0 2>/dev/null || true");
                } else {
                    restoreSetting(b, "global", "dropbox_max_files");
                    restoreSetting(b, "global", "activity_starts_logging_enabled");
                }
                break;

            case "tcp_westwood_tune":
                if (en) {
                    applySys(b, "tcp_fo", "/proc/sys/net/ipv4/tcp_fastopen", "3");
                    applySys(b, "tcp_ecn", "/proc/sys/net/ipv4/tcp_ecn", "0");
                    applySys(b, "tcp_ts", "/proc/sys/net/ipv4/tcp_timestamps", "0");
                    if (probe.tcpAvailable.contains("westwood")) {
                        applySys(b, "tcp_cc", "/proc/sys/net/ipv4/tcp_congestion_control", "westwood");
                    }
                } else {
                    restoreFile(b, "tcp_fo", "/proc/sys/net/ipv4/tcp_fastopen");
                    restoreFile(b, "tcp_ecn", "/proc/sys/net/ipv4/tcp_ecn");
                    restoreFile(b, "tcp_ts", "/proc/sys/net/ipv4/tcp_timestamps");
                    restoreFile(b, "tcp_cc", "/proc/sys/net/ipv4/tcp_congestion_control");
                }
                break;

            case "dns_cf":
                if (en) {
                    b.setTweakEnabled("dns_adguard", false);
                    backupSetting(b, "global", "private_dns_mode");
                    backupSetting(b, "global", "private_dns_specifier");
                    ShellBridge.putSetting("global", "private_dns_mode", "hostname");
                    ShellBridge.putSetting("global", "private_dns_specifier", "1dot1dot1dot1.cloudflare-dns.com");
                } else {
                    restoreSetting(b, "global", "private_dns_mode");
                    restoreSetting(b, "global", "private_dns_specifier");
                }
                break;

            case "dns_adguard":
                if (en) {
                    b.setTweakEnabled("dns_cf", false);
                    backupSetting(b, "global", "private_dns_mode");
                    backupSetting(b, "global", "private_dns_specifier");
                    ShellBridge.putSetting("global", "private_dns_mode", "hostname");
                    ShellBridge.putSetting("global", "private_dns_specifier", "dns.adguard-dns.com");
                } else {
                    restoreSetting(b, "global", "private_dns_mode");
                    restoreSetting(b, "global", "private_dns_specifier");
                }
                break;

            case "tcp_buffer_opt":
                if (en) {
                    applySys(b, "net_rmem_max", "/proc/sys/net/core/rmem_max", "4194304");
                    applySys(b, "net_wmem_max", "/proc/sys/net/core/wmem_max", "4194304");
                    applySys(b, "net_tcp_rmem", "/proc/sys/net/ipv4/tcp_rmem", "4096 131072 4194304");
                    applySys(b, "net_tcp_wmem", "/proc/sys/net/ipv4/tcp_wmem", "4096 65536 4194304");
                    applySys(b, "net_tcp_mod", "/proc/sys/net/ipv4/tcp_moderate_rcvbuf", "1");
                    applySys(b, "net_tcp_ss", "/proc/sys/net/ipv4/tcp_slow_start_after_idle", "0");
                } else {
                    restoreFile(b, "net_rmem_max", "/proc/sys/net/core/rmem_max");
                    restoreFile(b, "net_wmem_max", "/proc/sys/net/core/wmem_max");
                    restoreFile(b, "net_tcp_rmem", "/proc/sys/net/ipv4/tcp_rmem");
                    restoreFile(b, "net_tcp_wmem", "/proc/sys/net/ipv4/tcp_wmem");
                    restoreFile(b, "net_tcp_mod", "/proc/sys/net/ipv4/tcp_moderate_rcvbuf");
                    restoreFile(b, "net_tcp_ss", "/proc/sys/net/ipv4/tcp_slow_start_after_idle");
                }
                break;

            case "mobile_data_bg_off":
                if (en) {
                    backupSetting(b, "global", "mobile_data_always_on");
                    ShellBridge.putSetting("global", "mobile_data_always_on", "0");
                } else {
                    restoreSetting(b, "global", "mobile_data_always_on");
                }
                break;

            case "wifi_ping_opt":
                if (en) {
                    backupSetting(b, "global", "wifi_sleep_policy");
                    backupSetting(b, "global", "wifi_power_save");
                    ShellBridge.putSetting("global", "wifi_sleep_policy", "2");
                    ShellBridge.putSetting("global", "wifi_power_save", "0");
                } else {
                    restoreSetting(b, "global", "wifi_sleep_policy");
                    restoreSetting(b, "global", "wifi_power_save");
                }
                break;

            case "cpuset_bg_a55":
                if (en) {
                    applySys(b, "cpuset_bg", "/dev/cpuset/background/cpus", "0-3");
                    applySys(b, "cpuset_sbg", "/dev/cpuset/system-background/cpus", "0-3");
                } else {
                    restoreFile(b, "cpuset_bg", "/dev/cpuset/background/cpus");
                    restoreFile(b, "cpuset_sbg", "/dev/cpuset/system-background/cpus");
                }
                break;

            case "sched_deep_tune":
                if (en) {
                    applySys(b, "sch_mig", "/proc/sys/kernel/sched_migration_cost_ns", "500000");
                    applySys(b, "sch_nrm", "/proc/sys/kernel/sched_nr_migrate", "16");
                    applySys(b, "sch_min", "/proc/sys/kernel/sched_min_granularity_ns", "2250000");
                    applySys(b, "sch_wup", "/proc/sys/kernel/sched_wakeup_granularity_ns", "3000000");
                    applySys(b, "sch_ag", "/proc/sys/kernel/sched_autogroup_enabled", "1");
                } else {
                    restoreFile(b, "sch_mig", "/proc/sys/kernel/sched_migration_cost_ns");
                    restoreFile(b, "sch_nrm", "/proc/sys/kernel/sched_nr_migrate");
                    restoreFile(b, "sch_min", "/proc/sys/kernel/sched_min_granularity_ns");
                    restoreFile(b, "sch_wup", "/proc/sys/kernel/sched_wakeup_granularity_ns");
                    restoreFile(b, "sch_ag", "/proc/sys/kernel/sched_autogroup_enabled");
                }
                break;

            case "ram_plus_off":
                if (en) {
                    backupSetting(b, "global", "ram_expand_size");
                    ShellBridge.putSetting("global", "ram_expand_size", "0");
                } else {
                    restoreSetting(b, "global", "ram_expand_size");
                }
                break;

            case "touch_boost_sens":
                if (en) {
                    backupSetting(b, "system", "pointer_speed");
                    backupSetting(b, "secure", "long_press_timeout");
                    backupSetting(b, "system", "auto_adjust_touch");
                    ShellBridge.putSetting("system", "pointer_speed", "3");
                    ShellBridge.putSetting("secure", "long_press_timeout", "300");
                    ShellBridge.putSetting("system", "auto_adjust_touch", "1");
                } else {
                    restoreSetting(b, "system", "pointer_speed");
                    restoreSetting(b, "secure", "long_press_timeout");
                    restoreSetting(b, "system", "auto_adjust_touch");
                }
                break;

            case "nav_swipe_vibrate_off":
                if (en) {
                    backupSetting(b, "system", "navigation_gestures_vibrate");
                    backupSetting(b, "system", "haptic_feedback_enabled");
                    ShellBridge.putSetting("system", "navigation_gestures_vibrate", "0");
                    ShellBridge.putSetting("system", "haptic_feedback_enabled", "0");
                } else {
                    restoreSetting(b, "system", "navigation_gestures_vibrate");
                    restoreSetting(b, "system", "haptic_feedback_enabled");
                }
                break;

            case "nearby_scan_off":
                if (en) {
                    backupSetting(b, "system", "nearby_scanning_enabled");
                    backupSetting(b, "global", "ble_scan_always_enabled");
                    backupSetting(b, "global", "wifi_scan_always_enabled");
                    ShellBridge.putSetting("system", "nearby_scanning_enabled", "0");
                    ShellBridge.putSetting("global", "ble_scan_always_enabled", "0");
                    ShellBridge.putSetting("global", "wifi_scan_always_enabled", "0");
                } else {
                    restoreSetting(b, "system", "nearby_scanning_enabled");
                    restoreSetting(b, "global", "ble_scan_always_enabled");
                    restoreSetting(b, "global", "wifi_scan_always_enabled");
                }
                break;

            case "auto_sync_boot_only":
                if (en) {
                    ShellBridge.exec("content call --uri content://settings/global --method PUT_global --arg auto_sync_enabled --extra value:s:0 2>/dev/null || true");
                    ShellBridge.exec("cmd content set-master-sync-automatically false 2>/dev/null || true");
                } else {
                    ShellBridge.exec("cmd content set-master-sync-automatically true 2>/dev/null || true");
                }
                break;

            case "telemetry_nuke":
                if (en) {
                    backupSetting(b, "global", "dropbox_max_files");
                    backupSetting(b, "global", "activity_starts_logging_enabled");
                    backupSetting(b, "system", "samsung_errorlog_agree");
                    backupSetting(b, "global", "send_action_app_error");
                    backupSetting(b, "global", "upload_apk_enable");
                    ShellBridge.putSetting("global", "dropbox_max_files", "1");
                    ShellBridge.putSetting("global", "activity_starts_logging_enabled", "0");
                    ShellBridge.putSetting("system", "samsung_errorlog_agree", "0");
                    ShellBridge.putSetting("global", "send_action_app_error", "0");
                    ShellBridge.putSetting("global", "upload_apk_enable", "0");
                    ShellBridge.exec("setprop persist.log.tag S 2>/dev/null || true; setprop debug.atrace.tags.enableflags 0 2>/dev/null || true; logcat -G 64K 2>/dev/null || true");
                } else {
                    restoreSetting(b, "global", "dropbox_max_files");
                    restoreSetting(b, "global", "activity_starts_logging_enabled");
                    restoreSetting(b, "system", "samsung_errorlog_agree");
                    restoreSetting(b, "global", "send_action_app_error");
                    restoreSetting(b, "global", "upload_apk_enable");
                    ShellBridge.exec("setprop persist.log.tag I 2>/dev/null || true");
                }
                break;

            default: ok = false;
        }
        b.setTweakEnabled(id, en);
        return ok;
    }

    public static void revertAll(BackupManager b, ProgressCallback cb) {
        if (ShellBridge.isAnyAvailable()) {
            List<TweakItem> list = getAllTweaks();
            for (int i = 0; i < list.size(); i++) {
                TweakItem t = list.get(i);
                if (cb != null) cb.onProgress((i * 75) / list.size(), Lang.t("Khôi phục: ", "Restoring: ") + t.id);
                setTweak(b, t.id, false, 100, 2000, 2000);
            }
            if (cb != null) cb.onProgress(85, Lang.t("Khôi phục app & scale...", "Restoring apps & scales..."));
            if (b.hasBackup("global_wm_changed")) setGlobalResolution(b, 0, 0, 0);
            for (String p : b.getScaledPackages()) setAppDownscale(b, p, 1.0f);
            for (String p : b.getDisabledPackages()) ShellBridge.exec("pm enable " + ShellBridge.shellQuote(p));
            for (String p : b.getFrozenPackages()) AppManager.setFrozen(b, p, false);
            for (String p : b.getUninstalledPackages()) ShellBridge.exec("cmd package install-existing " + ShellBridge.shellQuote(p));
            ensureAlarmWhitelisted();
        }
        b.clearAllBackupsAndStates();
        if (cb != null) cb.onProgress(100, Lang.t("Hoàn tất khôi phục!", "Restore complete!"));
    }

    private static void applySys(BackupManager b, String key, String path, String val) {
        backupFile(b, key, path);
        ShellBridge.writeFile(path, val);
    }
    private static void backupFile(BackupManager b, String key, String path) {
        if (!b.hasBackup(key)) { String cur = ShellBridge.readFile(path); if (!cur.isEmpty()) b.saveOriginalIfAbsent(key, cur); }
    }
    private static void restoreFile(BackupManager b, String key, String path) {
        String o = b.getOriginal(key);
        if (o != null && !o.isEmpty()) { ShellBridge.writeFile(path, o); b.removeBackup(key); }
    }
    private static void backupSetting(BackupManager b, String ns, String key) {
        String bk = "set_" + ns + "_" + key;
        if (!b.hasBackup(bk)) b.saveOriginalIfAbsent(bk, ShellBridge.getSetting(ns, key));
    }
    private static void restoreSetting(BackupManager b, String ns, String key) {
        String bk = "set_" + ns + "_" + key;
        if (!b.hasBackup(bk)) return;
        String o = b.getOriginal(bk);
        if (o == null || o.isEmpty()) ShellBridge.deleteSetting(ns, key);
        else ShellBridge.putSetting(ns, key, o);
        b.removeBackup(bk);
    }
    private static int nearestFreq(String policyDir, int targetKhz) {
        String avail = ShellBridge.readFile(policyDir + "/scaling_available_frequencies");
        if (avail.isEmpty()) return targetKhz;
        int best = targetKhz, diff = Integer.MAX_VALUE;
        for (String tk : avail.trim().split("\\s+")) {
            try { int f = Integer.parseInt(tk); int d = Math.abs(f - targetKhz); if (d < diff) { diff = d; best = f; } }
            catch (NumberFormatException ignored) {}
        }
        return best;
    }
}
