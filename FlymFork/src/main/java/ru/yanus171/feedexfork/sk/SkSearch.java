package ru.yanus171.feedexfork.sk;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;

import org.xmlpull.v1.XmlPullParser;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import ru.yanus171.feedexfork.R;

/**
 * 白い熊: the search of the UI page (black-yellow-theme "Search"). The index is read from the
 * page's own XML and from the role table, so the rows of folded sections are in it and a row added
 * to the page is found without anything else. A query is matched against the strings of every
 * listed language at once, whatever language is set; case and Latin diacritics are ignored, and
 * several words must all occur.
 */
public final class SkSearch {
    private static final String ANDROID = "http://schemas.android.com/apk/res/android";

    public static final class Entry {
        public String section;      // the id of the section the item lives in
        public String key;          // the key of the row; null for a section heading
        public int label, group, desc, options;
        public boolean heading;
        String[] foldedLabel, foldedRest, rest;
        String[] labels;
    }

    public static final class Hit {
        public Entry entry;
        public int rank;            // 0 heading, 1 label, 2 the rest
        public String note;         // the text the words were found in, when it is not the shown label
    }

    private final List<Entry> mEntries = new ArrayList<>();
    private final Resources[] mResources;
    private boolean mLoaded = false;

    public SkSearch(Context context) {
        final List<SkLanguage.Lang> langs = SkLanguage.all();
        mResources = new Resources[langs.size()];
        for (int i = 0; i < mResources.length; i++) {
            final Configuration config = new Configuration(context.getResources().getConfiguration());
            config.setLocale(langs.get(i).locale());
            mResources[i] = context.createConfigurationContext(config).getResources();
        }
        try {
            final XmlResourceParser p = context.getResources().getXml(R.xml.sk_ui);
            String section = null;
            int group = 0;
            for (int event = p.getEventType(); event != XmlPullParser.END_DOCUMENT; event = p.next()) {
                if (event != XmlPullParser.START_TAG)
                    continue;
                final String tag = p.getName();
                final String key = p.getAttributeValue(ANDROID, "key");
                final int title = p.getAttributeResourceValue(ANDROID, "title", 0);
                if (tag.endsWith("SkSection")) {
                    section = key == null ? "" : key.replaceFirst("^sec_", "");
                    group = 0;
                    final Entry e = new Entry();
                    e.section = section;
                    e.label = title;
                    e.heading = true;
                    mEntries.add(e);
                } else if (tag.equals("PreferenceCategory")) {
                    group = title;      // a sub-heading: not a hit, but it names the rows under it
                } else if (section != null && key != null && title != 0) {
                    final Entry e = new Entry();
                    e.section = section;
                    e.key = key;
                    e.label = title;
                    // "Font", "Weight" and "Size" repeat under every sub-heading: name the group.
                    e.group = key.startsWith("font_") ? group : 0;
                    e.desc = p.getAttributeResourceValue(ANDROID, "summary", 0);
                    e.options = p.getAttributeResourceValue(ANDROID, "entries", 0);
                    mEntries.add(e);
                }
            }
            p.close();
        } catch (Exception ignored) { }
        for (SkRole role : SkRole.values()) {
            final Entry e = new Entry();
            e.section = role.section;
            e.key = "sk_row_" + role.key;
            e.label = role.label;
            mEntries.add(e);
        }
    }

    public List<Entry> entries() { return mEntries; }

    // Lower case, and Latin letters without their diacritics. Only Latin: stripping every
    // combining mark would make が equal か.
    static String fold(String s) {
        final StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            final char ch = s.charAt(i);
            if (ch >= 0x00C0 && ch <= 0x024F || ch >= 0x1E00 && ch <= 0x1EFF) {
                final String parts = Normalizer.normalize(String.valueOf(ch), Normalizer.Form.NFD);
                for (int j = 0; j < parts.length(); j++)
                    if (Character.getType(parts.charAt(j)) != Character.NON_SPACING_MARK)
                        out.append(parts.charAt(j));
            } else
                out.append(ch);
        }
        return out.toString().toLowerCase(Locale.ROOT);
    }

    private static String text(Resources r, int id) {
        if (id == 0)
            return "";
        try {
            final String s = r.getString(id);
            return "%s".equals(s) ? "" : s;
        } catch (Exception e) {
            return "";
        }
    }

    private void load() {
        if (mLoaded)
            return;
        mLoaded = true;
        for (Entry e : mEntries) {
            final int n = mResources.length;
            e.labels = new String[n];
            e.rest = new String[n];
            e.foldedLabel = new String[n];
            e.foldedRest = new String[n];
            for (int i = 0; i < n; i++) {
                final Resources r = mResources[i];
                String label = text(r, e.label);
                if (e.group != 0)
                    label = text(r, e.group) + " · " + label;
                final StringBuilder rest = new StringBuilder(text(r, e.desc));
                if (e.options != 0)
                    try {
                        for (String option : r.getStringArray(e.options))
                            rest.append(rest.length() > 0 ? " · " : "").append(option);
                    } catch (Exception ignored) { }
                e.labels[i] = label;
                e.rest[i] = rest.toString();
                e.foldedLabel[i] = fold(label);
                e.foldedRest[i] = fold(e.rest[i]);
            }
        }
    }

    private static boolean all(String text, String[] words) {
        for (String w : words)
            if (!text.contains(w))
                return false;
        return true;
    }

    /** The hits of a query: section headings first, then labels, then the rest, in page order. */
    public List<Hit> find(String query) {
        load();
        final List<Hit> hits = new ArrayList<>();
        final String folded = fold(query.trim());
        if (folded.isEmpty())
            return hits;
        final String[] words = folded.split("\\s+");
        for (int rank = 0; rank <= 2; rank++)
            for (Entry e : mEntries) {
                if ((rank == 0) != e.heading)
                    continue;
                String label = null, rest = null;
                for (int i = 0; i < mResources.length && label == null; i++)
                    if (all(e.foldedLabel[i], words))
                        label = e.labels[i];
                if (label == null)
                    for (int i = 0; i < mResources.length && rest == null; i++)
                        if (all(e.foldedLabel[i] + " " + e.foldedRest[i], words))
                            rest = e.rest[i].isEmpty() ? e.labels[i] : e.rest[i];
                final boolean inLabel = label != null;
                if (rank <= 1 && !inLabel || rank == 2 && (inLabel || rest == null))
                    continue;
                final Hit hit = new Hit();
                hit.entry = e;
                hit.rank = rank;
                hit.note = inLabel ? label : rest;
                hits.add(hit);
            }
        return hits;
    }
}
