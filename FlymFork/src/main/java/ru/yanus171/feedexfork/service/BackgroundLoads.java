package ru.yanus171.feedexfork.service;

import static android.provider.BaseColumns._ID;
import static ru.yanus171.feedexfork.MainApplication.getContext;
import static ru.yanus171.feedexfork.service.FetcherService.Status;
import static ru.yanus171.feedexfork.service.LongOper.isCancelRefresh;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.SystemClock;

import java.io.IOException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import ru.yanus171.feedexfork.Constants;
import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.activity.SiteCheckActivity;
import ru.yanus171.feedexfork.parser.FeedFilters;
import ru.yanus171.feedexfork.provider.FeedData.EntryColumns;
import ru.yanus171.feedexfork.provider.FeedData.TaskColumns;
import ru.yanus171.feedexfork.sk.SkDiag;
import ru.yanus171.feedexfork.utils.ArticleTextExtractor;
import ru.yanus171.feedexfork.utils.EntryUrlVoc;
import ru.yanus171.feedexfork.utils.FileUtils;
import ru.yanus171.feedexfork.utils.LoadRecords;
import ru.yanus171.feedexfork.utils.WebViewPageLoader;

/**
 * 白い熊: the full texts a refresh loads by itself. One queue, one entry per article, one try each.
 *
 * <p>A plain request comes first, several at a time. A page that needs a browser waits for the second
 * round: one invisible page at a time, a few per refresh, the rest at the next one. What fails is not tried
 * again by itself, only when the article is opened. Two things are no try: a lost connection, and a refresh
 * that was stopped. When a site's check comes back, the site is left alone, one notice asks for the check,
 * and the articles that wait for it are loaded once it is passed.</p>
 */
public final class BackgroundLoads {
    /** For {@link EntryMobilizer}: the page needs a browser, and this is not the time for one. */
    static final class NeedsPageException extends IOException {
        NeedsPageException(String url) { super("needs a browser: " + WebViewPageLoader.host(url)); }
    }

    enum Mode { PLAIN, PAGE }
    /** How the load on this thread fetches; a background load outside the queue is PLAIN. */
    private static final ThreadLocal<Mode> mMode = new ThreadLocal<>();

    // In the task's attempt column: the plain request has been made, a browser is needed.
    private static final int NEEDS_PAGE = 100;
    private static final int PAGES_PER_REFRESH = 3;
    // After a check passed by hand the waiting articles are fetched while the pass holds.
    private static final int PAGES_AFTER_CHECK = 20;
    // Every load has time limits of its own, well below this one.
    private static final long LAST_RESORT_MS = 120 * 1000;

    private static volatile boolean mIsAfterCheck = false;

    private enum Outcome { LOADED, FAILED, NEEDS_PAGE, HELD, LATER, GONE }

    private static final class Task {
        final long id, entryId;
        final boolean needsPage;
        Task(long id, long entryId, boolean needsPage) {
            this.id = id;
            this.entryId = entryId;
            this.needsPage = needsPage;
        }
    }

    private BackgroundLoads() {}

    static boolean isPage() {
        return mMode.get() == Mode.PAGE;
    }

    // ---- the queue -----------------------------------------------------------------------------

    /** Puts articles that have never been tried into the queue, each once. */
    static void add(List<Long> entryIds, List<String> links) {
        final Set<String> tried = LoadRecords.get().triedLinks();
        final Set<Long> known = new HashSet<>();
        for (Task task : tasks())
            known.add(task.entryId);
        final List<ContentValues> values = new ArrayList<>();
        for (int i = 0; i < entryIds.size(); i++)
            if (!tried.contains(links.get(i)) && known.add(entryIds.get(i))) {
                final ContentValues v = new ContentValues();
                v.put(TaskColumns.ENTRY_ID, entryIds.get(i));
                values.add(v);
            }
        if (!values.isEmpty())
            resolver().bulkInsert(TaskColumns.CONTENT_URI, values.toArray(new ContentValues[0]));
    }

