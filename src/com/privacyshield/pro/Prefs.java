package com.privacyshield.pro;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

public final class Prefs {
    public static final String NAME = "privacy_shield_pro_prefs";

    // Modes
    public static final int MODE_SIDES = 0;
    public static final int MODE_BAND = 1;
    public static final int MODE_SPOTLIGHT = 2;
    public static final int MODE_MESH = 3;
    public static final int MODE_KEYBOARD = 4;
    public static final int MODE_GLOBAL_DIM = 5;

    // Optical Patterns
    public static final int PAT_NONE = 0;
    public static final int PAT_VERTICAL = 1;
    public static final int PAT_DIAGONAL = 2;
    public static final int PAT_GRID = 3;
    public static final int PAT_GRAIN = 4;

    // Colors
    public static final int COL_OLED = 0;
    public static final int COL_NAVY = 1;
    public static final int COL_CHARCOAL = 2;
    public static final int COL_AMBER = 3;
    public static final int COL_EMERALD = 4;

    private static final String K_MODE = "mode";
    private static final String K_PAT = "pattern";
    private static final String K_PAT_STR = "pat_strength"; // 15..100
    private static final String K_OPACITY = "opacity";      // 10..98
    private static final String K_WIDTH = "width";          // 8..46
    private static final String K_SOFTNESS = "softness";    // 0..100
    private static final String K_DIM = "extra_dim";        // 0..65
    private static final String K_POS = "window_pos";       // 10..90
    private static final String K_COLOR = "color_id";       // 0..4
    private static final String K_BUBBLE = "show_bubble";
    private static final String K_HANDLE = "show_handle";
    private static final String K_SAFE = "safe_touch";
    private static final String K_SECURE = "flag_secure";
    private static final String K_BOOT = "auto_boot";
    private static final String K_ACTIVE = "is_active";
    private static final String K_PAUSED = "is_paused";
    private static final String K_PANIC = "is_panic";
    private static final String K_BUBBLE_Y = "bubble_y";
    private static final String K_BUBBLE_LEFT = "bubble_left";
    private static final String K_VAULT = "secret_vault";

    private Prefs() {}

    public static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static int getMode(Context c) { return sp(c).getInt(K_MODE, MODE_SIDES); }
    public static void setMode(Context c, int v) { sp(c).edit().putInt(K_MODE, clamp(v, 0, 5)).apply(); }

    public static int getPattern(Context c) { return sp(c).getInt(K_PAT, PAT_VERTICAL); }
    public static void setPattern(Context c, int v) { sp(c).edit().putInt(K_PAT, clamp(v, 0, 4)).apply(); }

    public static int getPatternStrength(Context c) { return sp(c).getInt(K_PAT_STR, 65); }
    public static void setPatternStrength(Context c, int v) { sp(c).edit().putInt(K_PAT_STR, clamp(v, 15, 100)).apply(); }

    public static int getOpacity(Context c) { return sp(c).getInt(K_OPACITY, 86); }
    public static void setOpacity(Context c, int v) { sp(c).edit().putInt(K_OPACITY, clamp(v, 10, 98)).apply(); }

    public static int getWidth(Context c) { return sp(c).getInt(K_WIDTH, 30); }
    public static void setWidth(Context c, int v) { sp(c).edit().putInt(K_WIDTH, clamp(v, 8, 46)).apply(); }

    public static int getSoftness(Context c) { return sp(c).getInt(K_SOFTNESS, 50); }
    public static void setSoftness(Context c, int v) { sp(c).edit().putInt(K_SOFTNESS, clamp(v, 0, 100)).apply(); }

    public static int getExtraDim(Context c) { return sp(c).getInt(K_DIM, 10); }
    public static void setExtraDim(Context c, int v) { sp(c).edit().putInt(K_DIM, clamp(v, 0, 65)).apply(); }

    public static int getWindowPos(Context c) { return sp(c).getInt(K_POS, 52); }
    public static void setWindowPos(Context c, int v) { sp(c).edit().putInt(K_POS, clamp(v, 10, 90)).apply(); }

    public static int getColorId(Context c) { return sp(c).getInt(K_COLOR, COL_OLED); }
    public static void setColorId(Context c, int v) { sp(c).edit().putInt(K_COLOR, clamp(v, 0, 4)).apply(); }

    public static int getBaseRgb(int colorId) {
        switch (colorId) {
            case COL_NAVY: return Color.rgb(5, 10, 24);
            case COL_CHARCOAL: return Color.rgb(18, 21, 28);
            case COL_AMBER: return Color.rgb(26, 15, 5);
            case COL_EMERALD: return Color.rgb(4, 18, 14);
            case COL_OLED:
            default: return Color.rgb(0, 0, 0);
        }
    }

    public static boolean isBubbleEnabled(Context c) { return sp(c).getBoolean(K_BUBBLE, true); }
    public static void setBubbleEnabled(Context c, boolean v) { sp(c).edit().putBoolean(K_BUBBLE, v).apply(); }

    public static boolean isHandleEnabled(Context c) { return sp(c).getBoolean(K_HANDLE, true); }
    public static void setHandleEnabled(Context c, boolean v) { sp(c).edit().putBoolean(K_HANDLE, v).apply(); }

