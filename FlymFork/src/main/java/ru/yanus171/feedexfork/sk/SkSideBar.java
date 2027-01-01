package ru.yanus171.feedexfork.sk;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;


import java.util.List;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.activity.ArticleWebSearchActivity;
import ru.yanus171.feedexfork.activity.EditFeedsListActivity;
import ru.yanus171.feedexfork.activity.GeneralPrefsActivity;
import ru.yanus171.feedexfork.adapter.DrawerAdapter;
import ru.yanus171.feedexfork.provider.FeedData.FeedColumns;
import ru.yanus171.feedexfork.utils.FeedInactive;
import ru.yanus171.feedexfork.utils.FontUtil;
import ru.yanus171.feedexfork.utils.Label;
import ru.yanus171.feedexfork.utils.LabelVoc;
import ru.yanus171.feedexfork.utils.PrefUtils;

/**
 * 白い熊: the side bar of both screens: the lists, the groups with their feeds and
 * the labels, each section folding. A tap opens a list in a tab of its own.
 */
public class SkSideBar extends LinearLayout implements SkTabs.Listener, SkLists.Listener,
        SharedPreferences.OnSharedPreferenceChangeListener {
    public interface Host {
        void goTo(SkTabs.Tab tab);
        void closeTab(SkTabs.Tab tab);
    }

    private final Activity mActivity;
    private final Host mHost;
    private final LinearLayout mRows;
    private String mShown = "";

    public SkSideBar(Activity a, Host host) {
        super(a);
        mActivity = a;
        mHost = host;
        setOrientation(VERTICAL);
        mRows = new LinearLayout(a);
        mRows.setOrientation(VERTICAL);
        final int side = SkUi.dp(a, 8);
        mRows.setPadding(side, SkUi.dp(a, 6), side, SkUi.dp(a, 12));
        final ScrollView scroll = new ScrollView(a);
        scroll.addView(mRows);
        addView(scroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));
        addView(tools());
    }

    // What stood in the head of the old drawer.
    private View tools() {
        final LinearLayout row = new LinearLayout(mActivity);
        row.addView(tool(R.drawable.ic_add_circle_outline, SkRole.MENU_CONTACT, R.string.menu_add_feed,
                () -> new Intent(Intent.ACTION_INSERT).setData(FeedColumns.CONTENT_URI)));
        row.addView(tool(R.drawable.web_search_white, SkRole.MENU_VIEW, R.string.menu_article_web_search,
                () -> new Intent(mActivity, ArticleWebSearchActivity.class).setAction(Intent.ACTION_WEB_SEARCH)));
        row.addView(tool(R.drawable.ic_edit, SkRole.MENU_CONTACT, R.string.sk_side_edit_feeds,
                () -> new Intent(mActivity, EditFeedsListActivity.class)));
        final View settings = tool(R.drawable.ic_settings, SkRole.MENU_VIEW, R.string.settings,
                () -> new Intent(mActivity, GeneralPrefsActivity.class));
        settings.setOnLongClickListener(v -> {
            mActivity.startActivity(new Intent(mActivity, SkUiActivity.class));
            return true;
        });
        row.addView(settings);
        return row;
    }

    private interface Opens { Intent intent(); }

    private View tool(int icon, SkRole role, int name, Opens opens) {
        final ImageView v = new ImageView(mActivity);
        v.setImageDrawable(SkUi.icon(mActivity, icon, SkRoles.get(role)));
        v.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        final int p = SkUi.dp(mActivity, 11);
        v.setPadding(p, p, p, p);
        v.setContentDescription(mActivity.getString(name));
        v.setBackground(SkUi.pill(mActivity, 0, false));
        SkTooltips.set(v, mActivity.getString(name));
        v.setOnClickListener(x -> mActivity.startActivity(opens.intent()));
        v.setLayoutParams(new LayoutParams(0, SkUi.dp(mActivity, 46), 1));
        return v;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        SkTabs.addListener(this);
        SkLists.addListener(this);
        PrefUtils.registerOnPrefChangeListener(this);
        SkLists.refresh();
        rebuild();
    }

    @Override
    protected void onDetachedFromWindow() {
        SkTabs.removeListener(this);
        SkLists.removeListener(this);
        PrefUtils.unregisterOnPrefChangeListener(this);
        super.onDetachedFromWindow();
    }

    @Override public void onTabsChanged() { rebuild(); }
    @Override public void onListsChanged() { rebuild(); }
    @Override public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        if (SkLists.isCountKey(key))
            SkLists.refresh();
    }

    // ---- the rows ------------------------------------------------------------------------------

    private float mZoom = 1, mPinchFrom = 1;
    /** The height of the bar's letters in pixels: every size in it is a part or a multiple of this. */
    private float mLetter = 1;
    private int em(float n) { return Math.round(mLetter * n); }

    // Two fingers: the texts, icons and distances of the bar alike.
    public void pinchBegin() { mPinchFrom = SkZoom.side(); }
    public void pinch(float factor) {
        SkZoom.setSide(mPinchFrom * factor);
        rebuild();
    }

    private static boolean isOpen(String id) { return PrefUtils.getBoolean("sk_side_open_" + id, !id.startsWith("g") && !id.startsWith("l_")); }
    private void toggle(String id) {
        PrefUtils.putBoolean("sk_side_open_" + id, !isOpen(id));
        rebuild();
    }

    public void rebuild() {
        setBackgroundColor(SkRoles.get(SkRole.DRAWER_GROUND));
        mShown = SkTabs.active().isArticle() ? "" : SkTabs.active().uri;
        mRows.removeAllViews();
        mZoom = SkZoom.side();
        final int size = PrefUtils.getIntFromText("font_size_side", 0);
        mLetter = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, (size > 0 ? size : 14) * mZoom, getResources().getDisplayMetrics());

        if (heading("lists", R.string.sk_side_lists, R.drawable.ic_view_module, SkRole.SEC_BASE))
            for (SkLists.Fixed f : SkLists.fixed())
                listRow(f.uri, mActivity.getString(f.title), picture(SkUi.icon(mActivity, f.icon, SkRoles.get(f.role))), SkRoles.get(f.role), 0, SkLists.count(f.uri), null, null);

        if (heading("groups", R.string.sk_side_groups, R.drawable.ic_receipt, SkRole.SEC_OUT)) {
            for (SkLists.Feed f : SkLists.feeds()) {
                if (!f.isGroup && f.group != 0 && !isOpen("g" + f.group))
                    continue;
                if (f.isGroup) {
                    final String fold = "g" + f.id;
                    final int colour = SkMarks.groupColour(f.id);
                    listRow(f.uri(), f.title, SkMarks.badge(mActivity, f, mLetter), colour, 0, SkLists.count(f.uri()), isOpen(fold), () -> toggle(fold));
                } else {
                    final View row = listRow(f.uri(), f.inactive ? mActivity.getString(R.string.feed_inactive_mark, f.title) : f.title,
                            picture(null), SkRoles.get(SkRole.DRAWER_DIVIDER), f.group != 0 ? 1 : 0, SkLists.count(f.uri()), null, null);
                    final ImageView icon = row.findViewById(android.R.id.icon);
                    SkMarks.siteIcon(icon, f);
                    if (f.inactive)
                        row.setAlpha(FeedInactive.DIM_ALPHA);
                }
            }
        }

        final List<Label> labels = LabelVoc.INSTANCE.getList();
        if (!labels.isEmpty() && heading("labels", R.string.labels_group_title, R.drawable.ic_label, SkRole.SEC_WORDS)) {
            listRow(SkLists.allLabelsUri(), mActivity.getString(R.string.sk_side_all_labels), picture(SkUi.icon(mActivity, R.drawable.ic_label, SkRoles.get(SkRole.MENU_VIEW))), SkRoles.get(SkRole.MENU_VIEW), 0, "", null, null);
            for (Label l : labels) {
                final List<Long> children = LabelVoc.INSTANCE.getChildrenIDs(l.mID);
                final String fold = "l_" + l.mID;
                labelRow(l, SkLists.labelUri(l.mID), 0, "LabelEntriesUnreadCount_" + l.mID,
                        children.isEmpty() ? null : isOpen(fold), () -> toggle(fold));
                if (!children.isEmpty() && isOpen(fold))
                    for (long id : children) {
                        final Label child = LabelVoc.INSTANCE.get(id);
                        if (child != null)
                            labelRow(child, SkLists.childLabelUri(l.mID, id), 1, DrawerAdapter.CHILD_LABEL_KEY + l.mID + "_" + id, null, null);
                    }
            }
        }
    }

    private void labelRow(Label l, String uri, int level, String countKey, Boolean open, Runnable fold) {
        final int n = PrefUtils.getInt(countKey, 0);
        final int colour = l.colorInt() | 0xFF000000;
        final View row = listRow(uri, l.mName, picture(SkUi.icon(mActivity, R.drawable.ic_label, colour)), colour, level, n == 0 ? "" : String.valueOf(n), open, fold);
        ((TextView) row.findViewById(android.R.id.text1)).setTextColor(colour);
    }

    // ---- what a row is made of -----------------------------------------------------------------

    private static final int NOTHING = 0, ROW = 1, SHOWN = 2;
    /** What stands above the next row: a thin line goes only between two plain rows. */
    private int mAbove = NOTHING;

    /** @return whether the section is open */
    private boolean heading(String id, int name, int icon, SkRole role) {
        final boolean open = isOpen(id);
        if (mRows.getChildCount() > 0) {
            line(SkRoles.get(SkRole.DRAWER_DIVIDER), 1.25f, em(0.13f));
        }
        mAbove = NOTHING;
        final LinearLayout row = new LinearLayout(mActivity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(em(1.57f));
        final ImageView i = picture(SkUi.icon(mActivity, icon, SkRoles.get(role)));
        row.addView(i, side(1f, 0.3f));
        final TextView t = text(mActivity.getString(name), 1, SkRoles.get(SkRole.DRAWER_TEXT), true);
        SkUi.underline(t);
        row.addView(t, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        row.addView(chevron(open));
        row.setOnClickListener(v -> toggle(id));
        mRows.addView(row);
        return open;
    }

    private void line(int colour, float thick, int above) {
        final View v = new View(mActivity);
        v.setBackgroundColor(colour);
        final LayoutParams p = new LayoutParams(LayoutParams.MATCH_PARENT, Math.max(1, SkUi.dp(mActivity, thick)));
        p.topMargin = above;
        mRows.addView(v, p);
    }

    private TextView text(CharSequence s, float ems, int colour, boolean bold) {
        final TextView t = new TextView(mActivity);
        t.setText(s);
        t.setTextColor(colour);
        t.setTypeface(FontUtil.typeface(FontUtil.DRAWER), bold ? Typeface.BOLD : Typeface.NORMAL);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, mLetter * ems);
        t.setIncludeFontPadding(false);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    private LayoutParams side(float ems, float after) {
        final LayoutParams p = new LayoutParams(em(ems), em(ems));
        p.setMarginEnd(em(after));
        return p;
    }

    private ImageView picture(Drawable d) {
        final ImageView i = new ImageView(mActivity);
        i.setId(android.R.id.icon);
        i.setImageDrawable(d);
        return i;
    }

    private TextView chevron(boolean open) {
        final TextView t = text(open ? "⌄" : "›", 1.1f, SkRoles.get(SkRole.DRAWER_TEXT), true);
        t.setEllipsize(null);
        t.setGravity(Gravity.CENTER);
        t.setMinWidth(em(0.8f));
        return t;
    }

    private View listRow(String uri, String name, View picture, int colour, int level, String count, Boolean open, Runnable fold) {
        final boolean shown = uri.equals(mShown);
        if (!shown && mAbove == ROW)
            line(thin(SkRoles.get(SkRole.DRAWER_DIVIDER)), 0.75f, 0);
        mAbove = shown ? SHOWN : ROW;
        final LinearLayout row = new LinearLayout(mActivity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(em(0.22f + 1.04f * level), 0, em(0.22f), 0);
        // The list shown now wears the thick frame; the others have only the ripple.
        row.setBackground(SkUi.pill(mActivity, shown ? SkRoles.get(SkRole.TAB_FRAME) : 0, shown));
        final int height = em(1.48f);
        if (open != null) {
            final TextView c = chevron(open);
            c.setOnClickListener(v -> fold.run());
            final LayoutParams cp = new LayoutParams(em(1f), LayoutParams.MATCH_PARENT);
            cp.setMarginEnd(em(0.15f));
            row.addView(c, cp);
        }
        row.addView(picture, side(picture instanceof TextView ? 1.13f : 0.96f, 0.3f));
        final TextView t = text(name, 1, SkRoles.get(SkRole.DRAWER_TEXT), shown);
        t.setId(android.R.id.text1);
        row.addView(t, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        if (!TextUtils.isEmpty(count)) {
            final TextView n = text(count, 0.78f, SkRoles.get(SkRole.DRAWER_COUNT), true);
            n.setGravity(Gravity.CENTER);
            n.setMinWidth(em(1.13f));
            n.setPadding(em(0.3f), 0, em(0.3f), 0);
            n.setBackground(SkMarks.frame(mLetter, colour));
            final LayoutParams np = new LayoutParams(LayoutParams.WRAP_CONTENT, em(1.13f));
            np.setMarginStart(em(0.2f));
            row.addView(n, np);
        }
        row.setOnClickListener(v -> mHost.goTo(SkTabs.openList(uri, name)));
        final LayoutParams rp = new LayoutParams(LayoutParams.MATCH_PARENT, height);
        if (shown)
            rp.topMargin = rp.bottomMargin = em(0.07f);
        mRows.addView(row, rp);
        return row;
    }

    /** The lines between items stand back behind those between sections. */
    private static int thin(int c) {
        return Color.rgb(Color.red(c) * 57 / 100, Color.green(c) * 57 / 100, Color.blue(c) * 57 / 100);
    }
}
