package ru.yanus171.feedexfork.sk;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Base64;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.FileUtils;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.SaveName;
import ru.yanus171.feedexfork.utils.UiUtils;

/**
 * 白い熊: the direct targets of the share panel, a place inside another app such as one paired device
 * of 魔法絨毯, and the apps hidden from it. The contract between the 白い熊 apps is written down in
 * 書類管理's skui/SkShareDestination.kt: an app that answers ACTION_PICK lets one of its destinations be
 * chosen and gives back an opaque text, which goes with every later share; since 2026-12-31 perhaps also
 * a picture, and whether the contact is a protected one. Also here: the order of the pills, and what
 * was changed on them in the editor (SkShareEditor).
 */
public final class SkShareLinks {
    private SkShareLinks() {}

    // Both named in the manifest's queries.
    static final String ACTION_PICK = "shiroikuma.action.PICK_SHARE_DESTINATION";
    static final String ACTION_SEND_TO = "shiroikuma.action.SEND_TO_DESTINATION";
    static final String EXTRA_DESTINATION = "shiroikuma.extra.SHARE_DESTINATION";
    static final String EXTRA_LABEL = "shiroikuma.extra.SHARE_DESTINATION_LABEL";
    static final String EXTRA_ICON = "shiroikuma.extra.SHARE_DESTINATION_ICON";
    static final String EXTRA_PROTECTED = "shiroikuma.extra.SHARE_DESTINATION_PROTECTED";
    /** On the activity for ACTION_SEND_TO: it takes EXTRA_TEXT without a file. */
    static final String META_TEXT = "shiroikuma.share.TEXT";

    // "sk_ui_" puts them into the export with the other settings.
    private static final String LINKS = "sk_ui_share_links", HIDDEN = "sk_ui_share_hidden",
            ORDER = "sk_ui_share_order", EDITS = "sk_ui_share_edits";

    /** What such a target gets of an article: they take files, and an article is an address. */
    public enum Form {
        LINK(R.string.sk_share_form_link, R.drawable.ic_http),
        HTML(R.string.sk_share_form_html, R.drawable.ic_sk_html),
        PDF(R.string.sk_share_form_pdf, R.drawable.ic_sk_pdf);
        final int label, icon;
        Form(int label, int icon) { this.label = label; this.icon = icon; }
    }

    public static final class Link {
        // The name and the picture (a PNG in Base64, or null) are those it was chosen with.
        final String app, destination, name, picture;
        Form form = Form.LINK;
        Link(String app, String destination, String name, String picture) {
            this.app = app;
            this.destination = destination;
            this.name = name;
            this.picture = picture;
        }
        String key() { return "link:" + app + ":" + destination; }
    }

    static List<Link> all() {
        final List<Link> out = new ArrayList<>();
        try {
            final JSONArray a = new JSONArray(PrefUtils.getString(LINKS, "[]"));
            for (int i = 0; i < a.length(); i++) {
                final JSONObject o = a.getJSONObject(i);
                final Link l = new Link(o.getString("app"), o.getString("destination"), o.optString("name"),
                        o.has("picture") ? o.getString("picture") : null);
                for (Form f : Form.values())
                    if (f.name().equals(o.optString("form")))
                        l.form = f;
                out.add(l);
            }
        } catch (JSONException e) {
            SkDiag.article("share links unreadable: " + e.getMessage());
        }
        return out;
    }

    private static void store(List<Link> links) {
        final JSONArray a = new JSONArray();
        try {
            for (Link l : links)
                a.put(new JSONObject().put("app", l.app).put("destination", l.destination)
                        .put("name", l.name).put("form", l.form.name())
                        .putOpt("picture", l.picture));
        } catch (JSONException e) {
            return;
        }
        PrefUtils.putString(LINKS, a.toString());
    }

    /** Keeps what was changed on a target that is there already, and only that. */
    static void setForm(Link link) {
        final List<Link> links = all();
        for (Link l : links)
            if (l.key().equals(link.key()))
                l.form = link.form;
        store(links);
    }