    public static boolean isSafeTouch(Context c) { return sp(c).getBoolean(K_SAFE, true); }
    public static void setSafeTouch(Context c, boolean v) { sp(c).edit().putBoolean(K_SAFE, v).apply(); }

    public static boolean isFlagSecure(Context c) { return sp(c).getBoolean(K_SECURE, true); }
    public static void setFlagSecure(Context c, boolean v) { sp(c).edit().putBoolean(K_SECURE, v).apply(); }

    public static boolean isAutoBoot(Context c) { return sp(c).getBoolean(K_BOOT, false); }
    public static void setAutoBoot(Context c, boolean v) { sp(c).edit().putBoolean(K_BOOT, v).apply(); }

    public static boolean isActive(Context c) { return sp(c).getBoolean(K_ACTIVE, false); }
    public static void setActive(Context c, boolean v) { sp(c).edit().putBoolean(K_ACTIVE, v).apply(); }

    public static boolean isPaused(Context c) { return sp(c).getBoolean(K_PAUSED, false); }
    public static void setPaused(Context c, boolean v) { sp(c).edit().putBoolean(K_PAUSED, v).apply(); }

    public static boolean isPanic(Context c) { return sp(c).getBoolean(K_PANIC, false); }
    public static void setPanic(Context c, boolean v) { sp(c).edit().putBoolean(K_PANIC, v).apply(); }

    public static int getBubbleY(Context c, int defY) { return sp(c).getInt(K_BUBBLE_Y, defY); }
    public static void setBubbleY(Context c, int y) { sp(c).edit().putInt(K_BUBBLE_Y, y).apply(); }

    public static boolean isBubbleLeft(Context c) { return sp(c).getBoolean(K_BUBBLE_LEFT, true); }
    public static void setBubbleLeft(Context c, boolean left) { sp(c).edit().putBoolean(K_BUBBLE_LEFT, left).apply(); }

    public static String getVaultNote(Context c) { return sp(c).getString(K_VAULT, ""); }
    public static void setVaultNote(Context c, String s) { sp(c).edit().putString(K_VAULT, s == null ? "" : s).apply(); }

    public static void applyProfile(Context c, int idx) {
        SharedPreferences.Editor e = sp(c).edit();
        switch (idx) {
            case 0: // Max Transit (مواصلات قصوى)
                e.putInt(K_MODE, MODE_SIDES);
                e.putInt(K_PAT, PAT_VERTICAL);
                e.putInt(K_PAT_STR, 78);
                e.putInt(K_OPACITY, 92);
                e.putInt(K_WIDTH, 34);
                e.putInt(K_SOFTNESS, 42);
                e.putInt(K_DIM, 16);
                e.putInt(K_COLOR, COL_OLED);
                break;
            case 1: // Cafe/Office (كافيه ومكتب)
                e.putInt(K_MODE, MODE_MESH);
                e.putInt(K_PAT, PAT_DIAGONAL);
                e.putInt(K_PAT_STR, 48);
                e.putInt(K_OPACITY, 70);
                e.putInt(K_WIDTH, 24);
                e.putInt(K_SOFTNESS, 72);
                e.putInt(K_DIM, 4);
                e.putInt(K_COLOR, COL_CHARCOAL);
                break;
            case 2: // Bank / OTP (بنك / OTP)
                e.putInt(K_MODE, MODE_BAND);
                e.putInt(K_PAT, PAT_GRID);
                e.putInt(K_PAT_STR, 70);
                e.putInt(K_OPACITY, 94);
                e.putInt(K_WIDTH, 34);
                e.putInt(K_SOFTNESS, 30);
                e.putInt(K_POS, 48);
                e.putInt(K_DIM, 8);
                e.putInt(K_COLOR, COL_OLED);
                break;
            case 3: // Stealth Night (خفي ليلي)
                e.putInt(K_MODE, MODE_SPOTLIGHT);
                e.putInt(K_PAT, PAT_NONE);
                e.putInt(K_OPACITY, 92);
                e.putInt(K_WIDTH, 30);
                e.putInt(K_SOFTNESS, 85);
                e.putInt(K_POS, 50);
                e.putInt(K_DIM, 36);
                e.putInt(K_COLOR, COL_AMBER);
                break;
            case 4: // Keyboard Shield (درع الكيبورد)
                e.putInt(K_MODE, MODE_KEYBOARD);
                e.putInt(K_PAT, PAT_GRID);
                e.putInt(K_PAT_STR, 55);
                e.putInt(K_OPACITY, 86);
                e.putInt(K_WIDTH, 36);
                e.putInt(K_SOFTNESS, 38);
                e.putInt(K_DIM, 6);
                e.putInt(K_COLOR, COL_NAVY);
                break;
            case 5: // Ultra Dim Stealth (تعتيم كامل)
                e.putInt(K_MODE, MODE_GLOBAL_DIM);
                e.putInt(K_PAT, PAT_GRAIN);
                e.putInt(K_PAT_STR, 75);
                e.putInt(K_OPACITY, 80);
                e.putInt(K_WIDTH, 28);
                e.putInt(K_SOFTNESS, 65);
                e.putInt(K_DIM, 52);
                e.putInt(K_COLOR, COL_OLED);
                break;
        }
        e.apply();
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
