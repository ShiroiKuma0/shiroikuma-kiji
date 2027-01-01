package ru.yanus171.feedexfork.sk;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Typeface;
import android.preference.Preference;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.TypefaceSpan;
import android.util.AttributeSet;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.SaveName;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.view.ArticleSaver;

/**
 * 白い熊: the file name setting of a saved article (UI page, "Saving articles"): the template and, beneath it,
 * the name it gives. A tap opens the editor with a live example, the mistakes named, and the syntax help.
 */
public class SkSaveNameRow extends Preference {
    private final ArticleSaver.Kind mKind;

    public SkSaveNameRow(Context context, AttributeSet attrs) {
        super(context, attrs);
        mKind = ArticleSaver.Kind.PDF.key.equals(getKey()) ? ArticleSaver.Kind.PDF : ArticleSaver.Kind.HTML;
        setPersistent(false);
        setLayoutResource(R.layout.sk_row);
        refresh();
    }

    /** The row shows what is stored. */
    public void refresh() {
        final SpannableStringBuilder s = new SpannableStringBuilder(mKind.template());
        s.setSpan(new TypefaceSpan("monospace"), 0, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.append("\n").append(getContext().getString(R.string.sk_save_example)).append(" ").append(example(mKind.template()));
        setSummary(s);
    }

    private SaveName.Article article() {
        if (ArticleSaver.sLast != null)
            return ArticleSaver.sLast;
        final Context c = getContext();
        final SaveName.Article a = new SaveName.Article();
        a.title = c.getString(R.string.sk_save_sample_title);
        a.author = c.getString(R.string.sk_save_sample_author);
        a.source = c.getString(R.string.sk_save_sample_source);
        a.site = "example.org";
        a.saved = System.currentTimeMillis();
        a.date = a.saved;
        return a;
    }

    private String example(String template) {
        try {
            return SaveName.make(template, article(), mKind.extension);
        } catch (SaveName.Mistake e) {
            return mistake(e);
        }
    }

    private String mistake(SaveName.Mistake e) {
        final int text;
        switch (e.problem) {
            case OPEN_FIELD: text = R.string.sk_save_bad_open_field; break;
            case OPEN_PART: text = R.string.sk_save_bad_open_part; break;
            case STRAY: text = R.string.sk_save_bad_stray; break;
            case FIELD: text = R.string.sk_save_bad_field; break;
            case CHANGE: text = R.string.sk_save_bad_change; break;
            case NUMBER: text = R.string.sk_save_bad_number; break;
            case FORMAT: text = R.string.sk_save_bad_format; break;
            case REPLACE: text = R.string.sk_save_bad_replace; break;
            default: text = R.string.sk_save_bad_empty;
        }
        return getContext().getString(text, e.what);
    }

    @Override
    protected void onClick() {
        final Context c = getContext();
        final LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(SkUi.dp(c, 20), SkUi.dp(c, 12), SkUi.dp(c, 20), SkUi.dp(c, 8));
        final EditText field = new EditText(c);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setTypeface(Typeface.MONOSPACE);
        field.setText(mKind.template());
        box.addView(field, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        final TextView example = SkUi.text(c, "", 14, SkRoles.get(SkRole.DIM), false);
        example.setPadding(0, SkUi.dp(c, 10), 0, SkUi.dp(c, 10));
        box.addView(example);
        final LinearLayout help = SkUi.pillButton(c, c.getString(R.string.sk_save_help), R.drawable.ic_sk_help,
                SkRoles.get(SkRole.MENU_VIEW), SkRoles.get(SkRole.DLG_BTN_TEXT), false, true);
        help.setOnClickListener(v -> SkSaveNameHelp.show(c, text -> {
            final int from = Math.max(0, Math.min(field.getSelectionStart(), field.getSelectionEnd()));
            final int to = Math.max(from, Math.max(field.getSelectionStart(), field.getSelectionEnd()));
            field.getText().replace(from, to, text);
        }));
        box.addView(help, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        final ScrollView scroll = new ScrollView(c);
        scroll.addView(box);

        final AlertDialog.Builder builder = Theme.CreateDialog(c);
        builder.setTitle(getTitle());
        builder.setView(scroll);
        builder.setNegativeButton(android.R.string.cancel, null);
        builder.setNeutralButton(R.string.sk_colour_default, null);
        builder.setPositiveButton(android.R.string.ok, (d, which) -> {
            store(mKind, field.getText().toString());
            refresh();
        });
        final AlertDialog dialog = builder.show();
        Theme.TintDialog(dialog);
        Theme.StyleEntryField(field);
        if (dialog.getWindow() != null)
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        // "Default" fills the field; only OK stores it.
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            field.setText(SaveName.DEFAULT);
            field.setSelection(field.length());
        });
        final Runnable check = () -> {
            // An entry field for several lines: a line break has no place in a file name.
            final String template = field.getText().toString();
            boolean good = true;
            try {
                example.setText(c.getString(R.string.sk_save_example) + " " + SaveName.make(template, article(), mKind.extension));
            } catch (SaveName.Mistake e) {
                good = false;
                example.setText(mistake(e));
            }
            example.setTextColor(SkRoles.get(good ? SkRole.DIM : SkRole.DELETE));
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(good);
        };
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) { check.run(); }
        });
        check.run();
    }

    /** The default is not stored, so that a later default reaches a setting nobody has changed. */
    static void store(ArticleSaver.Kind kind, String template) {
        final String one = template.replaceAll("[\\r\\n]+", " ");
        if (one.equals(SaveName.DEFAULT))
            PrefUtils.remove(kind.key);
        else
            PrefUtils.putString(kind.key, one);
    }
}
