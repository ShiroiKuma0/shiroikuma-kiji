package ru.yanus171.feedexfork.sk;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ru.yanus171.feedexfork.utils.PrefUtils;

/**
 * 白い熊: the open tabs — the list, lists kept as tabs of their own, and every open article: the
 * reading queue. It is one string in the app's own preferences, so it outlives closing the app, an
 * update and a restart, and travels in the export. Every change is written at once.
 *
 * <p>An article is kept by number and by address: an import numbers the articles anew. Its place in
 * the text is kept by the article itself (its row in the database).</p>
 */
public final class SkTabs {
    private SkTabs() {}

    public static final String KEY = "sk_open_tabs";
    private static final String KEY_ACTIVE = "sk_open_tab_active";
    /** The list that is always there: Back from an article leads to a list in any case (see close). */
    public static final String MAIN = "main";

    public interface Listener { void onTabsChanged(); }

    public static final class Tab {
        public String key;
        /** An article's number and address; 0 and "" for a list. An article whose number is not
         *  known (any more) has 0 and is opened by its address. */
        public long entry;
        public String link = "";
        public String title = "";
        /** The address of the list: the list itself, or the one the article was opened from. */
        public String uri = "";
        /** How this list is shown: see "each list its own look". Null: not shown yet. */
        JSONObject view = null;
        /** Where this list was left: the articles then on screen. Null: not left yet. */
        JSONObject place = null;
        /** Kept at the front. */
        public boolean kept;

        Tab(String key) { this.key = key; }
        public boolean isArticle() { return key.startsWith("a"); }
        public boolean isMain() { return MAIN.equals(key); }

        private JSONObject json() throws JSONException {
            return new JSONObject().put("k", key).put("e", entry).put("l", link)
                    .put("t", title).put("u", uri).put("f", kept).put("v", view).put("p", place);
        }
        private static Tab of(JSONObject o) {
            final Tab t = new Tab(o.optString("k"));
            t.entry = o.optLong("e");
            t.link = o.optString("l");
            t.title = o.optString("t");
            t.uri = o.optString("u");
            t.kept = o.optBoolean("f");
            t.view = o.optJSONObject("v");
            t.place = o.optJSONObject("p");
            return t;
        }
    }

    private static List<Tab> mTabs = null;
    private static final String KEY_LIST = "sk_open_tab_list";
    private static String mActive = MAIN;
    /** The list shown last: Back from an article goes there. */
    private static String mList = MAIN;
    private static final List<Listener> mListeners = new CopyOnWriteArrayList<>();
    private static final Handler mMain = new Handler(Looper.getMainLooper());
    private static final ExecutorService mWriter = Executors.newSingleThreadExecutor();

    // ---- reading -------------------------------------------------------------------------------

    private static List<Tab> tabs() {
        if (mTabs != null)
            return mTabs;
        final List<Tab> list = new ArrayList<>();
        try {
            final JSONArray a = new JSONArray(PrefUtils.getString(KEY, "[]"));
            for (int i = 0; i < a.length(); i++) {
                final Tab t = Tab.of(a.getJSONObject(i));
                if (!t.key.isEmpty())
                    list.add(t);
            }
        } catch (JSONException e) {
            // An unreadable list is not thrown away: it stays under another key.
            PrefUtils.putString(KEY + "_unreadable", PrefUtils.getString(KEY, ""));
            SkDiag.article("open tabs unreadable: " + e.getMessage());
        }
        if (find(list, MAIN) == null)
            list.add(0, new Tab(MAIN));
        mTabs = list;
        mActive = PrefUtils.getString(KEY_ACTIVE, MAIN);
        if (find(list, mActive) == null)
            mActive = MAIN;
        mList = PrefUtils.getString(KEY_LIST, MAIN);
        return mTabs;
    }

    private static Tab find(List<Tab> list, String key) {
        for (Tab t : list)
            if (t.key.equals(key))
                return t;
        return null;
    }

