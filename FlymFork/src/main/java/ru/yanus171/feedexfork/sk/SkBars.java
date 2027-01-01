package ru.yanus171.feedexfork.sk;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.view.ContextThemeWrapper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.appcompat.view.menu.MenuBuilder;
import androidx.appcompat.view.menu.MenuPopupHelper;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.provider.FeedData.EntryColumns;
import ru.yanus171.feedexfork.provider.FeedData.FeedColumns;

/**
 * 白い熊: what stands at the top of both screens instead of the toolbar: the tabs, and the pills
 * under them. The toolbar itself stays, unseen, because the screen's menu lives in it; it is shown
 * only while a text is searched for in an article.
 */
public class SkBars extends LinearLayout implements SkTabs.Listener, SkLists.Listener, SkTabBar.Host, SkPillBar.Host {
    public interface Host extends SkSideBar.Host {
        /** Whether a pill stands for something that is switched on, beyond its checked state. */
        boolean isOn(int itemId);
    }

    private final Activity mActivity;
    private final Host mHost;
    private final SkPills.Place mPlace;
    private final SkTabBar mTabs;
    private final SkPillBar mPills;
    private final FrameLayout mToolbarHolder;
    private Menu mMenu;
    private boolean mWholeMenuOpen;

    /** Takes the toolbar's place. @param tabs false in a window of its own, which has no tabs */
    public static SkBars install(Activity a, Toolbar toolbar, SkPills.Place place, boolean tabs, Host host) {
        final ViewGroup parent = (ViewGroup) toolbar.getParent();
        final int at = parent.indexOfChild(toolbar);
        parent.removeView(toolbar);
        final SkBars bars = new SkBars(a, toolbar, place, tabs, host);
        parent.addView(bars, at, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return bars;
    }

    private SkBars(Activity a, Toolbar toolbar, SkPills.Place place, boolean tabs, Host host) {
        super(a);
        mActivity = a;
        mHost = host;
        mPlace = place;
        setOrientation(VERTICAL);
        mTabs = tabs ? new SkTabBar(a, this) : null;
        mPills = new SkPillBar(a, place, this);
        if (tabs)
            addView(mTabs);
        addView(mPills);
        mToolbarHolder = new FrameLayout(a);
        mToolbarHolder.addView(toolbar, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        mToolbarHolder.setVisibility(GONE);
        addView(mToolbarHolder);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        SkTabs.addListener(this);
        SkLists.addListener(this);
        SkLists.refresh();
        onTabsChanged();
    }

    @Override
    protected void onDetachedFromWindow() {
        SkTabs.removeListener(this);
        SkLists.removeListener(this);
        super.onDetachedFromWindow();
    }

    @Override
    public void onTabsChanged() {
        if (!SkTabs.active().key.equals(mShownKey)) {
            mShownKey = SkTabs.active().key;
            roll(false, false); // another text, from its top until it says otherwise
        }
        if (mTabs != null)
            mTabs.update();
    }
    private String mShownKey = "";

    // ---- rolled up while reading ---------------------------------------------------------------

    /**
     * The text or list below stands at this place now. Further down than the bars get lower, they
     * roll up to one line each; at the top they are whole again. The distance keeps the two apart:
     * rolling moves the text itself by that much under the finger.
     */
    public void follow(int y) {
        if (y <= 0)
            roll(false, true);
        else {
            final int less = mPills.rollable() + (mTabs == null ? 0 : mTabs.rollable());
            if (less > 0 && y > less + SkUi.dp(mActivity, 24))
                roll(true, true);
        }
    }

    private void roll(boolean rolled, boolean moving) {
        if (mTabs != null)
            mTabs.roll(rolled, moving);
        mPills.roll(rolled, moving);
    }
    @Override public void onListsChanged() { if (mTabs != null) mTabs.update(); }

    // ---- the pills -----------------------------------------------------------------------------

    /** Called whenever the screen's menu was made anew or changed. */
    public void bindMenu(Menu menu) {
        mMenu = menu;
        final MenuItem search = menu.findItem(R.id.menu_search);
        if (mPlace == SkPills.Place.ARTICLE && search != null) {
            mToolbarHolder.setVisibility(search.isActionViewExpanded() ? VISIBLE : GONE);
            search.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
                @Override public boolean onMenuItemActionExpand(MenuItem item) {
                    mToolbarHolder.setVisibility(VISIBLE);
                    return true;
                }
                @Override public boolean onMenuItemActionCollapse(MenuItem item) {
                    mToolbarHolder.setVisibility(GONE);
                    return true;
                }
            });
        }
        updatePills();
    }

    public void updatePills() {
        if (!mWholeMenuOpen)
            mPills.update();
    }

    @Override public Menu menu() { return mMenu; }
    @Override public boolean isOn(int itemId) { return mHost.isOn(itemId); }

    @Override
    public void onPill(int itemId) {
        if (mMenu == null)
            return;
        mMenu.performIdentifierAction(itemId, 0);
        // What it switched shows in the pill at once, or when the change has been written.
        post(this::updatePills);
        postDelayed(this::updatePills, 400);
    }

    /** Everything of the menu that is not a pill already. */
    @Override
    public void onWholeMenu(View anchor) { showMenu(anchor, true, null); }