    /**
     * Puts the link in the place of the one with the old key, or before all others when that is null.
     * With another destination the key is another one: its place in the order and its edits go along.
     * False, and nothing is written, when another pill has the destination already.
     */
    static boolean save(String oldKey, Link link, Edit edit) {
        final String key = link.key();
        final List<Link> links = all();
        int at = -1;
        for (int i = 0; i < links.size(); i++) {
            final String k = links.get(i).key();
            if (k.equals(oldKey))
                at = i;
            else if (k.equals(key))
                return false;
        }
        if (at < 0)
            links.add(link);
        else
            links.set(at, link);
        final List<String> order = order();
        if (oldKey == null) {
            order.remove(key);
            order.add(0, key);
        } else if (!oldKey.equals(key)) {
            order.remove(key);
            final int place = order.indexOf(oldKey);
            if (place >= 0)
                order.set(place, key);
        }
        final Map<String, Edit> edits = edits();
        edits.remove(oldKey);
        edits.remove(key);
        if (edit != null)
            edits.put(key, edit);
        store(links);
        setOrder(order);
        store(edits);
        return true;
    }

    static void remove(Link link) {
        final List<Link> links = all();
        for (int i = links.size() - 1; i >= 0; i--)
            if (links.get(i).key().equals(link.key()))
                links.remove(i);
        store(links);
        final List<String> order = order();
        if (order.remove(link.key()))
            setOrder(order);
        setEdit(link.key(), null);
    }

    // ---- the order -----------------------------------------------------------------------------

    static List<String> order() { return strings(ORDER); }

    static void setOrder(List<String> order) { PrefUtils.putString(ORDER, new JSONArray(order).toString()); }

    static void resetOrder() { PrefUtils.remove(ORDER); }

    private static List<String> strings(String key) {
        final List<String> out = new ArrayList<>();
        try {
            final JSONArray a = new JSONArray(PrefUtils.getString(key, "[]"));
            for (int i = 0; i < a.length(); i++)
                out.add(a.getString(i));
        } catch (JSONException e) {
            out.clear();
        }
        return out;
    }

    // ---- what was changed on the pills ---------------------------------------------------------

    /** Only what differs from the pill as it is by itself: null means its own. */
    public static final class Edit {
        final String name, icon;   // the icon: a key of SkSharePill.GLYPHS
        final Integer color;
        final boolean colorsFrame, colorsText;
        final String picture;      // in the place of the icon: an app's icon or a picture (SkSharePicture)
        final boolean isAppIcon;
        Edit(String name, String icon, Integer color, boolean colorsFrame, boolean colorsText, String picture, boolean isAppIcon) {
            this.name = name;
            this.icon = icon;
            this.color = color;
            this.colorsFrame = colorsFrame;
            this.colorsText = colorsText;
            this.picture = picture;
            this.isAppIcon = isAppIcon;
        }
    }

    /** By the key of the pill. That of an app that is gone stays: it may come back. */
    static Map<String, Edit> edits() {
        final Map<String, Edit> out = new LinkedHashMap<>();
        try {
            final JSONObject all = new JSONObject(PrefUtils.getString(EDITS, "{}"));
            for (Iterator<String> i = all.keys(); i.hasNext(); ) {
                final String key = i.next();
                final JSONObject o = all.getJSONObject(key);
                out.put(key, new Edit(o.has("name") ? o.getString("name") : null, o.has("icon") ? o.getString("icon") : null,
                        o.has("color") ? (Integer) o.getInt("color") : null, o.optBoolean("frame"), o.optBoolean("text"),
                        o.has("picture") ? o.getString("picture") : null, o.optBoolean("appIcon")));
            }
        } catch (JSONException e) {
            SkDiag.article("share edits unreadable: " + e.getMessage());
        }
        return out;
    }

    static void setEdit(String key, Edit edit) {
        final Map<String, Edit> edits = edits();
        if (edit == null)
            edits.remove(key);
        else
            edits.put(key, edit);
        store(edits);
    }

