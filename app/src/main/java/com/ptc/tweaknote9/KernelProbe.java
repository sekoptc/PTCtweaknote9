package com.ptc.tweaknote9;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Auto-probes real Exynos 9810 / DS-ACK 4.9.337 kernel sysfs nodes on Galaxy Note9 (crownlte / N960N).
 * Avoids hardcoding fragile paths across ROM/kernel builds.
 */
public final class KernelProbe {

    public static final class ProbeInfo {
        public String kernelVersion = "";
        public String model = "";
        public String device = "";
        public String androidVersion = "";
        public String littlePolicy = "";
        public String bigPolicy = "";
        public String littleGovs = "";
        public String bigGovs = "";
        public String littleMaxFreq = "";
        public String bigMaxFreq = "";
        public String gpuNode = "";
        public String gpuPowerPolicy = "";
        public String gpuCurFreq = "";
        public String backlightPath = "";
        public int backlightMax = 255;
        public String tcpAvailable = "";
        public String tcpCurrent = "";
        public String zramSizeMb = "";
        public boolean hasSdhms = false;
        public boolean hasSdhmsActivity = false;
        public List<String> thermalSummary = new ArrayList<>();
    }

    private static volatile ProbeInfo cached = null;

    private KernelProbe() {}

    public static ProbeInfo probe(boolean force) {
        if (!force && cached != null) return cached;

        ProbeInfo info = new ProbeInfo();
        info.kernelVersion = RootShell.readFile("/proc/version");
        if (info.kernelVersion.length() > 64) {
            int idx = info.kernelVersion.indexOf(" (");
            if (idx > 0) info.kernelVersion = info.kernelVersion.substring(0, idx);
        }
        info.model = RootShell.execQuiet("getprop ro.product.model").stdout;
        info.device = RootShell.execQuiet("getprop ro.product.device").stdout;
        info.androidVersion = RootShell.execQuiet("getprop ro.build.version.release").stdout;

        // CPU policies (Exynos 9810 usually policy0 = A55, policy4 = M3)
        if (exists("/sys/devices/system/cpu/cpufreq/policy0/scaling_governor")) {
            info.littlePolicy = "/sys/devices/system/cpu/cpufreq/policy0";
            info.littleGovs = RootShell.readFile(info.littlePolicy + "/scaling_available_governors");
            info.littleMaxFreq = RootShell.readFile(info.littlePolicy + "/cpuinfo_max_freq");
        }
        for (String p : Arrays.asList(
                "/sys/devices/system/cpu/cpufreq/policy4",
                "/sys/devices/system/cpu/cpufreq/policy6")) {
            if (exists(p + "/scaling_governor")) {
                info.bigPolicy = p;
                info.bigGovs = RootShell.readFile(p + "/scaling_available_governors");
                info.bigMaxFreq = RootShell.readFile(p + "/cpuinfo_max_freq");
                break;
            }
        }

        // Mali-G72 GPU nodes on Exynos 9810
        for (String g : Arrays.asList(
                "/sys/devices/platform/17500000.mali",
                "/sys/devices/platform/17500000.mali/devfreq/17500000.mali",
                "/sys/class/misc/mali0/device")) {
            if (exists(g)) {
                if (exists(g + "/dvfs_governor") || exists(g + "/governor") || exists(g + "/clock")) {
                    info.gpuNode = g;
                    break;
                }
            }
        }
        if (exists("/sys/class/misc/mali0/device/power_policy")) {
            info.gpuPowerPolicy = "/sys/class/misc/mali0/device/power_policy";
        }
        if (exists("/sys/devices/platform/17500000.mali/clock")) {
            info.gpuCurFreq = RootShell.readFile("/sys/devices/platform/17500000.mali/clock");
        } else if (exists("/sys/devices/platform/17500000.mali/devfreq/17500000.mali/cur_freq")) {
            info.gpuCurFreq = RootShell.readFile("/sys/devices/platform/17500000.mali/devfreq/17500000.mali/cur_freq");
        }

        // Backlight sysfs probe
        RootShell.Result bl = RootShell.execQuiet("ls /sys/class/backlight/*/brightness 2>/dev/null | head -n 1");
        if (bl.ok() && !bl.stdout.isEmpty()) {
            info.backlightPath = bl.stdout.trim();
            String maxPath = info.backlightPath.replace("/brightness", "/max_brightness");
            String maxStr = RootShell.readFile(maxPath);
            try {
                if (!maxStr.isEmpty()) info.backlightMax = Integer.parseInt(maxStr.trim());
            } catch (NumberFormatException ignored) {}
        }

        // TCP
        info.tcpAvailable = RootShell.readFile("/proc/sys/net/ipv4/tcp_available_congestion_control");
        info.tcpCurrent = RootShell.readFile("/proc/sys/net/ipv4/tcp_congestion_control");

        // zRAM
        String disksize = RootShell.readFile("/sys/block/zram0/disksize");
        try {
            if (!disksize.isEmpty()) {
                long bytes = Long.parseLong(disksize.trim());
                info.zramSizeMb = (bytes / (1024L * 1024L)) + " MB";
            }
        } catch (NumberFormatException ignored) {}

        // SDHMS presence
        RootShell.Result sdhms = RootShell.execQuiet("pm path com.sec.android.sdhms");
        info.hasSdhms = sdhms.ok() && sdhms.stdout.contains("package:");
        if (info.hasSdhms) {
            RootShell.Result act = RootShell.execQuiet("cmd package resolve-activity --brief -n com.sec.android.sdhms/.debugger.ui.ThermalLimitStatusActivity");
            info.hasSdhmsActivity = act.ok() && act.stdout.contains("ThermalLimitStatusActivity");
        }

        // Thermal zones snapshot (first 6)
        RootShell.Result tz = RootShell.execQuiet(
                "for z in /sys/class/thermal/thermal_zone*; do " +
                        "t=$(cat $z/type 2>/dev/null); v=$(cat $z/temp 2>/dev/null); " +
                        "[ -n \"$t\" ] && [ -n \"$v\" ] && echo \"$t:$v\"; done | head -n 8");
        if (tz.ok() && !tz.stdout.isEmpty()) {
            for (String line : tz.stdout.split("\n")) {
                info.thermalSummary.add(line.trim());
            }
        }

        cached = info;
        return info;
    }

    public static boolean exists(String path) {
        return RootShell.execQuiet("[ -e " + RootShell.shellQuote(path) + " ] && echo 1 || echo 0").stdout.equals("1");
    }

    public static String pickBestGovernor(String available, String... preferred) {
        if (available == null || available.isEmpty()) return "";
        String[] list = available.trim().split("\\s+");
        for (String want : preferred) {
            for (String g : list) {
                if (g.equalsIgnoreCase(want)) return g;
            }
        }
        return "";
    }
}
