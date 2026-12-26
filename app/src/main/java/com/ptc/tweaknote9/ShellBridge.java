package com.ptc.tweaknote9;

import android.content.pm.PackageManager;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import rikka.shizuku.Shizuku;

/**
 * Unified Root (KernelSU Next / Magisk / APatch) + Shizuku (ADB) shell bridge.
 * Uses separate reader threads to prevent stdout/stderr deadlocks and supports safe timeouts.
 */
public final class ShellBridge {

    public static final class Result {
        public final int exitCode;
        public final String stdout;
        public final String stderr;

        public Result(int exitCode, String stdout, String stderr) {
            this.exitCode = exitCode;
            this.stdout = stdout == null ? "" : stdout.trim();
            this.stderr = stderr == null ? "" : stderr.trim();
        }

        public boolean ok() {
            return exitCode == 0;
        }
    }

    public static final int MODE_NONE = 0;
    public static final int MODE_ROOT = 1;
    public static final int MODE_SHIZUKU = 2;

    private static final int MAX_LOGS = 260;
    private static final List<String> LOGS = new ArrayList<>();
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm:ss", Locale.US);

    private static volatile Boolean cachedRoot = null;
    private static volatile boolean shizukuBinderAlive = false;

    private ShellBridge() {}

    public static synchronized void addLog(String line) {
        String ts;
        synchronized (TIME_FMT) {
            ts = TIME_FMT.format(new Date());
        }
        LOGS.add("[" + ts + "] " + line);
        while (LOGS.size() > MAX_LOGS) {
            LOGS.remove(0);
        }
    }

    public static synchronized List<String> getLogs() {
        return new ArrayList<>(LOGS);
    }

    public static synchronized void clearLogs() {
        LOGS.clear();
    }

    public static void setShizukuBinderAlive(boolean alive) {
        shizukuBinderAlive = alive;
    }

    public static boolean isShizukuBinderAlive() {
        try {
            return shizukuBinderAlive || Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isShizukuGranted() {
        try {
            if (!isShizukuBinderAlive()) return false;
            return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean checkRoot(boolean forceRefresh) {
        if (!forceRefresh && cachedRoot != null) return cachedRoot;
        Result r = runSu("id");
        boolean ok = r.ok() && r.stdout.contains("uid=0");
        cachedRoot = ok;
        addLog(ok ? "🟢 ROOT OK: " + r.stdout : "⚪ ROOT unavailable");
        return ok;
    }

    public static boolean isRootAvailable() {
        return Boolean.TRUE.equals(cachedRoot);
    }

    public static int getActiveMode() {
        if (Boolean.TRUE.equals(cachedRoot)) return MODE_ROOT;
        if (isShizukuGranted()) return MODE_SHIZUKU;
        return MODE_NONE;
    }

    public static boolean isAnyAvailable() {
        return getActiveMode() != MODE_NONE;
    }

    public static boolean hasKernelAccess() {
        return Boolean.TRUE.equals(cachedRoot);
    }

    public static String getBackendLabel() {
        int m = getActiveMode();
        if (m == MODE_ROOT) return "👑 ROOT";
        if (m == MODE_SHIZUKU) return "🔗 SHIZUKU";
        return "⚠️ NO AUTH";
    }

    public static Result exec(String command) {
        Result r = execQuiet(command);
        String preview = command.length() > 110 ? command.substring(0, 110) + "..." : command;
        addLog((r.ok() ? "✅ " : "❌(" + r.exitCode + ") ") + preview);
        if (!r.ok() && !r.stderr.isEmpty()) {
            addLog("   ↳ " + (r.stderr.length() > 150 ? r.stderr.substring(0, 150) : r.stderr));
        }
        return r;
    }

    public static Result execQuiet(String command) {
        if (Boolean.TRUE.equals(cachedRoot)) {
            return runSu(command);
        }
        if (isShizukuGranted()) {
            return runShizuku(command);
        }
        return new Result(-1, "", "No Root or Shizuku permission");
    }

    private static Result runSu(String command) {
        Process proc = null;
        DataOutputStream os = null;
        try {
            proc = Runtime.getRuntime().exec("su");
            os = new DataOutputStream(proc.getOutputStream());
            os.writeBytes(command + "\n");
            os.writeBytes("exit\n");
            os.flush();
            return collectProcess(proc);
        } catch (Throwable t) {
            return new Result(-1, "", t.getMessage() == null ? "su failed" : t.getMessage());
        } finally {
            try { if (os != null) os.close(); } catch (Throwable ignored) {}
            if (proc != null) {
                try { proc.destroy(); } catch (Throwable ignored) {}
            }
        }
    }

    /**
     * Calls Shizuku.newProcess via reflection for full compatibility with Shizuku API 13.x.
     */
    private static Result runShizuku(String command) {
        Process proc = null;
        try {
            Method m = Shizuku.class.getDeclaredMethod(
                    "newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            proc = (Process) m.invoke(null, new String[]{"sh", "-c", command}, null, null);
            if (proc == null) return new Result(-1, "", "Shizuku process null");
            return collectProcess(proc);
        } catch (Throwable t) {
            return new Result(-1, "", t.getMessage() == null ? "shizuku failed" : t.getMessage());
        } finally {
            if (proc != null) {
                try { proc.destroy(); } catch (Throwable ignored) {}
            }
        }
    }

    private static Result collectProcess(Process proc) throws Exception {
        StringBuilder out = new StringBuilder();
        StringBuilder err = new StringBuilder();

        Thread tOut = new Thread(() -> readStream(proc.getInputStream(), out));
        Thread tErr = new Thread(() -> readStream(proc.getErrorStream(), err));
        tOut.start();
        tErr.start();
        int code = proc.waitFor();
        tOut.join(2000L);
        tErr.join(2000L);
        return new Result(code, out.toString(), err.toString());
    }

    private static void readStream(InputStream is, StringBuilder sb) {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(line);
            }
        } catch (Throwable ignored) {}
    }

    public static String readFile(String path) {
        Result r = execQuiet("cat " + shellQuote(path) + " 2>/dev/null");
        return r.ok() ? r.stdout.trim() : "";
    }

    public static boolean writeFile(String path, String value) {
        String cmd = "if [ -e " + shellQuote(path) + " ] && [ -w " + shellQuote(path)
                + " ]; then printf '%s' " + shellQuote(value) + " > " + shellQuote(path) + "; fi";
        return exec(cmd).ok();
    }

    public static String getSetting(String ns, String key) {
        Result r = execQuiet("settings get " + ns + " " + key);
        if (!r.ok() || "null".equalsIgnoreCase(r.stdout)) return "";
        return r.stdout.trim();
    }

    public static boolean putSetting(String ns, String key, String value) {
        return exec("settings put " + ns + " " + key + " " + shellQuote(value)).ok();
    }

    public static boolean deleteSetting(String ns, String key) {
        return exec("settings delete " + ns + " " + key).ok();
    }

    public static String shellQuote(String s) {
        if (s == null) return "''";
        return "'" + s.replace("'", "'\"'\"'") + "'";
    }
}
