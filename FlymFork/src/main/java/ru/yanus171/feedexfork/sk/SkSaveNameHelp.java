package ru.yanus171.feedexfork.sk;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.SaveName;
import ru.yanus171.feedexfork.utils.Theme;

/**
 * 白い熊: the syntax of the file names of saved articles ({@link SaveName}), to read beside the setting. Opened
 * from the editor, every entry is a pill that puts itself at the cursor.
 */
public final class SkSaveNameHelp {
    private SkSaveNameHelp() {}

    public interface Insert { void insert(String text); }

    // A heading: { title }. An entry: { what is written, what it does }.
    private static final Object[][] LINES = {
            { R.string.sk_save_h_fields },
            { "{title}",  R.string.sk_save_h_title },
            { "{author}", R.string.sk_save_h_author },
            { "{source}", R.string.sk_save_h_source },
            { "{site}",   R.string.sk_save_h_site },
            { "{date}",   R.string.sk_save_h_date },
            { "{saved}",  R.string.sk_save_h_saved },
            { "{time}",   R.string.sk_save_h_time },
            { "{date:yyyy-MM}", R.string.sk_save_h_format },
            { R.string.sk_save_h_together },
            { "{author?source?site}", R.string.sk_save_h_first },
            { "{author+source}", R.string.sk_save_h_both },
            { "< ({author})>", R.string.sk_save_h_part },
            { R.string.sk_save_h_changes },
            { "|fit",     R.string.sk_save_h_fit },
            { "|cut:100", R.string.sk_save_h_cut },
            { "|fixcaps", R.string.sk_save_h_fixcaps },
            { "|new",     R.string.sk_save_h_new },
            { "|or:text", R.string.sk_save_h_or },
            { "|replace:a:b", R.string.sk_save_h_replace },
            { "|upper",   R.string.sk_save_h_upper },
            { "|lower",   R.string.sk_save_h_lower },
            { R.string.sk_save_h_rest },
            { "\\{",      R.string.sk_save_h_escape },
    };

    /** @param insert null when there is no field to put an entry into */
    public static void show(Context c, Insert insert) {
        final LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(SkUi.dp(c, 20), SkUi.dp(c, 8), SkUi.dp(c, 20), SkUi.dp(c, 8));
        note(c, box, c.getString(insert == null ? R.string.sk_save_h_intro : R.string.sk_save_h_intro_insert));
        final AlertDialog[] dialog = { null };
        for (Object[] line : LINES) {
            if (line.length == 1) {
                final TextView head = SkUi.text(c, c.getString((Integer) line[0]), 16, SkRoles.get(SkRole.SET_HEADING), true);
                SkUi.underline(head);
                head.setPadding(0, SkUi.dp(c, 14), 0, SkUi.dp(c, 4));
                box.addView(head);
                continue;
            }
            final String code = (String) line[0];
            if (insert != null) {
                final LinearLayout pill = SkUi.pillButton(c, code, 0, 0, SkRoles.get(SkRole.DLG_BTN_TEXT), false, false);
                ((TextView) pill.getChildAt(0)).setTypeface(Typeface.MONOSPACE);
                pill.setPadding(SkUi.dp(c, 12), SkUi.dp(c, 5), SkUi.dp(c, 12), SkUi.dp(c, 5));
                pill.setOnClickListener(v -> {
                    insert.insert(code);
                    dialog[0].dismiss();
                });
                final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.topMargin = SkUi.dp(c, 6);
                box.addView(pill, lp);
            } else {
                final TextView t = SkUi.text(c, code, 15, SkRoles.get(SkRole.DLG_TEXT), false);
                t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                t.setTextIsSelectable(true);
                t.setPadding(0, SkUi.dp(c, 6), 0, 0);
                box.addView(t);
            }
            note(c, box, c.getString((Integer) line[1]));
        }
        final TextView head = SkUi.text(c, c.getString(R.string.sk_save_h_default), 16, SkRoles.get(SkRole.SET_HEADING), true);
        SkUi.underline(head);
        head.setPadding(0, SkUi.dp(c, 14), 0, SkUi.dp(c, 4));
        box.addView(head);
        final TextView standard = SkUi.text(c, SaveName.DEFAULT, 14, SkRoles.get(SkRole.DLG_TEXT), false);
        standard.setTypeface(Typeface.MONOSPACE);
        standard.setTextIsSelectable(true);
        box.addView(standard);
        note(c, box, c.getString(R.string.sk_save_h_default_text));

        final ScrollView scroll = new ScrollView(c);
        scroll.addView(box);
        final AlertDialog.Builder builder = Theme.CreateDialog(c);
        builder.setTitle(R.string.sk_save_help);
        builder.setView(scroll);
        builder.setPositiveButton(android.R.string.ok, null);
        dialog[0] = builder.show();
        // The window and its buttons only: the texts have their roles already.
        Theme.TintDialog(dialog[0]);
    }

    private static void note(Context c, LinearLayout box, String text) {
        final TextView t = SkUi.text(c, text, 13, SkRoles.get(SkRole.DIM), false);
        t.setPadding(0, SkUi.dp(c, 2), 0, 0);
        box.addView(t);
    }
}
