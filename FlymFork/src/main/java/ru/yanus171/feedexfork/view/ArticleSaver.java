package ru.yanus171.feedexfork.view;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.print.PrintAttributes;
import android.print.SkPdfWriter;
import android.util.Base64;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;

import org.jsoup.parser.Parser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;

import ru.yanus171.feedexfork.MainApplication;
import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.service.FetcherService;
import ru.yanus171.feedexfork.sk.SkDiag;
import ru.yanus171.feedexfork.sk.SkRole;
import ru.yanus171.feedexfork.sk.SkRoles;
import ru.yanus171.feedexfork.sk.SkUi;
import ru.yanus171.feedexfork.sk.file.SkFileDialog;
import ru.yanus171.feedexfork.utils.ArticlePage;
import ru.yanus171.feedexfork.utils.HtmlUtils;
import ru.yanus171.feedexfork.utils.NetworkUtils;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.SaveName;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.utils.UiUtils;

/**
 * 白い熊: "Save as HTML" and "Save as PDF" of the article's share menu. The file is made in the cache first,
 * then the "Save file" dialog of 白い熊 書類管理 — addressed by component, never the system's picker — asks for
 * the directory and the name, and the file is written to the address it answers with.
 */
public final class ArticleSaver {
    private ArticleSaver() {}

    public enum Kind {
        HTML("html", "text/html", "sk_ui_save_name_html", 7301),
        PDF("pdf", "application/pdf", "sk_ui_save_name_pdf", 7302);
        public final String extension, mime, key;
        final int request;
        Kind(String extension, String mime, String key, int request) {
            this.extension = extension;
            this.mime = mime;
            this.key = key;
            this.request = request;
        }
        public String template() { return PrefUtils.getString(key, SaveName.DEFAULT); }
    }

    private static final String PICKER_PACKAGE = "shiroikuma.shoruikanri";
    private static final String PICKER_ACTIVITY = "me.zhanghai.android.files.filelist.FileListActivity";
    private static final String EXTRA_ABSOLUTE_PATH = "org.openintents.extra.ABSOLUTE_PATH";
    private static final String PREF_LAST_DIRECTORY = "sk_ui_save_last_directory";

    private static final int MAX_WIDTH = 1600;
    private static final int JPEG_QUALITY = 82;
    private static final int SMALL_ENOUGH = 400 * 1024;
    private static final int PICTURE_LIMIT_MS = 25000;
    private static final long MAX_FONT = 24L * 1024 * 1024;
    private static final int PDF_LIMIT_MS = 120000;

    private static boolean sBusy = false;
    private static int sMissing = 0;
    private static WebView sPrinter = null;     // held until the PDF is written

    /** The article shown last: the live example of the file name settings. */
    public static SaveName.Article sLast = null;

    // --- 1. The file --------------------------------------------------------------------------------

    /** The file is there, under a passing name in the cache; the name is the one it should have. */
    public interface Ready { void ready(File file, String name); }

    static void start(final Fragment fragment, final WebEntryContent content, final long entryId, final Kind kind) {
        make(content, entryId, kind, (file, name) -> pick(fragment, kind, name));
    }

    static void make(final WebEntryContent content, final long entryId, final Kind kind, final Ready ready) {
        if (content == null || sBusy)
            return;
        final Context app = MainApplication.getContext();
        sBusy = true;
        final int status = FetcherService.Status().Start(app.getString(R.string.sk_save_preparing), true);
        new Thread(() -> {
            try {
                final SaveName.Article names = content.nameParts();
                String name;
                try {
                    name = SaveName.make(kind.template(), names, kind.extension);
                } catch (SaveName.Mistake e) {
                    name = SaveName.make(SaveName.DEFAULT, names, kind.extension);
                }
                final ArticlePage page = content.page();
                if (kind == Kind.PDF) {
                    page.forPdf = true;
                    page.font = font(content.fontAddress(false));
                    page.headingFont = font(content.fontAddress(true));
                }
                final String html = page.make(pictures(page.body, content.link(), entryId));
                sMissing = page.missing;
                final File file = pending(kind);
                file.getParentFile().mkdirs();
                final String title = name;
                if (kind == Kind.HTML) {
                    write(file, html);
                    end(status, () -> ready.ready(file, title));
                } else {
                    final File source = new File(file.getParentFile(), "print.html");
                    write(source, html);
                    UiUtils.RunOnGuiThread(() -> print(source, file, error -> {
                        source.delete();
                        end(status, () -> {
                            if (error == null)
                                ready.ready(file, title);
                            else
                                failed(error);
                        });
                    }));
                }
            } catch (Exception | OutOfMemoryError e) {
                end(status, () -> failed(String.valueOf(e)));
            }
        }, "article-save").start();
    }