    private static void store(Map<String, Edit> edits) {
        final JSONObject all = new JSONObject();
        try {
            for (Map.Entry<String, Edit> each : edits.entrySet()) {
                final Edit e = each.getValue();
                final JSONObject o = new JSONObject().putOpt("name", e.name).putOpt("icon", e.icon).putOpt("color", e.color).putOpt("picture", e.picture);
                if (e.picture != null && e.isAppIcon)
                    o.put("appIcon", true);
                if (e.colorsFrame)
                    o.put("frame", true);
                if (e.colorsText)
                    o.put("text", true);
                all.put(each.getKey(), o);
            }
        } catch (JSONException e) {
            return;
        }
        PrefUtils.putString(EDITS, all.toString());
    }

    // ---- hidden apps ---------------------------------------------------------------------------

    static List<String> hidden() { return strings(HIDDEN); }

    static void setHidden(String component, boolean hide) {
        final List<String> list = hidden();
        list.remove(component);
        if (hide)
            list.add(component);
        PrefUtils.putString(HIDDEN, new JSONArray(list).toString());
    }

    // ---- the other app -------------------------------------------------------------------------

    /** The apps that have places of their own to offer: package and name. */
    static Map<String, String> offering(Context c) {
        final PackageManager pm = c.getPackageManager();
        final Map<String, String> out = new LinkedHashMap<>();
        for (ResolveInfo i : pm.queryIntentActivities(new Intent(ACTION_PICK), PackageManager.MATCH_DEFAULT_ONLY))
            if (i.activityInfo.exported && !i.activityInfo.packageName.equals(c.getPackageName()))
                out.put(i.activityInfo.packageName, i.activityInfo.applicationInfo.loadLabel(pm).toString());
        return out;
    }

    public interface Picked { void onPicked(Link link, boolean isProtected); }

    /** Lets a destination be chosen in the other app; nothing comes back when none was. */
    static void pick(ComponentActivity activity, String app, String current, Picked then) {
        final ActivityResultLauncher<?>[] launcher = new ActivityResultLauncher<?>[1];
        final ActivityResultLauncher<Intent> l = activity.getActivityResultRegistry().register(
                "sk_share_pick_" + System.nanoTime(), new ActivityResultContracts.StartActivityForResult(), result -> {
                    launcher[0].unregister();
                    final Intent data = result.getData();
                    final String destination = data == null ? null : data.getStringExtra(EXTRA_DESTINATION);
                    if (result.getResultCode() != Activity.RESULT_OK || TextUtils.isEmpty(destination))
                        return;
                    final String label = data.getStringExtra(EXTRA_LABEL);
                    then.onPicked(new Link(app, destination,
                            label == null || label.trim().isEmpty() ? activity.getString(R.string.sk_share_unnamed) : label,
                            picture(data.getByteArrayExtra(EXTRA_ICON))), data.getBooleanExtra(EXTRA_PROTECTED, false));
                });
        launcher[0] = l;
        final Intent ask = new Intent(ACTION_PICK).setPackage(app);
        if (current != null)
            ask.putExtra(EXTRA_DESTINATION, current);
        try {
            l.launch(ask);
        } catch (ActivityNotFoundException | SecurityException e) {
            l.unregister();
            UiUtils.toast(R.string.sk_share_app_gone);
        }
    }

