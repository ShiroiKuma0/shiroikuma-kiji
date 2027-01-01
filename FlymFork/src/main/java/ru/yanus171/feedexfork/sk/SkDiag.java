package ru.yanus171.feedexfork.sk;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.FileProvider;
import androidx.documentfile.provider.DocumentFile;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

import ru.yanus171.feedexfork.BuildConfig;
import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.UiUtils;

/**
 * 白い熊: UI page → Diagnostics (the diagnostics-ui-settings skill). Every recording sits behind
 * its own switch, all off by default: off means that nothing is written.
 *
 * The lines go to the diag directory of the app,
 * /sdcard/Android/data/&lt;package&gt;/files/diag/kiji-&lt;kind&gt;_&lt;day&gt;.txt — one file per kind and
 * day, never ".log": the nightly clean-up of EMUI deletes those as junk.
 *
 * CRASH: every uncaught exception, with its thread, the build and the stack trace.
 * ARTICLE: what the article screen does — opened, left, page changed, loaders restarted or
 * skipped, the full-text load starting and ending, a redraw skipped for want of data.
 * LOADS: what a refresh does — feeds found unchanged, every article load with its site, time and
 * result, the invisible pages apart, and the processor time of the whole refresh. No addresses.
 */
public final class SkDiag {
    private SkDiag() { }

    public enum Kind {
        CRASH("crash", R.string.sk_diag_crash, R.string.sk_diag_crash_desc),
        ARTICLE("article", R.string.sk_diag_article, R.string.sk_diag_article_desc),
        LOADS("loads", R.string.sk_diag_loads, R.string.sk_diag_loads_desc);

        public final String key;
        public final int titleRes;
        public final int descRes;

        Kind(String key, int titleRes, int descRes) {
            this.key = key;
            this.titleRes = titleRes;
            this.descRes = descRes;
        }
    }

    private static final String PREFS = "sk_diag";
    private static final String DIR = "diag";
    private static final String APP = "kiji";
    private static final String EXT = ".txt";
    private static final String KEY_KEEP_DAYS = "keep_days";
    private static final String CHANNEL = "sk_diag";
    private static final int NOTIFICATION_ID = 0x5D1A6;
    private static final long DAY_CAP = 64L * 1024 * 1024;

    static final String ACTION_MARK = "shiroikuma.kiji.SK_DIAG_MARK";
    static final String ACTION_ALL_OFF = "shiroikuma.kiji.SK_DIAG_ALL_OFF";

    private static final int N = Kind.values().length;
    private static final boolean[] on = new boolean[N];
    private static volatile boolean anyOn;
    private static volatile boolean crashOn;
    private static volatile boolean articleOn;
    private static volatile boolean loadsOn;
    private static volatile Context app;
    // Raised whenever files are deleted: the writers open their files anew.
    private static volatile int generation;
    private static int marks;

    // ---- switches ------------------------------------------------------------------------------

    public static void init(Context context) {
        try {
            app = context.getApplicationContext();
            final SharedPreferences p = prefs(app);
            for (Kind k : Kind.values())
                on[k.ordinal()] = p.getBoolean(k.key, false);
            update();
            updateNotification(app);
            final Thread t = new Thread(() -> {
                try {
                    cleanup(app);
                } catch (Throwable ignored) { }
            }, "sk-diag-cleanup");
            t.setDaemon(true);
            t.start();
        } catch (Throwable ignored) { }
    }

    public static boolean isOn(Kind k) { return on[k.ordinal()]; }
    public static boolean isAnyOn() { return anyOn; }
    /** For a caller whose line is costly to build. */
    public static boolean articleOn() { return articleOn; }

    public static void set(Context context, Kind k, boolean value) {
        if (!value && on[k.ordinal()])
            write(k, "diag " + k.key + " off");
        on[k.ordinal()] = value;
        update();
        prefs(context).edit().putBoolean(k.key, value).apply();
        updateNotification(context);
        if (value)
            write(k, "diag " + k.key + " on, " + version());
    }

    public static void allOff(Context context) {
        final SharedPreferences.Editor e = prefs(context).edit();
        for (Kind k : Kind.values()) {
            if (on[k.ordinal()])
                write(k, "diag " + k.key + " off from the notification");
            on[k.ordinal()] = false;
            e.putBoolean(k.key, false);
        }
        e.apply();
        update();
        updateNotification(context);
    }

