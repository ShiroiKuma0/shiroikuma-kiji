package ru.yanus171.feedexfork.sk;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.preference.Preference;
import android.preference.PreferenceManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.sk.filter.FilterStyle;
import ru.yanus171.feedexfork.utils.Theme;

/**
 * 白い熊: the row of one measure of the filter look on the UI page (section “Filters”) — a plain
 * control row: icon, label, and the value at the right. A tap opens a slider; “Default” puts the
 * measure back. The value is an int in the default preferences, in hundredths of its unit
 * ({@link FilterStyle.Measure}), so it travels in the settings export.
 */
public class SkMeasureRow extends Preference {
    private final FilterStyle.Measure mMeasure;
    private final Runnable mOnChanged;

    public SkMeasureRow(Context context, FilterStyle.Measure measure, Runnable onChanged) {
        super(context);
        mMeasure = measure;
        mOnChanged = onChanged;
        setKey("sk_row_" + measure.key);
        setPersistent(false);
        setLayoutResource(R.layout.sk_row_deep);
        setTitle(measure.labelRes);
    }

    private static SharedPreferences prefs(Context c) {
        return PreferenceManager.getDefaultSharedPreferences(c.getApplicationContext());
    }

    private String text(float value) {
        final String number = value == Math.round(value)
                ? String.valueOf(Math.round(value))
                : String.format(Locale.ROOT, "%.2f", value).replaceAll("0+$", "");
        return number + " " + mMeasure.unit;
    }

    @Override
    protected View onCreateView(ViewGroup parent) {
        final View view = super.onCreateView(parent);
        final ViewGroup frame = view.findViewById(android.R.id.widget_frame);
        if (frame != null) {
            frame.setVisibility(View.VISIBLE);
            final TextView value = SkUi.text(getContext(), "", 12, SkRoles.get(SkRole.DIM), false);
            value.setTypeface(Typeface.MONOSPACE);
            value.setId(R.id.sk_row_icon);
            frame.addView(value);
        }
        return view;
    }

    @Override
    protected void onBindView(View view) {
        super.onBindView(view);
        final TextView value = view.findViewById(R.id.sk_row_icon);
        if (value != null) {
            final float v = FilterStyle.get(getContext(), mMeasure);
            value.setText(v == mMeasure.def
                    ? text(v) + " · " + getContext().getString(R.string.sk_colour_is_default)
                    : text(v));
        }
    }

    @Override
    protected void onClick() {
        final Context c = getContext();
        final int steps = Math.round((mMeasure.max - mMeasure.min) / mMeasure.step);
        final LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(SkUi.dp(c, 20), SkUi.dp(c, 12), SkUi.dp(c, 20), 0);
        final TextView shown = SkUi.text(c, "", 18, SkRoles.get(SkRole.DLG_TEXT), true);
        box.addView(shown);
        final SeekBar bar = new SeekBar(c);
        bar.setMax(steps);
        final float now = FilterStyle.get(c, mMeasure);
        bar.setProgress(Math.max(0, Math.min(steps, Math.round((now - mMeasure.min) / mMeasure.step))));
        shown.setText(text(now));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) { shown.setText(text(mMeasure.min + p * mMeasure.step)); }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        box.addView(bar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        SkWidgets.style(bar);
        final AlertDialog.Builder builder = Theme.CreateDialog(c);
        builder.setTitle(getTitle());
        builder.setView(box);
        builder.setPositiveButton(android.R.string.ok, (d, which) -> {
            final float v = mMeasure.min + bar.getProgress() * mMeasure.step;
            prefs(c).edit().putInt(mMeasure.key, Math.round(v * 100)).apply();
            notifyChanged();
            mOnChanged.run();
        });
        builder.setNeutralButton(R.string.sk_colour_default, (d, which) -> {
            prefs(c).edit().remove(mMeasure.key).apply();
            notifyChanged();
            mOnChanged.run();
        });
        Theme.TintDialog(builder.show());
    }
}
