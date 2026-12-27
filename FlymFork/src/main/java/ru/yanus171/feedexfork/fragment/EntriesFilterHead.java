package ru.yanus171.feedexfork.fragment;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.provider.FeedData.EntryColumns;
import ru.yanus171.feedexfork.provider.FeedData.EntryLabelColumns;
import ru.yanus171.feedexfork.sk.filter.FilterHead;
import ru.yanus171.feedexfork.sk.filter.FilterLookPrefs;
import ru.yanus171.feedexfork.sk.filter.FilterModel;
import ru.yanus171.feedexfork.sk.filter.FilterStyle;
import ru.yanus171.feedexfork.utils.Label;
import ru.yanus171.feedexfork.utils.LabelVoc;
import ru.yanus171.feedexfork.utils.PrefUtils;

import static ru.yanus171.feedexfork.Constants.DB_AND;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.WHERE_READ;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.WHERE_UNREAD;

/**
 * 白い熊 記事 (2026-12-26; 白い熊: “4.1. Yes.” over the picture of that day): the filter look of the
 * black-yellow skill over the article list.
 *
 * <ul>
 * <li>The field searches the titles (upstream's search, which stood behind the magnifier of the
 * top bar); the count is “<b>found</b> / all the articles of this view”; the ⋮ opens the top bar's
 * menu.</li>
 * <li>The share bar: Unread and Read — every article is one of the two. It replaces upstream's
 * “Unread|All” switch. Not shown in the “Unread” view, where it means nothing.</li>
 * <li>The fold-under: State, Labels (upstream's “Filter by labels” dialog, live; not shown in a
 * label's own view) and Sort by (the setting “Oldest first”). No 族 — the list holds articles.</li>
 * </ul>
 *
 * <p>The counts are taken on a worker thread after every load of the list, each a query of the
 * article ids under the view's other filters; a newer request makes an older answer void.
 */
final class EntriesFilterHead {
    static final String SCREEN = "articles";
    static final String STATE_UNREAD = "unread";
    static final String STATE_READ = "read";
    static final String GROUP_LABELS = "labels";
    static final String GROUP_SORT = "sort";
    static final String SORT_NEWEST = "newest";
    static final String SORT_OLDEST = "oldest";

    private static final ExecutorService COUNTER = Executors.newSingleThreadExecutor();

    private final EntriesListFragment mFragment;
    private final FilterHead mHead;
    private final Handler mMain = new Handler(Looper.getMainLooper());
    private final AtomicInteger mGeneration = new AtomicInteger();

    /** 白い熊 (2026-12-26: “it doesn't need to be open always in this app”): the head is opened
     *  by a top-bar button; whether it is open is kept per screen. */
    private static final String SHOWN_KEY = FilterLookPrefs.PREFIX + SCREEN + ".shown";
    private boolean mBarAllowed = true;

    private int mFound = -1;
    private int mUnread = -1;
    private int mRead = -1;
    private Map<Long, Integer> mLabelCounts = new HashMap<>();

    EntriesFilterHead(@NonNull EntriesListFragment fragment, @NonNull Activity activity) {
        mFragment = fragment;
        mHead = new FilterHead(activity, SCREEN);
        mHead.setId(R.id.sk_fl_head);
        mHead.useOwnField(R.string.sk_fl_search_hint);
        mHead.setQueryText(fragment.filterSearchText());
        mHead.setOverflow(v -> fragment.filterOpenMenu());
        mHead.setCloseHead(v -> {
            PrefUtils.putBoolean(SHOWN_KEY, false);
            final android.view.inputmethod.InputMethodManager imm = (android.view.inputmethod.InputMethodManager)
                    activity.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(mHead.getWindowToken(), 0);
            applyShown(mBarAllowed);
        });
        mHead.setListener(new Listener());
        update();
    }

    @NonNull
    View view() {
        return mHead;
    }

    private boolean isShown() {
        return PrefUtils.getBoolean(SHOWN_KEY, false);
    }

