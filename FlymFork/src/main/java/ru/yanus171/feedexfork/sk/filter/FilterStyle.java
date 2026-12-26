package ru.yanus171.feedexfork.sk.filter;

import android.content.Context;
import android.util.DisplayMetrics;
import android.util.TypedValue;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.sk.SkRole;
import ru.yanus171.feedexfork.sk.SkRoles;

/**
 * 白い熊 記事 (2026-12-26; ported from 白い熊 読書, itself from 白い熊 応用管理, 2026-12-15): the
 * colours and measures of the filter look — the black-yellow skill's “Filters — one look for every
 * list that is narrowed”. The colours are the {@code FL_*} roles of {@link SkRole} (section
 * “filters” of the UI page); a measure is an int in the default preferences, in hundredths of its
 * unit, set by an {@code SkMeasureRow} of the same section. Both travel in the settings export.
 */
public final class FilterStyle {
    private FilterStyle() {
    }

    public static final String FIELD_FRAME = SkRole.FL_FIELD_FRAME.key;
    public static final String FIELD_TEXT = SkRole.FL_FIELD_TEXT.key;
    public static final String FIELD_HINT = SkRole.FL_FIELD_HINT.key;
    public static final String COUNT_FOUND = SkRole.FL_COUNT_FOUND.key;
    public static final String COUNT_TOTAL = SkRole.FL_COUNT_TOTAL.key;
    public static final String CLEAR_ALL = SkRole.FL_CLEAR_ALL.key;
    public static final String BASE = SkRole.FL_BASE.key;
    public static final String BADGE_GROUND = SkRole.FL_BADGE_GROUND.key;
    public static final String BADGE_TEXT = SkRole.FL_BADGE_TEXT.key;
    public static final String PANEL_FRAME = SkRole.FL_PANEL_FRAME.key;
    public static final String PANEL_GROUND = SkRole.FL_PANEL_GROUND.key;
    public static final String HELP = SkRole.FL_HELP.key;
    public static final String DROP_MARK = SkRole.FL_DROP_MARK.key;
    public static final String GREEN = SkRole.FL_GREEN.key;
    public static final String RED = SkRole.FL_RED.key;
    public static final String ORANGE = SkRole.FL_ORANGE.key;
    public static final String BLUE = SkRole.FL_BLUE.key;
    public static final String LIGHT_BLUE = SkRole.FL_LIGHT_BLUE.key;
    public static final String ROSE = SkRole.FL_ROSE.key;
    public static final String VIOLET = SkRole.FL_VIOLET.key;

    /** Every colour role, in the order the UI page lists them. */
    public static final String[] COLOR_KEYS = {
            FIELD_FRAME, FIELD_TEXT, FIELD_HINT, COUNT_FOUND, COUNT_TOTAL, CLEAR_ALL, BASE,
            BADGE_GROUND, BADGE_TEXT, PANEL_FRAME, PANEL_GROUND, HELP, DROP_MARK,
            GREEN, RED, ORANGE, BLUE, LIGHT_BLUE, ROSE, VIOLET,
    };

    @ColorInt
    public static int color(@NonNull Context context, @NonNull String key) {
        final SkRole role = SkRoles.byKey(key);
        return role == null ? 0xFFFFFF00 : SkRoles.get(context, role);
    }

    // ---- measures ----

    public static final class Measure {
        /** The preference key; the value is stored in hundredths of {@link #unit}. */
        @NonNull
        public final String key;
        @StringRes
        public final int labelRes;
        public final float def;
        public final float min;
        public final float max;
        public final float step;
        /** "dp", "sp" or "%". */
        @NonNull
        public final String unit;

        Measure(@NonNull String key, @StringRes int labelRes, float def, float min, float max, float step,
                @NonNull String unit) {
            this.key = key;
            this.labelRes = labelRes;
            this.def = def;
            this.min = min;
            this.max = max;
            this.step = step;
            this.unit = unit;
        }

        /** The default as it is stored. */
        public int stored() {
            return Math.round(def * 100);
        }
    }