    private static void end(int status, Runnable then) {
        UiUtils.RunOnGuiThread(() -> {
            FetcherService.Status().End(status);
            sBusy = false;
            then.run();
        });
    }

    private static void failed(String error) {
        SkDiag.article("save: " + error);
        UiUtils.toast(MainApplication.getContext().getString(R.string.sk_save_failed) + "\n" + error);
    }

    private static File pending(Kind kind) {
        return new File(new File(MainApplication.getContext().getCacheDir(), "save"), "article." + kind.extension);
    }

    private static void write(File file, String text) throws IOException {
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static byte[] read(InputStream in) throws IOException {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        final byte[] buffer = new byte[16384];
        for (int n; (n = in.read(buffer)) > 0; )
            out.write(buffer, 0, n);
        return out.toByteArray();
    }

    private static String data(String mime, byte[] bytes) {
        return "data:" + mime + ";base64," + Base64.encodeToString(bytes, Base64.NO_WRAP);
    }

    // The reading font, as the app's own pages name it: an asset or a file.
    private static String font(String address) {
        final String asset = "file:///android_asset/";
        if (address.isEmpty())
            return "";
        try (InputStream in = address.startsWith(asset)
                ? MainApplication.getContext().getAssets().open(address.substring(asset.length()))
                : new FileInputStream(address.substring("file://".length()))) {
            if (in.available() > MAX_FONT)
                return "";
            return data("font/ttf", read(in));
        } catch (IOException e) {
            SkDiag.article("save, font: " + e);
            return "";
        }
    }

    // --- 2. The pictures ----------------------------------------------------------------------------

    private static ArticlePage.Pictures pictures(String body, String link, long entryId) {
        // A picture is stored under a name made from its address as the text writes it ("&amp;" and all).
        final Map<String, String> written = new HashMap<>();
        final Matcher matcher = HtmlUtils.IMG_PATTERN.matcher(body);
        while (matcher.find())
            written.put(Parser.unescapeEntities(matcher.group(1), true), matcher.group(1).replace(" ", HtmlUtils.URL_SPACE));
        return address -> {
            final String raw = written.containsKey(address) ? written.get(address) : address;
            final File file = new File(NetworkUtils.getDownloadedImagePath(link, raw));
            try {
                if (!file.exists() && raw.startsWith("http"))
                    NetworkUtils.downloadImage(entryId, link, raw, false, false, PICTURE_LIMIT_MS);
                return file.exists() ? picture(file) : null;
            } catch (Exception | OutOfMemoryError e) {
                SkDiag.article("save, picture " + raw + ": " + e);
                return null;
            }
        };
    }

    // The picture for the file: as it is when it is small already, else at most 1600 px wide.
    private static String picture(File file) throws IOException {
        final String path = file.getPath();
        final BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, bounds);
        if (bounds.outWidth <= 0 || bounds.outMimeType == null) {
            final byte[] bytes = bytes(file);
            final String start = new String(bytes, 0, Math.min(bytes.length, 1000), StandardCharsets.UTF_8);
            return start.contains("<svg") ? data("image/svg+xml", bytes) : null;
        }
        final String mime = bounds.outMimeType;
        final boolean isCommon = mime.equals("image/jpeg") || mime.equals("image/png") || mime.equals("image/webp");
        if (mime.equals("image/gif") || isCommon && bounds.outWidth <= MAX_WIDTH && file.length() <= SMALL_ENOUGH)
            return data(mime, bytes(file));

        final BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        while (bounds.outWidth / (options.inSampleSize * 2) >= MAX_WIDTH)
            options.inSampleSize *= 2;
        Bitmap bitmap = BitmapFactory.decodeFile(path, options);
        if (bitmap == null)
            return null;
        final Matrix matrix = new Matrix();
        if (bitmap.getWidth() > MAX_WIDTH) {
            final float scale = (float) MAX_WIDTH / bitmap.getWidth();
            matrix.postScale(scale, scale);
        }
        if (mime.equals("image/jpeg"))
            matrix.postRotate(turn(path));      // the note about the turn is lost with the new coding
        if (!matrix.isIdentity()) {
            final Bitmap turned = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            if (turned != bitmap)
                bitmap.recycle();
            bitmap = turned;
        }
        final boolean isClear = bitmap.hasAlpha();
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(isClear ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out);
        bitmap.recycle();
        if (isCommon && out.size() >= file.length())
            return data(mime, bytes(file));
        return data(isClear ? "image/png" : "image/jpeg", out.toByteArray());
    }