    public static synchronized List<Tab> all() { return new ArrayList<>(tabs()); }

    public static synchronized Tab get(String key) { return find(tabs(), key); }

    public static synchronized Tab main() { return find(tabs(), MAIN); }

    public static synchronized Tab active() {
        final Tab t = find(tabs(), mActive);
        return t == null ? main() : t;
    }

    public static synchronized Tab lastList() {
        final Tab t = find(tabs(), mList);
        return t == null || t.isArticle() ? main() : t;
    }

    public static synchronized Tab article(long entry) {
        for (Tab t : tabs())
            if (entry != 0 && t.entry == entry)
                return t;
        return null;
    }

    public static synchronized List<Tab> articles() {
        final List<Tab> out = new ArrayList<>();
        for (Tab t : tabs())
            if (t.isArticle())
                out.add(t);
        return out;
    }

    /** The numbers of the open articles: the clean-up leaves them and their pictures alone. */
    public static synchronized Set<Long> entryIds() {
        final Set<Long> out = new HashSet<>();
        for (Tab t : tabs())
            if (t.isArticle())
                out.add(t.entry);
        return out;
    }

    public static synchronized Set<String> links() {
        final Set<String> out = new HashSet<>();
        for (Tab t : tabs())
            if (t.isArticle() && !t.link.isEmpty())
                out.add(t.link);
        return out;
    }

    // ---- changing ------------------------------------------------------------------------------

    /**
     * Opens an article, or finds the tab it is open in. A new tab goes behind the last article.
     * @param show false: the tab waits behind, the screen stays as it is
     */
    public static synchronized Tab openArticle(long entry, String link, String title, String listUri, boolean show) {
        Tab t = article(entry);
        if (t == null && link != null && !link.isEmpty())
            for (Tab other : tabs())
                if (other.isArticle() && other.link.equals(link) && other.entry != entry) {
                    // The same article under another number: loaded anew, or after an import.
                    t = other;
                    if (mActive.equals(t.key))
                        mActive = "a" + entry;
                    t.key = "a" + entry;
                    t.entry = entry;
                    break;
                }
        if (t == null) {
            t = new Tab("a" + entry);
            t.entry = entry;
            tabs().add(t);
        }
        if (link != null && !link.isEmpty())
            t.link = link;
        if (title != null && !title.isEmpty())
            t.title = title;
        if (listUri != null && !listUri.isEmpty())
            t.uri = listUri;
        if (show)
            mActive = t.key;
        changed();
        return t;
    }

    /** Shows a list: in the tab it is open in, else in a new one to the right of the shown tab. */
    public static synchronized Tab openList(String uri, String title) {
        Tab t = null;
        for (Tab other : tabs())
            if (!other.isArticle() && other.uri.equals(uri))
                t = other;
        if (t == null && main().uri.isEmpty())
            t = main(); // the very first list
        if (t == null) {
            t = new Tab("l" + Long.toString(System.currentTimeMillis(), 36));
            tabs().add(tabs().indexOf(active()) + 1, t);
        }
        t.uri = uri;
        if (title != null && !title.isEmpty())
            t.title = title;
        mActive = t.key;
        changed();
        return t;
    }

    public static synchronized void setTitle(long entry, String title, String link) {
        final Tab t = article(entry);
        if (t == null || title == null || title.isEmpty() || t.title.equals(title) && t.link.equals(link))
            return;
        t.title = title;
        if (link != null && !link.isEmpty())
            t.link = link;
        changed();
    }

    // ---- each list its own look ----------------------------------------------------------------

