package com.ptc.tweaknote9;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.provider.Settings;

import java.io.BufferedReader;
import java.io.FileReader;

/**
 * Lightweight live telemetry reader for Galaxy Note9 (RAM, battery, CPU temp, freqs, brightness).
 */
public final class SystemMonitor {

    public static final class Snapshot {
        public int batteryPct = 0;
        public float batteryTempC = 0f;
        public boolean charging = false;
        public float cpuTempC = 0f;
        public int ramUsedMb = 0;
        public int ramTotalMb = 0;
        public int littleFreqMhz = 0;
        public int bigFreqMhz = 0;
        public int currentBrightness = 0;
        public boolean autoBrightness = false;
    }

    private SystemMonitor() {}

    public static Snapshot collect(Context ctx) {
        Snapshot s = new Snapshot();

        // Battery
        try {
            Intent bat = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bat != null) {
                int level = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (level >= 0 && scale > 0) s.batteryPct = (level * 100) / scale;
                s.batteryTempC = bat.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
                int status = bat.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                s.charging = (status == BatteryManager.BATTERY_STATUS_CHARGING
                        || status == BatteryManager.BATTERY_STATUS_FULL);
            }
        } catch (Throwable ignored) {}

        // RAM
        try {
            ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                s.ramTotalMb = (int) (mi.totalMem / (1024L * 1024L));
                s.ramUsedMb = (int) ((mi.totalMem - mi.availMem) / (1024L * 1024L));
            }
        } catch (Throwable ignored) {}

        // Current system brightness
        try {
            s.currentBrightness = Settings.System.getInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128);
            int mode = Settings.System.getInt(ctx.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
            s.autoBrightness = (mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC);
        } catch (Throwable ignored) {}

        // CPU freqs & temp (direct read first, fallback to root if SELinux denies)
        s.littleFreqMhz = readFreqMhz("/sys/devices/system/cpu/cpufreq/policy0/scaling_cur_freq");
        s.bigFreqMhz = readFreqMhz("/sys/devices/system/cpu/cpufreq/policy4/scaling_cur_freq");
        s.cpuTempC = readCpuTemp();

        return s;
    }

    private static int readFreqMhz(String path) {
        String raw = readFirstLine(path);
        if (raw.isEmpty() && RootShell.isRootAvailable()) {
            raw = RootShell.readFile(path);
        }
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
                String t = readFirstLine("/sys/class/thermal/thermal_zone" + i + "/temp");
                float val = parseTemp(t);
                if (val > 15f && val < 110f) return val;
            }
        }
        // fallback zone 0
        float z0 = parseTemp(readFirstLine("/sys/class/thermal/thermal_zone0/temp"));
        if (z0 > 15f && z0 < 110f) return z0;
        return 0f;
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
            String line = br.readLine();
            return line == null ? "" : line.trim();
        } catch (Throwable t) {
            return "";
        }
    }
}
