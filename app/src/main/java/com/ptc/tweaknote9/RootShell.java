package com.ptc.tweaknote9;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Lightweight Root Shell bridge compatible with KernelSU Next, Magisk, and APatch.
 * Maintains a thread-safe in-memory log buffer for live diagnostics.
 */
public final class RootShell {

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

    private static final int MAX_LOGS = 200;
    private static final List<String> LOGS = new ArrayList<>();
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm:ss", Locale.US);
    private static volatile Boolean cachedRoot = null;

    private RootShell() {}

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

    public static boolean checkRoot(boolean forceRefresh) {
        if (!forceRefresh && cachedRoot != null) {
            return cachedRoot;
        }
        Result r = execQuiet("id");
        boolean ok = r.ok() && r.stdout.contains("uid=0");
        cachedRoot = ok;
        addLog(ok ? "ROOT OK: " + r.stdout : "ROOT UNAVAILABLE (exit " + r.exitCode + ")");
        return ok;
    }

    public static boolean isRootAvailable() {
        return checkRoot(false);
    }

    public static Result exec(String command) {
        Result r = runSu(command);
        String preview = command.length() > 110 ? command.substring(0, 110) + "..." : command;
        addLog((r.ok() ? "OK  " : "ERR(" + r.exitCode + ") ") + "$ " + preview);
        if (!r.stderr.isEmpty() && !r.ok()) {
            addLog("    " + (r.stderr.length() > 140 ? r.stderr.substring(0, 140) : r.stderr));
        }
        return r;
    }

    public static Result execQuiet(String command) {
        return runSu(command);
    }

    private static Result runSu(String command) {
        Process process = null;
        DataOutputStream os = null;
        try {
            process = Runtime.getRuntime().exec("su");
            os = new DataOutputStream(process.getOutputStream());
            os.writeBytes(command + "\n");
            os.writeBytes("exit\n");
            os.flush();

            StringBuilder out = new StringBuilder();
            StringBuilder err = new StringBuilder();

            BufferedReader stdoutReader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            BufferedReader stderrReader = new BufferedReader(new InputStreamReader(process.getErrorStream()));

            String line;
            while ((line = stdoutReader.readLine()) != null) {
                if (out.length() > 0) out.append('\n');
                out.append(line);
            }
            while ((line = stderrReader.readLine()) != null) {
                if (err.length() > 0) err.append('\n');
                err.append(line);
            }

            int code = process.waitFor();
            return new Result(code, out.toString(), err.toString());
        } catch (Throwable t) {
            return new Result(-1, "", t.getMessage() == null ? "exec failed" : t.getMessage());
        } finally {
            try { if (os != null) os.close(); } catch (Throwable ignored) {}
            if (process != null) {
                try { process.destroy(); } catch (Throwable ignored) {}
            }
        }
    }

    public static String readFile(String path) {
        Result r = execQuiet("cat " + shellQuote(path) + " 2>/dev/null");
        return r.ok() ? r.stdout.trim() : "";
    }

    public static boolean writeFile(String path, String value) {
        String cmd = "if [ -e " + shellQuote(path) + " ]; then printf '%s' " + shellQuote(value) + " > " + shellQuote(path) + "; fi";
        return exec(cmd).ok();
    }

    public static boolean writeFileQuiet(String path, String value) {
        String cmd = "if [ -e " + shellQuote(path) + " ]; then printf '%s' " + shellQuote(value) + " > " + shellQuote(path) + "; fi";
        return execQuiet(cmd).ok();
    }

    public static String getSetting(String namespace, String key) {
        Result r = execQuiet("settings get " + namespace + " " + key);
        if (!r.ok() || "null".equalsIgnoreCase(r.stdout)) return "";
        return r.stdout.trim();
    }

    public static boolean putSetting(String namespace, String key, String value) {
        return exec("settings put " + namespace + " " + key + " " + shellQuote(value)).ok();
    }

    public static boolean deleteSetting(String namespace, String key) {
        return exec("settings delete " + namespace + " " + key).ok();
    }

    public static String shellQuote(String s) {
        if (s == null) return "''";
        return "'" + s.replace("'", "'\"'\"'") + "'";
    }
}
