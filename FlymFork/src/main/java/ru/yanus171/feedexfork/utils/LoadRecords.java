package ru.yanus171.feedexfork.utils;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ru.yanus171.feedexfork.MainApplication;

/**
 * 白い熊: what the refresh must remember to stay light — in a small database of our own, so that
 * upstream's database and its version number are left alone.
 *
 * <ul><li><b>tried</b>: articles whose full text has had its one automatic try without success. One with a
 * host is held back by that site's check and is loaded once more after the check has been passed.</li>
 * <li><b>host</b>: sites whose check has come back; background loads leave them alone.</li>
 * <li><b>feed</b>: what the server said about a feed when it was last read, to ask whether it has changed.</li></ul>
 *
 * <p>Articles are kept by address, not by number: an import numbers them anew.</p>
 */
public final class LoadRecords extends SQLiteOpenHelper {
    private static final long KEEP_MS = 400L * 24 * 3600 * 1000;
    private static LoadRecords mInstance = null;

    public static synchronized LoadRecords get() {
        if (mInstance == null)
            mInstance = new LoadRecords(MainApplication.getContext());
        return mInstance;
    }

    private LoadRecords(Context context) {
        super(context, "shiroikuma-loads.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE tried (link TEXT PRIMARY KEY, host TEXT, at INTEGER)");
        db.execSQL("CREATE TABLE host (host TEXT PRIMARY KEY, at INTEGER)");
        db.execSQL("CREATE TABLE feed (feed TEXT PRIMARY KEY, etag TEXT, modified TEXT, hash TEXT, last_update INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}

    // ---- articles ------------------------------------------------------------------------------

    public Set<String> triedLinks() {
        getWritableDatabase().delete("tried", "at < ?", new String[]{String.valueOf(System.currentTimeMillis() - KEEP_MS)});
        final Set<String> result = new HashSet<>();
        try (Cursor c = getReadableDatabase().query("tried", new String[]{"link"}, null, null, null, null, null)) {
            while (c.moveToNext())
                result.add(c.getString(0));
        }
        return result;
    }

    public boolean isTried(String link) {
        return exists("tried", "link", link);
    }

    /** @param heldByHost the site whose check stands in the way, or null */
    public void setTried(String link, String heldByHost) {
        final ContentValues v = new ContentValues();
        v.put("link", link);
        v.put("host", heldByHost);
        v.put("at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("tried", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void forget(String link) {
        if (link != null)
            getWritableDatabase().delete("tried", "link = ?", new String[]{link});
    }

    // ---- sites ---------------------------------------------------------------------------------

    public boolean isHeld(String host) {
        return exists("host", "host", host);
    }

    /** @return true when the site was not held before */
    public boolean hold(String host) {
        final ContentValues v = new ContentValues();
        v.put("host", host);
        v.put("at", System.currentTimeMillis());
        return getWritableDatabase().insertWithOnConflict("host", null, v, SQLiteDatabase.CONFLICT_IGNORE) != -1;
    }

    /** Lets the site go; returns the articles that were waiting for it, no longer counted as tried. */
    public synchronized List<String> release(String host) {
        final List<String> links = new ArrayList<>();
        final SQLiteDatabase db = getWritableDatabase();
        try (Cursor c = db.query("tried", new String[]{"link"}, "host = ?", new String[]{host}, null, null, "at DESC")) {
            while (c.moveToNext())
                links.add(c.getString(0));
        }
        db.delete("tried", "host = ?", new String[]{host});
        db.delete("host", "host = ?", new String[]{host});
        return links;
    }

    // ---- feeds ---------------------------------------------------------------------------------

    public static final class Feed {
        public String etag, modified, hash;
        /** The feed row's own mark after that reading: when it differs, the feed was reset meanwhile. */
        public long lastUpdate;
    }

    public Feed feed(String key) {
        try (Cursor c = getReadableDatabase().query("feed", new String[]{"etag", "modified", "hash", "last_update"},
                "feed = ?", new String[]{key}, null, null, null)) {
            if (!c.moveToFirst())
                return null;
            final Feed f = new Feed();
            f.etag = c.getString(0);
            f.modified = c.getString(1);
            f.hash = c.getString(2);
            f.lastUpdate = c.getLong(3);
            return f;
        }
    }

    public void setFeed(String key, Feed f) {
        final ContentValues v = new ContentValues();
        v.put("feed", key);
        v.put("etag", f.etag);
        v.put("modified", f.modified);
        v.put("hash", f.hash);
        v.put("last_update", f.lastUpdate);
        getWritableDatabase().insertWithOnConflict("feed", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    private boolean exists(String table, String column, String value) {
        try (Cursor c = getReadableDatabase().query(table, new String[]{column}, column + " = ?", new String[]{value}, null, null, null)) {
            return c.moveToFirst();
        }
    }
}
