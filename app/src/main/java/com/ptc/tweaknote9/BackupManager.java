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
 * Persists user preferences, active tweak states, and ORIGINAL values
 * before any tweak is applied so "Revert All" cleanly restores defaults.
 */
public final class BackupManager {

    private static final String PREF_NAME = "ptc_tweak_note9_prefs";
    private static final String KEY_ORIG_PREFIX = "orig_";
    private static final String KEY_TWEAK_PREFIX = "tweak_";
    private static final String KEY_DISABLED_PKGS = "disabled_pkgs";

    private static final String KEY_LANG = "lang";
    private static final String KEY_PROFILE = "active_profile";
    private static final String KEY_APPLY_ON_BOOT = "apply_on_boot";

    private static final String KEY_GUARD_ENABLED = "guard_enabled";
    private static final String KEY_GUARD_BRIGHTNESS = "guard_brightness";
    private static final String KEY_GUARD_BYPASS_5PCT = "guard_auto_release_5pct";

    private static final String KEY_DIMMER_ENABLED = "dimmer_enabled";
    private static final String KEY_DIMMER_ALPHA = "dimmer_alpha_pct";

    private final SharedPreferences prefs;

    public BackupManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // ---- Language ----
    public String getLanguage() {
        return prefs.getString(KEY_LANG, "vi");
    }

    public void setLanguage(String code) {
        prefs.edit().putString(KEY_LANG, code).apply();
    }

    // ---- Profile & Boot ----
    public String getActiveProfile() {
        return prefs.getString(KEY_PROFILE, "none");
    }

    public void setActiveProfile(String profileId) {
        prefs.edit().putString(KEY_PROFILE, profileId).apply();
    }

    public boolean isApplyOnBoot() {
        return prefs.getBoolean(KEY_APPLY_ON_BOOT, true);
    }

    public void setApplyOnBoot(boolean enabled) {
        prefs.edit().putBoolean(KEY_APPLY_ON_BOOT, enabled).apply();
    }

    // ---- Brightness Guard ----
    public boolean isGuardEnabled() {
        return prefs.getBoolean(KEY_GUARD_ENABLED, false);
    }

    public void setGuardEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_GUARD_ENABLED, enabled).apply();
    }

    /** Hardware brightness target in Android scale 1..255 (default 200 to prevent OLED green tint). */
    public int getGuardBrightness() {
        return prefs.getInt(KEY_GUARD_BRIGHTNESS, 200);
    }

    public void setGuardBrightness(int value) {
        int clamped = Math.max(10, Math.min(255, value));
        prefs.edit().putInt(KEY_GUARD_BRIGHTNESS, clamped).apply();
    }

    public boolean isAutoReleaseAt5Pct() {
        return prefs.getBoolean(KEY_GUARD_BYPASS_5PCT, true);
    }

    public void setAutoReleaseAt5Pct(boolean enabled) {
        prefs.edit().putBoolean(KEY_GUARD_BYPASS_5PCT, enabled).apply();
    }

    // ---- Black Dimmer Overlay ----
    public boolean isDimmerEnabled() {
        return prefs.getBoolean(KEY_DIMMER_ENABLED, false);
    }

    public void setDimmerEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_DIMMER_ENABLED, enabled).apply();
    }

    /** Opacity percentage 0..85 (hard-capped at 85% so screen is never pitch-black). */
    public int getDimmerAlphaPct() {
        return prefs.getInt(KEY_DIMMER_ALPHA, 40);
    }

    public void setDimmerAlphaPct(int pct) {
        int clamped = Math.max(0, Math.min(85, pct));
        prefs.edit().putInt(KEY_DIMMER_ALPHA, clamped).apply();
    }

    // ---- Tweak states ----
    public boolean isTweakEnabled(String id) {
        return prefs.getBoolean(KEY_TWEAK_PREFIX + id, false);
    }

    public void setTweakEnabled(String id, boolean enabled) {
        prefs.edit().putBoolean(KEY_TWEAK_PREFIX + id, enabled).apply();
    }

    public int getEnabledTweakCount() {
        int count = 0;
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (e.getKey().startsWith(KEY_TWEAK_PREFIX) && Boolean.TRUE.equals(e.getValue())) {
                count++;
            }
        }
        return count;
    }

    // ---- Original value backups ----
    public void saveOriginalIfAbsent(String key, String value) {
        String full = KEY_ORIG_PREFIX + key;
        if (!prefs.contains(full)) {
            prefs.edit().putString(full, value == null ? "__EMPTY__" : value).apply();
        }
    }

    public boolean hasBackup(String key) {
        return prefs.contains(KEY_ORIG_PREFIX + key);
    }

    public String getOriginal(String key) {
        if (!prefs.contains(KEY_ORIG_PREFIX + key)) return null;
        String val = prefs.getString(KEY_ORIG_PREFIX + key, null);
        return "__EMPTY__".equals(val) ? "" : val;
    }

    public void removeBackup(String key) {
        prefs.edit().remove(KEY_ORIG_PREFIX + key).apply();
    }

    public int getBackupCount() {
        int count = 0;
        for (String k : prefs.getAll().keySet()) {
            if (k.startsWith(KEY_ORIG_PREFIX)) count++;
        }
        return count;
    }

    public List<String> getBackupSummaryLines() {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (e.getKey().startsWith(KEY_ORIG_PREFIX)) {
                String k = e.getKey().substring(KEY_ORIG_PREFIX.length());
                String v = String.valueOf(e.getValue());
                if ("__EMPTY__".equals(v)) v = "(empty)";
                lines.add(k + " = " + v);
            }
        }
        Collections.sort(lines);
        return lines;
    }

    public void clearAllBackupsAndStates() {
        SharedPreferences.Editor ed = prefs.edit();
        for (String k : prefs.getAll().keySet()) {
            if (k.startsWith(KEY_ORIG_PREFIX) || k.startsWith(KEY_TWEAK_PREFIX)) {
                ed.remove(k);
            }
        }
        ed.putString(KEY_PROFILE, "none");
        ed.remove(KEY_DISABLED_PKGS);
        ed.apply();
    }

    // ---- Disabled package tracking ----
    public Set<String> getDisabledPackages() {
        return new HashSet<>(prefs.getStringSet(KEY_DISABLED_PKGS, new HashSet<>()));
    }

    public void addDisabledPackage(String pkg) {
        Set<String> set = getDisabledPackages();
        set.add(pkg);
        prefs.edit().putStringSet(KEY_DISABLED_PKGS, set).apply();
    }

    public void removeDisabledPackage(String pkg) {
        Set<String> set = getDisabledPackages();
        set.remove(pkg);
        prefs.edit().putStringSet(KEY_DISABLED_PKGS, set).apply();
    }
}
