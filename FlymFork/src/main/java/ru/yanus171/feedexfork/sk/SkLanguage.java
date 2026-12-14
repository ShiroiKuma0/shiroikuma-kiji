package ru.yanus171.feedexfork.sk;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.preference.PreferenceManager;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.Collator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.Theme;

/**
 * 白い熊: the short list of app languages and their picker (black-yellow-theme "App language").
 * Japanese and English always, then only the languages in which the app is translated to four
 * fifths or more of upstream's strings (measured 2026-12-14: ru 98, zh 97, uk 97, de 97, et 94,
 * ar 93, it 92, es 92, fr 84 per cent). The value chosen is the one upstream's own picker stores
 * (preference "language", "System" for the phone's language), so both pickers set one value.
 */
public final class SkLanguage {
    private SkLanguage() {}

    public static final String SYSTEM = "System";

    public static final class Lang {
        public final String value, tag, name, country;
        public final int flag;
        Lang(String value, String tag, String name, String country, int flag) {
            this.value = value; this.tag = tag; this.name = name; this.country = country; this.flag = flag;
        }
        public Locale locale() { return new Locale(value); }
    }

    // Each written in its own language; the flag and the country of a language declared without
    // one are those of its main country.
    public static final Lang JA = new Lang("ja", "ja-JP", "日本語", "日本", R.drawable.sk_flag_jp);
    public static final Lang EN = new Lang("en", "en-US", "English", "United States", R.drawable.sk_flag_us);
    private static final Lang[] OTHERS = {
            new Lang("ar", "ar-EG", "العربية", "مصر", R.drawable.sk_flag_eg),
            new Lang("de", "de-DE", "Deutsch", "Deutschland", R.drawable.sk_flag_de),
            new Lang("es", "es-ES", "Español", "España", R.drawable.sk_flag_es),
            new Lang("et", "et-EE", "Eesti", "Eesti", R.drawable.sk_flag_ee),
            new Lang("fr", "fr-FR", "Français", "France", R.drawable.sk_flag_fr),
            new Lang("it", "it-IT", "Italiano", "Italia", R.drawable.sk_flag_it),
            new Lang("ru", "ru-RU", "Русский", "Россия", R.drawable.sk_flag_ru),
            new Lang("uk", "uk-UA", "Українська", "Україна", R.drawable.sk_flag_ua),
            new Lang("zh", "zh-CN", "简体中文", "中国", R.drawable.sk_flag_cn),
    };

    /** Every listed language: the ones the search reads its strings in. */
    public static List<Lang> all() {
        final List<Lang> list = new ArrayList<>();
        list.add(JA);
        list.add(EN);
        for (Lang l : OTHERS)
            list.add(l);
        return list;
    }

    public static String current() { return PrefUtils.getString(PrefUtils.LANGUAGE, SYSTEM); }

    private static Lang find(String value) {
        for (Lang l : all())
            if (l.value.equals(value))
                return l;
        return null;
    }

    /** The name of the language in force, for the row "Language: …". */
    public static String currentName(Context c) {
        final String value = current();
        if (SYSTEM.equals(value))
            return c.getString(R.string.sk_lang_system);
        final Lang l = find(value);
        return l != null ? l.name : new Locale(value).getDisplayName(new Locale(value));
    }

    // The boxed languages: sorted by their own name; a language chosen earlier that is no longer
    // listed stays in force and is shown, with a globe.
    private static List<Lang> boxed() {
        final List<Lang> list = new ArrayList<>();
        for (Lang l : OTHERS)
            list.add(l);
        final String value = current();
        if (!SYSTEM.equals(value) && find(value) == null) {
            final Locale locale = new Locale(value);
            list.add(new Lang(value, value, locale.getDisplayName(locale), "", R.drawable.sk_flag_globe));
        }
        final Collator collator = Collator.getInstance(Locale.ROOT);
        java.util.Collections.sort(list, (a, b) -> collator.compare(a.name, b.name));
        return list;
    }

    private interface Chooser { void accept(View view, String value); }

    private static Drawable mark(Context c, boolean on) {
        final int color = SkRoles.get(on ? SkRole.MARK_ON : SkRole.MARK_OFF);
        final GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(Color.TRANSPARENT);
        ring.setStroke(SkUi.dp(c, 2), color);
        if (!on)
            return ring;
        final GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(color);
        final LayerDrawable both = new LayerDrawable(new Drawable[]{ ring, dot });
        final int inset = SkUi.dp(c, 5);
        both.setLayerInset(1, inset, inset, inset, inset);
        return both;
    }