    // Filters, sorting, grid and font live in the app's preferences, where the whole app reads them.
    // They are those of the list on screen, whose address is KEY_VIEW; going to another list puts
    // them away with the one and takes out those of the other.
    private static final String KEY_VIEW = "sk_open_tab_view";
    private static final String CLOSED = "-";
    private static final String NEW_TAB_UNREAD = "sk_new_tab_unread";
    public static final String VIEW_LABELS = "sk_open_view_labels", VIEW_SEARCH = "sk_open_view_search";
    /** A new tab begins without these; the rest of its look it takes from the list shown before. */
    private static final List<String> FILTERS = java.util.Arrays.asList("STATE_SHOW_UNREAD", "STATE_SHOW_READ",
            PrefUtils.DISPLAY_OLDEST_FIRST, VIEW_LABELS, VIEW_SEARCH, "fl_articles.shown");
    private static final List<String> LOOK = java.util.Arrays.asList("font_family_title", PrefUtils.SHOW_ARTICLE_URL,
            PrefUtils.SHOW_ARTICLE_TEXT_PREVIEW, PrefUtils.SHOW_ARTICLE_TEXT, PrefUtils.SHOW_ARTICLE_BIG_IMAGE, PrefUtils.SHOW_ARTICLE_CATEGORY);
    private static boolean mViewKept = false;

    private static android.content.SharedPreferences prefs() {
        return android.preference.PreferenceManager.getDefaultSharedPreferences(ru.yanus171.feedexfork.MainApplication.getContext());
    }

    private static boolean isOfView(String key) { return key.startsWith("list_grid_") || LOOK.contains(key) || FILTERS.contains(key); }

    private static JSONObject viewNow() {
        final JSONObject o = new JSONObject();
        for (java.util.Map.Entry<String, ?> e : prefs().getAll().entrySet())
            if (isOfView(e.getKey()))
                try {
                    o.put(e.getKey(), e.getValue());
                } catch (JSONException ignored) { }
        return o;
    }

    private static Tab list(String uri) {
        for (Tab t : tabs())
            if (!t.isArticle() && t.uri.equals(uri))
                return t;
        return null;
    }

    /** Before the list of this address is shown. Its tab is there already. */
    public static synchronized void showView(String uri) {
        final String owner = PrefUtils.getString(KEY_VIEW, "");
        if (owner.equals(uri))
            return;
        final Tab before = list(owner), t = list(uri);
        if (before != null && !owner.isEmpty())
            before.view = viewNow();
        final android.content.SharedPreferences.Editor e = prefs().edit().putString(KEY_VIEW, uri);
        if (t != null && t.view != null) {
            for (String key : prefs().getAll().keySet())
                if (isOfView(key) && !t.view.has(key))
                    e.remove(key);
            for (java.util.Iterator<String> i = t.view.keys(); i.hasNext(); ) {
                final String key = i.next();
                final Object v = t.view.opt(key);
                if (v instanceof Boolean)
                    e.putBoolean(key, (Boolean) v);
                else if (v instanceof Integer)
                    e.putInt(key, (Integer) v);
                else if (v instanceof String)
                    e.putString(key, (String) v);
            }
        } else if (!owner.isEmpty())
            for (String key : FILTERS)
                e.remove(key);
        // A new tab shows the unread articles only; "Last read" would be empty with that, and Starred is always whole (白い熊, 2026-12-30).
        if ((t == null || t.view == null) && PrefUtils.getBoolean(NEW_TAB_UNREAD, true)
                && !uri.equals(ru.yanus171.feedexfork.provider.FeedData.EntryColumns.LAST_READ_CONTENT_URI.toString())
                && !uri.equals(ru.yanus171.feedexfork.provider.FeedData.EntryColumns.FAVORITES_CONTENT_URI.toString()))
            e.putBoolean("STATE_SHOW_UNREAD", true).remove("STATE_SHOW_READ");
        e.apply();
        changed();
    }

    /** Where the list on screen was left the last time, or null. */
    public static synchronized JSONObject place() {
        final Tab t = list(PrefUtils.getString(KEY_VIEW, ""));
        return t == null ? null : t.place;
    }

