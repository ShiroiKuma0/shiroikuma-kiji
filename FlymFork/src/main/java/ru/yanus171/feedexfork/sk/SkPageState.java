package ru.yanus171.feedexfork.sk;

import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ru.yanus171.feedexfork.utils.PrefUtils;

/**
 * 白い熊: what the UI page remembers — the order of its sections and which of them are open. Two
 * small strings in the app's own preferences, so they travel in the settings export. Every section
 * is folded on a fresh install.
 */
public final class SkPageState {
    private SkPageState() {}

    public static final String KEY_ORDER = "sk_ui_section_order";
    public static final String KEY_OPEN = "sk_ui_sections_open";
    /** The fold state of the "About this app" block is kept with the sections', under this id. */
    public static final String ABOUT = "about";

    private static List<String> list(String key) {
        final String s = PrefUtils.getString(key, "");
        final List<String> out = new ArrayList<>();
        if (!s.isEmpty())
            out.addAll(Arrays.asList(s.split(",")));
        return out;
    }

    /**
     * The stored order, completed by the default one: a section the stored order does not know
     * yet (it came with an update) goes where the default order has it — "App language" first.
     */
    public static List<String> order(List<String> defaults) {
        final List<String> stored = list(KEY_ORDER);
        stored.retainAll(defaults);
        if (stored.isEmpty())
            return new ArrayList<>(defaults);
        final List<String> out = new ArrayList<>(stored);
        for (int i = 0; i < defaults.size(); i++) {
            final String id = defaults.get(i);
            if (out.contains(id))
                continue;
            // After the nearest earlier section of the default order that is present.
            int at = 0;
            for (int j = i - 1; j >= 0; j--) {
                final int k = out.indexOf(defaults.get(j));
                if (k >= 0) { at = k + 1; break; }
            }
            out.add(at, id);
        }
        return out;
    }

    public static void setOrder(List<String> ids) {
        PrefUtils.putString(KEY_ORDER, TextUtils.join(",", ids));
    }

    public static void resetOrder() { PrefUtils.remove(KEY_ORDER); }

    public static Set<String> open() { return new HashSet<>(list(KEY_OPEN)); }

    public static boolean isOpen(String id) { return open().contains(id); }

    public static void setOpen(String id, boolean open) {
        final Set<String> set = open();
        if (open)
            set.add(id);
        else
            set.remove(id);
        PrefUtils.putString(KEY_OPEN, TextUtils.join(",", set));
    }
}
