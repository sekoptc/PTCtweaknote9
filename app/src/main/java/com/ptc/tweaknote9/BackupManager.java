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
 * Persists user settings, tweak flags, disabled/frozen/uninstalled packages,
 * and original system/kernel values for safe Revert All.
 */
public final class BackupManager {

    private static final String PREF_NAME = "ptc_tweak_note9_v2_prefs";
    private static final String KEY_ORIG_PREFIX = "orig_";
    private static final String KEY_TWEAK_PREFIX = "tweak_";
    private static final String KEY_DISABLED_PKGS = "disabled_pkgs";
    private static final String KEY_FROZEN_PKGS = "frozen_pkgs";
    private static final String KEY_UNINSTALLED_PKGS = "uninstalled_pkgs";

    private static final String KEY_LANG = "lang";
    private static final String KEY_PROFILE = "active_profile";
    private static final String KEY_APPLY_ON_BOOT = "apply_on_boot";

    private final SharedPreferences prefs;

    public BackupManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public String getLanguage() {
        return prefs.getString(KEY_LANG, "vi");
    }

    public void setLanguage(String code) {
        prefs.edit().putString(KEY_LANG, code).apply();
    }

    public String getActiveProfile() {
        return prefs.getString(KEY_PROFILE, "none");
    }

    public void setActiveProfile(String id) {
        prefs.edit().putString(KEY_PROFILE, id).apply();
    }

    public boolean isApplyOnBoot() {
        return prefs.getBoolean(KEY_APPLY_ON_BOOT, true);
    }

    public void setApplyOnBoot(boolean enabled) {
        prefs.edit().putBoolean(KEY_APPLY_ON_BOOT, enabled).apply();
    }

    public boolean isTweakEnabled(String id) {
        return prefs.getBoolean(KEY_TWEAK_PREFIX + id, false);
    }

    public void setTweakEnabled(String id, boolean enabled) {
        prefs.edit().putBoolean(KEY_TWEAK_PREFIX + id, enabled).apply();
    }

    public int getEnabledTweakCount() {
        int count = 0;
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (e.getKey().startsWith(KEY_TWEAK_PREFIX) && Boolean.TRUE.equals(e.getValue())) count++;
        }
        return count;
    }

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

    public List<String> getBackupLines() {
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) {
            if (e.getKey().startsWith(KEY_ORIG_PREFIX)) {
                String k = e.getKey().substring(KEY_ORIG_PREFIX.length());
                String v = String.valueOf(e.getValue());
                if ("__EMPTY__".equals(v)) v = "(empty)";
                out.add(k + " = " + v);
            }
        }
        Collections.sort(out);
        return out;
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
        ed.remove(KEY_FROZEN_PKGS);
        ed.remove(KEY_UNINSTALLED_PKGS);
        ed.apply();
    }

    public Set<String> getDisabledPackages() {
        return new HashSet<>(prefs.getStringSet(KEY_DISABLED_PKGS, new HashSet<>()));
    }

    public void addDisabledPackage(String pkg) {
        Set<String> s = getDisabledPackages();
        s.add(pkg);
        prefs.edit().putStringSet(KEY_DISABLED_PKGS, s).apply();
    }

    public void removeDisabledPackage(String pkg) {
        Set<String> s = getDisabledPackages();
        s.remove(pkg);
        prefs.edit().putStringSet(KEY_DISABLED_PKGS, s).apply();
    }

    public Set<String> getFrozenPackages() {
        return new HashSet<>(prefs.getStringSet(KEY_FROZEN_PKGS, new HashSet<>()));
    }

    public void addFrozenPackage(String pkg) {
        Set<String> s = getFrozenPackages();
        s.add(pkg);
        prefs.edit().putStringSet(KEY_FROZEN_PKGS, s).apply();
    }

    public void removeFrozenPackage(String pkg) {
        Set<String> s = getFrozenPackages();
        s.remove(pkg);
        prefs.edit().putStringSet(KEY_FROZEN_PKGS, s).apply();
    }

    public Set<String> getUninstalledPackages() {
        return new HashSet<>(prefs.getStringSet(KEY_UNINSTALLED_PKGS, new HashSet<>()));
    }

    public void addUninstalledPackage(String pkg) {
        Set<String> s = getUninstalledPackages();
        s.add(pkg);
        prefs.edit().putStringSet(KEY_UNINSTALLED_PKGS, s).apply();
    }

    public void removeUninstalledPackage(String pkg) {
        Set<String> s = getUninstalledPackages();
        s.remove(pkg);
        prefs.edit().putStringSet(KEY_UNINSTALLED_PKGS, s).apply();
    }
}