    /** Before the list on screen gives way to another, or the app leaves the screen. */
    public static synchronized void keepPlace(JSONObject place) {
        final Tab t = list(PrefUtils.getString(KEY_VIEW, ""));
        if (t == null)
            return;
        t.place = place;
        changed();
    }

    /** The lists leave the screen. What changes until they are back was changed in the settings. */
    public static synchronized void keepView() {
        final Tab t = list(PrefUtils.getString(KEY_VIEW, ""));
        if (t == null)
            return;
        t.view = viewNow();
        mViewKept = true;
        changed();
    }

    /** The lists are back: what was changed in the settings meanwhile holds for every tab. */
    public static synchronized void spreadSettings() {
        final Tab shown = list(PrefUtils.getString(KEY_VIEW, ""));
        if (!mViewKept || shown == null || shown.view == null)
            return;
        mViewKept = false;
        final JSONObject now = viewNow();
        final Set<String> keys = new HashSet<>();
        for (java.util.Iterator<String> i = now.keys(); i.hasNext(); )
            keys.add(i.next());
        for (java.util.Iterator<String> i = shown.view.keys(); i.hasNext(); )
            keys.add(i.next());
        boolean any = false;
        for (String key : keys) {
            if (String.valueOf(now.opt(key)).equals(String.valueOf(shown.view.opt(key))))
                continue;
            any = true;
            for (Tab t : tabs())
                if (t.view != null && t != shown)
                    try {
                        t.view.put(key, now.opt(key)); // null takes it out
                    } catch (JSONException ignored) { }
        }
        shown.view = now;
        if (any)
            changed();
    }

    public static synchronized void activate(String key) {
        if (find(tabs(), key) == null || mActive.equals(key))
            return;
        mActive = key;
        changed();
    }

    /**
     * Closes a tab. When it was the one shown, an article gives way to the list shown last, where it
     * was opened from, as with Back (白い熊, 2026-12-31); a list to its right neighbour, else its left one. There
     * is always one list left to go back to: closing the main list makes the nearest other list the
     * main one, and the last list of all turns into the unread articles.
     */
    public static synchronized Tab close(String key) {
        final Tab t = find(tabs(), key);
        if (t == null)
            return active();
        if (!t.isArticle() && t.uri.equals(PrefUtils.getString(KEY_VIEW, "")))
            PrefUtils.putString(KEY_VIEW, CLOSED); // opened again it begins anew
        if (t.isMain()) {
            final int from = tabs().indexOf(t);
            Tab heir = null;
            for (int i = from + 1; i < tabs().size() && heir == null; i++)
                if (!tabs().get(i).isArticle())
                    heir = tabs().get(i);
            for (int i = from - 1; i >= 0 && heir == null; i--)
                if (!tabs().get(i).isArticle())
                    heir = tabs().get(i);
            if (heir == null) {
                t.view = t.place = null;
                t.uri = ru.yanus171.feedexfork.provider.FeedData.EntryColumns.UNREAD_ENTRIES_CONTENT_URI.toString();
                t.title = ru.yanus171.feedexfork.MainApplication.getContext().getString(ru.yanus171.feedexfork.R.string.unread_entries);
            } else {
                tabs().remove(t);
                if (mActive.equals(heir.key))
                    mActive = MAIN;
                if (mList.equals(heir.key))
                    mList = MAIN;
                heir.key = MAIN;
            }
            changed();
            return active();
        }
        final int at = tabs().indexOf(t);
        tabs().remove(t);
        if (mActive.equals(key)) {
            Tab next = null;
            if (t.isArticle())
                next = lastList();
            else if (at < tabs().size() && !tabs().get(at).isArticle())
                next = tabs().get(at);
            else if (at > 0)
                next = tabs().get(at - 1);
            mActive = next == null ? lastList().key : next.key;
        }
        changed();
        return active();
    }

    /** A deleted article takes its tab with it. */
    public static synchronized void closeEntry(long entry) {
        final Tab t = article(entry);
        if (t != null)
            close(t.key);
    }