    /** The top bar's button: a plain magnifier (白い熊, 2026-12-26: no badge in the top bar). */
    void installToggle(@Nullable android.view.MenuItem item) {
        if (item == null)
            return;
        final Context c = mHead.getContext();
        final android.widget.FrameLayout box = new android.widget.FrameLayout(c);
        final int side = FilterStyle.dp(c, 48);
        box.setLayoutParams(new android.view.ViewGroup.LayoutParams(side, side));
        final android.widget.ImageView icon = new android.widget.ImageView(c);
        icon.setImageResource(R.drawable.sk_fl_search);
        icon.setColorFilter(ru.yanus171.feedexfork.sk.SkRoles.get(c, ru.yanus171.feedexfork.sk.SkRole.BAR_FG));
        final int iconSide = FilterStyle.dp(c, 26);
        box.addView(icon, new android.widget.FrameLayout.LayoutParams(iconSide, iconSide, android.view.Gravity.CENTER));
        box.setContentDescription(c.getString(R.string.sk_fl_toggle_head));
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O)
            box.setTooltipText(c.getString(R.string.sk_fl_toggle_head));
        box.setOnClickListener(v -> {
            PrefUtils.putBoolean(SHOWN_KEY, !isShown());
            applyShown(mBarAllowed);
        });
        item.setActionView(box);
    }

    /** Shown when opened and while the top bar itself is shown (not in full screen). */
    void applyShown(boolean barShown) {
        mBarAllowed = barShown;
        mHead.setVisibility(barShown && isShown() ? View.VISIBLE : View.GONE);
    }

    void onListScrolled(int first) {
        mHead.onListScrolled(first);
    }

    /** After the list was (re)loaded: the found count, then the counts of the chips. */
    void onLoaded(int found) {
        mFound = found;
        update();
        recount();
    }

    // ---------------------------------------------------------------- counts (worker thread)

    private void recount() {
        final Uri uri = mFragment.filterUri();
        final Context context = mFragment.getContext();
        if (uri == null || context == null)
            return;
        final int generation = mGeneration.incrementAndGet();
        final String noState = mFragment.filterWhere(false, true);
        final String noLabels = mFragment.filterWhere(true, false);
        final boolean labels = mFragment.filterLabelsShown();
        final List<Long> ids = new ArrayList<>();
        if (labels)
            for (Label l : LabelVoc.INSTANCE.getList())
                ids.add(l.mID);
        final ContentResolver cr = context.getApplicationContext().getContentResolver();
        COUNTER.execute(() -> {
            if (generation != mGeneration.get())
                return;
            final int unread = count(cr, uri, noState + DB_AND + WHERE_UNREAD);
            final int read = count(cr, uri, noState + DB_AND + WHERE_READ);
            final Map<Long, Integer> byLabel = new HashMap<>();
            for (Long id : ids) {
                if (generation != mGeneration.get())
                    return;
                byLabel.put(id, count(cr, uri, noLabels + DB_AND + EntryColumns._ID + " IN (SELECT "
                        + EntryLabelColumns.ENTRY_ID + " FROM " + EntryLabelColumns.TABLE_NAME + " WHERE "
                        + EntryLabelColumns.LABEL_ID + " = " + id + ")"));
            }
            mMain.post(() -> {
                if (generation != mGeneration.get())
                    return;
                mUnread = unread;
                mRead = read;
                mLabelCounts = byLabel;
                update();
            });
        });
    }

    private static int count(@NonNull ContentResolver cr, @NonNull Uri uri, @NonNull String where) {
        try (Cursor c = cr.query(uri, new String[]{EntryColumns._ID}, where, null, null)) {
            return c == null ? -1 : c.getCount();
        } catch (Exception e) {
            return -1;
        }
    }

    // ---------------------------------------------------------------- the model (main thread)

    void update() {
        final Context c = mHead.getContext();
        final FilterModel m = new FilterModel();
        final int base = FilterStyle.color(c, FilterStyle.BASE);
        final boolean states = mFragment.filterStatesShown();
        if (states) {
            m.states.add(new FilterModel.State(STATE_UNREAD, c.getString(R.string.sk_fl_state_unread),
                    R.drawable.sk_fl_unread, FilterStyle.color(c, FilterStyle.GREEN), Math.max(0, mUnread)));
            m.states.add(new FilterModel.State(STATE_READ, c.getString(R.string.sk_fl_state_read),
                    R.drawable.sk_fl_read, FilterStyle.color(c, FilterStyle.BLUE), Math.max(0, mRead)));
            m.chosenState = mFragment.filterState();
        }
        m.allColor = base;
        m.found = mFound;
        m.total = mUnread >= 0 && mRead >= 0 ? mUnread + mRead : -1;
        m.queryOn = !mFragment.filterSearchText().isEmpty();

        if (mFragment.filterLabelsShown()) {
            final int words = FilterStyle.color(c, FilterStyle.LIGHT_BLUE);
            final FilterModel.Group labels = new FilterModel.Group(GROUP_LABELS,
                    c.getString(R.string.sk_fl_group_labels), R.drawable.sk_fl_label, words);
            final HashSet<Long> on = mFragment.filterLabels();
            for (Label l : LabelVoc.INSTANCE.getList()) {
                int colour;
                try {
                    colour = l.colorInt() | 0xFF000000;
                } catch (Exception e) {
                    colour = words;
                }
                final FilterModel.Chip chip = new FilterModel.Chip(String.valueOf(l.mID), l.mName,
                        R.drawable.sk_fl_label, colour).on(on.contains(l.mID));
                final Integer n = mLabelCounts.get(l.mID);
                if (n != null && n >= 0)
                    chip.count(n);
                chip.help = c.getString(R.string.sk_fl_chip_help, l.mName);
                labels.add(chip);
            }
            if (!labels.chips.isEmpty())
                m.groups.add(labels);
        }

        final FilterModel.Group sort = new FilterModel.Group(GROUP_SORT, c.getString(R.string.sk_fl_group_sort),
                R.drawable.sk_fl_sort, base);
        sort.sort = true;
        sort.defaultChip = SORT_NEWEST;
        final boolean oldest = PrefUtils.getBoolean(PrefUtils.DISPLAY_OLDEST_FIRST, false);
        final String newestLabel = c.getString(R.string.sk_fl_sort_newest);
        final String oldestLabel = c.getString(R.string.sk_fl_sort_oldest);
        sort.add(new FilterModel.Chip(SORT_NEWEST, newestLabel, R.drawable.sk_fl_sort, base).on(!oldest)
                .help(c.getString(R.string.sk_fl_sort_help, newestLabel)));
        sort.add(new FilterModel.Chip(SORT_OLDEST, oldestLabel, R.drawable.sk_fl_sort, base).on(oldest)
                .help(c.getString(R.string.sk_fl_sort_help, oldestLabel)));
        m.groups.add(sort);

        // Pinned while nothing is on: the two states — or, where there are none (the “Unread”
        // view), the labels (白い熊, 2026-12-26: “3.1.”).
        if (states) {
            m.defaultPins.add(FilterLookPrefs.pin(FilterHead.GROUP_STATE, STATE_UNREAD));
            m.defaultPins.add(FilterLookPrefs.pin(FilterHead.GROUP_STATE, STATE_READ));
        } else {
            final FilterModel.Group labels = m.group(GROUP_LABELS);
            if (labels != null)
                for (FilterModel.Chip ch : labels.chips)
                    m.defaultPins.add(FilterLookPrefs.pin(GROUP_LABELS, ch.id));
        }
        mHead.setModel(m);
    }

    private void setSort(boolean oldest) {
        PrefUtils.putBoolean(PrefUtils.DISPLAY_OLDEST_FIRST, oldest);
        mFragment.filterChanged();
    }

    private final class Listener implements FilterHead.Listener {
        @Override
        public void onQuery(@NonNull String text) {
            mFragment.filterSetSearchText(text);
        }

        @Override
        public void onClearAll() {
            mFragment.filterSetState(null);
            mFragment.filterLabels().clear();
            PrefUtils.putBoolean(PrefUtils.DISPLAY_OLDEST_FIRST, false);
            // The search text is not a filter: only the field's own ✕ empties it (白い熊, 2026-12-27).
            mFragment.filterChanged();
        }

        @Override
        public void onState(@Nullable String stateId) {
            mFragment.filterSetState(stateId);
            mFragment.filterChanged();
        }

        @Override
        public void onChip(@NonNull FilterModel.Group group, @NonNull FilterModel.Chip chip) {
            if (GROUP_LABELS.equals(group.id)) {
                final long id = Long.parseLong(chip.id);
                final HashSet<Long> on = mFragment.filterLabels();
                if (!on.remove(id))
                    on.add(id);
                mFragment.filterChanged();
            } else if (GROUP_SORT.equals(group.id)) {
                setSort(SORT_OLDEST.equals(chip.id));
            }
        }

        @Override
        public void onTokenRemoved(@NonNull FilterModel.Group group, @NonNull FilterModel.Chip chip) {
            if (GROUP_LABELS.equals(group.id)) {
                mFragment.filterLabels().remove(Long.parseLong(chip.id));
                mFragment.filterChanged();
            } else if (GROUP_SORT.equals(group.id)) {
                setSort(false);
            }
        }
    }
}
