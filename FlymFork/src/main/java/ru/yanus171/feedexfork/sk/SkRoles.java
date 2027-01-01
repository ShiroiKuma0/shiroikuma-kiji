package ru.yanus171.feedexfork.sk;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.preference.PreferenceManager;

import java.util.HashMap;
import java.util.Map;

import ru.yanus171.feedexfork.MainApplication;

/**
 * 白い熊: the store of the colour roles (black-yellow-theme skill, "Colours — nothing hard-coded,
 * every item settable"). A role is kept in the app's default preferences under {@link SkRole#key}
 * as "#RRGGBB" — the format the colour rows of the settings have always written, so the colours
 * 白い熊 set before the roles existed (chrome_bg, chrome_fg, chrome_warning, chrome_menu_*) are
 * simply read on. They travel in the settings export with every other preference.
 */
public final class SkRoles {
    private SkRoles() {}

    private static final int[] sCache = new int[SkRole.values().length];
    private static boolean sCacheValid = false;
    private static int sGeneration = 1;

    private static SharedPreferences prefs(Context context) {
        if (context == null)
            context = MainApplication.getContext();
        return context == null ? null : PreferenceManager.getDefaultSharedPreferences(context);
    }

    /** Rises whenever a role changes; a surface built at an older generation is rebuilt. */
    public static synchronized int generation() { return sGeneration; }

    public static synchronized void invalidate() {
        sCacheValid = false;
        sGeneration++;
        try { ru.yanus171.feedexfork.utils.Theme.ReInit(); } catch (Throwable ignored) { }
    }

    private static synchronized void load(Context context) {
        if (sCacheValid)
            return;
        SharedPreferences p = null;
        try { p = prefs(context); } catch (Throwable ignored) { }
        for (SkRole role : SkRole.values()) {
            int value = role.def;
            if (p != null)
                try {
                    final String s = p.getString(role.key, null);
                    if (s != null && !s.isEmpty())
                        value = Color.parseColor(s) | 0xFF000000;
                } catch (Throwable ignored) { }
            sCache[role.ordinal()] = value;
        }
        // Without preferences (a process that starts before they can be read) the roles answer
        // with their defaults and are read again on the next call.
        sCacheValid = p != null;
    }

    public static int get(SkRole role) {
        load(null);
        return sCache[role.ordinal()];
    }

    public static int get(Context context, SkRole role) {
        load(context);
        return sCache[role.ordinal()];
    }

    public static String hex(int color) {
        return String.format("#%02X%02X%02X", Color.red(color), Color.green(color), Color.blue(color));
    }

    public static boolean isDefault(SkRole role) { return get(role) == role.def; }

    public static void set(SkRole role, int color) {
        final SharedPreferences p = prefs(null);
        if (p != null)
            p.edit().putString(role.key, hex(color)).apply();
        invalidate();
    }

    public static void reset(SkRole role) {
        final SharedPreferences p = prefs(null);
        if (p != null)
            p.edit().remove(role.key).remove(role.key + "_background").apply();
        invalidate();
    }

    public static void resetAll() {
        final SharedPreferences p = prefs(null);
        if (p != null) {
            final SharedPreferences.Editor e = p.edit();
            for (SkRole role : SkRole.values())
                e.remove(role.key).remove(role.key + "_background");
            e.apply();
        }
        invalidate();
    }

    public static SkRole byKey(String key) {
        for (SkRole role : SkRole.values())
            if (role.key.equals(key))
                return role;
        return null;
    }

    /** Every colour resource a role is laid over, with the role's present value. */
    public static Map<Integer, Integer> resourceColors(Context context) {
        load(context);
        final Map<Integer, Integer> map = new HashMap<>();
        for (SkRole role : SkRole.values())
            for (int id : role.resources)
                map.put(id, sCache[role.ordinal()]);
        return map;
    }

    // --- colours derived in code from roles, never constants -------------------------------

    /** A colour at a fraction of its opacity: the 38 % disabled look, a 30 % ripple. */
    public static int alpha(int color, float fraction) {
        return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, Math.round(fraction * 255f))) << 24);
    }

    public static int disabled(int color) { return alpha(color, 0.38f); }

    public static int ripple(int color) { return alpha(color, 0.30f); }

    /** An opaque colour part of the way from one role to another. */
    public static int mix(int from, int to, float part) {
        return Color.rgb(Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * part),
                Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * part),
                Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * part));
    }
}