    /** The queue, without the doubles that older versions left in it. */
    private static synchronized List<Task> tasks() {
        final List<Task> result = new ArrayList<>();
        final List<Long> doubles = new ArrayList<>();
        final Set<Long> seen = new HashSet<>();
        try (Cursor c = resolver().query(TaskColumns.CONTENT_URI, new String[]{_ID, TaskColumns.ENTRY_ID, TaskColumns.NUMBER_ATTEMPT},
                TaskColumns.IMG_URL_TO_DL + Constants.DB_IS_NULL, null, null)) {
            while (c != null && c.moveToNext())
                if (seen.add(c.getLong(1)))
                    result.add(new Task(c.getLong(0), c.getLong(1), !c.isNull(2) && c.getInt(2) == NEEDS_PAGE));
                else
                    doubles.add(c.getLong(0));
        }
        for (Long id : doubles)
            remove(id);
        return result;
    }

    private static void remove(long taskId) {
        resolver().delete(TaskColumns.CONTENT_URI(taskId), null, null);
    }

    /** Loads what is in the queue; called by the refresh, one at a time. */
    static void run(ExecutorService executor, String statusText, int status) {
        final int maxPages = mIsAfterCheck ? PAGES_AFTER_CHECK : PAGES_PER_REFRESH;
        mIsAfterCheck = false;
        final List<Task> tasks = tasks();
        if (tasks.isEmpty())
            return;
        if (isOffline(null)) {
            SkDiag.loads("queue " + tasks.size() + ", no connection, nothing loaded");
            return;
        }
        final long start = SystemClock.elapsedRealtime();
        final int[] count = new int[Outcome.values().length];

        final List<Task> plain = new ArrayList<>(), pages = new ArrayList<>();
        for (Task task : tasks)
            (task.needsPage ? pages : plain).add(task);

        final List<Future<Outcome>> futures = new ArrayList<>();
        for (Task task : plain)
            futures.add(executor.submit(() -> load(task, Mode.PLAIN)));
        for (int i = 0; i < futures.size(); i++) {
            Outcome outcome = Outcome.FAILED;
            try {
                outcome = futures.get(i).get(LAST_RESORT_MS, TimeUnit.MILLISECONDS);
            } catch (Exception e) {
                // It is marked as tried since its start, so it does not come back.
                futures.get(i).cancel(true);
                remove(plain.get(i).id);
                e.printStackTrace();
            }
            count[outcome.ordinal()]++;
            if (outcome == Outcome.NEEDS_PAGE)
                pages.add(plain.get(i));
            Status().Change(status, statusText + " " + (i + 1) + "/" + futures.size());
        }

        int loads = 0;
        for (Task task : pages) {
            if (loads >= maxPages || isCancelRefresh() || isOffline(null))
                break;
            final Outcome outcome = load(task, Mode.PAGE);
            if (outcome != Outcome.HELD && outcome != Outcome.GONE)
                loads++;
            count[outcome.ordinal()]++;
        }
        final StringBuilder s = new StringBuilder("queue " + tasks.size() + ", " + (SystemClock.elapsedRealtime() - start) + " ms:");
        for (Outcome o : Outcome.values())
            if (count[o.ordinal()] > 0)
                s.append(' ').append(o).append('=').append(count[o.ordinal()]);
        SkDiag.loads(s.append(", left ").append(tasks().size()).toString());
    }

