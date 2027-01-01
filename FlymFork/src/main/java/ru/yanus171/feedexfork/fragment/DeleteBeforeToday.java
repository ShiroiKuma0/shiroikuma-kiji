package ru.yanus171.feedexfork.fragment;

import static ru.yanus171.feedexfork.Constants.DB_AND;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.text.TextUtils;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.adapter.DrawerAdapter;
import ru.yanus171.feedexfork.provider.FeedData.EntryColumns;
import ru.yanus171.feedexfork.provider.FeedData.FeedColumns;
import ru.yanus171.feedexfork.provider.FeedDataContentProvider;
import ru.yanus171.feedexfork.service.FetcherService;
import ru.yanus171.feedexfork.sk.SkLists;
import ru.yanus171.feedexfork.sk.SkTabs;
import ru.yanus171.feedexfork.utils.EntryUrlVoc;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.Theme;

/**
 * 白い熊: deletes the articles of one feed or one group from before today, read or not, whatever keep
 * time the feeds have. Starred articles and those open in a tab stay. It asks first, and says which
 * feeds the articles come from and how long each keeps its own: a feed's own keep time is what the
 * general clean-up obeys, so “Forever” there is why old articles pile up.
 *
 * <p>Only for the addresses of a feed or a group: a delete on the address of all articles also clears
 * the waiting downloads (FeedDataContentProvider.delete).</p>
 */
final class DeleteBeforeToday {
    private DeleteBeforeToday() {}

    static boolean isFor(Uri uri) {
        if (uri == null)
            return false;
        final int match = FeedDataContentProvider.URI_MATCHER.match(uri);
        return match == FeedDataContentProvider.URI_ENTRIES_FOR_FEED || match == FeedDataContentProvider.URI_ENTRIES_FOR_GROUP;
    }

    static void ask(Activity activity, Uri uri) {
        if (!isFor(uri))
            return;
        final Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);
        final String before = EntryColumns.DATE + "<" + today.getTimeInMillis() + DB_AND + EntryColumns.WHERE_NOT_FAVORITE;
        final ContentResolver cr = activity.getApplicationContext().getContentResolver();
        new Thread(() -> {
            final Map<Long, Integer> byFeed = new HashMap<>();
            int all = 0;
            try (Cursor c = cr.query(uri, new String[]{EntryColumns.FEED_ID}, before + notOpen(), null, null)) {
                while (c != null && c.moveToNext()) {
                    final Integer n = byFeed.get(c.getLong(0));
                    byFeed.put(c.getLong(0), n == null ? 1 : n + 1);
                    all++;
                }
            }
            final List<Long> feeds = new ArrayList<>(byFeed.keySet());
            java.util.Collections.sort(feeds, (a, b) -> byFeed.get(b) - byFeed.get(a));
            final StringBuilder lines = new StringBuilder();
            for (long id : feeds.subList(0, Math.min(8, feeds.size())))
                lines.append('\n').append(line(activity, cr, id, byFeed.get(id)));
            final int count = all;
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed())
                    return;
                final AlertDialog.Builder b = new AlertDialog.Builder(activity).setTitle(R.string.sk_delete_before_today);
                if (count == 0)
                    b.setMessage(R.string.sk_delete_before_today_none).setPositiveButton(android.R.string.ok, null);
                else
                    b.setMessage(activity.getString(R.string.sk_delete_before_today_ask, count) + "\n" + lines)
                            .setPositiveButton(R.string.context_menu_delete, (d, w) -> delete(cr, uri, before))
                            .setNegativeButton(android.R.string.cancel, null);
                final AlertDialog dialog = b.create();
                dialog.show();
                Theme.TintDialog(dialog);
            });
        }).start();
    }

    private static String notOpen() {
        final Set<Long> open = SkTabs.entryIds();
        return open.isEmpty() ? "" : DB_AND + EntryColumns.TABLE_NAME + "." + EntryColumns._ID + " NOT IN (" + TextUtils.join(",", open) + ")";
    }

    private static String line(Activity activity, ContentResolver cr, long feed, int count) {
        String name = "", keep = PrefUtils.getString(PrefUtils.KEEP_TIME, "4");
        try (Cursor c = cr.query(FeedColumns.CONTENT_URI(feed), new String[]{FeedColumns.NAME, FeedColumns.OPTIONS}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                name = c.getString(0);
                if (!c.isNull(1) && !c.getString(1).isEmpty())
                    keep = new JSONObject(c.getString(1)).optString(FetcherService.CUSTOM_KEEP_TIME, keep);
            }
        } catch (org.json.JSONException ignored) { }
        final String[] values = activity.getResources().getStringArray(R.array.settings_keep_time_values);
        final String[] names = activity.getResources().getStringArray(R.array.settings_keep_times);
        for (int i = 0; i < values.length; i++)
            try {
                if (Double.parseDouble(values[i]) == Double.parseDouble(keep)) {
                    keep = names[i];
                    break;
                }
            } catch (NumberFormatException ignored) { }
        return activity.getString(R.string.sk_delete_before_today_feed, name, count, keep);
    }

    private static void delete(ContentResolver cr, Uri uri, String before) {
        new Thread(() -> {
            cr.delete(uri, before + notOpen(), null);
            EntryUrlVoc.INSTANCE.reinit(true);
            SkLists.refresh();
        }).start();
    }
}