    public static synchronized void closeArticles(Set<Long> entries) {
        boolean any = false;
        for (Tab t : all())
            if (t.isArticle() && !t.kept && entries.contains(t.entry)) {
                tabs().remove(t);
                any = true;
            }
        if (!any)
            return;
        if (find(tabs(), mActive) == null)
            mActive = lastList().key;
        changed();
    }

    public static synchronized void setKept(String key, boolean kept) {
        final Tab t = find(tabs(), key);
        if (t == null || t.isMain())
            return;
        t.kept = kept;
        if (kept) {
            tabs().remove(t);
            int at = 0;
            while (at < tabs().size() && (!tabs().get(at).isArticle() || tabs().get(at).kept))
                at++;
            tabs().add(at, t);
        }
        changed();
    }

    /** The order after a drag. A tab the bar did not know yet keeps its place at the end. */
    public static synchronized void setOrder(List<String> keys) {
        final List<Tab> out = new ArrayList<>();
        for (String k : keys) {
            final Tab t = find(tabs(), k);
            if (t != null && !out.contains(t))
                out.add(t);
        }
        for (Tab t : tabs())
            if (!out.contains(t))
                out.add(t);
        mTabs = out;
        changed();
    }

    /** The open article next to the one shown, in the order of the bar; null at the end. */
    public static synchronized Tab neighbour(String key, int step) {
        final List<Tab> list = articles();
        for (int i = 0; i < list.size(); i++)
            if (list.get(i).key.equals(key))
                return i + step >= 0 && i + step < list.size() ? list.get(i + step) : null;
        return null;
    }

    /** After an import, off the main thread: another list of tabs, and the articles are numbered anew. */
    public static synchronized void reload() {
        mTabs = null;
        mViewKept = false;
        final List<Tab> list = tabs();
        for (Tab t : list) {
            if (!t.isArticle() || t.link.isEmpty())
                continue;
            long entry = 0;
            try (android.database.Cursor c = ru.yanus171.feedexfork.MainApplication.getContext().getContentResolver().query(
                    ru.yanus171.feedexfork.provider.FeedData.EntryColumns.CONTENT_URI,
                    ru.yanus171.feedexfork.provider.FeedData.EntryColumns.PROJECTION_ID,
                    ru.yanus171.feedexfork.provider.FeedData.EntryColumns.LINK + "=?", new String[]{t.link}, null)) {
                if (c != null && c.moveToFirst())
                    entry = c.getLong(0);
            }
            if (entry == t.entry && entry != 0)
                continue;
            final String key = entry != 0 ? "a" + entry : "a_" + Integer.toHexString(t.link.hashCode());
            if (mActive.equals(t.key))
                mActive = key;
            t.key = key;
            t.entry = entry;
        }
        changed();
    }

    // ---- writing and telling -------------------------------------------------------------------

    private static void changed() {
        final Tab now = find(tabs(), mActive);
        if (now != null && !now.isArticle())
            mList = mActive;
        final JSONArray a = new JSONArray();
        try {
            for (Tab t : tabs())
                a.put(t.json());
        } catch (JSONException e) {
            SkDiag.article("open tabs not written: " + e.getMessage());
            return;
        }
        final String text = a.toString(), active = mActive, shownList = mList;
        // Written through to the disk, in order and off the main thread: a killed app loses nothing.
        mWriter.execute(() -> android.preference.PreferenceManager
                .getDefaultSharedPreferences(ru.yanus171.feedexfork.MainApplication.getContext())
                .edit().putString(KEY, text).putString(KEY_ACTIVE, active).putString(KEY_LIST, shownList).commit());
        tell();
    }

    private static void tell() {
        mMain.post(() -> {
            for (Listener l : mListeners)
                l.onTabsChanged();
        });
    }

    public static void addListener(Listener l) { if (!mListeners.contains(l)) mListeners.add(l); }
    public static void removeListener(Listener l) { mListeners.remove(l); }
}