    private static byte[] bytes(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            return read(in);
        }
    }

    private static int turn(String path) {
        try {
            switch (new ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                case ExifInterface.ORIENTATION_ROTATE_90: return 90;
                case ExifInterface.ORIENTATION_ROTATE_180: return 180;
                case ExifInterface.ORIENTATION_ROTATE_270: return 270;
            }
        } catch (IOException ignored) { }
        return 0;
    }

    // --- 3. The PDF ---------------------------------------------------------------------------------

    private interface Printed { void done(String error); }

    @SuppressLint("SetJavaScriptEnabled")
    private static void print(File source, File to, Printed printed) {
        if (Build.VERSION.SDK_INT < 21) {
            printed.done("Android 5");
            return;
        }
        final Handler handler = new Handler(Looper.getMainLooper());
        final boolean[] ended = { false };
        final Printed once = error -> handler.post(() -> {
            if (ended[0])
                return;
            ended[0] = true;
            handler.removeCallbacksAndMessages(null);
            if (sPrinter != null)
                sPrinter.destroy();
            sPrinter = null;
            printed.done(error);
        });
        handler.postDelayed(() -> once.done("time limit"), PDF_LIMIT_MS);
        try {
            final WebView view = new WebView(MainApplication.getContext());
            sPrinter = view;
            // Only for the question whether fonts and pictures are ready: the page has no script.
            view.getSettings().setJavaScriptEnabled(true);
            view.getSettings().setAllowFileAccess(true);
            view.getSettings().setBlockNetworkLoads(true);
            view.setWebViewClient(new WebViewClient() {
                private boolean mSeen = false;
                @Override public void onPageFinished(WebView v, String url) {
                    if (mSeen)
                        return;
                    mSeen = true;
                    v.evaluateJavascript("document.fonts.load('12pt Reading');document.fonts.load('12pt Heading');", null);
                    handler.postDelayed(() -> whenReady(view, handler, 0, () -> toPdf(view, to, once)), 300);
                }
            });
            view.layout(0, 0, 1200, 1700);
            view.loadUrl(Uri.fromFile(source).toString());
        } catch (Throwable e) {
            once.done(String.valueOf(e));
        }
    }

    private static void whenReady(WebView view, Handler handler, int tries, Runnable then) {
        if (sPrinter != view)
            return;
        view.evaluateJavascript("document.fonts.status=='loaded'&&Array.prototype.every.call(document.images,function(i){return i.complete})", answer -> {
            if ("true".equals(answer) || tries >= 60)
                then.run();
            else
                handler.postDelayed(() -> whenReady(view, handler, tries + 1, then), 250);
        });
    }

    @androidx.annotation.RequiresApi(21)
    private static void toPdf(WebView view, File to, Printed printed) {
        try {
            to.delete();
            final ParcelFileDescriptor out = ParcelFileDescriptor.open(to, ParcelFileDescriptor.MODE_READ_WRITE
                    | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE);
            final PrintAttributes attributes = new PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A5)
                    .setResolution(new PrintAttributes.Resolution("pdf", "pdf", 300, 300))
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                    .build();
            SkPdfWriter.write(view.createPrintDocumentAdapter("article"), attributes, out, error -> {
                try {
                    out.close();
                } catch (IOException ignored) { }
                printed.done(error != null ? error : to.length() == 0 ? "empty file" : null);
            });
        } catch (Throwable e) {
            printed.done(String.valueOf(e));
        }
    }

    // --- 4. Where to, and the writing ---------------------------------------------------------------

    private static void pick(Fragment fragment, Kind kind, String name) {
        if (!fragment.isAdded())
            return;
        final String last = PrefUtils.getString(PREF_LAST_DIRECTORY, "");
        if (SkFileDialog.canUse(fragment.getActivity())) {
            fragment.startActivityForResult(SkFileDialog.save(fragment.getActivity(),
                    kind == Kind.PDF ? R.string.sk_fd_what_pdf : R.string.sk_fd_what_html, name, last), kind.request);
            return;
        }
        // Without the access to all files: the dialog of 書類管理, and where that is not installed, Android's.
        final Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .setClassName(PICKER_PACKAGE, PICKER_ACTIVITY)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(kind.mime)
                .putExtra(Intent.EXTRA_TITLE, name);
        if (!last.isEmpty())
            intent.putExtra(EXTRA_ABSOLUTE_PATH, last);
        try {
            fragment.startActivityForResult(intent, kind.request);
        } catch (ActivityNotFoundException | SecurityException e) {
            try {
                fragment.startActivityForResult(intent.setComponent(null), kind.request);
            } catch (ActivityNotFoundException | SecurityException none) {
                UiUtils.toast(R.string.sk_save_no_picker);
            }
        }
    }

    /** The answer of the "Save file" dialog; false when the request was not ours. */
    public static boolean onResult(Fragment fragment, int request, int result, Intent data) {
        Kind found = null;
        for (Kind k : Kind.values())
            if (k.request == request)
                found = k;
        if (found == null)
            return false;
        final Kind kind = found;
        final File file = pending(kind);
        final Uri uri = result == Activity.RESULT_OK && data != null ? data.getData() : null;
        if (uri == null) {
            file.delete();
            return true;
        }
        new Thread(() -> {
            final String error = copy(file, uri);
            final String path = pathOf(uri);
            if (error == null) {
                file.delete();
                if (path != null && new File(path).getParent() != null)
                    PrefUtils.putString(PREF_LAST_DIRECTORY, new File(path).getParent());
            }
            UiUtils.RunOnGuiThread(() -> {
                if (error != null)
                    failed(error);
                else
                    saved(fragment, kind, uri, path != null ? new File(path).getName() : "");
            });
        }, "article-save").start();
        return true;
    }

    private static String copy(File from, Uri to) {
        final Context app = MainApplication.getContext();
        if (!from.exists())
            return "the prepared file is gone";
        // 書類管理 creates a new file on the first open, but that one may refuse to be cut to length; once
        // the file exists it is opened directly. So create it first.
        try (OutputStream create = app.getContentResolver().openOutputStream(to, "wt")) {
            // nothing to write yet
        } catch (Exception ignored) { }
        try (InputStream in = new FileInputStream(from); OutputStream out = app.getContentResolver().openOutputStream(to, "wt")) {
            if (out == null)
                return "no output";
            final byte[] buffer = new byte[16384];
            for (int n; (n = in.read(buffer)) > 0; )
                out.write(buffer, 0, n);
            out.flush();
            return null;
        } catch (Exception e) {
            return String.valueOf(e);
        }
    }

    private static String pathOf(Uri uri) {
        String s = uri.getPath();
        if (s == null || "file".equals(uri.getScheme()))
            return s;
        if (s.startsWith("/"))
            s = s.substring(1);
        if (s.startsWith("file%3A"))
            s = Uri.decode(s);
        return s.startsWith("file:/") ? Uri.parse(s).getPath() : null;
    }

    private static void saved(Fragment fragment, Kind kind, Uri uri, String name) {
        final Context app = MainApplication.getContext();
        String text = app.getString(R.string.sk_save_done, name);
        if (sMissing > 0)
            text += "\n" + app.getString(R.string.sk_save_missing, sMissing);
        final View root = fragment.isAdded() ? fragment.getView() : null;
        if (root == null) {
            UiUtils.toast(text);
            return;
        }
        final Snackbar bar = Snackbar.make(root, text, 9000);
        bar.setAction(R.string.menu_share, v -> share(fragment, kind, uri));
        UiUtils.styleSnackbar(bar, root);
        final TextView message = bar.getView().findViewById(com.google.android.material.R.id.snackbar_text);
        if (message != null)
            message.setMaxLines(8);
        final Button button = bar.getView().findViewById(com.google.android.material.R.id.snackbar_action);
        if (button != null) {
            Theme.Pill(button, false, SkRoles.get(SkRole.TOAST_TEXT), SkRoles.get(SkRole.TOAST_FRAME));
            final android.graphics.drawable.Drawable icon = SkUi.icon(button.getContext(), R.drawable.ic_share, SkRoles.get(SkRole.MENU_SHARE));
            if (icon != null) {
                final int side = SkUi.iconSize(button);
                icon.setBounds(0, 0, side, side);
                button.setCompoundDrawablesRelative(icon, null, null, null);
                button.setCompoundDrawablePadding(SkUi.dp(button.getContext(), 8));
            }
        }
        bar.show();
    }

    private static void share(Fragment fragment, Kind kind, Uri saved) {
        if (!fragment.isAdded())
            return;
        // Other apps get an address of ours, never the path.
        final Uri uri;
        try {
            uri = "file".equals(saved.getScheme()) ? androidx.core.content.FileProvider.getUriForFile(fragment.getActivity(),
                    fragment.getActivity().getPackageName() + ".fileprovider", new File(saved.getPath())) : saved;
        } catch (IllegalArgumentException e) {
            UiUtils.toast(R.string.cant_open_activity);
            return;
        }
        final Intent send = new Intent(Intent.ACTION_SEND)
                .setType(kind.mime)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri("", uri));
        try {
            ru.yanus171.feedexfork.sk.SkShare.show(fragment.getActivity(), send);
        } catch (ActivityNotFoundException | SecurityException e) {
            UiUtils.toast(R.string.cant_open_activity);
        }
    }
}