    public static final Measure FRAME_OFF = new Measure("fl_m_frame_off", R.string.sk_fl_m_frame_off, 1.25f, 0.5f, 4f, 0.25f, "dp");
    public static final Measure FRAME_ON = new Measure("fl_m_frame_on", R.string.sk_fl_m_frame_on, 3f, 1f, 6f, 0.25f, "dp");
    public static final Measure GLOW = new Measure("fl_m_glow", R.string.sk_fl_m_glow, 5f, 0f, 12f, 0.5f, "dp");
    public static final Measure GLOW_STRENGTH = new Measure("fl_m_glow_strength", R.string.sk_fl_m_glow_strength, 70f, 0f, 100f, 5f, "%");
    public static final Measure CHIP_HEIGHT = new Measure("fl_m_chip_height", R.string.sk_fl_m_chip_height, 30f, 22f, 44f, 1f, "dp");
    public static final Measure CHIP_TEXT = new Measure("fl_m_chip_text", R.string.sk_fl_m_chip_text, 13f, 9f, 20f, 0.5f, "sp");
    public static final Measure FIELD_HEIGHT = new Measure("fl_m_field_height", R.string.sk_fl_m_field_height, 42f, 32f, 60f, 1f, "dp");
    public static final Measure FIELD_FRAME_W = new Measure("fl_m_field_frame", R.string.sk_fl_m_field_frame, 1.25f, 0.5f, 4f, 0.25f, "dp");
    public static final Measure BAR_HEIGHT = new Measure("fl_m_bar_height", R.string.sk_fl_m_bar_height, 5f, 2f, 14f, 0.5f, "dp");
    public static final Measure BAR_CHOSEN = new Measure("fl_m_bar_chosen", R.string.sk_fl_m_bar_chosen, 9f, 3f, 20f, 0.5f, "dp");
    public static final Measure BAR_DIM = new Measure("fl_m_bar_dim", R.string.sk_fl_m_bar_dim, 38f, 0f, 100f, 1f, "%");
    public static final Measure BAR_MIN = new Measure("fl_m_bar_min", R.string.sk_fl_m_bar_min, 14f, 4f, 48f, 1f, "dp");
    public static final Measure ROUND_BUTTON = new Measure("fl_m_round_button", R.string.sk_fl_m_round_button, 34f, 26f, 52f, 1f, "dp");
    public static final Measure BADGE = new Measure("fl_m_badge", R.string.sk_fl_m_badge, 16f, 10f, 26f, 1f, "dp");
    public static final Measure PANEL_FRAME_W = new Measure("fl_m_panel_frame", R.string.sk_fl_m_panel_frame, 1.25f, 0.5f, 4f, 0.25f, "dp");
    public static final Measure PANEL_RADIUS = new Measure("fl_m_panel_radius", R.string.sk_fl_m_panel_radius, 14f, 0f, 32f, 1f, "dp");

    public static final Measure[] MEASURES = {
            FRAME_OFF, FRAME_ON, GLOW, GLOW_STRENGTH, CHIP_HEIGHT, CHIP_TEXT, FIELD_HEIGHT, FIELD_FRAME_W,
            BAR_HEIGHT, BAR_CHOSEN, BAR_DIM, BAR_MIN, ROUND_BUTTON, BADGE, PANEL_FRAME_W, PANEL_RADIUS,
    };

    public static float get(@NonNull Context context, @NonNull Measure m) {
        final SharedPreferences p = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
        int v;
        try {
            v = p.getInt(m.key, m.stored());
        } catch (ClassCastException e) {
            v = m.stored();
        }
        return v / 100f;
    }

    /** A measure in pixels ("dp" measures) — or in scaled pixels for "sp". */
    public static float px(@NonNull Context context, @NonNull Measure m) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        float v = get(context, m);
        if ("sp".equals(m.unit)) {
            return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, dm);
        }
        return v * dm.density;
    }

    /** {@code px} of a plain dp value — for spacing that is not a role. */
    public static int dp(@NonNull Context context, float dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }

    /** The glow colour of an ink: the ink at the glow strength. */
    @ColorInt
    public static int glowOf(@NonNull Context context, @ColorInt int ink) {
        float strength = get(context, GLOW_STRENGTH) / 100f;
        int a = Math.round(android.graphics.Color.alpha(ink) * strength);
        return (ink & 0x00FFFFFF) | (a << 24);
    }

    /** An ink dimmed to the share bar's dim percentage. */
    @ColorInt
    public static int dimmed(@NonNull Context context, @ColorInt int ink) {
        float f = get(context, BAR_DIM) / 100f;
        int a = Math.round(android.graphics.Color.alpha(ink) * f);
        return (ink & 0x00FFFFFF) | (a << 24);
    }

    /** The colour of a group heading: one of the UI page's seven section colours. */
    @ColorInt
    public static int section(@NonNull Context context, @NonNull SkRole sec) {
        return SkRoles.get(context, sec);
    }
}
