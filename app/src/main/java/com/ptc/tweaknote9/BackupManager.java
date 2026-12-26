package com.ptc.tweaknote9;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Persists preferences (dark/light theme, language, apply-on-boot), active profile,
 * tweak states, per-app downscale factors, disabled/frozen/uninstalled packages,
 * and original system/kernel values for safe Revert All.
 */
public final class BackupManager {

    private static final String PREF = "ptc_tweak_note9_v3";
    private static final String K_ORIG = "orig_";
    private static final String K_TWEAK = "tweak_";
    private static final String K_SCALE = "scale_";
    private static final String K_DISABLED = "disabled_pkgs";
    private static final String K_FROZEN = "frozen_pkgs";
    private static final String K_UNINST = "uninstalled_pkgs";

    private final SharedPreferences prefs;

    public BackupManager(Context ctx) {
        this.prefs = ctx.getApplicationContext().getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public String getLanguage() { return prefs.getString("lang", "vi"); }
    public void setLanguage(String code) { prefs.edit().putString("lang", code).apply(); }

    public boolean isDarkMode() { return prefs.getBoolean("dark_mode", true); }
    public void setDarkMode(boolean dark) { prefs.edit().putBoolean("dark_mode", dark).apply(); }

    public String getActiveProfile() { return prefs.getString("active_profile", "none"); }
    public void setActiveProfile(String id) { prefs.edit().putString("active_profile", id).apply(); }

    public boolean isApplyOnBoot() { return prefs.getBoolean("apply_on_boot", true); }
    public void setApplyOnBoot(boolean on) { prefs.edit().putBoolean("apply_on_boot", on).apply(); }

    public boolean isTweakEnabled(String id) { return prefs.getBoolean(K_TWEAK + id, false); }
    public void setTweakEnabled(String id, boolean on) { prefs.edit().putBoolean(K_TWEAK + id, on).apply(); }

    public int getEnabledTweakCount() {
        int c = 0;
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (e.getKey().startsWith(K_TWEAK) && Boolean.TRUE.equals(e.getValue())) c++;
        }
        return c;
    }

    public float getAppScale(String pkg) { return prefs.getFloat(K_SCALE + pkg, 1.0f); }
    public void setAppScale(String pkg, float scale) {
        if (scale >= 0.99f) prefs.edit().remove(K_SCALE + pkg).apply();
        else prefs.edit().putFloat(K_SCALE + pkg, scale).apply();
    }

    public List<String> getScaledPackages() {
        List<String> out = new ArrayList<>();
        for (String k : prefs.getAll().keySet()) {
            if (k.startsWith(K_SCALE)) out.add(k.substring(K_SCALE.length()));
        }
        Collections.sort(out);
        return out;
    }

    public void saveOriginalIfAbsent(String key, String value) {
        String full = K_ORIG + key;
        if (!prefs.contains(full)) {
            prefs.edit().putString(full, value == null ? "__EMPTY__" : value).apply();
        }
    }

    public boolean hasBackup(String key) { return prefs.contains(K_ORIG + key); }

    public String getOriginal(String key) {
        if (!prefs.contains(K_ORIG + key)) return null;
        String v = prefs.getString(K_ORIG + key, null);
        return "__EMPTY__".equals(v) ? "" : v;
    }

    public void removeBackup(String key) { prefs.edit().remove(K_ORIG + key).apply(); }

    public int getBackupCount() {
        int c = 0;
        for (String k : prefs.getAll().keySet()) if (k.startsWith(K_ORIG)) c++;
        return c;
    }

    public void clearAllBackupsAndStates() {
        SharedPreferences.Editor ed = prefs.edit();
        for (String k : prefs.getAll().keySet()) {
            if (k.startsWith(K_ORIG) || k.startsWith(K_TWEAK) || k.startsWith(K_SCALE)) {
                ed.remove(k);
            }
        }
        ed.putString("active_profile", "none");
        ed.remove(K_DISABLED);
        ed.remove(K_FROZEN);
        ed.remove(K_UNINST);
        ed.apply();
    }

    public Set<String> getDisabledPackages() { return new HashSet<>(prefs.getStringSet(K_DISABLED, new HashSet<>())); }
    public void addDisabledPackage(String p) { Set<String> s = getDisabledPackages(); s.add(p); prefs.edit().putStringSet(K_DISABLED, s).apply(); }
    public void removeDisabledPackage(String p) { Set<String> s = getDisabledPackages(); s.remove(p); prefs.edit().putStringSet(K_DISABLED, s).apply(); }

    public Set<String> getFrozenPackages() { return new HashSet<>(prefs.getStringSet(K_FROZEN, new HashSet<>())); }
    public void addFrozenPackage(String p) { Set<String> s = getFrozenPackages(); s.add(p); prefs.edit().putStringSet(K_FROZEN, s).apply(); }
    public void removeFrozenPackage(String p) { Set<String> s = getFrozenPackages(); s.remove(p); prefs.edit().putStringSet(K_FROZEN, s).apply(); }

    public Set<String> getUninstalledPackages() { return new HashSet<>(prefs.getStringSet(K_UNINST, new HashSet<>())); }
    public void addUninstalledPackage(String p) { Set<String> s = getUninstalledPackages(); s.add(p); prefs.edit().putStringSet(K_UNINST, s).apply(); }
    public void removeUninstalledPackage(String p) { Set<String> s = getUninstalledPackages(); s.remove(p); prefs.edit().putStringSet(K_UNINST, s).apply(); }
}
