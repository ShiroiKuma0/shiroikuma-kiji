package ru.yanus171.feedexfork.sk;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;

import java.util.List;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.FontUtil;
import ru.yanus171.feedexfork.utils.Label;
import ru.yanus171.feedexfork.utils.LabelVoc;

/** 白い熊: the picture of a list, the same in the side bar and on its tab. */
final class SkMarks {
    private SkMarks() {}

    /** The groups' colours, in turn: neighbours differ. */
    private static final SkRole[] COLOURS = { SkRole.MENU_CONNECT, SkRole.MENU_CONTACT, SkRole.MENU_SHARE,
            SkRole.MENU_BLOCK, SkRole.MENU_MARK, SkRole.MENU_VIEW };

    static int groupColour(long id) {
        int at = 0;
        for (SkLists.Feed f : SkLists.feeds())
            if (f.isGroup) {
                if (f.id == id)
                    break;
                at++;
            }
        return SkRoles.get(COLOURS[at % COLOURS.length]);
    }

    static GradientDrawable frame(float letter, int colour) {
        final GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(letter * 2);
        d.setStroke(Math.max(1, Math.round(letter * 0.07f)), colour);
        return d;
    }

    /** A group's badge: its own character in a round frame of its colour. */
    static TextView badge(Context c, SkLists.Feed group, float letter) {
        final int colour = groupColour(group.id);
        final TextView t = new TextView(c);
        t.setText(character(group));
        t.setTextColor(colour);
        t.setTypeface(FontUtil.typeface(FontUtil.DRAWER), Typeface.BOLD);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, letter * 0.68f);
        t.setIncludeFontPadding(false);
        t.setSingleLine(true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(frame(letter, colour));
        return t;
    }

    /** The first character of a group's name; of names that begin alike, the first that tells them apart. */
    private static String character(SkLists.Feed group) {
        final int[] a = group.title.trim().codePoints().toArray();
        if (a.length == 0)
            return "?";
        int at = 0;
        for (SkLists.Feed other : SkLists.feeds()) {
            if (!other.isGroup || other.id == group.id)
                continue;
            final int[] b = other.title.trim().codePoints().toArray();
            int same = 0;
            while (same < a.length && same < b.length && a[same] == b[same])
                same++;
            if (same < a.length)
                at = Math.max(at, same);
        }
        while (at < a.length - 1 && Character.isWhitespace(a[at]))
            at++;
        return new String(Character.toChars(Character.toUpperCase(a[at])));
    }

    static void siteIcon(ImageView icon, SkLists.Feed f) {
        if (TextUtils.isEmpty(f.icon))
            icon.setImageResource(R.drawable.cup_new_empty);
        else
            Glide.with(icon.getContext().getApplicationContext())
                    .load(ru.yanus171.feedexfork.utils.NetworkUtils.GetImageFileUri(f.icon, f.icon))
                    .placeholder(R.drawable.cup_new_empty).into(icon);
    }

    /** The picture of the list with this address, for its tab. */
    static View of(Context c, String uri, float letter) {
        for (SkLists.Feed f : SkLists.feeds())
            if (f.uri().equals(uri)) {
                if (f.isGroup)
                    return badge(c, f, letter);
                final ImageView i = new ImageView(c);
                siteIcon(i, f);
                return i;
            }
        int icon = R.drawable.ic_view_module, colour = SkRoles.get(SkRole.TAB_LIST);
        final String label = Uri.parse(uri).getFragment();
        if (label != null) {
            icon = R.drawable.ic_label;
            colour = SkRoles.get(SkRole.MENU_VIEW);
            try {
                final Label l = "labels".equals(label) ? null
                        : LabelVoc.INSTANCE.get(Long.parseLong(label.substring(Math.max(label.indexOf('='), label.indexOf(',')) + 1)));
                if (l != null)
                    colour = l.colorInt() | 0xFF000000;
            } catch (NumberFormatException ignored) { }
        } else
            for (SkLists.Fixed f : SkLists.fixed())
                if (f.uri.equals(uri)) {
                    icon = f.icon;
                    colour = SkRoles.get(f.role);
                }
        final ImageView i = new ImageView(c);
        i.setImageDrawable(SkUi.icon(c, icon, colour));
        return i;
    }
}