    private static Outcome load(Task task, Mode mode) {
        if (isCancelRefresh())
            return Outcome.LATER;
        final String link, feedId;
        try (Cursor c = resolver().query(EntryColumns.CONTENT_URI(task.entryId), new String[]{EntryColumns.LINK, EntryColumns.FEED_ID}, null, null, null)) {
            if (c == null || !c.moveToFirst() || c.isNull(0)) {
                remove(task.id);
                return Outcome.GONE;
            }
            link = c.getString(0);
            feedId = c.getString(1);
        }
        final LoadRecords records = LoadRecords.get();
        final String host = WebViewPageLoader.host(link);
        if (mode == Mode.PAGE && records.isHeld(host))
            return held(task, link, host);
        if (records.isTried(link)) {
            remove(task.id);
            return Outcome.GONE;
        }
        // Counted from the start: a load that is cut off with the whole app is not begun again for ever.
        records.setTried(link, null);
        final long start = SystemClock.elapsedRealtime();
        mMode.set(mode);
        boolean ok = false;
        Exception failure = null;
        try {
            EntryMobilizer.takeFailure();
            ok = FetcherService.mobilizeEntry(task.entryId, new FeedFilters(feedId), ArticleTextExtractor.MobilizeType.Yes,
                    EntryMobilizer.IsAutoDownloadImages(feedId), false, false, false, false);
            failure = EntryMobilizer.takeFailure();
        } catch (Exception e) {
            failure = e;
        } finally {
            mMode.remove();
        }
        final Outcome outcome;
        if (ok) {
            records.forget(link);
            remove(task.id);
            outcome = Outcome.LOADED;
        } else if (isCancelRefresh() || isOffline(failure)) {
            records.forget(link);
            outcome = Outcome.LATER;
        } else if (failure instanceof NeedsPageException) {
            if (records.isHeld(host))
                outcome = held(task, link, host);
            else {
                records.forget(link);
                final ContentValues v = new ContentValues();
                v.put(TaskColumns.NUMBER_ATTEMPT, NEEDS_PAGE);
                resolver().update(TaskColumns.CONTENT_URI(task.id), v, null, null);
                outcome = Outcome.NEEDS_PAGE;
            }
        } else if (failure instanceof WebViewPageLoader.PageLoadException && ((WebViewPageLoader.PageLoadException) failure).mIsCheck) {
            if (records.hold(host))
                FetcherNotifications.showEventNotification(getContext().getString(R.string.site_check_needed_text, host), R.string.site_check_needed,
                        SiteCheckActivity.intent(getContext(), link, String.valueOf(task.entryId)), notificationId(host), null);
            outcome = held(task, link, host);
        } else {
            remove(task.id);
            outcome = Outcome.FAILED;
        }
        SkDiag.loads((mode == Mode.PAGE ? "invisible page " : "plain ") + host + " " + outcome + " "
                + (SystemClock.elapsedRealtime() - start) + " ms" + (failure == null ? "" : ", " + failure.getClass().getSimpleName()));
        return outcome;
    }

    private static Outcome held(Task task, String link, String host) {
        LoadRecords.get().setTried(link, host);
        remove(task.id);
        return Outcome.HELD;
    }

    // ---- a site's check ------------------------------------------------------------------------

    /** The site has let us in: its check was passed, or it was logged in to. Any thread. */
    public static void siteOpened(String url) {
        final String host = WebViewPageLoader.host(url);
        new Thread(() -> {
            final LoadRecords records = LoadRecords.get();
            if (!records.isHeld(host))
                return;
            final List<Long> ids = new ArrayList<>();
            final List<String> links = new ArrayList<>();
            for (String link : records.release(host)) {
                final Long id = EntryUrlVoc.INSTANCE.get(link);
                if (id != null && !FileUtils.INSTANCE.isMobilized(link, null, 0, 0)) {
                    ids.add(id);
                    links.add(link);
                }
            }
            if (Constants.NOTIF_MGR != null)
                Constants.NOTIF_MGR.cancel(notificationId(host));
            SkDiag.loads("site open again: " + host + ", waiting " + ids.size());
            if (ids.isEmpty())
                return;
            add(ids, links);
            mIsAfterCheck = true;
            try {
                FetcherService.Start(new Intent(getContext(), FetcherService.class).setAction(FetcherService.ACTION_MOBILIZE_FEEDS), true);
            } catch (Exception e) {
                e.printStackTrace(); // the app has left the screen: the next refresh loads them
            }
        }, "site-opened").start();
    }

    private static int notificationId(String host) {
        return 0x51C00000 | (host.hashCode() & 0xFFFFF);
    }

    // ---- the connection ------------------------------------------------------------------------

    /** Was it the connection, not the site? @param failure what the load ended with, or null */
    static boolean isOffline(Exception failure) {
        try {
            final ConnectivityManager cm = (ConnectivityManager) getContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            final NetworkInfo info = cm.getActiveNetworkInfo();
            if (info == null || !info.isConnected())
                return true;
            if (!(failure instanceof UnknownHostException) || android.os.Build.VERSION.SDK_INT < 23)
                return false;
            final NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
            return nc == null || !nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        } catch (Exception e) {
            return false;
        }
    }

    private static ContentResolver resolver() {
        return getContext().getContentResolver();
    }
}