    // One language, left to right: the selection mark, the flag, the name in its own language with
    // the country beneath, and the tag in its own right-aligned column.
    private static LinearLayout row(Context c, Lang lang, String name, boolean current, boolean pill) {
        final LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row.setPadding(SkUi.dp(c, 12), SkUi.dp(c, 7), SkUi.dp(c, 14), SkUi.dp(c, 7));
        row.setClickable(true);
        row.setFocusable(true);
        if (pill || current)
            row.setBackground(SkUi.pill(c, SkRoles.get(SkRole.BTN_FRAME), current));

        final View mark = new View(c);
        mark.setBackground(mark(c, current));
        row.addView(mark, new LinearLayout.LayoutParams(SkUi.dp(c, 20), SkUi.dp(c, 20)));

        final ImageView flag = new ImageView(c);
        flag.setImageResource(lang == null ? R.drawable.sk_flag_globe : lang.flag);
        final LinearLayout.LayoutParams flagLp = new LinearLayout.LayoutParams(SkUi.dp(c, 28), SkUi.dp(c, 26));
        flagLp.setMarginStart(SkUi.dp(c, 10));
        flagLp.setMarginEnd(SkUi.dp(c, 10));
        row.addView(flag, flagLp);

        final LinearLayout names = new LinearLayout(c);
        names.setOrientation(LinearLayout.VERTICAL);
        names.addView(SkUi.text(c, name, 16, SkRoles.get(SkRole.DLG_TEXT), current));
        if (lang != null && !lang.country.isEmpty())
            names.addView(SkUi.text(c, lang.country, 12, SkRoles.get(SkRole.DIM), false));
        row.addView(names, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (lang != null) {
            final TextView tag = SkUi.text(c, lang.tag, 12, SkRoles.get(SkRole.DIM), false);
            tag.setTypeface(Typeface.MONOSPACE);
            tag.setGravity(Gravity.END);
            row.addView(tag);
        }
        return row;
    }

    /** The picker: 日本語 and English as two pills that never scroll, the rest in a framed box. */
    public static void show(Activity activity, Runnable onChosen) {
        final Context c = activity;
        final String value = current();
        final AlertDialog[] shown = new AlertDialog[1];
        final LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(SkUi.dp(c, 16), SkUi.dp(c, 12), SkUi.dp(c, 16), SkUi.dp(c, 4));

        final Chooser choose = (view, v) -> view.setOnClickListener(x -> {
            if (!v.equals(current())) {
                PrefUtils.putString(PrefUtils.LANGUAGE, v);
                // Upstream reads the value when a context is attached: have it on disk first.
                PreferenceManager.getDefaultSharedPreferences(c.getApplicationContext()).edit().commit();
            }
            if (shown[0] != null)
                shown[0].dismiss();
            if (!v.equals(value))
                onChosen.run();
        });

        for (Lang pinned : new Lang[]{ JA, EN }) {
            final LinearLayout pill = row(c, pinned, pinned.name, pinned.value.equals(value), true);
            final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = SkUi.dp(c, 6);
            root.addView(pill, lp);
            choose.accept(pill, pinned.value);
        }

        final LinearLayout list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        final int pad = SkUi.dp(c, 4);
        list.setPadding(pad, pad, pad, pad);
        final List<Lang> boxed = boxed();
        boolean previousCurrent = SYSTEM.equals(value);
        final LinearLayout system = row(c, null, c.getString(R.string.sk_lang_system), previousCurrent, false);
        list.addView(system);
        choose.accept(system, SYSTEM);
        for (Lang lang : boxed) {
            final boolean current = lang.value.equals(value);
            // A hairline between rows, but none directly above or below the current one's pill.
            if (!current && !previousCurrent) {
                final View line = new View(c);
                line.setBackgroundColor(SkRoles.get(SkRole.DIVIDER));
                final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1);
                lp.setMarginStart(SkUi.dp(c, 8));
                lp.setMarginEnd(SkUi.dp(c, 8));
                list.addView(line, lp);
            }
            final LinearLayout row = row(c, lang, lang.name, current, false);
            list.addView(row);
            choose.accept(row, lang.value);
            previousCurrent = current;
        }
        final ScrollView scroll = new ScrollView(c);
        scroll.setBackground(SkUi.box(c, SkRoles.get(SkRole.DLG_FRAME), SkRoles.get(SkRole.DLG_GROUND)));
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        final AlertDialog.Builder builder = Theme.CreateDialog(c);
        builder.setTitle(R.string.sk_sec_language);
        builder.setIcon(SkUi.icon(c, R.drawable.ic_sk_globe, SkRoles.get(SkRole.SEC_WORDS)));
        builder.setView(root);
        builder.setNegativeButton(android.R.string.cancel, null);
        shown[0] = builder.show();
        Theme.TintDialog(shown[0]);
    }
}
