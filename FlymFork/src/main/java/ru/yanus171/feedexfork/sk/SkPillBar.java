package ru.yanus171.feedexfork.sk;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.view.MenuPills;

/**
 * 白い熊: the row of pills under the tabs. A tap does what the menu item does; held and moved a pill
 * travels and the others make room; held and let go it opens its menu: edit, add, arrange, remove.
 * The round button at the end opens the whole menu. While the side bar is put away, three lines
 * before the first line of pills bring it back; the lines below keep to the edge.
 */
public class SkPillBar extends LinearLayout {
    public interface Host {
        /** The screen's menu as it stands now, or null before it exists. */
        Menu menu();
        void onPill(int itemId);
        void onWholeMenu(View anchor);
        /** Switched on, beyond the item's own check mark. */
        boolean isOn(int itemId);
    }

    private final SkPills.Place mPlace;
    private final Host mHost;
    private final SkChipFlow mFlow;
    private final SkFold mFold;
    private ViewGroup mScroll;
    private final View mMore;
    /** Holds the pills, and over them the mark that opens the side bar. */
    private final FrameLayout mHolder;
    private final ImageView mSide;
    private static final int EDGE = 8, TOP = 6, BOTTOM = 4, PILL = 35, SIDE = 42;

    public SkPillBar(Context c, SkPills.Place place, Host host) {
        super(c);
        mPlace = place;
        mHost = host;
        setOrientation(HORIZONTAL);
        setPadding(0, 0, SkUi.dp(c, 4), 0); // the room at the other sides belongs to the children: the mark is touched there too
        mHolder = new FrameLayout(c);
        addView(mHolder, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));
        mSide = new ImageView(c);
        mSide.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        mSide.setPadding(0, SkUi.dp(c, TOP), 0, SkUi.dp(c, BOTTOM));
        mSide.setContentDescription(c.getString(R.string.sk_side_open));
        mSide.setOnClickListener(v -> {
            if (pane() != null)
                pane().open();
        });
        mSide.setVisibility(GONE);
        mHolder.addView(mSide, new FrameLayout.LayoutParams(SkUi.dp(c, SIDE), SkUi.dp(c, TOP + PILL + BOTTOM)));
        mFold = new SkFold(c, place.key + "_unfolded", place.unfolded, R.string.sk_pills_fold, R.string.sk_pills_unfold,
                this::refold, () -> mScroll.requestLayout());
        mFlow = new SkChipFlow(c);
        mFlow.setOnReorder(ids -> {
            SkPills.store(mPlace, SkPills.ordered(SkPills.row(mPlace), ids));
            post(this::update);
        });
        mFlow.setOnHeld(chip -> post(() -> holdMenu((String) chip.getTag())));
        refold();
        final ImageView more = new ImageView(c);
        more.setImageDrawable(SkUi.icon(c, R.drawable.ic_more_vert, SkRoles.get(SkRole.BTN_ICON)));
        more.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        more.setBackground(SkUi.pill(c, SkRoles.get(SkRole.BTN_FRAME), false));
        final int pad = SkUi.dp(c, 7);
        more.setPadding(pad, pad, pad, pad);
        more.setContentDescription(c.getString(R.string.menu_more_options));
        more.setOnClickListener(mHost::onWholeMenu);
        more.setOnLongClickListener(v -> {
            c.startActivity(new android.content.Intent(c, SkUiActivity.class));
            return true;
        });
        final LayoutParams lp = new LayoutParams(SkUi.dp(c, 35), SkUi.dp(c, 35));
        lp.setMargins(0, SkUi.dp(c, TOP), 0, SkUi.dp(c, BOTTOM));
        lp.setMarginStart(SkUi.dp(c, 7));
        addView(more, lp);
        mMore = more;
        final LayoutParams fp = new LayoutParams(SkUi.dp(c, 35), SkUi.dp(c, 35));
        fp.setMargins(0, SkUi.dp(c, TOP), 0, SkUi.dp(c, BOTTOM));
        addView(mFold.mark, fp);
    }

    private SkSidePane pane() {
        for (android.view.ViewParent p = getParent(); p != null; p = p.getParent())
            if (p instanceof SkSidePane)
                return (SkSidePane) p;
        return null;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (pane() != null)
            pane().setWatcher(this::showSide);
        showSide();
    }

    /** One line: the pills scroll beside the mark. All lines: only the first makes room for it. */
    private void showSide() {
        final boolean there = pane() != null && pane().isAway(), all = mScroll instanceof Lines;
        mSide.setImageDrawable(SkUi.icon(getContext(), R.drawable.ic_sk_side, SkRoles.get(SkRole.TAB_SIDE)));
        mSide.setVisibility(there ? VISIBLE : GONE);
        mSide.setTranslationY(all ? -mScroll.getScrollY() : 0);
        mFlow.setIndent(there && all ? SkUi.dp(getContext(), SIDE - EDGE) : 0);
        final FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) mScroll.getLayoutParams();
        lp.setMargins(SkUi.dp(getContext(), there && !all ? SIDE : EDGE), SkUi.dp(getContext(), TOP), 0, SkUi.dp(getContext(), BOTTOM));
        mScroll.setLayoutParams(lp);
    }

    /** One line that scrolls sideways, or all lines. */
    private void refold() {
        if (mScroll != null) {
            mScroll.removeView(mFlow);
            mHolder.removeView(mScroll);
        }
        final boolean all = mFold.isUnfolded();
        mFlow.setOneLine(!all);
        if (all) {
            mScroll = new Lines(getContext());
            mScroll.setOnScrollChangeListener((v, x, y, oldX, oldY) -> mSide.setTranslationY(-y));
        } else {
            mScroll = new HorizontalScrollView(getContext());
            mScroll.setHorizontalScrollBarEnabled(false);
        }
        mScroll.addView(mFlow, new ViewGroup.LayoutParams(all ? LayoutParams.MATCH_PARENT : LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        mHolder.addView(mScroll, 0, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        showSide();
    }

    void roll(boolean rolled, boolean moving) {
        if (rolled)
            mScroll.scrollTo(0, 0);
        mFold.roll(rolled, moving);
    }
    /** How much lower the bar gets when it is rolled up. */
    int rollable() { return mScroll instanceof Lines ? Math.max(0, ((Lines) mScroll).mFull - SkUi.dp(getContext(), 35)) : 0; }

    View more() { return mMore; }

    /** As tall as its pills, but never taller than six lines: then it scrolls. Rolled up, one line. */
    private final class Lines extends ScrollView {
        int mFull = 0;
        Lines(Context c) {
            super(c);
            setVerticalScrollBarEnabled(false);
        }
        @Override
        protected void onMeasure(int w, int h) {
            super.onMeasure(w, MeasureSpec.makeMeasureSpec(SkUi.dp(getContext(), 6 * 35 + 5 * 6), MeasureSpec.AT_MOST));
            mFull = getMeasuredHeight();
            setMeasuredDimension(getMeasuredWidth(), mFold.height(mFull, SkUi.dp(getContext(), 35)));
        }
    }

    /** Draws the row anew from the stored pills and the screen's menu. */
    public void update() {
        final Menu menu = mHost.menu();
        if (menu == null || mFlow.isDragging())
            return;
        setBackgroundColor(SkRoles.get(SkRole.TAB_GROUND));
        mFold.show(false);
        showSide();
        mFlow.removeAllViews();
        for (SkPills.Pill p : SkPills.row(mPlace)) {
            MenuItem item = menu.findItem(p.itemId(getContext()));
            // While a refresh runs, its pill stops it.
            if ("menu_refresh".equals(p.id) && menu.findItem(R.id.menu_cancel_refresh) != null
                    && menu.findItem(R.id.menu_cancel_refresh).isVisible())
                item = menu.findItem(R.id.menu_cancel_refresh);
            if (item == null || !item.isVisible())
                continue;
            mFlow.addView(chip(p, item, true));
        }
    }

    private String nameOf(SkPills.Pill p, MenuItem item) {
        if (!p.name.isEmpty())
            return p.name;
        final int own = shortName(p.id);
        return own != 0 && item.getItemId() == p.itemId(getContext()) ? getContext().getString(own)
                : String.valueOf(item.getTitle());
    }

    // The menu's own words are made for a menu; under a heading of its own a pill needs less.
    private static int shortName(String id) {
        switch (id) {
            case "menu_reload_full_text": return R.string.sk_pill_reload;
            case "menu_save_html": return R.string.sk_pill_html;
            case "menu_save_pdf": return R.string.sk_pill_pdf;
            case "menu_read_text_size": return R.string.sk_pill_text_size;
            case "menu_read_title_size": return R.string.sk_pill_title_size;
            case "menu_read_text_font": return R.string.sk_pill_text_font;
            case "menu_grid_layout": return R.string.sk_pill_grid;
            case "menu_grid_title_font": return R.string.sk_pill_title_font;
            case "menu_filter_head": return R.string.sk_pill_search;
            case "menu_toogle_toogle_unread_all": return R.string.sk_pill_unread_only;
            case "menu_mark_as_unread": return R.string.sk_pill_mark_unread;
            case "menu_mark_all_visible_as_read": return R.string.sk_pill_all_read;
            default: return 0;
        }
    }

    private int colourOf(SkPills.Pill p, MenuItem item) {
        final SkRole given = p.colour.isEmpty() ? SkPills.defaultColour(p.id) : SkRoles.byKey(p.colour);
        return given != null ? SkRoles.get(given) : MenuPills.roleColor(MenuPills.role(item.getItemId()));
    }

    private Drawable iconOf(SkPills.Pill p, MenuItem item) {
        final int colour = colourOf(p, item);
        final int res = p.iconRes(getContext());
        if (res != 0)
            return SkUi.icon(getContext(), res, colour);
        if ("menu_toogle_toogle_unread_all".equals(p.id))
            return SkUi.icon(getContext(), R.drawable.ic_cup, colour);
        final Drawable own = item.getIcon();
        if (own == null || own.getConstantState() == null)
            return SkUi.icon(getContext(), R.drawable.ic_touch_app, colour);
        final Drawable copy = own.getConstantState().newDrawable(getResources()).mutate();
        copy.setTint(colour);
        return copy;
    }

    private View chip(SkPills.Pill p, MenuItem item, boolean live) {
        final Context c = getContext();
        final boolean on = item.isCheckable() && item.isChecked() || mHost.isOn(item.getItemId());
        final LinearLayout chip = new LinearLayout(c);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setMinimumHeight(SkUi.dp(c, 35));
        chip.setPadding(SkUi.dp(c, 11), 0, SkUi.dp(c, 13), 0);
        chip.setBackground(SkUi.pill(c, SkRoles.get(SkRole.BTN_FRAME), on));
        chip.setTag(p.id);
        final ImageView icon = new ImageView(c);
        icon.setImageDrawable(iconOf(p, item));
        final LayoutParams ip = new LayoutParams(SkUi.dp(c, 18), SkUi.dp(c, 18));
        ip.setMarginEnd(SkUi.dp(c, 7));
        chip.addView(icon, ip);
        final TextView t = SkUi.text(c, nameOf(p, item), 15, SkRoles.get(SkRole.BTN_TEXT), on);
        t.setSingleLine(true);
        chip.addView(t);
        chip.setContentDescription(item.getTitle());
        if (live) {
            chip.setAlpha(item.isEnabled() ? 1f : 0.38f);
            final int id = item.getItemId();
            chip.setOnClickListener(v -> mHost.onPill(id));
            chip.setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                mFlow.startChipDrag(v);
                return true;
            });
        }
        return chip;
    }

    // ---- editing -------------------------------------------------------------------------------

    private static SkPills.Pill find(List<SkPills.Pill> row, String id) {
        for (SkPills.Pill p : row)
            if (p.id.equals(id))
                return p;
        return null;
    }

    private void holdMenu(String id) {
        final Menu menu = mHost.menu();
        final SkPills.Pill p = find(SkPills.row(mPlace), id);
        final MenuItem item = menu == null || p == null ? null : menu.findItem(p.itemId(getContext()));
        if (item == null)
            return;
        ru.yanus171.feedexfork.view.MenuItem.ShowMenu(new ru.yanus171.feedexfork.view.MenuItem[]{
                new ru.yanus171.feedexfork.view.MenuItem(R.string.sk_pill_edit, R.drawable.ic_edit, (a, b) -> edit(id)).opens(),
                new ru.yanus171.feedexfork.view.MenuItem(R.string.sk_pill_add, R.drawable.ic_add_circle_outline, (a, b) -> arrange()).mark().opens(),
                new ru.yanus171.feedexfork.view.MenuItem(R.string.sk_pill_arrange, R.drawable.ic_sk_reorder, (a, b) -> arrange()).opens(),
                new ru.yanus171.feedexfork.view.MenuItem(R.string.sk_pill_remove, R.drawable.ic_delete, (a, b) -> {
                    final List<SkPills.Pill> row = SkPills.row(mPlace);
                    row.remove(find(row, id));
                    SkPills.store(mPlace, row);
                    update();
                }).destructive() }, nameOf(p, item), getContext());
    }

    private TextView heading(int text) {
        final TextView t = SkUi.text(getContext(), getContext().getString(text), 16, SkRoles.get(SkRole.DLG_TITLE), true);
        t.setPadding(0, SkUi.dp(getContext(), 12), 0, SkUi.dp(getContext(), 6));
        return t;
    }

    private void collect(Menu menu, List<MenuItem> out) {
        for (int i = 0; i < menu.size(); i++) {
            final MenuItem item = menu.getItem(i);
            if (item.hasSubMenu())
                collect(item.getSubMenu(), out);
            else if (item.getItemId() != 0 && item.getItemId() != R.id.menu_cancel_refresh && item.getTitle() != null)
                out.add(item);
        }
    }

    /** One dialog for the whole row: above what is in it (drag, tap takes out), below the rest (tap adds). */
    private void arrange() {
        final Context c = getContext();
        final Menu menu = mHost.menu();
        if (menu == null)
            return;
        final LinearLayout box = new LinearLayout(c);
        box.setOrientation(VERTICAL);
        final int pad = SkUi.dp(c, 16);
        box.setPadding(pad, 0, pad, pad);
        final SkChipFlow in = new SkChipFlow(c), out = new SkChipFlow(c);
        box.addView(heading(R.string.sk_pill_in_row));
        box.addView(in);
        box.addView(heading(R.string.sk_pill_not_in_row));
        box.addView(out);
        final ScrollView scroll = new ScrollView(c);
        scroll.addView(box);
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            in.removeAllViews();
            out.removeAllViews();
            final List<SkPills.Pill> row = SkPills.row(mPlace);
            for (SkPills.Pill p : row) {
                final MenuItem item = menu.findItem(p.itemId(c));
                if (item == null)
                    continue;
                final View v = chip(p, item, false);
                v.setOnClickListener(x -> {
                    final List<SkPills.Pill> now = SkPills.row(mPlace);
                    now.remove(find(now, p.id));
                    SkPills.store(mPlace, now);
                    draw[0].run();
                });
                v.setOnLongClickListener(x -> {
                    x.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                    in.startChipDrag(x);
                    return true;
                });
                in.addView(v);
            }
            final List<MenuItem> all = new ArrayList<>();
            collect(menu, all);
            for (MenuItem item : all) {
                final String id;
                try {
                    id = c.getResources().getResourceEntryName(item.getItemId());
                } catch (android.content.res.Resources.NotFoundException e) {
                    continue;
                }
                if (find(row, id) != null)
                    continue;
                final SkPills.Pill p = new SkPills.Pill(id);
                final View v = chip(p, item, false);
                v.setOnClickListener(x -> {
                    final List<SkPills.Pill> now = SkPills.row(mPlace);
                    now.add(p);
                    SkPills.store(mPlace, now);
                    draw[0].run();
                });
                out.addView(v);
            }
        };
        in.setOnReorder(ids -> SkPills.store(mPlace, SkPills.ordered(SkPills.row(mPlace), ids)));
        draw[0].run();
        final AlertDialog dialog = Theme.CreateDialog(c).setTitle(R.string.sk_pill_arrange).setView(scroll)
                .setPositiveButton(android.R.string.ok, null)
                .setNeutralButton(R.string.sk_pill_default_row, null).create();
        dialog.setOnDismissListener(d -> update());
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            SkPills.reset(mPlace);
            draw[0].run();
        });
        Theme.TintDialog(dialog);
    }

    /** Name, icon and colour of one pill; what is not chosen stays the menu's own. */
    private void edit(String id) {
        final Context c = getContext();
        final Menu menu = mHost.menu();
        final List<SkPills.Pill> row = SkPills.row(mPlace);
        final SkPills.Pill p = find(row, id);
        final MenuItem item = menu == null || p == null ? null : menu.findItem(p.itemId(c));
        if (item == null)
            return;
        final LinearLayout box = new LinearLayout(c);
        box.setOrientation(VERTICAL);
        final int pad = SkUi.dp(c, 16);
        box.setPadding(pad, 0, pad, pad);
        final EditText name = new EditText(c);
        name.setInputType(InputType.TYPE_CLASS_TEXT);
        name.setSingleLine(true);
        name.setText(p.name);
        name.setHint(nameOf(new SkPills.Pill(id), item));
        SkWidgets.style(name);
        final SkChipFlow icons = new SkChipFlow(c), colours = new SkChipFlow(c);
        box.addView(heading(R.string.sk_pill_name));
        box.addView(name);
        box.addView(heading(R.string.sk_pill_icon));
        box.addView(icons);
        box.addView(heading(R.string.sk_pill_colour));
        box.addView(colours);
        final Runnable[] draw = new Runnable[1];
        draw[0] = () -> {
            icons.removeAllViews();
            colours.removeAllViews();
            final int colour = colourOf(p, item);
            for (int res : SkPills.ICONS) {
                final String key = c.getResources().getResourceEntryName(res);
                icons.addView(choice(SkUi.icon(c, res, colour), key.equals(p.icon), v -> {
                    p.icon = key.equals(p.icon) ? "" : key;
                    draw[0].run();
                }));
            }
            for (SkRole role : SkPills.COLOURS) {
                final Drawable d = p.iconRes(c) != 0 ? SkUi.icon(c, p.iconRes(c), 0) : iconOf(p, item);
                d.setTint(SkRoles.get(role));
                final View v = choice(d, role.key.equals(p.colour), x -> {
                    p.colour = role.key.equals(p.colour) ? "" : role.key;
                    draw[0].run();
                });
                v.setContentDescription(c.getString(role.label));
                colours.addView(v);
            }
        };
        draw[0].run();
        final ScrollView scroll = new ScrollView(c);
        scroll.addView(box);
        final AlertDialog dialog = Theme.CreateDialog(c).setTitle(R.string.sk_pill_edit).setView(scroll)
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton(R.string.sk_pill_default, (d, w) -> {
                    p.name = p.icon = p.colour = "";
                    SkPills.store(mPlace, row);
                    update();
                })
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    p.name = name.getText().toString().trim();
                    SkPills.store(mPlace, row);
                    update();
                }).create();
        dialog.show();
        Theme.TintDialog(dialog);
    }

    private View choice(Drawable d, boolean on, OnClickListener l) {
        final ImageView v = new ImageView(getContext());
        final int p = SkUi.dp(getContext(), 9);
        v.setPadding(p, p, p, p);
        v.setMinimumWidth(SkUi.dp(getContext(), 42));
        v.setMinimumHeight(SkUi.dp(getContext(), 42));
        v.setImageDrawable(d);
        v.setBackground(on ? SkUi.pill(getContext(), SkRoles.get(SkRole.BTN_FRAME), true) : null);
        v.setOnClickListener(l);
        return v;
    }
}