    @SuppressLint("RestrictedApi")
    private void showMenu(View anchor, boolean withoutPills, Runnable closed) {
        if (!(mMenu instanceof MenuBuilder) || mWholeMenuOpen)
            return;
        final Set<Integer> pills = new HashSet<>();
        if (withoutPills)
            for (SkPills.Pill p : SkPills.row(mPlace))
                pills.add(p.itemId(mActivity));
        final List<MenuItem> away = new ArrayList<>();
        for (int i = 0; i < mMenu.size(); i++) {
            final MenuItem item = mMenu.getItem(i);
            final int id = item.getItemId();
            if (item.isVisible() && (pills.contains(id) || id == R.id.menu_search_next || id == R.id.menu_search_previous
                    || id == R.id.menu_reload_full_text_toolbar && pills.contains(R.id.menu_reload_full_text)))
                away.add(item);
        }
        mWholeMenuOpen = true;
        for (MenuItem item : away)
            item.setVisible(false);
        final MenuPopupHelper popup = new MenuPopupHelper(new ContextThemeWrapper(mActivity, R.style.ThemeOverlay_HandyRss_Popup), (MenuBuilder) mMenu, anchor);
        popup.setForceShowIcon(true);
        popup.setOnDismissListener(() -> {
            for (MenuItem item : away)
                item.setVisible(true);
            mWholeMenuOpen = false;
            if (closed != null)
                closed.run();
            post(this::updatePills);
        });
        popup.show();
    }

    public void openWholeMenu() { onWholeMenu(mPills.more()); }

    /** For full screen, where the bars are not there to open it from. */
    public void openWholeMenu(View anchor, Runnable closed) {
        showMenu(isShown() ? mPills.more() : anchor, false, closed);
    }

    // ---- the tabs ------------------------------------------------------------------------------

    @Override
    public void onTab(SkTabs.Tab tab) {
        if (!tab.key.equals(SkTabs.active().key))
            mHost.goTo(tab);
    }

    @Override public void onTabClosed(SkTabs.Tab tab) { mHost.closeTab(tab); }
    @Override public String count(SkTabs.Tab tab) { return SkLists.count(tab.uri); }

    /** Closes a tab, and shows the next one when it was the tab shown. */
    public static void close(SkTabs.Tab tab, SkSideBar.Host host) {
        final boolean shown = tab.key.equals(SkTabs.active().key);
        final SkTabs.Tab next = SkTabs.close(tab.key);
        if (shown)
            host.goTo(next);
    }

    private void closeMany(Set<Long> entries) {
        final String shown = SkTabs.active().key;
        SkTabs.closeArticles(entries);
        if (!SkTabs.active().key.equals(shown))
            mHost.goTo(SkTabs.active());
    }

    @Override
    public void onTabMenu(SkTabs.Tab tab, View anchor) {
        final List<ru.yanus171.feedexfork.view.MenuItem> rows = new ArrayList<>();
        if (!tab.isMain())
            rows.add(new ru.yanus171.feedexfork.view.MenuItem(tab.kept ? R.string.sk_tab_unkeep : R.string.sk_tab_keep,
                    R.drawable.ic_star_border, (d, w) -> SkTabs.setKept(tab.key, !tab.kept)));
        if (tab.isArticle())
            rows.add(new ru.yanus171.feedexfork.view.MenuItem(R.string.menu_share, R.drawable.ic_share, (d, w) ->
                    ru.yanus171.feedexfork.view.EntryView.share(mActivity, Uri.parse(tab.link), tab.title)).share().opens());
        final long feed = tab.isArticle() ? 0 : SkLists.feedId(tab.uri);
        if (feed != 0)
            rows.add(new ru.yanus171.feedexfork.view.MenuItem(R.string.sk_tab_edit_list, R.drawable.ic_edit,
                    new Intent(Intent.ACTION_EDIT).setData(FeedColumns.CONTENT_URI(feed))).opens());
        rows.add(new ru.yanus171.feedexfork.view.MenuItem(R.string.sk_tab_close_read, R.drawable.ic_done_all, (d, w) -> closeRead()).mark());
        rows.add(new ru.yanus171.feedexfork.view.MenuItem(R.string.sk_tab_close_others, R.drawable.ic_close, (d, w) -> {
            final Set<Long> others = SkTabs.entryIds();
            others.remove(tab.entry);
            closeMany(others);
        }).destructive());
            rows.add(new ru.yanus171.feedexfork.view.MenuItem(R.string.sk_tab_close, R.drawable.ic_close, (d, w) -> mHost.closeTab(tab)));
        ru.yanus171.feedexfork.view.MenuItem.ShowMenu(rows.toArray(new ru.yanus171.feedexfork.view.MenuItem[0]),
                tab.title.isEmpty() ? tab.link : tab.title, mActivity);
    }

    private void closeRead() {
        final Set<Long> open = SkTabs.entryIds();
        if (open.isEmpty())
            return;
        new Thread(() -> {
            final Set<Long> read = new HashSet<>();
            try (Cursor c = mActivity.getContentResolver().query(EntryColumns.CONTENT_URI, new String[]{EntryColumns._ID},
                    EntryColumns.WHERE_READ + " AND " + EntryColumns._ID + " IN (" + android.text.TextUtils.join(",", open) + ")", null, null)) {
                while (c != null && c.moveToNext())
                    read.add(c.getLong(0));
            }
            mActivity.runOnUiThread(() -> closeMany(read));
        }).start();
    }
}