    private static void update() {
        boolean any = false;
        for (boolean b : on)
            any |= b;
        crashOn = on[Kind.CRASH.ordinal()];
        articleOn = on[Kind.ARTICLE.ordinal()];
        loadsOn = on[Kind.LOADS.ordinal()];
        anyOn = any;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String version() {
        return BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + "), Android " + Build.VERSION.RELEASE;
    }

    // ---- the recordings ------------------------------------------------------------------------

    /** A line of the article trace. Costs one volatile read while the switch is off. */
    public static void article(String text) {
        if (!articleOn)
            return;
        final Thread t = Thread.currentThread();
        write(Kind.ARTICLE, "[" + t.getName() + "] " + text);
    }

    /** A line about the loads of a refresh. */
    public static void loads(String text) {
        if (loadsOn)
            write(Kind.LOADS, text);
    }

    /** Called by the uncaught-exception handler, before anything else is done with the crash. */
    public static void crash(Thread thread, Throwable throwable) {
        try {
            if (crashOn) {
                final StringWriter sw = new StringWriter();
                throwable.printStackTrace(new PrintWriter(sw));
                write(Kind.CRASH, "crash in thread " + (thread == null ? "?" : thread.getName()) + ", "
                        + version() + "\n" + sw.toString().trim());
            }
            if (articleOn)
                write(Kind.ARTICLE, "CRASH in thread " + (thread == null ? "?" : thread.getName()) + ": " + throwable);
        } catch (Throwable ignored) { }
    }

    // ---- the writers: one open file per kind ---------------------------------------------------

    private static final Writer[] out = new Writer[N];
    private static final File[] outFile = new File[N];
    private static final String[] outDay = new String[N];
    private static final int[] outGeneration = new int[N];

    public static File dir(Context context) {
        final Context c = context != null ? context : app;
        final File base = c == null ? null : c.getExternalFilesDir(null);
        if (base == null)
            return null;
        final File d = new File(base, DIR);
        return d.isDirectory() || d.mkdirs() ? d : null;
    }

    private static synchronized void write(Kind kind, String text) {
        final int i = kind.ordinal();
        try {
            final Date now = new Date();
            final String day = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now);
            // A file deleted under an open stream takes every later line with it.
            if (out[i] == null || !day.equals(outDay[i]) || outGeneration[i] != generation
                    || outFile[i] == null || !outFile[i].exists()) {
                close(i);
                final File d = dir(null);
                if (d == null)
                    return;
                outFile[i] = new File(d, APP + "-" + kind.key + "_" + day + EXT);
                out[i] = new OutputStreamWriter(new FileOutputStream(outFile[i], true), StandardCharsets.UTF_8);
                outDay[i] = day;
                outGeneration[i] = generation;
            }
            if (outFile[i].length() > DAY_CAP)
                return;
            out[i].write(new SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(now));
            out[i].write(' ');
            out[i].write(text);
            out[i].write('\n');
            out[i].flush();
        } catch (Throwable ex) {
            close(i);
        }
    }

    private static void close(int i) {
        try {
            if (out[i] != null)
                out[i].close();
        } catch (Throwable ignored) { }
        out[i] = null;
    }

    // ---- what is stored ------------------------------------------------------------------------

    public static List<File> files(Context c) {
        final File d = dir(c);
        final File[] all = d == null ? null : d.listFiles();
        final List<File> list = new ArrayList<>();
        if (all != null)
            for (File f : all)
                if (f.isFile())
                    list.add(f);
        final File[] sorted = list.toArray(new File[0]);
        Arrays.sort(sorted);
        return new ArrayList<>(Arrays.asList(sorted));
    }

    public static final class Summary {
        public int files;
        public long bytes;
        /** Day → kind → {first, last, bytes} on that day. */
        public final TreeMap<String, TreeMap<String, long[]>> days = new TreeMap<>();
    }

    public static Summary summarize(Context c) {
        final Summary s = new Summary();
        for (File f : files(c)) {
            final long end = f.lastModified();
            long start = firstTime(f);
            if (start <= 0 || start > end)
                start = end;
            s.files++;
            s.bytes += f.length();
            final String day = dayOf(f.getName());
            if (day == null)
                continue;
            TreeMap<String, long[]> kinds = s.days.get(day);
            if (kinds == null)
                s.days.put(day, kinds = new TreeMap<>());
            kinds.put(kindOf(f.getName()), new long[] { start, end, f.length() });
        }
        return s;
    }

    private static String dayOf(String name) {
        final int us = name.indexOf('_');
        return us >= 0 && name.length() >= us + 11 ? name.substring(us + 1, us + 11) : null;
    }

    private static String kindOf(String name) {
        final int dash = name.indexOf('-'), us = name.indexOf('_');
        return dash >= 0 && us > dash ? name.substring(dash + 1, us) : name;
    }

