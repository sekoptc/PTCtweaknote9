package com.ptc.tweaknote9;

/**
 * Bilingual Vietnamese / English string helper.
 */
public final class Lang {

    private static volatile String code = "vi";

    private Lang() {}

    public static void set(String langCode) {
        code = "en".equalsIgnoreCase(langCode) ? "en" : "vi";
    }

    public static String getCode() {
        return code;
    }

    public static boolean isEn() {
        return "en".equals(code);
    }

    public static String t(String vi, String en) {
        return isEn() ? en : vi;
    }
}
