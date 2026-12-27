package ru.yanus171.feedexfork.fragment;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.LinkedHashSet;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.sk.SkRole;
import ru.yanus171.feedexfork.sk.SkRoles;
import ru.yanus171.feedexfork.utils.Theme;

/**
 * 白い熊: picking several articles of the list at once (the long-press menu's “Select”).
 *
 * While a selection is on, a tap on an article selects or deselects it instead of opening it, and a
 * long-press selects every article between the last one picked and this one. The bar shown in
 * place of the top bar counts them and marks them read or unread. The state lives here, in the
 * fragment, so it survives the adapter being made anew; the adapter only asks and draws.
 */
public class EntrySelection {

    public interface Host {
        /** The selection changed: redraw the list and the bar. */
        void onSelectionChanged();
        /** The selection ended (✕, Back, or after an action). */
        void onSelectionEnded();
        /** Every article id of the list, in list order. */
        ArrayList<Long> allIds();
        /** The ids of the list's articles from position [from] to [to], both included. */
        ArrayList<Long> idsBetween(long fromId, long toId);
        void markSelected(ArrayList<Long> ids, boolean read);
    }

    private final Host mHost;
    private final LinkedHashSet<Long> mIds = new LinkedHashSet<>();
    private long mAnchorId = -1;
    private boolean mActive = false;

    private LinearLayout mBar = null;
    private TextView mCountView = null;

    EntrySelection(Host host) {
        mHost = host;
    }

    public boolean isActive() { return mActive; }

    public boolean isSelected(long id) { return mActive && mIds.contains(id); }

    public int count() { return mIds.size(); }

    public void start(long id) {
        mActive = true;
        mIds.clear();
        mIds.add(id);
        mAnchorId = id;
        changed();
    }

    public void toggle(long id) {
        if (!mIds.remove(id))
            mIds.add(id);
        mAnchorId = id;
        changed();
    }

    /** Selects everything from the last article picked to this one. */
    public void selectRangeTo(long id) {
        if (mAnchorId < 0)
            mIds.add(id);
        else
            mIds.addAll(mHost.idsBetween(mAnchorId, id));
        mAnchorId = id;
        changed();
    }

    public void selectAll() {
        mIds.addAll(mHost.allIds());
        changed();
    }

    public void end() {
        if (!mActive)
            return;
        mActive = false;
        mIds.clear();
        mAnchorId = -1;
        if (mBar != null)
            mBar.setVisibility(View.GONE);
        mHost.onSelectionEnded();
    }

    private void changed() {
        if (mCountView != null)
            mCountView.setText(mCountView.getResources().getString(R.string.sk_sel_count, mIds.size()));
        if (mBar != null)
            mBar.setVisibility(mActive ? View.VISIBLE : View.GONE);
        mHost.onSelectionChanged();
    }

    private void act(boolean read) {
        final ArrayList<Long> ids = new ArrayList<>(mIds);
        end();
        if (!ids.isEmpty())
            mHost.markSelected(ids, read);
    }

    // ---- the bar --------------------------------------------------------------------------------

