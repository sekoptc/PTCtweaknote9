package com.ptc.tweaknote9;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Environment;
import android.os.StatFs;

import java.io.BufferedReader;
import java.io.FileReader;

/**
 * Live telemetry reader for Note9 (CPU temp, battery, 6GB RAM, storage, A55/M3 MHz).
 */
public final class SystemMonitor {

    public static final class Snapshot {
        public int batteryPct = 0;
        public float batteryTempC = 0f;
        public float cpuTempC = 0f;
        public int ramUsedMb = 0;
        public int ramTotalMb = 0;
        public int ramAvailMb = 0;
        public int storageUsedGb = 0;
        public int storageTotalGb = 0;
        public int littleFreqMhz = 0;
        public int bigFreqMhz = 0;
    }

    private SystemMonitor() {}

    public static Snapshot collect(Context ctx) {
        Snapshot s = new Snapshot();

        try {
            Intent bat = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bat != null) {
                int lv = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int sc = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (lv >= 0 && sc > 0) s.batteryPct = (lv * 100) / sc;
                s.batteryTempC = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
            }
        } catch (Throwable ignored) {}

        try {
            ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                s.ramTotalMb = (int) (mi.totalMem / (1024L * 1024L));
                s.ramAvailMb = (int) (mi.availMem / (1024L * 1024L));
                s.ramUsedMb = s.ramTotalMb - s.ramAvailMb;
            }
        } catch (Throwable ignored) {}

        try {
            StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
            long total = sf.getTotalBytes();
            long avail = sf.getAvailableBytes();
            s.storageTotalGb = (int) (total / (1024L * 1024L * 1024L));
            s.storageUsedGb = (int) ((total - avail) / (1024L * 1024L * 1024L));
        } catch (Throwable ignored) {}

        s.littleFreqMhz = readFreqMhz("/sys/devices/system/cpu/cpufreq/policy0/scaling_cur_freq");
        s.bigFreqMhz = readFreqMhz("/sys/devices/system/cpu/cpufreq/policy4/scaling_cur_freq");
        s.cpuTempC = readCpuTemp();
        return s;
    }

    private static int readFreqMhz(String path) {
        String raw = readFirstLine(path);
        if (raw.isEmpty() && ShellBridge.isAnyAvailable()) raw = ShellBridge.readFile(path);
        try {
            return raw.isEmpty() ? 0 : Integer.parseInt(raw.trim()) / 1000;
        } catch (NumberFormatException e) {
            return 0;
        }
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
        } catch (NumberFormatException e) {
            return 0f;
        }
    }

    private static String readFirstLine(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String l = br.readLine();
            return l == null ? "" : l.trim();
        } catch (Throwable t) {
            return "";
        }
    }
}