    // The picture comes from another app: its size is looked at before it is decoded, and what is
    // kept is encoded anew. One that is not as agreed is left out.
    private static String picture(byte[] bytes) {
        if (bytes == null || bytes.length == 0 || bytes.length > 128 * 1024)
            return null;
        try {
            final BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
            if (!"image/png".equals(o.outMimeType) || o.outWidth < 1 || o.outWidth > 96 || o.outHeight < 1 || o.outHeight > 96)
                return null;
            final Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (bitmap == null)
                return null;
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /**
     * The intent that sends a text or an address as it is; null when the app does not say that it takes
     * one. The type in its intent filter tells nothing: some that name every type take files only.
     */
    static Intent sendingText(Context c, Link link, String subject, String text) {
        final Intent intent = new Intent(ACTION_SEND_TO).setPackage(link.app).setType("text/plain");
        for (ResolveInfo i : c.getPackageManager().queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY | PackageManager.GET_META_DATA)) {
            if (!i.activityInfo.exported || i.activityInfo.metaData == null || !i.activityInfo.metaData.getBoolean(META_TEXT))
                continue;
            intent.setComponent(new ComponentName(i.activityInfo.packageName, i.activityInfo.name));
            intent.putExtra(EXTRA_DESTINATION, link.destination).putExtra(Intent.EXTRA_TEXT, text);
            if (!TextUtils.isEmpty(subject))
                intent.putExtra(Intent.EXTRA_SUBJECT, subject);
            return intent;
        }
        return null;
    }

    /** The intent that sends files to the target at once; null when the app is gone. */
    static Intent sending(Context c, Link link, ArrayList<Uri> files, String type) {
        // First the app's own small dialog over our screen, else its ordinary share.
        final String share = files.size() > 1 ? Intent.ACTION_SEND_MULTIPLE : Intent.ACTION_SEND;
        for (String action : new String[]{ ACTION_SEND_TO, share }) {
            final Intent intent = new Intent(action).setPackage(link.app).setType(type);
            for (ResolveInfo i : c.getPackageManager().queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)) {
                if (!i.activityInfo.exported)
                    continue;
                intent.setComponent(new ComponentName(i.activityInfo.packageName, i.activityInfo.name));
                intent.putExtra(EXTRA_DESTINATION, link.destination);
                if (files.size() > 1)
                    intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, files);
                else
                    intent.putExtra(Intent.EXTRA_STREAM, files.get(0));
                // The system fills the clip data for its own send actions only, and the right to
                // read goes by the clip data.
                final ClipData clip = ClipData.newRawUri("", files.get(0));
                for (Uri file : files.subList(1, files.size()))
                    clip.addItem(new ClipData.Item(file));
                intent.setClipData(clip);
                return intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
        }
        return null;
    }

    // ---- the files -----------------------------------------------------------------------------

    /** A place in the cache for a file on its way; those of earlier days are cleared away. */
    static File outgoing(Context c, String name) {
        final File root = new File(c.getCacheDir(), "share");
        final long now = System.currentTimeMillis();
        final File[] old = root.listFiles();
        if (old != null)
            for (File d : old)
                if (now - d.lastModified() > 24 * 3600 * 1000L) {
                    final File[] files = d.listFiles();
                    if (files != null)
                        for (File f : files)
                            f.delete();
                    d.delete();
                }
        final File dir = new File(root, String.valueOf(now));
        dir.mkdirs();
        return new File(dir, name);
    }

    /** An address becomes a small page that leads to it, so that a tap opens it; other text stays text. */
    static File textFile(Context c, String title, String text) throws IOException {
        final String t = text.trim();
        final boolean address = t.matches("(?i)https?://\\S+");
        String name = SaveName.clean(title == null || title.trim().isEmpty() ? (address ? Uri.parse(t).getHost() : c.getString(R.string.app_name)) : title);
        if (name.codePointCount(0, name.length()) > 60)
            name = name.substring(0, name.offsetByCodePoints(0, 60)).trim() + "…";
        final String content;
        if (address) {
            final String url = android.text.TextUtils.htmlEncode(t), head = android.text.TextUtils.htmlEncode(title == null ? t : title);
            content = "<!DOCTYPE html>\n<html><head><meta charset=\"utf-8\"><title>" + head + "</title>"
                    + "<meta http-equiv=\"refresh\" content=\"0;url=" + url + "\"></head>\n<body><p>" + head
                    + "</p><p><a href=\"" + url + "\">" + url + "</a></p></body></html>\n";
        } else
            content = text;
        final File file = outgoing(c, name + (address ? ".html" : ".txt"));
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        }
        return file;
    }

    static Uri uri(File file) { return FileUtils.INSTANCE.getUriForFile(file); }
}