    /** The bar: the count at the left, the actions as outlined pills, ✕ at the right. Hidden until used. */
    View bar(Context context) {
        if (mBar != null)
            return mBar;
        final float d = context.getResources().getDisplayMetrics().density;
        final int fg = SkRoles.get(SkRole.BAR_FG);

        mBar = new LinearLayout(context);
        mBar.setOrientation(LinearLayout.HORIZONTAL);
        mBar.setGravity(Gravity.CENTER_VERTICAL);
        mBar.setBackgroundColor(SkRoles.get(SkRole.BAR_GROUND));
        mBar.setPadding(Math.round(12 * d), Math.round(8 * d), Math.round(4 * d), Math.round(8 * d));
        mBar.setMinimumHeight(Math.round(56 * d));
        mBar.setVisibility(View.GONE);

        mCountView = new TextView(context);
        mCountView.setTextColor(fg);
        mCountView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        mCountView.setTypeface(mCountView.getTypeface(), Typeface.BOLD);
        mCountView.setSingleLine(true);
        mBar.addView(mCountView, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // The actions scroll sideways when the folded screen is too narrow for them all.
        final HorizontalScrollView scroll = new HorizontalScrollView(context);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        final LinearLayout actions = new LinearLayout(context);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        actions.setClipChildren(false);
        actions.setPadding(Math.round(8 * d), Math.round(4 * d), 0, Math.round(4 * d));
        scroll.addView(actions, new HorizontalScrollView.LayoutParams(HorizontalScrollView.LayoutParams.MATCH_PARENT, HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        mBar.addView(scroll, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        addPill(actions, R.string.sk_sel_mark_read, true, v -> act(true));
        addPill(actions, R.string.sk_sel_mark_unread, false, v -> act(false));
        addPill(actions, R.string.sk_sel_select_all, false, v -> selectAll());

        final TextView close = new TextView(context);
        close.setText("✕");
        close.setTextColor(fg);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        close.setTypeface(close.getTypeface(), Typeface.BOLD);
        close.setGravity(Gravity.CENTER);
        close.setContentDescription(context.getString(R.string.sk_sel_close));
        close.setPadding(Math.round(12 * d), 0, Math.round(12 * d), 0);
        close.setOnClickListener(v -> end());
        mBar.addView(close, new LinearLayout.LayoutParams(Math.round(48 * d), Math.round(48 * d)));
        return mBar;
    }

    private static void addPill(LinearLayout row, int textId, boolean main, View.OnClickListener click) {
        final Button b = new Button(row.getContext());
        b.setText(textId);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        b.setSingleLine(true);
        row.addView(b, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        Theme.Pill(b, main, SkRoles.get(SkRole.BTN_TEXT), SkRoles.get(SkRole.BTN_FRAME));
        b.setOnClickListener(click);
    }

    // ---- the look of a selected article -----------------------------------------------------------

    private static Drawable sMark = null;
    private static int sMarkColor = 0;

    /** A thick accent frame with a ✓ in the top-right corner, laid over a selected article. */
    public static Drawable selectedMark(Context context) {
        final int accent = SkRoles.get(SkRole.ACCENT);
        if (sMark != null && sMarkColor == accent)
            return sMark;
        final float d = context.getResources().getDisplayMetrics().density;
        final GradientDrawable frame = new GradientDrawable();
        frame.setColor(Color.argb(40, Color.red(accent), Color.green(accent), Color.blue(accent)));
        frame.setCornerRadius(10 * d);
        frame.setStroke(Math.round(4 * d), accent);
        Drawable result = frame;
        if (Build.VERSION.SDK_INT >= 23) {
            final GradientDrawable badge = new GradientDrawable();
            badge.setShape(GradientDrawable.OVAL);
            badge.setColor(Color.BLACK);
            badge.setStroke(Math.round(2.5f * d), accent);
            final Drawable check = ContextCompat.getDrawable(context, R.drawable.ic_check).mutate();
            check.setTint(accent);
            final LayerDrawable layers = new LayerDrawable(new Drawable[]{ frame, badge, check });
            final int size = Math.round(34 * d), inset = Math.round(8 * d), pad = Math.round(6 * d);
            for (int i = 1; i <= 2; i++) {
                layers.setLayerGravity(i, Gravity.TOP | Gravity.END);
                layers.setLayerSize(i, size - (i == 2 ? 2 * pad : 0), size - (i == 2 ? 2 * pad : 0));
                layers.setLayerInsetTop(i, inset + (i == 2 ? pad : 0));
                layers.setLayerInsetEnd(i, inset + (i == 2 ? pad : 0));
            }
            result = layers;
        }
        sMark = result;
        sMarkColor = accent;
        return result;
    }
}
