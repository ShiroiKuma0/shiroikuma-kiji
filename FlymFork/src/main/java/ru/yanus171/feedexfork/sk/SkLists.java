package ru.yanus171.feedexfork.sk;

import static ru.yanus171.feedexfork.Constants.DB_IS_NOT_NULL;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import ru.yanus171.feedexfork.MainApplication;
import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.provider.FeedData;
import ru.yanus171.feedexfork.provider.FeedData.EntryColumns;
import ru.yanus171.feedexfork.provider.FeedData.FeedColumns;
import ru.yanus171.feedexfork.service.FetcherService;
import ru.yanus171.feedexfork.utils.FeedInactive;
import ru.yanus171.feedexfork.utils.GroupHidden;
import ru.yanus171.feedexfork.utils.PrefUtils;

/**
 * 白い熊: the lists an article can be found in, each known by one address: the fixed ones (Unread,
 * All, Starred …), the groups and feeds, and the labels, whose address is that of All with the label
 * behind a "#". The side bar and the tabs of both screens read them and their counts from here.
 */
public final class SkLists {
    private SkLists() {}

    public interface Listener { void onListsChanged(); }

    /** A group or a feed. */
    public static final class Feed {
        public long id, group;
        public boolean isGroup, inactive;
        public String title, icon;
        public int unread;
        public String uri() {
            return (isGroup ? EntryColumns.ENTRIES_FOR_GROUP_CONTENT_URI(id) : EntryColumns.ENTRIES_FOR_FEED_CONTENT_URI(id)).toString();
        }
    }

    public static final class Fixed {
        public final String uri;
        public final int title, icon;
        public final SkRole role;
        final String countKey;
        Fixed(Uri uri, int title, int icon, SkRole role, String countKey) {
            this.uri = uri.toString();
            this.title = title;
            this.icon = icon;
            this.role = role;
            this.countKey = countKey;
        }
    }

    public static List<Fixed> fixed() {
        final List<Fixed> out = new ArrayList<>();
        out.add(new Fixed(EntryColumns.UNREAD_ENTRIES_CONTENT_URI, R.string.unread_entries, R.drawable.cup_new_unread, SkRole.MENU_CONTACT, "AllUnreadNumber"));
        out.add(new Fixed(EntryColumns.CONTENT_URI, R.string.all_entries, R.drawable.cup_new_pot, SkRole.MENU_VIEW, "AllNumber"));
        out.add(new Fixed(EntryColumns.FAVORITES_CONTENT_URI, R.string.favorites, R.drawable.star_yellow, SkRole.MENU_VIEW, "FavoritesUnreadNumber"));
        out.add(new Fixed(EntryColumns.LAST_READ_CONTENT_URI, R.string.last_read, R.drawable.clock_green_filled, SkRole.MENU_CONNECT, "LastReadUnreadNumber"));
        out.add(new Fixed(EntryColumns.ENTRIES_FOR_FEED_CONTENT_URI(FetcherService.GetExtrenalLinkFeedID()), R.string.externalLinks, R.drawable.download_gray, SkRole.MENU_SHARE, "ExternalUnreadNumber"));
        return out;
    }

    // ---- labels ----------------------------------------------------------------------------------

    public static String labelUri(long label) { return EntryColumns.CONTENT_URI + "#label=" + label; }
    public static String childLabelUri(long parent, long child) { return EntryColumns.CONTENT_URI + "#child=" + parent + "," + child; }
    public static String allLabelsUri() { return EntryColumns.CONTENT_URI + "#labels"; }

    // ---- groups and feeds ------------------------------------------------------------------------

    private static volatile List<Feed> mFeeds = Collections.emptyList();
    private static volatile Map<String, Integer> mUnread = Collections.emptyMap();
    private static final List<Listener> mListeners = new CopyOnWriteArrayList<>();
    private static final Handler mMain = new Handler(Looper.getMainLooper());
    private static final ExecutorService mReader = Executors.newSingleThreadExecutor();
    private static final AtomicBoolean mWaiting = new AtomicBoolean();

    /** In the order of the Feeds screen: each group before its feeds. */
    public static List<Feed> feeds() { return mFeeds; }

    /** Reads the groups and feeds again, soon; many calls in a row make one. */
    public static void refresh() {
        if (mWaiting.compareAndSet(false, true))
            mMain.postDelayed(() -> mReader.execute(() -> {
                mWaiting.set(false);
                try {
                    read();
                } catch (Exception e) {
                    SkDiag.article("groups not read: " + e);
                    return;
                }
                mMain.post(() -> {
                    for (Listener l : mListeners)
                        l.onListsChanged();
                });
            }), PrefUtils.getBoolean(PrefUtils.IS_REFRESHING, false) ? 3000 : 300);
    }