    // The time of the first line: the day from the name, the clock from the line.
    private static long firstTime(File f) {
        final String day = dayOf(f.getName());
        if (day == null)
            return 0;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            final String line = r.readLine();
            if (line == null || line.length() < 8)
                return 0;
            final Date d = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).parse(day + " " + line.substring(0, 8));
            return d == null ? 0 : d.getTime();
        } catch (Throwable ex) {
            return 0;
        }
    }

    // ---- keeping, purging ----------------------------------------------------------------------

    /** Days of data kept; 0 keeps everything (the default). */
    public static int getKeepDays(Context c) { return prefs(c).getInt(KEY_KEEP_DAYS, 0); }

    public static void setKeepDays(Context c, int days) {
        prefs(c).edit().putInt(KEY_KEEP_DAYS, Math.max(0, days)).apply();
    }

    /** Deletes the files of days older than the kept ones. */
    public static int cleanup(Context c) {
        final int keep = getKeepDays(c);
        if (keep <= 0)
            return 0;
        final Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, -(keep - 1));
        final String oldestKept = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.getTime());
        int n = 0;
        for (File f : files(c)) {
            final String day = dayOf(f.getName());
            if (day != null && day.compareTo(oldestKept) < 0 && f.delete())
                n++;
        }
        if (n > 0)
            generation++;
        return n;
    }

    public static int purge(Context c) {
        int n = 0;
        for (File f : files(c))
            if (f.delete())
                n++;
        generation++;
        return n;
    }

    // ---- export, share -------------------------------------------------------------------------

    /** Copies every file into a new dated subdirectory of the chosen directory; returns its name. */
    public static String export(Context c, Uri tree) throws Exception {
        final DocumentFile root = ru.yanus171.feedexfork.sk.file.SkFileDialog.directoryOf(c, tree.toString());
        if (root == null || !root.canWrite())
            throw new IllegalStateException(c.getString(R.string.sk_diag_export_not_writable));
        final String name = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(new Date()) + "_" + APP + "-diag";
        final DocumentFile sub = root.createDirectory(name);
        if (sub == null)
            throw new IllegalStateException(c.getString(R.string.sk_diag_export_not_writable));
        for (File f : files(c)) {
            final DocumentFile target = "file".equals(tree.getScheme()) ? ru.yanus171.feedexfork.sk.file.SkFileDialog.create(sub, f.getName()) : sub.createFile("text/plain", f.getName());
            if (target == null)
                throw new IllegalStateException(f.getName());
            try (OutputStream os = c.getContentResolver().openOutputStream(target.getUri());
                 InputStream in = new FileInputStream(f)) {
                if (os == null)
                    throw new IllegalStateException(f.getName());
                final byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0)
                    os.write(buf, 0, n);
            }
        }
        return name;
    }

    public static Intent shareIntent(Context c) {
        final ArrayList<Uri> uris = new ArrayList<>();
        for (File f : files(c))
            uris.add(FileProvider.getUriForFile(c, c.getPackageName() + ".fileprovider", f));
        if (uris.isEmpty())
            return null;
        final Intent send = new Intent(Intent.ACTION_SEND_MULTIPLE)
                .setType("text/plain")
                .putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                .putExtra(Intent.EXTRA_SUBJECT, c.getString(R.string.sk_diag_share_subject))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return send;
    }

    // ---- marking, the recording notification ---------------------------------------------------

    /** A numbered line in every recording that is on: "something happened here". 0 when none is. */
    public static int mark(String from) {
        if (!anyOn)
            return 0;
        final int n;
        synchronized (SkDiag.class) {
            n = ++marks;
        }
        for (Kind k : Kind.values())
            if (on[k.ordinal()])
                write(k, "mark #" + n + " from " + from);
        return n;
    }

    public static void updateNotification(Context context) {
        final Context c = context.getApplicationContext();
        try {
            final NotificationManagerCompat nm = NotificationManagerCompat.from(c);
            if (!anyOn) {
                nm.cancel(NOTIFICATION_ID);
                return;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                final NotificationManager manager = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
                if (manager != null)
                    manager.createNotificationChannel(new NotificationChannel(CHANNEL,
                            c.getString(R.string.sk_diag_channel), NotificationManager.IMPORTANCE_LOW));
            }
            final StringBuilder which = new StringBuilder();
            for (Kind k : Kind.values())
                if (on[k.ordinal()])
                    which.append(which.length() > 0 ? ", " : "").append(c.getString(k.titleRes));
            final int flags = PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
            final NotificationCompat.Builder b = new NotificationCompat.Builder(c, CHANNEL)
                    .setSmallIcon(R.drawable.ic_sk_bug)
                    .setContentTitle(c.getString(R.string.sk_diag_recording))
                    .setContentText(which)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(which))
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setContentIntent(PendingIntent.getActivity(c, 3, new Intent(c, SkUiActivity.class), flags))
                    .addAction(0, c.getString(R.string.sk_diag_mark), PendingIntent.getBroadcast(c, 1,
                            new Intent(ACTION_MARK).setClass(c, Receiver.class), flags))
                    .addAction(0, c.getString(R.string.sk_diag_all_off), PendingIntent.getBroadcast(c, 2,
                            new Intent(ACTION_ALL_OFF).setClass(c, Receiver.class), flags));
            nm.notify(NOTIFICATION_ID, b.build());
        } catch (Throwable ignored) {
            // No permission to notify: the recording goes on regardless.
        }
    }

    public static class Receiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            try {
                final String action = intent == null ? null : intent.getAction();
                if (ACTION_MARK.equals(action)) {
                    final int n = mark("the notification");
                    if (n > 0)
                        UiUtils.styledToast(context, context.getString(R.string.sk_diag_marked, n), Toast.LENGTH_SHORT);
                } else if (ACTION_ALL_OFF.equals(action))
                    allOff(context);
            } catch (Throwable ignored) { }
        }
    }
}
