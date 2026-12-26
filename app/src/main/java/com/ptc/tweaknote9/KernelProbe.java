package com.ptc.tweaknote9;

import java.util.Arrays;

/**
 * Tailored Exynos 9810 / DS-ACK 4.9.337 probe using verified device paths:
 * policy0/policy4 (schedutil), 17500000.mali (power_policy), /sys/class/backlight/panel/brightness (max 44700),
 * zRAM 8192 MB, TCP westwood/reno/cubic, and SDHMS thermal activities.
 */
public final class KernelProbe {

    public static final class ProbeInfo {
        public String kernelVersion = "";
        public String model = "";
        public String device = "";
        public String androidVersion = "";
        public String littlePolicy = "/sys/devices/system/cpu/cpufreq/policy0";
        public String bigPolicy = "/sys/devices/system/cpu/cpufreq/policy4";
        public String littleGovs = "";
        public String bigGovs = "";
        public String bigMaxFreq = "";
        public boolean hasSchedutilRate = false;
        public String gpuNode = "/sys/devices/platform/17500000.mali";
        public String gpuPowerPolicy = "";
        public String backlightPath = "/sys/class/backlight/panel/brightness";
        public int backlightMax = 44700;
        public String tcpAvailable = "";
        public String tcpCurrent = "";
        public String zramSizeMb = "";
        public boolean hasSdhms = false;
        public String sdhmsActivity = "";
        public boolean probed = false;
    }

    private static volatile ProbeInfo cached = new ProbeInfo();

    private KernelProbe() {}

    public static ProbeInfo getCached() {
        return cached;
    }

    public static ProbeInfo probe(boolean force) {
        if (!force && cached.probed) return cached;

        ProbeInfo info = new ProbeInfo();
        if (!ShellBridge.isAnyAvailable()) return info;

        String ver = ShellBridge.readFile("/proc/version");
        if (ver.length() > 68) {
            int idx = ver.indexOf(" (");
            if (idx > 0) ver = ver.substring(0, idx);
        }
        info.kernelVersion = ver;
        info.model = ShellBridge.execQuiet("getprop ro.product.model").stdout;
        info.device = ShellBridge.execQuiet("getprop ro.product.device").stdout;
        info.androidVersion = ShellBridge.execQuiet("getprop ro.build.version.release").stdout;

        if (exists(info.littlePolicy + "/scaling_governor")) {
            info.littleGovs = ShellBridge.readFile(info.littlePolicy + "/scaling_available_governors");
            info.hasSchedutilRate = exists(info.littlePolicy + "/schedutil/up_rate_limit_us");
        }
        if (exists(info.bigPolicy + "/scaling_governor")) {
            info.bigGovs = ShellBridge.readFile(info.bigPolicy + "/scaling_available_governors");
            info.bigMaxFreq = ShellBridge.readFile(info.bigPolicy + "/cpuinfo_max_freq");
        }

        if (exists("/sys/class/misc/mali0/device/power_policy")) {
            info.gpuPowerPolicy = "/sys/class/misc/mali0/device/power_policy";
        } else if (exists("/sys/devices/platform/17500000.mali/power_policy")) {
            info.gpuPowerPolicy = "/sys/devices/platform/17500000.mali/power_policy";
        }

        if (exists("/sys/class/backlight/panel/max_brightness")) {
            try {
                info.backlightMax = Integer.parseInt(
                        ShellBridge.readFile("/sys/class/backlight/panel/max_brightness").trim());
            } catch (NumberFormatException ignored) {}
        }

        info.tcpAvailable = ShellBridge.readFile("/proc/sys/net/ipv4/tcp_available_congestion_control");
        info.tcpCurrent = ShellBridge.readFile("/proc/sys/net/ipv4/tcp_congestion_control");

        String ds = ShellBridge.readFile("/sys/block/zram0/disksize");
        try {
            if (!ds.isEmpty()) info.zramSizeMb = (Long.parseLong(ds.trim()) / (1024L * 1024L)) + " MB";
        } catch (NumberFormatException ignored) {}

        ShellBridge.Result sdhms = ShellBridge.execQuiet("pm path com.sec.android.sdhms");
        info.hasSdhms = sdhms.ok() && sdhms.stdout.contains("package:");
        if (info.hasSdhms) {
            for (String act : Arrays.asList(
                    "com.sec.android.sdhms/.debugger.ui.ThermalLimitSettingActivity",
                    "com.sec.android.sdhms/.debugger.ui.ThermalLimitStatusActivity")) {
                ShellBridge.Result r = ShellBridge.execQuiet("cmd package resolve-activity --brief -n " + act);
                if (r.ok() && r.stdout.contains("ThermalLimit")) {
                    info.sdhmsActivity = act;
                    break;
                }
            }
        }

        info.probed = true;
        cached = info;
        return info;
    }

    public static boolean exists(String path) {
        return ShellBridge.execQuiet("[ -e " + ShellBridge.shellQuote(path) + " ] && echo 1 || echo 0").stdout.equals("1");
    }
}
