package ru.yanus171.feedexfork.sk;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.PrefUtils;

/**
 * 白い熊: the pills under the tabs. A pill stands for one action of the screen's own menu and is
 * known by that item's resource name, so whatever the menu can do can be a pill. The row, and the
 * name, icon and colour given to a pill by hand, are one string per place in the app's own
 * preferences: they travel in the export.
 */
public final class SkPills {
    private SkPills() {}

    public enum Place {
        LIST("list", false, "menu_refresh", "menu_mark_all_visible_as_read", "menu_toogle_toogle_unread_all",
                "menu_grid_layout", "menu_filter_head", "menu_grid_title_font"),
        ARTICLE("article", true, "menu_reload_full_text", "menu_save_html", "menu_save_pdf", "menu_share",
                "menu_star", "menu_search", "menu_read_text_size", "menu_open_link", "menu_copy_clipboard",
                "menu_labels", "menu_mark_as_unread", "menu_font_bold");

        final String key;
        /** All its lines are shown until the fold mark says otherwise. */
        final boolean unfolded;
        final List<String> defaults;
        Place(String id, boolean unfolded, String... defaults) {
            this.key = "sk_pills_" + id;
            this.unfolded = unfolded;
            this.defaults = Arrays.asList(defaults);
        }
    }

    public static final class Pill {
        public final String id;
        /** Given by hand; "" where the menu's own name, icon or colour stands. */
        public String name = "", icon = "", colour = "";
        Pill(String id) { this.id = id; }

        boolean isPlain() { return name.isEmpty() && icon.isEmpty() && colour.isEmpty(); }
        public int itemId(Context c) { return c.getResources().getIdentifier(id, "id", c.getPackageName()); }
        public int iconRes(Context c) {
            return icon.isEmpty() ? 0 : c.getResources().getIdentifier(icon, "drawable", c.getPackageName());
        }
    }

    /** The colours a pill's icon can be given; each is a role, so it follows the UI page. */
    public static final SkRole[] COLOURS = { SkRole.MENU_VIEW, SkRole.MENU_CONNECT, SkRole.MENU_MARK,
            SkRole.MENU_CONTACT, SkRole.MENU_SHARE, SkRole.MENU_BLOCK, SkRole.DELETE };

    public static final int[] ICONS = {
            R.drawable.ic_sync, R.drawable.ic_file_download, R.drawable.ic_done_all, R.drawable.ic_check_box,
            R.drawable.ic_visibility, R.drawable.ic_cup, R.drawable.ic_star_border, R.drawable.ic_star,
            R.drawable.ic_share, R.drawable.ic_content_copy, R.drawable.ic_open_in_browser, R.drawable.ic_sk_globe,
            R.drawable.ic_sk_html, R.drawable.ic_sk_pdf, R.drawable.ic_sk_save, R.drawable.ic_search,
            R.drawable.ic_label, R.drawable.ic_format_size, R.drawable.ic_format_bold, R.drawable.ic_sk_font,
            R.drawable.ic_view_module, R.drawable.ic_sort, R.drawable.ic_receipt, R.drawable.ic_photo_size_select_actual,
            R.drawable.ic_edit, R.drawable.ic_add_circle_outline, R.drawable.ic_delete, R.drawable.ic_close,
            R.drawable.ic_home, R.drawable.ic_settings, R.drawable.ic_fullscreen, R.drawable.ic_touch_app };

    // The colours that differ from the menu's: beside one another, three orange icons say nothing.
    static SkRole defaultColour(String id) {
        switch (id) {
            case "menu_save_html": return SkRole.MENU_CONTACT;
            case "menu_save_pdf": return SkRole.MENU_BLOCK;
            case "menu_filter_head":
            case "menu_search":
            case "menu_labels":
            case "menu_toogle_toogle_unread_all": return SkRole.MENU_CONTACT;
            case "menu_open_link": return SkRole.MENU_MARK;
            case "menu_star": return SkRole.MENU_VIEW;
            default: return null;
        }
    }

    public static List<Pill> row(Place place) {
        final List<Pill> out = new ArrayList<>();
        final String stored = PrefUtils.getString(place.key, "");
        if (!stored.isEmpty())
            try {
                final JSONArray a = new JSONArray(stored);
                for (int i = 0; i < a.length(); i++) {
                    final JSONObject o = a.getJSONObject(i);
                    final Pill p = new Pill(o.getString("id"));
                    p.name = o.optString("name");
                    p.icon = o.optString("icon");
                    p.colour = o.optString("colour");
                    out.add(p);
                }
                return out;
            } catch (JSONException e) {
                SkDiag.article("pill row unreadable: " + e.getMessage());
                out.clear();
            }
        for (String id : place.defaults)
            out.add(new Pill(id));
        return out;
    }

    public static void store(Place place, List<Pill> row) {
        final JSONArray a = new JSONArray();
        try {
            for (Pill p : row) {
                final JSONObject o = new JSONObject().put("id", p.id);
                if (!p.isPlain())
                    o.put("name", p.name).put("icon", p.icon).put("colour", p.colour);
                a.put(o);
            }
        } catch (JSONException e) {
            return;
        }
        PrefUtils.putString(place.key, a.toString());
    }

    public static void reset(Place place) { PrefUtils.remove(place.key); }

    static List<Pill> ordered(List<Pill> row, List<String> ids) {
        final List<Pill> out = new ArrayList<>();
        for (String id : ids)
            for (Pill p : row)
                if (p.id.equals(id) && !out.contains(p))
                    out.add(p);
        // A pill whose action this screen does not offer just now is not shown; it is kept.
        for (Pill p : row)
            if (!out.contains(p))
                out.add(p);
        return out;
    }
}
