package com.ptc.tweaknote9;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

import java.io.BufferedReader;
import java.io.FileReader;

/**
 * Enhanced telemetry: CPU/Battery temps, power draw (mA / W), available RAM,
 * CPU usage %, and Mali-G72 GPU load %.
 */
public final class SystemMonitor {

    public static final class Snapshot {
        public int batteryPct = 0;
        public float batteryTempC = 0f;
        public boolean charging = false;
        public int currentMa = 0;
        public float powerW = 0f;
        public float cpuTempC = 0f;
        public int cpuUsagePct = 0;
        public int gpuUsagePct = -1;
        public int ramUsedMb = 0;
        public int ramAvailMb = 0;
        public int ramTotalMb = 0;
        public int ramUsedPct = 0;
        public int littleFreqMhz = 0;
        public int bigFreqMhz = 0;
    }

    private static long prevTotal = 0;
    private static long prevIdle = 0;

    private SystemMonitor() {}

    public static Snapshot collect(Context ctx) {
        Snapshot s = new Snapshot();

        // Battery & current / wattage
        try {
            Intent bat = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int voltageMv = 4000;
            if (bat != null) {
                int lv = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int sc = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (lv >= 0 && sc > 0) s.batteryPct = (lv * 100) / sc;
                s.batteryTempC = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
                voltageMv = bat.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 4000);
                int st = bat.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                s.charging = (st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL);
            }
            BatteryManager bm = (BatteryManager) ctx.getSystemService(Context.BATTERY_SERVICE);
            if (bm != null) {
                int raw = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
                // Some Samsung kernels report uA, some mA
                int ma = Math.abs(raw) > 20000 ? raw / 1000 : raw;
                s.currentMa = ma;
                s.powerW = Math.abs((ma * (voltageMv / 1000f)) / 1000f);
            }
        } catch (Throwable ignored) {}

        // RAM
        try {
            ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                s.ramTotalMb = (int) (mi.totalMem / (1024L * 1024L));
                s.ramAvailMb = (int) (mi.availMem / (1024L * 1024L));
                s.ramUsedMb = s.ramTotalMb - s.ramAvailMb;
                s.ramUsedPct = s.ramTotalMb > 0 ? (s.ramUsedMb * 100) / s.ramTotalMb : 0;
            }
        } catch (Throwable ignored) {}

        // CPU %
        s.cpuUsagePct = readCpuUsagePct();

        // GPU %
        s.gpuUsagePct = readGpuUsagePct();

        // Freqs & CPU temp
        s.littleFreqMhz = readFreqMhz("/sys/devices/system/cpu/cpufreq/policy0/scaling_cur_freq");
        s.bigFreqMhz = readFreqMhz("/sys/devices/system/cpu/cpufreq/policy4/scaling_cur_freq");
        s.cpuTempC = readCpuTemp();

        return s;
    }

    private static int readCpuUsagePct() {
        String line = readFirstLine("/proc/stat");
        if (line.isEmpty() && ShellBridge.isAnyAvailable()) {
            line = ShellBridge.execQuiet("head -n 1 /proc/stat").stdout;
        }
        if (line.startsWith("cpu ")) {
            String[] p = line.trim().split("\\s+");
            if (p.length >= 5) {
                try {
                    long user = Long.parseLong(p[1]);
                    long nice = Long.parseLong(p[2]);
                    long sys = Long.parseLong(p[3]);
                    long idle = Long.parseLong(p[4]);
                    long iow = p.length > 5 ? Long.parseLong(p[5]) : 0;
                    long irq = p.length > 6 ? Long.parseLong(p[6]) : 0;
                    long soft = p.length > 7 ? Long.parseLong(p[7]) : 0;
                    long total = user + nice + sys + idle + iow + irq + soft;
                    long idleAll = idle + iow;
                    long dt = total - prevTotal;
                    long di = idleAll - prevIdle;
                    prevTotal = total;
                    prevIdle = idleAll;
                    if (dt > 0) return (int) Math.max(0, Math.min(100, ((dt - di) * 100L) / dt));
                } catch (NumberFormatException ignored) {}
            }
        }
        return 0;
    }

    private static int readGpuUsagePct() {
        KernelProbe.ProbeInfo info = KernelProbe.getCached();
        String[] candidates = info.gpuLoadPath.isEmpty()
                ? new String[]{"/sys/devices/platform/17500000.mali/utilization", "/sys/kernel/gpu/gpu_busy"}
                : new String[]{info.gpuLoadPath};
        for (String path : candidates) {
            String raw = readFirstLine(path);
            if (raw.isEmpty() && ShellBridge.isAnyAvailable()) raw = ShellBridge.readFile(path);
            if (!raw.isEmpty()) {
                try {
                    String num = raw.replaceAll("[^0-9]", "");
                    if (!num.isEmpty()) return Math.max(0, Math.min(100, Integer.parseInt(num)));
                } catch (NumberFormatException ignored) {}
            }
        }
        return -1;
    }

    private static int readFreqMhz(String path) {
        String raw = readFirstLine(path);
        if (raw.isEmpty() && ShellBridge.isAnyAvailable()) raw = ShellBridge.readFile(path);
        try { return raw.isEmpty() ? 0 : Integer.parseInt(raw.trim()) / 1000; }
        catch (NumberFormatException e) { return 0; }
    }

    private static float readCpuTemp() {
        for (int i = 0; i < 6; i++) {
            String type = readFirstLine("/sys/class/thermal/thermal_zone" + i + "/type").toLowerCase();
            if (type.contains("big") || type.contains("cpu") || type.contains("soc") || type.contains("m3")) {
                float v = parseTemp(readFirstLine("/sys/class/thermal/thermal_zone" + i + "/temp"));
                if (v > 15f && v < 110f) return v;
            }
        }
        float z0 = parseTemp(readFirstLine("/sys/class/thermal/thermal_zone0/temp"));
        return (z0 > 15f && z0 < 110f) ? z0 : 0f;
    }

    private static float parseTemp(String raw) {
        try {
            if (raw.isEmpty()) return 0f;
            float v = Float.parseFloat(raw.trim());
            if (v > 1000f) return v / 1000f;
            if (v > 150f) return v / 10f;
            return v;
        } catch (NumberFormatException e) { return 0f; }
    }

    private static String readFirstLine(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String l = br.readLine();
            return l == null ? "" : l.trim();
        } catch (Throwable t) { return ""; }
    }
}