    private static void read() {
        final List<Feed> list = new ArrayList<>();
        final Map<Long, Integer> sums = new HashMap<>();
        // Counted in the articles themselves. The drawer's stored numbers are recounted only for groups
        // unfolded in the drawer; a folded group kept its numbers through every clean-up.
        final Map<Long, Integer> unreadOf = new HashMap<>();
        try (Cursor c = MainApplication.getContext().getContentResolver().query(EntryColumns.CONTENT_URI,
                new String[]{EntryColumns._ID, EntryColumns.FEED_ID}, EntryColumns.WHERE_UNREAD, null, null)) {
            while (c != null && c.moveToNext()) {
                if (ru.yanus171.feedexfork.adapter.EntriesCursorAdapter.isWaitingAsRead(c.getLong(0)))
                    continue;
                final Integer n = unreadOf.get(c.getLong(1));
                unreadOf.put(c.getLong(1), n == null ? 1 : n + 1);
            }
        }
        try (Cursor c = MainApplication.getContext().getContentResolver().query(FeedColumns.GROUPED_FEEDS_CONTENT_URI,
                new String[]{FeedColumns._ID, FeedColumns.GROUP_ID, FeedColumns.IS_GROUP, FeedColumns.NAME, FeedColumns.URL, FeedColumns.ICON_URL, FeedColumns.OPTIONS},
                FeedColumns._ID + DB_IS_NOT_NULL + FeedData.getWhereNotExternal() + GroupHidden.WHERE_NOT_HIDDEN, null, null)) {
            while (c != null && c.moveToNext()) {
                final Feed f = new Feed();
                f.id = c.getLong(0);
                f.group = c.isNull(1) ? 0 : c.getLong(1);
                f.isGroup = c.getInt(2) == 1;
                f.title = c.isNull(3) ? c.getString(4) : c.getString(3);
                f.icon = c.getString(5);
                f.inactive = !f.isGroup && !c.isNull(6) && FeedInactive.isOn(c.getString(6));
                if (f.title == null)
                    f.title = "";
                if (!f.isGroup) {
                    f.unread = unreadOf.containsKey(f.id) ? unreadOf.get(f.id) : 0;
                    final Integer sum = sums.get(f.group);
                    sums.put(f.group, (sum == null ? 0 : sum) + f.unread);
                }
                list.add(f);
            }
        }
        final Map<String, Integer> unread = new HashMap<>();
        for (Feed f : list) {
            if (f.isGroup)
                f.unread = sums.containsKey(f.id) ? sums.get(f.id) : 0;
            unread.put(f.uri(), f.unread);
        }
        for (Fixed f : fixed())
            unread.put(f.uri, PrefUtils.getInt(f.countKey, 0));
        mFeeds = list;
        mUnread = unread;
    }

    /** The number behind a list's name; "" when there is none. */
    public static String count(String uri) {
        final Integer n = mUnread.get(uri);
        return n == null || n == 0 ? "" : String.valueOf(n);
    }

    static boolean isCountKey(String key) {
        return key != null && (key.startsWith("FeedUnreadArticleCountVoc_") || key.endsWith("UnreadNumber")
                || key.equals("AllNumber") || key.startsWith("LabelEntriesUnreadCount_") || key.startsWith("label_group"));
    }

    /** The group or feed a list belongs to, for its editor; 0 when it has none. */
    public static long feedId(String uri) {
        for (Feed f : mFeeds)
            if (f.uri().equals(uri))
                return f.id;
        return 0;
    }

    /** How the list of a feed is shown: its article texts in the list, its options. */
    public static boolean showsText(Context c, String uri, JSONObject[] options) {
        options[0] = new JSONObject();
        final List<String> path = Uri.parse(uri).getPathSegments();
        if (path.size() != 3)
            return false;
        try (Cursor cur = c.getContentResolver().query(FeedColumns.CONTENT_URI(path.get(1)),
                new String[]{FeedColumns.SHOW_TEXT_IN_ENTRY_LIST, FeedColumns.OPTIONS}, null, null, null)) {
            if (cur == null || !cur.moveToFirst())
                return false;
            if (!cur.isNull(1) && !cur.getString(1).isEmpty())
                options[0] = new JSONObject(cur.getString(1));
            return cur.getInt(0) == 1;
        } catch (Exception e) {
            return false;
        }
    }

    public static void addListener(Listener l) { if (!mListeners.contains(l)) mListeners.add(l); }
    public static void removeListener(Listener l) { mListeners.remove(l); }
}
