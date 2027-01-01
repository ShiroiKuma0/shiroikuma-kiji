/**
 * Flym
 * <p>
 * Copyright (c) 2012-2015 Frederic Julian
 * <p>
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * <p>
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * <p>
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package ru.yanus171.feedexfork.fragment;

import static android.provider.BaseColumns._ID;
import static ru.yanus171.feedexfork.Constants.DB_AND;
import static ru.yanus171.feedexfork.Constants.DB_ASC;
import static ru.yanus171.feedexfork.Constants.DB_DESC;
import static ru.yanus171.feedexfork.Constants.EMPTY_WHERE_SQL;
import static ru.yanus171.feedexfork.activity.BaseActivity.PAGE_SCROLL_DURATION_MSEC;
import static ru.yanus171.feedexfork.activity.EditFeedActivity.AUTO_SET_AS_READ;
import static ru.yanus171.feedexfork.activity.HomeActivity.GetIsActionBarEntryListHidden;
import static ru.yanus171.feedexfork.activity.HomeActivity.GetIsStatusBarEntryListHidden;
import static ru.yanus171.feedexfork.adapter.DrawerAdapter.newNumber;
import static ru.yanus171.feedexfork.adapter.EntriesCursorAdapter.TakeMarkAsReadList;
import static ru.yanus171.feedexfork.adapter.EntriesCursorAdapter.getItemIsRead;
import static ru.yanus171.feedexfork.adapter.EntriesCursorAdapter.mMarkAsReadList;
import static ru.yanus171.feedexfork.fragment.EntryFragment.NEW_TASK_EXTRA;
import static ru.yanus171.feedexfork.fragment.EntryFragment.WHERE_SQL_EXTRA;
import static ru.yanus171.feedexfork.parser.OPML.FILENAME_DATETIME_FORMAT;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.DATE;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.LAST_READ_CONTENT_URI;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.LINK;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.TITLE;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.WHERE_FAVORITE;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.WHERE_NOT_FAVORITE;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.WHERE_READ;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.WHERE_UNREAD;
import static ru.yanus171.feedexfork.provider.FeedDataContentProvider.SetNotifyEnabled;
import static ru.yanus171.feedexfork.provider.FeedDataContentProvider.URI_ENTRIES_FOR_FEED;
import static ru.yanus171.feedexfork.provider.FeedDataContentProvider.notifyChangeOnAllUris;
import static ru.yanus171.feedexfork.service.FetcherService.Status;
import static ru.yanus171.feedexfork.service.LongOper.cancelRefresh;
import static ru.yanus171.feedexfork.utils.PrefUtils.PREF_ARTICLE_TAP_ENABLED_TEMP;
import static ru.yanus171.feedexfork.utils.PrefUtils.PREF_FORCE_ORIENTATION_BY_SENSOR;
import static ru.yanus171.feedexfork.utils.PrefUtils.SHOW_ARTICLE_BIG_IMAGE;
import static ru.yanus171.feedexfork.utils.PrefUtils.SHOW_ARTICLE_CATEGORY;
import static ru.yanus171.feedexfork.utils.PrefUtils.SHOW_ARTICLE_TEXT;
import static ru.yanus171.feedexfork.utils.PrefUtils.SHOW_ARTICLE_TEXT_PREVIEW;
import static ru.yanus171.feedexfork.utils.PrefUtils.SHOW_ARTICLE_URL;
import static ru.yanus171.feedexfork.utils.PrefUtils.SHOW_PROGRESS_INFO;
import static ru.yanus171.feedexfork.utils.StringUtils.DATE_FORMAT;
import static ru.yanus171.feedexfork.utils.UiUtils.CreateTextView;
import static ru.yanus171.feedexfork.view.EntryView.LoadIcon;
import static ru.yanus171.feedexfork.view.ImageDownloadNotifier.mImageDownloadObservable;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ContentProviderOperation;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences.OnSharedPreferenceChangeListener;
import android.database.Cursor;

import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Html;
import android.text.TextUtils;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AbsListView;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.SeekBar;
import android.widget.LinearLayout;
import android.util.TypedValue;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.pm.ShortcutInfoCompat;
import androidx.core.content.pm.ShortcutManagerCompat;
import androidx.core.graphics.drawable.IconCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.CursorLoader;
import androidx.loader.content.Loader;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import org.jetbrains.annotations.NotNull;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.Observable;
import java.util.Observer;

import ru.yanus171.feedexfork.Constants;
import ru.yanus171.feedexfork.MainApplication;
import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.activity.ArticleWebSearchActivity;
import ru.yanus171.feedexfork.activity.BaseActivity;
import ru.yanus171.feedexfork.activity.EntriesListTapActions;
import ru.yanus171.feedexfork.activity.GeneralPrefsActivity;
import ru.yanus171.feedexfork.activity.HomeActivity;
import ru.yanus171.feedexfork.activity.HomeActivityNewTask;
import ru.yanus171.feedexfork.adapter.DrawerAdapter;
import ru.yanus171.feedexfork.adapter.EntriesCursorAdapter;
import ru.yanus171.feedexfork.parser.FeedFilters;
import ru.yanus171.feedexfork.parser.OPML;
import ru.yanus171.feedexfork.provider.FeedData;
import ru.yanus171.feedexfork.provider.FeedData.EntryColumns;
import ru.yanus171.feedexfork.provider.FeedData.EntryLabelColumns;
import ru.yanus171.feedexfork.provider.FeedData.FeedColumns;
import ru.yanus171.feedexfork.provider.FeedDataContentProvider;
import ru.yanus171.feedexfork.service.FetcherService;
import ru.yanus171.feedexfork.utils.DebugApp;
import ru.yanus171.feedexfork.utils.Dog;
import ru.yanus171.feedexfork.utils.FeedOutOfUnread;
import ru.yanus171.feedexfork.utils.EntryUrlVoc;
import ru.yanus171.feedexfork.utils.GridLayoutPrefs;
import ru.yanus171.feedexfork.utils.Label;
import ru.yanus171.feedexfork.utils.LabelVoc;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.utils.Timer;
import ru.yanus171.feedexfork.utils.UiUtils;
import ru.yanus171.feedexfork.utils.WaitDialog;
import ru.yanus171.feedexfork.view.Entry;
import ru.yanus171.feedexfork.view.StatusText;

public class EntriesListFragment extends /*SwipeRefreshList*/Fragment implements Observer {
    public static final String LABEL_ID_EXTRA = "LABEL_ID";
    public static Uri mCurrentUri = null;
    public static final long ALL_LABELS = -2L;
    public AbsListView mListView;
    public boolean mIsSingleLabel = false;

    private static final String STATE_CURRENT_URI = "STATE_CURRENT_URI";
    private static final String STATE_SHOW_FEED_INFO = "STATE_SHOW_FEED_INFO";
    private static final String STATE_SHOW_TEXT_IN_ENTRY_LIST = "STATE_SHOW_TEXT_IN_ENTRY_LIST";
    private static final String STATE_SHOW_UNREAD_ONLY = "STATE_SHOW_UNREAD";
    // 白い熊: the state “Read” of the filter head's share bar (the counterpart of “Unread”).
    private static final String STATE_SHOW_READ_ONLY = "STATE_SHOW_READ";
    private static final String STATE_LAST_VISIBLE_ENTRY_ID = "STATE_LAST_VISIBLE_ENTRY_ID";
    private static final String STATE_LAST_VISIBLE_OFFSET = "STATE_LAST_VISIBLE_OFFSET";

    private static final int ENTRIES_LOADER_ID = 1;
    private static final int FILTERS_LOADER_ID = 3;
    private static final String STATE_OPTIONS = "STATE_OPTIONS";
    private static final long NO_LABEL = -1L;

    private boolean mShowFeedInfo = false;
    private boolean mShowTextInEntryList = false;
    private ArrayList<Integer> mEntryIdsToCancel = new ArrayList<>();
    private FloatingActionButton mFab;
    private boolean mNeedSetSelection = false;
    private long mLastVisibleTopEntryID = 0;
    private int mLastListViewTopOffset = 0;
    // The ids that were on screen, top row first. RestoreListScrollPosition walks it when the
    // anchor row itself is the article that was just read and has dropped out of the cursor.
    private final ArrayList<Long> mLastVisibleEntryIDList = new ArrayList<>();
    // The pixel top of each of those rows, same order, relative to the list padding.
    private final ArrayList<Integer> mLastVisibleEntryTopList = new ArrayList<>();
    private Menu mMenu = null;
    private TextView mTextViewFilterLabels = null;
    private FeedFilters mFilters = null;
    private boolean mIsResumed = false;
    private HashSet<Long> mLabelsID = new HashSet<>();
    private JSONObject mOptions;
    private EntriesCursorAdapter mEntriesCursorAdapter = null;
    private boolean mShowUnReadOnly = false;
    private static boolean mShowReadOnly = false;
    private EntriesFilterHead mFilterHead = null;
    // 白い熊: picking several articles at once (EntrySelection).
    private final EntrySelection mSelection = new EntrySelection( new EntrySelection.Host() {
        @Override public void onSelectionChanged() { applySelectionLook(); }
        @Override public void onSelectionEnded() { applySelectionLook(); }
        @Override public ArrayList<Long> allIds() {
            final ArrayList<Long> ids = new ArrayList<>();
            if ( mEntriesCursorAdapter != null )
                for ( int i = 0; i < mEntriesCursorAdapter.getCount(); i++ ) {
                    final long id = mEntriesCursorAdapter.getItemIDByPosition( i );
                    if ( id >= 0 ) ids.add( id );
                }
            return ids;
        }
        @Override public ArrayList<Long> idsBetween( long fromId, long toId ) {
            final ArrayList<Long> ids = new ArrayList<>();
            if ( mEntriesCursorAdapter == null )
                return ids;
            int a = mEntriesCursorAdapter.getItemPosition( fromId ), b = mEntriesCursorAdapter.getItemPosition( toId );
            if ( a < 0 ) a = b;
            if ( b < 0 ) return ids;
            for ( int i = Math.min( a, b ); i <= Math.max( a, b ); i++ ) {
                final long id = mEntriesCursorAdapter.getItemIDByPosition( i );
                if ( id >= 0 ) ids.add( id );
            }
            return ids;
        }
        @Override public void markSelected( ArrayList<Long> ids, boolean read ) { markSelectedAsReadUnRead( ids, read ); }
    } );

    public EntrySelection selection() { return mSelection; }

    /** 白い熊: whether the pill of this menu item is switched on. */
    public boolean isPillOn( int itemId ) {
        return itemId == R.id.menu_toogle_toogle_unread_all ? mShowUnReadOnly
                : itemId == R.id.menu_filter_head && mFilterHead != null && mFilterHead.isShown();
    }

    /** The open articles are marked in the list. */
    public void redrawCards() {
        if ( mEntriesCursorAdapter != null )
            mEntriesCursorAdapter.notifyDataSetChanged();
    }

    /** Back ends a selection first. */
    public boolean isSelecting() { return mSelection.isActive(); }

    public boolean selectionBack() {
        if ( !mSelection.isActive() )
            return false;
        mSelection.end();
        return true;
    }

    private void applySelectionLook() {
        final boolean on = mSelection.isActive();
        if ( mToolbar != null ) {
            if ( on && mSelectionBar == null && mBars.getParent() instanceof ViewGroup ) {
                final ViewGroup parent = (ViewGroup) mBars.getParent();
                mSelectionBar = mSelection.bar( getActivity() );
                parent.addView( mSelectionBar, parent.indexOfChild( mBars ) + 1,
                                new ViewGroup.LayoutParams( ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT ) );
            }
            mBars.setVisibility( on || GetIsActionBarEntryListHidden() ? View.GONE : View.VISIBLE );
        }
        if ( mSelectionBar != null )
            mSelectionBar.setVisibility( on ? View.VISIBLE : View.GONE );
        if ( mFilterHead != null )
            mFilterHead.view().setVisibility( on ? View.GONE : View.VISIBLE );
        if ( mListView != null )
            mListView.invalidateViews();
    }
    private View mSelectionBar = null;
    private EntriesSearch mEntriesSearch = new EntriesSearch();
    private boolean mIsSingleLabelWithoutChildren = false;
    private static final HashSet<String> mWasVisibleList = new HashSet<>();
    private EntriesListTapActions mTapActions = null;
    private Toolbar mToolbar = null;
    // 白い熊: the tabs and the pills, in the place of the toolbar.
    public ru.yanus171.feedexfork.sk.SkBars mBars = null;

    private boolean IsOldestFirst() { return mShowTextInEntryList || PrefUtils.getBoolean(PrefUtils.DISPLAY_OLDEST_FIRST, false); }
    private StatusText mStatusText = null;
    private int mStatus = 0;
    // 白い熊: the list is being read. A list that is left meanwhile hears nothing of the end, so its message
    // is taken away when it stops and comes back with it; else it stood over the article for good.
    private boolean mIsListLoading = false;

    private void showListLoading( boolean isLoading ) {
        mIsListLoading = isLoading;
        Status().End( mStatus );
        mStatus = 0;
        if ( isLoading && getLifecycle().getCurrentState().isAtLeast( androidx.lifecycle.Lifecycle.State.STARTED ) )
            mStatus = Status().Start( R.string.article_list_loading, true );
    }
    private HomeActivity mActivity = null;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        Timer timer = new Timer( "EntriesListFragment.onCreate" );
        mActivity = (HomeActivity) getActivity();
        setHasOptionsMenu(true);

        Dog.v( "EntriesListFragment.onCreate" );

        super.onCreate(savedInstanceState);

        if (savedInstanceState != null) {
            mCurrentUri = savedInstanceState.getParcelable(STATE_CURRENT_URI);
            mShowFeedInfo = savedInstanceState.getBoolean(STATE_SHOW_FEED_INFO);
            mShowTextInEntryList = savedInstanceState.getBoolean(STATE_SHOW_TEXT_IN_ENTRY_LIST);
            mShowUnReadOnly = savedInstanceState.getBoolean(STATE_SHOW_UNREAD_ONLY, PrefUtils.getBoolean(STATE_SHOW_UNREAD_ONLY, false ));
            mShowReadOnly = !mShowUnReadOnly && savedInstanceState.getBoolean(STATE_SHOW_READ_ONLY, PrefUtils.getBoolean(STATE_SHOW_READ_ONLY, false ));
            try {
                mOptions = savedInstanceState.containsKey( STATE_OPTIONS ) ? new JSONObject( savedInstanceState.getString( STATE_OPTIONS ) ) : new JSONObject();
            } catch (JSONException e) {
                e.printStackTrace();
            }
            Dog.v( String.format("EntriesListFragment.onCreate mShowUnRead = %b", mShowUnReadOnly) );

            //if ( mShowTextInEntryList )
            //    mNeedSetSelection = true;
            mEntriesCursorAdapter = new EntriesCursorAdapter(getActivity(), mCurrentUri, Constants.EMPTY_CURSOR, mShowFeedInfo, mShowTextInEntryList, mShowUnReadOnly, this);
        } else {
            mShowUnReadOnly = PrefUtils.getBoolean(STATE_SHOW_UNREAD_ONLY, false );
            mShowReadOnly = !mShowUnReadOnly && PrefUtils.getBoolean(STATE_SHOW_READ_ONLY, false );
        }

        timer.End();
    }

    @Override
    public void onStart() {
        super.onStart();
        if ( mIsListLoading && mStatus == 0 )
            mStatus = Status().Start( R.string.article_list_loading, true );
        Timer timer = new Timer( "EntriesListFragment.onStart" );

        PrefUtils.registerOnPrefChangeListener(mPrefListener);

        mFab = getActivity().findViewById(R.id.fab);
        mFab.setOnClickListener(v -> markVisibleArticlesAsReadUnRead( true ));
        mFab.setBackgroundTintList( android.content.res.ColorStateList.valueOf( Theme.GetChromeBgInt() ) );
        androidx.core.widget.ImageViewCompat.setImageTintList( mFab, android.content.res.ColorStateList.valueOf( Theme.GetChromeFgInt() ) );

        mLastVisibleTopEntryID = PrefUtils.getLong( STATE_LAST_VISIBLE_ENTRY_ID, -1 );
        mLastListViewTopOffset = PrefUtils.getInt( STATE_LAST_VISIBLE_OFFSET, 0 );
        UpdateActions();
        timer.End();
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
    }

    @Override
    public void onResume() {
        super.onResume();
        PrefUtils.putBoolean( PREF_ARTICLE_TAP_ENABLED_TEMP, true );
        mImageDownloadObservable.addObserver(this);
        mIsResumed = true;
        ApplyGridSettingsIfFoldChanged();
    }

    @Override
    public void onConfigurationChanged(@NonNull android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        ApplyGridSettingsIfFoldChanged();
    }

    @Override
    public void onPause() {
        mIsResumed = false;
        mImageDownloadObservable.deleteObserver( this);
        super.onPause();
    }

    // The StatusText subscribes to the process-wide static FetcherService.Status()
    // observable and holds this view tree's TextViews. Without unsubscribing, every
    // recreated HomeActivity (each fold/unfold of the Mate XT is a config change the
    // manifest does not handle) stayed reachable from that static forever.
    @Override
    public void onDestroyView() {
        if ( mStatusText != null ) {
            Status().deleteObserver( mStatusText );
            mStatusText = null;
        }
        super.onDestroyView();
    }

    @NotNull
    public String GetWhereSQL() {
        return filterWhere(true, true);
    }

    // 白い熊: the WHERE of the list, with or without the state and the labels — the filter head
    // counts each state and each label under the view's other filters.
    @NotNull
    String filterWhere(boolean withState, boolean withLabels) {
        String labelSQL = "";
        if ( mLabelsID.contains( ALL_LABELS ) )
            labelSQL = DB_AND + _ID + " IN ( SELECT " + EntryLabelColumns.ENTRY_ID + " FROM " + EntryLabelColumns.TABLE_NAME + ")";
        else if ( mIsSingleLabelWithoutChildren )
            labelSQL = DB_AND + _ID + " IN (SELECT " + EntryLabelColumns.ENTRY_ID + " FROM " + EntryLabelColumns.TABLE_NAME + " WHERE " +
                    EntryLabelColumns.LABEL_ID + " = " + GetSingleLabelID() + DB_AND +
                    EntryLabelColumns.ENTRY_ID + " NOT IN (SELECT " + EntryLabelColumns.ENTRY_ID + " FROM " + EntryLabelColumns.TABLE_NAME + " WHERE " + EntryLabelColumns.LABEL_ID + " <> " + GetSingleLabelID() + "))";
        else if ( !mLabelsID.isEmpty() ) {
            ArrayList<String> listCondition = new ArrayList<>();
            for( Long item: mLabelsID )
                listCondition.add( "(" + _ID + " IN ( SELECT " + EntryLabelColumns.ENTRY_ID + " FROM " + EntryLabelColumns.TABLE_NAME +
                        " WHERE " + EntryLabelColumns.LABEL_ID + " = " + item + "))" );
            labelSQL = DB_AND + TextUtils.join(DB_AND, listCondition);
        }
        if (!withLabels && !mIsSingleLabel && !mIsSingleLabelWithoutChildren)
            labelSQL = "";
        final String stateSQL = !withState ? ""
                : mShowUnReadOnly ? DB_AND + EntryColumns.WHERE_UNREAD
                : mShowReadOnly && filterStatesShown() ? DB_AND + EntryColumns.WHERE_READ : "";
        final String searchSQL = mEntriesSearch.getWhereClause().isEmpty() ? "" : DB_AND + "(" + mEntriesSearch.getWhereClause() + ")";
        // 白い熊: the Unread and All lists leave out the feeds kept out of them (FeedOutOfUnread), and with
        // the list everything built on this condition: its counts, “mark all as read”, “mark all visible”.
        // A label's own view (the same address as All) still shows them.
        final boolean isUnreadOrAll = EntryColumns.UNREAD_ENTRIES_CONTENT_URI.equals( mCurrentUri ) ||
            ( EntryColumns.CONTENT_URI.equals( mCurrentUri ) && !mIsSingleLabel && !mIsSingleLabelWithoutChildren && !mLabelsID.contains( ALL_LABELS ) );
        final String outSQL = isUnreadOrAll ? DB_AND + FeedOutOfUnread.WHERE_IN_UNREAD_AND_ALL : "";
        return EMPTY_WHERE_SQL + labelSQL + stateSQL + searchSQL + outSQL;
    }

    public void FilterByLabels() {
        LabelVoc.INSTANCE.showDialog(getContext(), R.string.filter_by_labels, true, mLabelsID, mEntriesCursorAdapter, (checkedLabels) -> {
            mLabelsID = checkedLabels;
            keepFilters();
            restartLoaders();
            UpdateActions();
            if ( mFilterHead != null )
                mFilterHead.update();
            return null;
        } );
    }



    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        Timer timer = new Timer( "EntriesListFragment.onCreateView" );

        getBaseActivity().mRootView = inflater.inflate(R.layout.fragment_entry_list, container, true);
        View rootView = getBaseActivity().mRootView;
        mTextViewFilterLabels = rootView.findViewById(R.id.filter_by_labels);
        mTextViewFilterLabels.setBackgroundColor(Theme.GetColorInt(Theme.TEXT_COLOR_BACKGROUND, R.string.default_text_color_background ) );
        mTextViewFilterLabels.setOnClickListener(view -> FilterByLabels());
        // 白い熊: the filter head (black-yellow skill, “Filters”) takes the place of the label line.
        {
            final ViewGroup column = (ViewGroup) mTextViewFilterLabels.getParent();
            mFilterHead = new EntriesFilterHead( this, getActivity() );
            column.addView( mFilterHead.view(), column.indexOfChild( mTextViewFilterLabels ),
                            new LinearLayout.LayoutParams( ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT ) );
        }
        mStatusText  = new StatusText(rootView.findViewById(R.id.statusText ),
                rootView.findViewById( R.id.errorText ),
                rootView.findViewById( R.id.progressBarLoader),
                rootView.findViewById( R.id.progressText ),
                Status());

        mToolbar = rootView.findViewById(R.id.toolbar);
        AppCompatActivity activity = ( ( AppCompatActivity )getActivity() );
        //mToolbar.setBackgroundColor( Theme.GetColorInt("toolBarColor",  ) );
        activity.setSupportActionBar( mToolbar );
        mBars = ru.yanus171.feedexfork.sk.SkBars.install( activity, mToolbar, ru.yanus171.feedexfork.sk.SkPills.Place.LIST, !mActivity.mIsNewTask, mActivity );
        if ( mBars.getLayoutParams() instanceof com.google.android.material.appbar.AppBarLayout.LayoutParams )
            ( (com.google.android.material.appbar.AppBarLayout.LayoutParams) mBars.getLayoutParams() ).setScrollFlags( 0 );

        getBaseActivity().mProgressBarRefresh = rootView.findViewById(R.id.progressBarRefresh);
        mListView = rootView.findViewById(android.R.id.list);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP)
            mListView.setNestedScrollingEnabled(true);
        mListView.setOnScrollListener(new AbsListView.OnScrollListener() {
            private int mScrollState = SCROLL_STATE_IDLE;

            // 白い熊: the tabs and pills roll up while the finger scrolls. A layout alone also calls
            // onScroll and must not roll them up again after a tap on the fold mark.
            private void followBars( AbsListView view, int first ) {
                if ( mBars == null || view.getChildCount() == 0 )
                    return;
                final View top = view.getChildAt( 0 );
                final int columns = view instanceof android.widget.GridView ? Math.max( 1, ((android.widget.GridView) view).getNumColumns() ) : 1;
                final int y = first / columns * top.getHeight() + view.getPaddingTop() - top.getTop();
                if ( mScrollState != SCROLL_STATE_IDLE || mScrollBar != null && mScrollBar.isHeld() || first == 0 && y <= 0 )
                    mBars.follow( y );
            }

            @Override
            public void onScrollStateChanged(AbsListView view, int scrollState) {
                mScrollState = scrollState;
                if ( scrollState != SCROLL_STATE_IDLE )
                    return;
                if ( mTapActions != null )
                    mTapActions.Update();
                UpdateHeader();
                //Dog.v( String.format( "EntriesListFragment.onScrollStateChanged(%d) last=%d count=%d", scrollState, mListView.getLastVisiblePosition(), mListView.getCount() ) );
            }

            @Override
            public void onScroll(AbsListView view, int firstVisibleItem, int visibleItemCount, int totalItemCount) {
                followBars( view, firstVisibleItem );
                if ( mScrollBar != null )
                    mScrollBar.update();
                if ( mFilterHead != null )
                    mFilterHead.onListScrolled( firstVisibleItem );
                if ( mEntriesCursorAdapter == null || !mIsResumed )
                    return;
                String item = new VisibleReadItem( GetUri(firstVisibleItem).toString(), false ).ToString();
                mWasVisibleList.add(item);
                if ( mShowTextInEntryList || isAlsoSetAsRead() ) {
                    final int pos = firstVisibleItem - 2;
                    final Uri uri = GetUri( pos );

                    synchronized( EntriesCursorAdapter.class ) {
                        if (mMarkAsReadList.add(uri.toString()) && !getItemIsRead(pos)) {
                            newNumber(mCurrentUri.getPathSegments().get(1), DrawerAdapter.NewNumberOperType.Update, true);
                            Dog.v( String.format( "EntriesListFragment.onScroll(%d, %d) id = %s", firstVisibleItem, visibleItemCount, uri.toString() ) );
                        }
                    }
                }
                {
                    // No `firstVisibleItem > 0` guard: sitting at the top of the list used to
                    // leave the anchor holding whatever it held before, so returning from the
                    // first article restored to a stale row.
                    mLastVisibleTopEntryID = mEntriesCursorAdapter.getItemId(firstVisibleItem);
                    View v = mListView.getChildAt(0);
                    mLastListViewTopOffset = (v == null) ? 0 : (v.getTop() - mListView.getPaddingTop());
                }
                {
                    ArrayList<Long> list = new ArrayList<>();
                    for ( int pos = firstVisibleItem; pos < firstVisibleItem + visibleItemCount; pos++ )
                        list.add( mEntriesCursorAdapter.getItemId( pos ) );
                    FetcherService.setEntryIDActiveList( list );
                    mLastVisibleEntryIDList.clear();
                    mLastVisibleEntryIDList.addAll( list );
                    mLastVisibleEntryTopList.clear();
                    for ( int i = 0; i < list.size(); i++ ) {
                        final View child = mListView.getChildAt( i );
                        mLastVisibleEntryTopList.add( child == null ? 0 : child.getTop() - mListView.getPaddingTop() );
                    }
                }
                Status().HideByScroll();

                //Dog.v( String.format( "EntriesListFragment.onScroll(%d, %d)", firstVisibleItem, visibleItemCount ) );
            }
        });

        if (mEntriesCursorAdapter != null) {
            SetListViewAdapter();
        }

        if ( mListView instanceof ListView )
            UiUtils.addEmptyFooterView((ListView)mListView, 90);

        TextView emptyView = CreateTextView( getContext() );
        emptyView.setText( getString( R.string.no_entries ) );
        mListView.setEmptyView( emptyView );
        mScrollBar = ru.yanus171.feedexfork.sk.SkScrollBar.over( (ViewGroup) rootView.findViewById( R.id.pageUpBtnFS ).getParent(),
                mListView, rootView.findViewById( R.id.statusLayout ), new ListScroll() );

        UpdateHeader();
        timer.End();
        return rootView;
    }


    public void UpdateHeader() {
        if ( mListView == null || getActivity() == null )
            return;
        if ( mFilterHead != null )
            mFilterHead.applyShown( !GetIsActionBarEntryListHidden() );
        if ( mScrollBar != null )
            mScrollBar.update();
    }

    // 白い熊: the scroll bar and the count of the list. Everything is reckoned in lines of cards.
    private ru.yanus171.feedexfork.sk.SkScrollBar mScrollBar = null;
    private class ListScroll implements ru.yanus171.feedexfork.sk.SkScrollBar.Source {
        private float mLine, mAt, mRoom; // height of a line; lines above the edge; lines there are to scroll
        private int mColumns;
        private boolean mAtEnd;

        private boolean read() {
            final int shown = mListView.getChildCount(), all = mListView.getCount();
            if ( shown == 0 || all == 0 )
                return false;
            mColumns = mListView instanceof android.widget.GridView ? Math.max( 1, ((android.widget.GridView) mListView).getNumColumns() ) : 1;
            final int first = mListView.getFirstVisiblePosition(), last = first + shown - 1;
            final int top = mListView.getChildAt( 0 ).getTop(), lines = last / mColumns - first / mColumns + 1;
            int bottom = 0;
            for ( int i = Math.max( 0, shown - mColumns ); i < shown; i++ )
                bottom = Math.max( bottom, mListView.getChildAt( i ).getBottom() );
            mLine = Math.max( 1, ( bottom - top ) / (float) lines );
            final int height = mListView.getHeight() - mListView.getPaddingTop() - mListView.getPaddingBottom();
            mAt = first / mColumns + ( mListView.getPaddingTop() - top ) / mLine;
            mRoom = ( all - 1 ) / mColumns + 1 - height / mLine;
            mAtEnd = last >= all - 1 && bottom <= mListView.getHeight() - mListView.getPaddingBottom() + 1;
            return !( mAtEnd && first == 0 && top >= mListView.getPaddingTop() );
        }
        @Override public float part() {
            if ( !read() )
                return -1;
            return mAtEnd || mRoom <= 0 ? 1 : Math.max( 0, Math.min( 1, mAt / mRoom ) );
        }
        @Override public void scrollTo( float part ) {
            if ( !read() )
                return;
            if ( part >= 1 ) {
                goToEnd();
                return;
            }
            final float target = part * Math.max( 0, mRoom ), way = ( target - mAt ) * mLine;
            if ( Math.abs( way ) < mListView.getHeight() * 0.8f )
                mListView.scrollListBy( Math.round( way ) );
            else
                mListView.setSelection( Math.min( mListView.getCount() - 1, (int) target * mColumns ) );
        }
        @Override public String count() {
            final int all = mListView.getCount();
            return all == 0 || mListView.getChildCount() == 0 ? "" : ( mListView.getLastVisiblePosition() + 1 ) + "/" + all;
        }
        @Override public View corner() { return mFab; }
    }

    private void goToEnd() {
        final int last = mListView.getCount() - 1;
        if ( last < 0 )
            return;
        if ( mListView.getLastVisiblePosition() < last )
            mListView.setSelection( last );
        mListView.post( () -> {
            if ( mListView == null )
                return;
            if ( mListView.getLastVisiblePosition() < mListView.getCount() - 1 )
                mListView.setSelection( mListView.getCount() - 1 );
            else
                mListView.scrollListBy( mListView.getHeight() / 2 ); // the last line whole
        } );
    }

    // 白い熊: where a list begins. An open tab comes back where it was left; a new one at its oldest
    // article (sk_new_tab_oldest). Not “Last read”; nor a feed that marks as read what scrolls out at
    // the top: from the end upwards that would be articles never seen.
    private void GoToStart() {
        final org.json.JSONObject place = mActivity == null || mActivity.mIsNewTask ? null : ru.yanus171.feedexfork.sk.SkTabs.place();
        if ( place != null && mEntriesCursorAdapter.getCount() > 0 ) {
            final org.json.JSONArray ids = place.optJSONArray( "ids" ), tops = place.optJSONArray( "tops" );
            for ( int i = 0; ids != null && i < ids.length(); i++ ) {
                final int pos = mEntriesCursorAdapter.GetPosByID( ids.optLong( i ) );
                if ( pos != -1 ) {
                    SetSelectionFromTop( pos, tops == null ? 0 : tops.optInt( i ) );
                    return;
                }
            }
            SetSelectionFromTop( Math.min( place.optInt( "at" ), mEntriesCursorAdapter.getCount() - 1 ), 0 );
            return;
        }
        if ( PrefUtils.getBoolean( "sk_new_tab_oldest", true ) && !LAST_READ_CONTENT_URI.equals( mCurrentUri )
                && ( IsOldestFirst() || mOptions == null || !isAlsoSetAsRead() ) ) {
            if ( IsOldestFirst() )
                mListView.setSelection( 0 );
            else
                goToEnd();
        } else
            mListView.setSelection( mEntriesCursorAdapter.getInitialPosition( IsOldestFirst() ) );
    }

    private void KeepPlace() {
        if ( mActivity == null || mActivity.mIsNewTask || mListView == null || mLastVisibleEntryIDList.isEmpty() )
            return;
        try {
            ru.yanus171.feedexfork.sk.SkTabs.keepPlace( new org.json.JSONObject().put( "at", mListView.getFirstVisiblePosition() )
                    .put( "ids", new org.json.JSONArray( mLastVisibleEntryIDList ) )
                    .put( "tops", new org.json.JSONArray( mLastVisibleEntryTopList ) ) );
        } catch ( org.json.JSONException e ) {
            e.printStackTrace();
        }
    }

    public static void ShowDeleteDialog(Context context, final String title, final long id, final String entryLink) {
        AlertDialog dialog = new AlertDialog.Builder(context) //
                .setIcon(android.R.drawable.ic_dialog_alert) //
                .setTitle( R.string.question_delete_entry ) //
                .setMessage( title ) //
                .setPositiveButton(android.R.string.yes, (dialog1, which) -> new Thread() {
                    @Override
                    public void run() {
                        ContentResolver cr = MainApplication.getContext().getContentResolver();
                        cr.delete(EntryColumns.CONTENT_URI(id), null, null);
                        ru.yanus171.feedexfork.sk.SkTabs.closeEntry(id);
                        EntryUrlVoc.INSTANCE.remove( entryLink );
                    }
                }.start()).setNegativeButton(android.R.string.no, null).create();
        dialog.getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        dialog.show();
        Theme.TintDialog( dialog );
    }


    @Override
    public void onStop() {
        Status().End( mStatus );
        mStatus = 0;
        PrefUtils.unregisterOnPrefChangeListener(mPrefListener);

        PrefUtils.putLong( STATE_LAST_VISIBLE_ENTRY_ID, mLastVisibleTopEntryID );
        PrefUtils.putInt( STATE_LAST_VISIBLE_OFFSET, mLastListViewTopOffset );
        KeepPlace();

        ApplyOldAndReadArticleList();

        mFab = null;

        super.onStop();
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        outState.putParcelable(STATE_CURRENT_URI, mCurrentUri);
        outState.putBoolean(STATE_SHOW_FEED_INFO, mShowFeedInfo);
        outState.putBoolean(STATE_SHOW_TEXT_IN_ENTRY_LIST, mShowTextInEntryList);
        outState.putBoolean(STATE_SHOW_UNREAD_ONLY, mShowUnReadOnly);
        outState.putBoolean(STATE_SHOW_READ_ONLY, mShowReadOnly);
        if ( mOptions != null )
            outState.putString( STATE_OPTIONS, mOptions.toString() );
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        mMenu = menu;
        menu.clear(); // This is needed to remove a bug on Android 4.0.3

        inflater.inflate(R.menu.entry_list, menu);

        // 白い熊: the search lives in the filter head's field now; a top-bar button opens the head.
        menu.findItem(R.id.menu_search).setVisible(false);
        UpdateActions();

        super.onCreateOptionsMenu(menu, inflater);
    }

    @Override
    public void onPrepareOptionsMenu (Menu menu) {
        menu.findItem( R.id.menu_show_article_url_toggle).setChecked(PrefUtils.getBoolean( SHOW_ARTICLE_URL, false ));
        menu.findItem( R.id.menu_show_article_category_toggle).setChecked(PrefUtils.getBoolean( PrefUtils.SHOW_ARTICLE_CATEGORY, true ));
        menu.findItem( R.id.menu_show_article_text_toggle).setChecked( PrefUtils.getBoolean( PrefUtils.SHOW_ARTICLE_TEXT, false ));
        menu.findItem( R.id.menu_show_article_text_preview_toggle).setChecked( PrefUtils.getBoolean( PrefUtils.SHOW_ARTICLE_TEXT_PREVIEW, false ));
        menu.findItem( R.id.menu_show_article_big_image_toggle ).setChecked( PrefUtils.getBoolean( PrefUtils.SHOW_ARTICLE_BIG_IMAGE, false ));
        menu.findItem( R.id.menu_show_progress_info).setChecked(PrefUtils.getBoolean( PrefUtils.SHOW_PROGRESS_INFO, false ));
        menu.findItem( R.id.menu_show_article_text_toggle ).setEnabled( !mShowTextInEntryList );
        menu.findItem( R.id.menu_delete_before_today ).setVisible( DeleteBeforeToday.isFor( mCurrentUri ) );
        menu.findItem( R.id.menu_copy_feed ).setVisible( IsFeedUri( mCurrentUri ) );
        menu.findItem( R.id.menu_edit_feed ).setVisible( IsFeedUri( mCurrentUri ) );
        menu.findItem( R.id.menu_full_screen ).setChecked(GetIsStatusBarEntryListHidden() );
        menu.findItem( R.id.menu_force_orientation_by_sensor ).setChecked( PrefUtils.isForceOrientationBySensor() );
        menu.findItem( R.id.menu_actionbar_visible ).setChecked(!GetIsActionBarEntryListHidden() );
        menu.findItem( R.id.menu_actionbar_visible).setVisible( PrefUtils.isTapActionEnabled() );
        menu.findItem( R.id.menu_show_article_text_toggle ).setEnabled( !mShowTextInEntryList );
        menu.findItem( R.id.menu_show_article_text_preview_toggle ).setEnabled( !mShowTextInEntryList );
        menu.findItem( R.id.menu_show_article_big_image_toggle ).setEnabled( !mShowTextInEntryList && PrefUtils.IsShowArticleBigImagesEnabled( mCurrentUri ) );
        boolean gridModeMenu = PrefUtils.getBoolean( "list_layout_grid", true );
        if ( menu.findItem( R.id.menu_grid_layout ) != null ) menu.findItem( R.id.menu_grid_layout ).setVisible( gridModeMenu );
        if ( menu.findItem( R.id.menu_grid_title_font ) != null ) menu.findItem( R.id.menu_grid_title_font ).setVisible( gridModeMenu );
        if ( mBars != null )
            mBars.bindMenu( menu );

    }
    @SuppressLint("Range")
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.menu_filter_head: {
                mFilterHead.toggle();
                return true;
            }
            case R.id.menu_grid_layout: {
                ShowGridLayoutDialog();
                return true;
            }
            case R.id.menu_grid_title_font: {
                ShowTitleFontPickerDialog();
                return true;
            }
            case R.id.menu_article_web_search: {
                startActivity(new Intent( Intent.ACTION_WEB_SEARCH )
                        .setPackage( getContext().getPackageName() )
                        .setClass(getContext(), ArticleWebSearchActivity.class));
                break;
            }
            case R.id.menu_add_feed: {
                startActivity( new Intent( Intent.ACTION_INSERT ).setData(FeedColumns.CONTENT_URI ) );
                break;
            }

            case R.id.menu_share_starred_articles_via_file: {
                shareArticleListViaFile( true );
                return true;
            }
            case R.id.menu_share_starred_articles_via_text: {
                shareArticleListViaText( true );
                return true;
            }
            case R.id.menu_share_all_articles_via_file: {
                shareArticleListViaFile( false );
                return true;
            }
            case R.id.menu_share_all_articles_via_text: {
                shareArticleListViaText( false );
                return true;
            }

            case R.id.menu_refresh: {
                startRefresh();
                return true;
            }

            case R.id.menu_start_auto_refersh: {
                FetcherService.Start(FetcherService.GetIntent(Constants.FROM_AUTO_REFRESH), true);
                return true;
            }

            case R.id.menu_cancel_refresh: {
                cancelRefresh();
                return true;
            }

            case R.id.menu_unstarr_articles: {
                unstarArticles();
                return true;
            }

            case R.id.menu_reset_feed_and_delete_all_articles: {
                resetFeedAndDeleteAllArticles();
                return true;
            }
            case R.id.menu_mark_all_visible_as_read: {
                markVisibleArticlesAsReadUnRead(true );
                return true;
            }
            case R.id.menu_mark_all_visible_as_unread: {
                markVisibleArticlesAsReadUnRead(false );
                return true;
            }
            case R.id.menu_delete_old: {
                FetcherService.Start(FetcherService.GetIntent(Constants.FROM_DELETE_OLD ), false );
                return true;
            }
            case R.id.menu_delete_before_today: {
                DeleteBeforeToday.ask( getActivity(), mCurrentUri );
                return true;
            }
            case R.id.menu_reload_all_texts: {
                FetcherService.Start(FetcherService.GetIntent(Constants.FROM_RELOAD_ALL_TEXT )
                        .setData( mCurrentUri )
                        .putExtra( WHERE_SQL_EXTRA, GetWhereSQL() ), false );
                return true;
            }
            case R.id.menu_show_article_url_toggle: {
                PrefUtils.toggleBoolean( SHOW_ARTICLE_URL, false );
                item.setChecked( PrefUtils.getBoolean( SHOW_ARTICLE_URL, false ) );
                mEntriesCursorAdapter.notifyDataSetChanged();
                return true;
            }
            case R.id.menu_show_article_text_preview_toggle: {
                PrefUtils.toggleBoolean( SHOW_ARTICLE_TEXT_PREVIEW, false );
                item.setChecked( PrefUtils.getBoolean( SHOW_ARTICLE_TEXT_PREVIEW, false ) );
                mEntriesCursorAdapter.notifyDataSetChanged();
                return true;
            }
            case R.id.menu_show_article_big_image_toggle: {
                PrefUtils.toggleBoolean( SHOW_ARTICLE_BIG_IMAGE, false );
                item.setChecked( PrefUtils.getBoolean( SHOW_ARTICLE_BIG_IMAGE, false ) );
                mEntriesCursorAdapter.notifyDataSetChanged();
                return true;
            }
            case R.id.menu_show_article_category_toggle: {
                PrefUtils.toggleBoolean( SHOW_ARTICLE_CATEGORY, true );
                item.setChecked( PrefUtils.getBoolean( SHOW_ARTICLE_CATEGORY, true ) );
                mEntriesCursorAdapter.notifyDataSetChanged();
                return true;
            }
            case R.id.menu_show_article_text_toggle: {
                PrefUtils.toggleBoolean( SHOW_ARTICLE_TEXT, false );
                item.setChecked( PrefUtils.getBoolean( SHOW_ARTICLE_TEXT, false ) );
                mEntriesCursorAdapter.notifyDataSetChanged();
                return true;
            }
            case R.id.menu_show_progress_info: {
                PrefUtils.toggleBoolean( SHOW_PROGRESS_INFO, false ) ;
                item.setChecked( PrefUtils.getBoolean( SHOW_PROGRESS_INFO, false ) );
                break;
            }
            case R.id.menu_create_backup: {
                OPML.OnMenuExportImportClick( getActivity(), OPML.ExportImport.Backup );
                return true;
            }
            case R.id.menu_create_auto_backup: {
                FetcherService.Start(FetcherService.GetIntent(Constants.FROM_AUTO_BACKUP ), false );
                return true;
            }
            case R.id.menu_import_from_backup: {
                OPML.OnMenuExportImportClick(getActivity(), OPML.ExportImport.Import );
                return true;
            }
            case R.id.menu_add_feed_shortcut: {
                addShortcut();
                return true;
            }
            case R.id.menu_toogle_toogle_unread_all: {
                // 白い熊: Unread ↔ All, kept in step with the filter head's state chips (a Read-only
                // state set in the head counts as “not unread only” and goes to All).
                filterSetState( mShowUnReadOnly ? null : EntriesFilterHead.STATE_UNREAD );
                filterChanged();
                return true;
            }
            case R.id.menu_force_orientation_by_sensor: {
                item.setChecked( !item.isChecked() );
                PrefUtils.putBoolean( PREF_FORCE_ORIENTATION_BY_SENSOR, item.isChecked() );
                getBaseActivity().applyOrientation();
                break;
            }
            case R.id.menu_full_screen: {
                mActivity.setFullScreen(!GetIsStatusBarEntryListHidden(), GetIsActionBarEntryListHidden() );
                item.setChecked( GetIsStatusBarEntryListHidden() );
                break;
            }
            case R.id.menu_actionbar_visible: {
                mActivity.setFullScreen( GetIsStatusBarEntryListHidden(), !GetIsActionBarEntryListHidden() );
                item.setChecked( !GetIsActionBarEntryListHidden() );
                break;
            }
            case R.id.menu_filter_by_labels: {
                FilterByLabels();
                break;
            }
            case R.id.menu_edit_feed: {
                if ( IsFeedUri( mCurrentUri) ) {
                    final String feedID = mCurrentUri.getPathSegments().get(1);
                    startActivity(new Intent(Intent.ACTION_EDIT).setData(FeedColumns.CONTENT_URI(feedID)));
                }
                break;
            }
            case R.id.menu_copy_feed: {
                copyFeed();
                return true;
            }
            case R.id.menu_send_report: {
                DebugApp.SendReport( getContext() );
                return true;
            }

        }
        return super.onOptionsItemSelected(item);
    }


    public void setData(Uri uri, boolean showFeedInfo, boolean showTextInEntryList, JSONObject options) {
        mOptions = options;
        if ( getActivity() == null ) // during configuration changes
            return;
        Timer timer = new Timer( "EntriesListFragment.setData" );

        Dog.v( String.format( "EntriesListFragment.setData( %s )", uri.toString() ) );
        mSelection.end(); // 白い熊: another list: the selection does not carry over
        mCurrentUri = uri;
        mLastVisibleEntryIDList.clear();
        mLastVisibleEntryTopList.clear();
        mLastVisibleTopEntryID = -1;
        mShowFeedInfo = showFeedInfo;
        mShowTextInEntryList = showTextInEntryList;

        ApplyOldAndReadArticleList();

        mEntriesCursorAdapter = new EntriesCursorAdapter(getActivity(), mCurrentUri, Constants.EMPTY_CURSOR, mShowFeedInfo, mShowTextInEntryList, mShowUnReadOnly, this);
        SetListViewAdapter();
        if (mListView instanceof ListView) ((ListView)mListView).setDividerHeight( mShowTextInEntryList ? 10 : 0 );
        if (mCurrentUri != null)
            restartLoaders();

        UpdateHeader();
        UpdateActions();
        if ( mStatusText != null )
            mStatusText.SetFeedID( mCurrentUri );
        timer.End();
    }

    public static boolean IsFeedUri( Uri uri ) {
        boolean result = false;
        if ( uri != null && uri.getPathSegments().size() > 1 )
            try {
                long feedID = Long.parseLong(uri.getPathSegments().get(1));
                result = feedID != Long.parseLong( FetcherService.GetExtrenalLinkFeedID() ) && !uri.toString().contains( "/group" );
            } catch ( NumberFormatException ignored ) { }
        return result;
    }

    public static void SetItemsAsRead(ArrayList<String> uriList) {
        final ArrayList<ContentProviderOperation> updates = new ArrayList<>();
        for (String data : uriList) {
            updates.add(
                    ContentProviderOperation.newUpdate(Uri.parse(data))
                            .withValues(FeedData.getReadContentValues())
                            .withSelection(EntryColumns.WHERE_UNREAD, null)
                            .build());
        }
        if (!updates.isEmpty()) {
            ContentResolver cr = MainApplication.getContext().getContentResolver();
            try {
                cr.applyBatch(FeedData.AUTHORITY, updates);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
    @Override
    public void update(Observable observable, Object o) {
        if ( o instanceof Entry && mEntriesCursorAdapter != null ) {
            final Entry entry = (Entry) o;
            if (entry.mRestorePosition ) {
                final int pos = mEntriesCursorAdapter.GetPosByID(entry.mID);
                if (pos >= mListView.getFirstVisiblePosition() && pos <= mListView.getLastVisiblePosition()) {
                    mEntriesCursorAdapter.mIgnoreClearContentVocOnCursorChange = true;
                    mEntriesCursorAdapter.notifyDataSetChanged();
                    RestoreListScrollPosition();
                }
            } else
                mEntriesCursorAdapter.notifyDataSetChanged();
        } else if ( o instanceof EntriesCursorAdapter.ListViewTopPos) {
            mListView.setSelection( ((EntriesCursorAdapter.ListViewTopPos)o).mPos );
        }
    }

    public void ClearSingleLabel() {
        mIsSingleLabel = false;
        mLabelsID.clear();
        mIsSingleLabelWithoutChildren = false;
    }
    public void SetSingleLabel( Long id ) {
        mIsSingleLabel = id != NO_LABEL;
        mLabelsID.clear();
        if ( id != NO_LABEL )
            mLabelsID.add( id );
        mIsSingleLabelWithoutChildren = false;
    }
    public void SetChildLabel( long parentLabelId, long childLabelId ) {
        if ( parentLabelId == childLabelId ) {
            SetSingleLabel( parentLabelId );
            mIsSingleLabelWithoutChildren = parentLabelId != NO_LABEL && parentLabelId != ALL_LABELS;
            return;
        }
        mIsSingleLabel = false;
        mIsSingleLabelWithoutChildren = false;
        mLabelsID.clear();
        mLabelsID.add( parentLabelId );
        mLabelsID.add( childLabelId );

    }

    public boolean IsAllLabels() {
        return mIsSingleLabel && mLabelsID.contains( ALL_LABELS );
    }

    public Long GetSingleLabelID() {
        return mLabelsID.size() == 1 && mIsSingleLabel ? (Long) mLabelsID.toArray()[0] : NO_LABEL;
    }

    // ---- 白い熊: what the filter head (EntriesFilterHead) reads and sets -----------------------

    Uri filterUri() { return mCurrentUri; }

    /** Unread / Read mean something here: not in the “Unread” view, where every article is unread. */
    boolean filterStatesShown() {
        return mCurrentUri == null || FeedDataContentProvider.URI_MATCHER.match(mCurrentUri) != FeedDataContentProvider.URI_UNREAD_ENTRIES;
    }

    /** The labels are a filter of their own except in a label's own view. */
    boolean filterLabelsShown() {
        return !mIsSingleLabel && !mIsSingleLabelWithoutChildren && !mLabelsID.contains( ALL_LABELS );
    }

    String filterState() {
        return mShowUnReadOnly ? EntriesFilterHead.STATE_UNREAD : mShowReadOnly ? EntriesFilterHead.STATE_READ : null;
    }

    void filterSetState( String state ) {
        mShowUnReadOnly = EntriesFilterHead.STATE_UNREAD.equals( state );
        mShowReadOnly = EntriesFilterHead.STATE_READ.equals( state );
    }

    HashSet<Long> filterLabels() { return mLabelsID; }

    String filterSearchText() { return mEntriesSearch.getSearchText(); }

    void filterSetSearchText( String text ) {
        if ( text.equals( mEntriesSearch.getSearchText() ) )
            return;
        mEntriesSearch.setSearchText( text );
        filterChanged();
    }

    void filterOpenMenu() {
        if ( mBars != null )
            mBars.openWholeMenu();
    }

    // The filters are the shown tab's own (SkTabs.showView) and are written at once.
    private void keepFilters() {
        if ( mActivity == null || mActivity.mIsNewTask )
            return;
        PrefUtils.putBoolean( STATE_SHOW_UNREAD_ONLY, mShowUnReadOnly );
        PrefUtils.putBoolean( STATE_SHOW_READ_ONLY, mShowReadOnly );
        PrefUtils.putString( ru.yanus171.feedexfork.sk.SkTabs.VIEW_SEARCH, filterSearchText() );
        PrefUtils.putString( ru.yanus171.feedexfork.sk.SkTabs.VIEW_LABELS, filterLabelsShown() ? TextUtils.join( ",", mLabelsID ) : "" );
    }

    /** Before setData: the filters and the look of the tab with this list. */
    public void enterTab( String address ) {
        KeepPlace(); // of the list that leaves
        ru.yanus171.feedexfork.sk.SkTabs.showView( address );
        mShowUnReadOnly = PrefUtils.getBoolean( STATE_SHOW_UNREAD_ONLY, false );
        mShowReadOnly = !mShowUnReadOnly && PrefUtils.getBoolean( STATE_SHOW_READ_ONLY, false );
        mEntriesSearch.setSearchText( PrefUtils.getString( ru.yanus171.feedexfork.sk.SkTabs.VIEW_SEARCH, "" ) );
        if ( !address.contains( "#" ) ) { // a label's own view has its labels from the address
            mLabelsID.clear();
            for ( String id : PrefUtils.getString( ru.yanus171.feedexfork.sk.SkTabs.VIEW_LABELS, "" ).split( "," ) )
                if ( !id.isEmpty() && LabelVoc.INSTANCE.get( Long.parseLong( id ) ) != null )
                    mLabelsID.add( Long.parseLong( id ) );
        }
        if ( mFilterHead != null )
            mFilterHead.showSearchText();
        if ( mBars != null )
            mBars.updatePills();
    }

    /** A filter changed: the list is loaded again (the head is redrawn when it arrives). */
    void filterChanged() {
        keepFilters();
        if ( mCurrentUri != null )
            restartLoaders();
        UpdateActions();
        if ( mFilterHead != null )
            mFilterHead.update();
    }

    //============END OF PUBLIC ===========================================================

    private void addShortcut() {
        if ( ShortcutManagerCompat.isRequestPinShortcutSupported(getContext()) ) {
            //Adding shortcut for MainActivity on Home screen

            String name = "";
            IconCompat image = null;
            String feedUrl = "";
            String iconUrl = "";
            if ( IsAllLabels() ) {
                name = getContext().getString( R.string.labels_group_title );
                image = IconCompat.createWithResource(getContext(), R.drawable.label_brown_small);
            } else if ( mIsSingleLabel ) {
                name = LabelVoc.INSTANCE.get(GetSingleLabelID()).mName;
                image = IconCompat.createWithResource(getContext(), R.drawable.label_brown_small);
            } else if ( EntryColumns.CONTENT_URI.equals(mCurrentUri) ) {
                name = getContext().getString(R.string.all_entries);
                image = IconCompat.createWithResource( getContext(), R.drawable.cup_new_pot);
            } else if ( EntryColumns.FAVORITES_CONTENT_URI.equals(mCurrentUri) ) {
                name = getContext().getString(R.string.favorites);
                image = IconCompat.createWithResource( getContext(), R.drawable.cup_new_star );
            } else if ( EntryColumns.LAST_READ_CONTENT_URI.equals(mCurrentUri) ) {
                name = getContext().getString(R.string.last_read);
                image = IconCompat.createWithResource( getContext(), R.drawable.cup_new_load_now );
            } else if ( EntryColumns.UNREAD_ENTRIES_CONTENT_URI.equals(mCurrentUri) ) {
                name = getContext().getString( R.string.unread_entries );
                image = IconCompat.createWithResource(getContext(), R.drawable.cup_new_unread);
            } else if ( EntryColumns.ENTRIES_FOR_FEED_CONTENT_URI( FetcherService.GetExtrenalLinkFeedID() ).equals(mCurrentUri) ) {
                name = getContext().getString( R.string.externalLinks );
                image = IconCompat.createWithResource(getContext(), R.drawable.cup_new_load_later);
            } else {
                long feedID = Long.parseLong( mCurrentUri.getPathSegments().get(1) );
                Cursor cursor = getContext().getContentResolver().query(FeedColumns.CONTENT_URI(feedID),
                        new String[]{FeedColumns.NAME, FeedColumns.ICON_URL },
                        null, null, null);
                if (cursor.moveToFirst()) {
                    name = cursor.getString(0);
                    if (!cursor.isNull(2) )
                        feedUrl = cursor.getString( 2 );
                    if (!cursor.isNull(1) )
                        iconUrl = cursor.getString(1);
                }
                cursor.close();
            }

            final Intent intent =
                    new Intent(getContext(), HomeActivityNewTask.class)
                            .setFlags( Intent.FLAG_ACTIVITY_CLEAR_TASK )
                            .setAction(Intent.ACTION_MAIN).setData( mCurrentUri )
                            .putExtra( NEW_TASK_EXTRA, true );

            if ( !feedUrl.isEmpty() )
                intent.putExtra( Constants.EXTRA_LINK, feedUrl );
            if ( mIsSingleLabel )
                intent.putExtra(LABEL_ID_EXTRA, GetSingleLabelID());
            final String finalIconUrl = iconUrl;
            final String finalName = name;
            final IconCompat finalImage = image;
            new WaitDialog(getActivity(), R.string.downloadImage, () -> {
                final IconCompat icon = (finalImage == null) ? LoadIcon(finalIconUrl, null) : finalImage;
                getActivity().runOnUiThread(() -> {

                    ShortcutInfoCompat pinShortcutInfo = new ShortcutInfoCompat.Builder(getContext(), mCurrentUri.toString() + intent.getLongExtra(LABEL_ID_EXTRA, 0))
                            .setIcon(icon)
                            .setShortLabel(finalName)
                            .setIntent(intent)
                            .setLongLived()
                            .build();
                    ShortcutManagerCompat.requestPinShortcut( getContext(), pinShortcutInfo, null);
                    if(Build.VERSION.SDK_INT< Build.VERSION_CODES.O)
                        UiUtils.styledToast(
                                getContext(),R.string.new_feed_shortcut_added,Toast.LENGTH_LONG);
                });
            }).execute();
        } else
            UiUtils.styledToast( getContext(), R.string.new_feed_shortcut_add_failed, Toast.LENGTH_LONG );
    }

    private Uri GetUri(int pos) {
        final long id = mEntriesCursorAdapter.getItemId(pos);
        return EntriesCursorAdapter.EntryUri(id);
    }

    private static void SetVisibleItemsAsOld(HashSet<String> uriList) {
        final ArrayList<ContentProviderOperation> updates = new ArrayList<>();
        for (String data : uriList) {
            VisibleReadItem item = new VisibleReadItem( data );
            updates.add(
                    ContentProviderOperation.newUpdate(Uri.parse(item.mUri))
                            .withValues(FeedData.getOldContentValues())
                            .withSelection(EntryColumns.WHERE_NEW, null)
                            .build());
            if ( item.mIsRead )
                updates.add(
                        ContentProviderOperation.newUpdate(Uri.parse(item.mUri))
                                .withValues(FeedData.getReadContentValues())
                                .withSelection(EntryColumns.WHERE_UNREAD, null)
                                .build());
        }
        if (!updates.isEmpty()) {
            ContentResolver cr = MainApplication.getContext().getContentResolver();
            try {
                cr.applyBatch(FeedData.AUTHORITY, updates);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

    }

    private static class VisibleReadItem {
        final String ITEM_SEP = "__####__";

        String mUri;
        Boolean mIsRead = false;
        public VisibleReadItem( String uri, boolean isRead ) {
            mUri = uri;
            mIsRead = isRead;
        }
        public VisibleReadItem( String data ) {
            String[] list = TextUtils.split( data, ITEM_SEP );
            mIsRead = Boolean.parseBoolean( list[0] );
            mUri = list[1];
        }
        String ToString() {
            return mIsRead.toString() + ITEM_SEP + mUri;
        }
    }

    private final LoaderManager.LoaderCallbacks<Cursor> mLoader = new LoaderManager.LoaderCallbacks<Cursor>() {
        @NonNull
        @Override
        public Loader<Cursor> onCreateLoader(int id, Bundle args) {
            if ( id == ENTRIES_LOADER_ID ) {
                Timer.Start(ENTRIES_LOADER_ID, "EntriesListFr.onCreateLoader");

                String entriesOrder = IsOldestFirst() ? DB_ASC : DB_DESC;
                String[] projection = EntryColumns.PROJECTION_WITH_TEXT;
                String orderField = mCurrentUri == LAST_READ_CONTENT_URI ? EntryColumns.READ_DATE: DATE;
                CursorLoader cursorLoader = new CursorLoader(getActivity(), mCurrentUri, projection, GetWhereSQL(), null, orderField + entriesOrder);
                cursorLoader.setUpdateThrottle(150);
                showListLoading( true );
                return cursorLoader;
            } else if ( id == FILTERS_LOADER_ID) {
                Timer.Start(FILTERS_LOADER_ID, "EntriesListFr.Filters.onCreateLoader");
                final String feedID = mCurrentUri.getPathSegments().get(1);
                CursorLoader cursorLoader = new CursorLoader(getActivity(), FeedFilters.getCursorUri(feedID), FeedFilters.getCursorProjection(), null, null, null);
                cursorLoader.setUpdateThrottle(150);
                return cursorLoader;
            }
            return null;
        }

        @Override
        public void onLoadFinished(@NonNull Loader<Cursor> loader, Cursor data) {
            if (loader.getId() == ENTRIES_LOADER_ID) {
                Timer.End(ENTRIES_LOADER_ID);
                Timer timer = new Timer("EntriesListFragment.onCreateLoader");

                    mEntriesCursorAdapter.changeCursor(data);
                    if (mNeedSetSelection) {
                        mNeedSetSelection = false;
                        GoToStart();
                    } else
                        RestoreListScrollPosition();

                getActivity().setProgressBarIndeterminateVisibility(false);
                if ( mFilterHead != null )
                    mFilterHead.onLoaded( data == null ? -1 : data.getCount() );
                if ( mTapActions != null )
                    mTapActions.Update();
                UiUtils.RunOnGuiThread( () -> UpdateHeader(), 1000 );

                showListLoading( false );
                timer.End();
            } else if (loader.getId() == FILTERS_LOADER_ID && mEntriesCursorAdapter != null ) {
                mFilters = new FeedFilters(data);
                mEntriesCursorAdapter.setFilter(mFilters);
            }
        }



        @Override
        public void onLoaderReset(@NonNull Loader<Cursor> loader) {
            if ( loader.getId() == ENTRIES_LOADER_ID ) {
                showListLoading( false );
                //getActivity().setProgressBarIndeterminateVisibility( true );
                mEntriesCursorAdapter.changeCursor(Constants.EMPTY_CURSOR);
            }
        }

    };


    /**
     * Put the list back exactly where it was after the cursor changes under it.
     *
     * Walk the ids that were on screen, top first, until one survives the cursor change — the
     * article just read may have been the anchor itself and dropped out with "show read" off —
     * and put that row back at the pixel top it had. The articles above the one that vanished
     * then do not move at all.
     */
    private void RestoreListScrollPosition() {
        if ( mEntriesCursorAdapter == null || mListView == null )
            return;
        for ( int i = 0; i < mLastVisibleEntryIDList.size(); i++ ) {
            final int pos = mEntriesCursorAdapter.GetPosByID( mLastVisibleEntryIDList.get( i ) );
            if ( pos == -1 )
                continue;
            SetSelectionFromTop( pos, i < mLastVisibleEntryTopList.size() ? mLastVisibleEntryTopList.get( i ) : 0 );
            return;
        }
        // Nothing that was on screen survived, or we have not scrolled yet this session and the
        // only anchor is the one restored from prefs in onStart.
        if ( mLastVisibleTopEntryID != -1 ) {
            final int pos = mEntriesCursorAdapter.GetPosByID( mLastVisibleTopEntryID );
            if ( pos != -1 )
                SetSelectionFromTop( pos, mLastListViewTopOffset );
        }
    }

    /**
     * Restore a list position, pixel offset and all.
     *
     * Deliberately NOT setSelectionFromTop. This view is a GridView in BOTH layout modes — row
     * layout is the same GridView with setNumColumns(1) — and GridView never overrides
     * setSelectionFromTop, so it falls through to AbsListView's, which in touch mode records only
     * mResurrectToPosition and leaves mSelectedPosition at INVALID_POSITION. GridView.layoutChildren
     * then hands that straight to fillSpecific(): with 4 columns it resolves to row 0, so the list
     * jumps to the very top of the feed; with 1 column it resolves to -1 and getView(-1) throws
     * "couldn't move cursor to position -1". 1.1.6+009 did exactly both.
     *
     * Nor may the offset be applied blindly after setSelection. changeCursor() makes the view
     * remember its old first position and that row's pixel top, and the next layout's
     * handleDataChanged() swaps our LAYOUT_SET_SELECTION for that LAYOUT_SYNC — so when the
     * anchor kept its position the page is already back exactly, and 1.1.6+010's posted
     * scrollListBy(-offset) moved it a second time, lifting a part-hidden top row clean off the
     * screen. Instead, once the layout has run, measure where the row actually is and scroll by
     * the difference only; if the sync left it off screen, setSelection it and measure again.
     */
    private void SetSelectionFromTop( final int pos, final int offset ) {
        mListView.setSelection( pos );
        mListView.post( () -> AlignRowTop( pos, offset, true ) );
    }

    private void AlignRowTop( final int pos, final int offset, final boolean retry ) {
        if ( mListView == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.KITKAT )
            return;
        final View v = mListView.getChildAt( pos - mListView.getFirstVisiblePosition() );
        if ( v == null ) {
            if ( retry ) {
                mListView.setSelection( pos );
                mListView.post( () -> AlignRowTop( pos, offset, false ) );
            }
            return;
        }
        final int delta = v.getTop() - mListView.getPaddingTop() - offset;
        if ( delta != 0 )
            mListView.scrollListBy( delta );
    }

    private final OnSharedPreferenceChangeListener mPrefListener = (sharedPreferences, key) -> {
        if (PrefUtils.IS_REFRESHING.equals(key)) {
            UpdateActions();
        }
    };

    private void UpdateActions() {
        if ( mMenu == null )
            return;

        MenuItem item = mMenu.findItem( R.id.menu_toogle_toogle_unread_all );
        if (mShowUnReadOnly) {
            item.setTitle(R.string.all_entries);
            item.setIcon(R.drawable.ic_check_box_outline_blank);
        } else {
            item.setTitle(R.string.unread_entries);
            item.setIcon(R.drawable.ic_check_box);
        }

        if ( mCurrentUri != null ) {
            int uriMatch = FeedDataContentProvider.URI_MATCHER.match(mCurrentUri);
            item.setVisible( uriMatch != FeedDataContentProvider.URI_UNREAD_ENTRIES );
            mMenu.findItem(R.id.menu_show_article_text_toggle).setEnabled( !mShowTextInEntryList );
            mMenu.findItem( R.id.menu_show_article_text_toggle).setChecked( PrefUtils.getBoolean( PrefUtils.SHOW_ARTICLE_TEXT, false ));
        }

        boolean isCanRefresh = !EntryColumns.FAVORITES_CONTENT_URI.equals( mCurrentUri ) && !EntryColumns.LAST_READ_CONTENT_URI.equals( mCurrentUri ) && !mIsSingleLabel;
        if ( mCurrentUri != null && mCurrentUri.getPathSegments().size() > 1 ) {
            String feedID = mCurrentUri.getPathSegments().get(1);
            isCanRefresh = !feedID.equals(FetcherService.GetExtrenalLinkFeedID());
        }
        boolean isRefresh = PrefUtils.getBoolean( PrefUtils.IS_REFRESHING, false );
        mMenu.findItem(R.id.menu_cancel_refresh).setVisible( isRefresh );
        mMenu.findItem(R.id.menu_refresh).setVisible( !isRefresh && isCanRefresh );
        // 白い熊: the labels and the sort are in the filter head now; the Unread ↔ All toggle stays in the bar.
        mMenu.findItem(R.id.menu_filter_by_labels).setVisible( false );

        if ( getBaseActivity().mProgressBarRefresh != null ) {
            if (isRefresh)
                getBaseActivity().mProgressBarRefresh.setVisibility(View.VISIBLE);
            else
                getBaseActivity().mProgressBarRefresh.setVisibility(View.GONE);
        }

        mTextViewFilterLabels.setVisibility( View.GONE );
        mTextViewFilterLabels.setText(Html.fromHtml( getContext().getString( R.string.filter_label_title ) + ": " + LabelVoc.INSTANCE.getStringList(mLabelsID ) ) );
        if (mFab != null )
            mFab.setVisibility( PrefUtils.getBoolean("show_mark_all_as_read_button", true) ? View.VISIBLE : View.GONE );
        if ( mBars != null )
            mBars.bindMenu( mMenu );
    }


    private BaseActivity getBaseActivity() {
        return (BaseActivity) getActivity();
    }

    private void SetListViewAdapter() {
        if (mListView instanceof android.widget.GridView) {
            boolean gridMode = PrefUtils.getBoolean("list_layout_grid", true);
            int gridCols = GridLayoutPrefs.get( GridLayoutPrefs.COLUMNS, 4 );
            ((android.widget.GridView) mListView).setNumColumns( gridMode ? Math.max(1, gridCols) : 1 );
        }
        mGridFoldState = GridLayoutPrefs.foldState();
        mListView.setAdapter(mEntriesCursorAdapter);
        mNeedSetSelection = true;
    }

    // The fold state the grid was last laid out for; null until the adapter is set.
    private String mGridFoldState = null;

    private void ApplyGridSettingsIfFoldChanged() {
        if ( mGridFoldState == null || mListView == null || !PrefUtils.getBoolean( "list_layout_grid", true ) )
            return;
        if ( !mGridFoldState.equals( GridLayoutPrefs.foldState() ) )
            ApplyGridSettingsLive();
    }

    private void ApplyGridSettingsLive() {
        mGridFoldState = GridLayoutPrefs.foldState();
        if (mListView instanceof android.widget.GridView) {
            int gridCols = GridLayoutPrefs.get( GridLayoutPrefs.COLUMNS, 4 );
            ((android.widget.GridView) mListView).setNumColumns( Math.max(1, gridCols) );
        }
        if (mEntriesCursorAdapter != null) {
            mEntriesCursorAdapter.RefreshGridSettings();
            mEntriesCursorAdapter.notifyDataSetChanged();
        }
    }

    // 白い熊: two fingers on the list. The card that stood at the top stays at the top.
    private ru.yanus171.feedexfork.sk.SkZoom.Cards mPinch = null;
    private int mPinchTop = 0;
    public void pinchBegin() {
        mPinch = new ru.yanus171.feedexfork.sk.SkZoom.Cards();
        mPinchTop = mListView == null ? 0 : mListView.getFirstVisiblePosition();
    }
    public void pinch( float factor ) {
        if ( mPinch == null || mListView == null || mEntriesCursorAdapter == null )
            return;
        mPinch.by( factor );
        if ( PrefUtils.getBoolean( "list_layout_grid", true ) )
            ApplyGridSettingsLive();
        else {
            mEntriesCursorAdapter.RefreshGridSettings();
            mEntriesCursorAdapter.notifyDataSetChanged();
        }
        SetSelectionFromTop( mPinchTop, 0 );
    }

    // One dialog for the whole grid layout, live, for the fold state the phone is in now.
    private void ShowGridLayoutDialog() {
        final Context ctx = getActivity();
        final String state = GridLayoutPrefs.foldState();
        LinearLayout root = new LinearLayout( ctx );
        root.setOrientation( LinearLayout.VERTICAL );
        int pad = UiUtils.dpToPixel( 20 );
        root.setPadding( pad, UiUtils.dpToPixel( 8 ), pad, pad );
        AddGridLayoutSlider( root, state, GridLayoutPrefs.COLUMNS, R.string.grid_layout_columns, 4, 1, 8 );
        AddGridLayoutSlider( root, state, GridLayoutPrefs.TITLE_LINES, R.string.grid_layout_title_lines, 3, 1, 12 );
        AddGridLayoutSlider( root, state, GridLayoutPrefs.IMAGE_HEIGHT, R.string.grid_layout_image_height, 100, 40, 400 );
        AlertDialog dlg = new AlertDialog.Builder( ctx )
                .setTitle( getString( R.string.grid_layout_dialog_title, getString( GridLayoutPrefs.foldStateLabel( state ) ) ) )
                .setView( root )
                .setPositiveButton( android.R.string.ok, null )
                .create();
        dlg.show();
        Theme.TintDialog( dlg );
    }

    private void AddGridLayoutSlider(LinearLayout root, final String state, final String prefKey, int labelResId, int defVal, final int min, final int max) {
        final Context ctx = root.getContext();
        int cur = Math.max( min, Math.min( max, GridLayoutPrefs.get( prefKey, state, defVal ) ) );
        LinearLayout line = new LinearLayout( ctx );
        line.setOrientation( LinearLayout.HORIZONTAL );
        line.setPadding( 0, UiUtils.dpToPixel( 12 ), 0, 0 );
        TextView labelView = new TextView( ctx );
        labelView.setTextColor( Theme.GetChromeFgInt() );
        labelView.setAlpha( 0.8f );
        labelView.setTextSize( TypedValue.COMPLEX_UNIT_DIP, 16 );
        labelView.setText( labelResId );
        line.addView( labelView, new LinearLayout.LayoutParams( 0, ViewGroup.LayoutParams.WRAP_CONTENT, 1 ) );
        final TextView valueView = new TextView( ctx );
        valueView.setTextColor( Theme.GetChromeFgInt() );
        valueView.setTextSize( TypedValue.COMPLEX_UNIT_DIP, 20 );
        valueView.setText( String.valueOf( cur ) );
        line.addView( valueView );
        root.addView( line );
        final SeekBar bar = new SeekBar( ctx );
        bar.setMax( max - min );
        bar.setProgress( cur - min );
        root.addView( bar );
        bar.setOnSeekBarChangeListener( new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                if ( !fromUser )
                    return;
                int v = min + progress;
                valueView.setText( String.valueOf( v ) );
                GridLayoutPrefs.put( prefKey, state, v );
                ApplyGridSettingsLive();
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        } );
    }

    private void ShowTitleFontPickerDialog() {
        final Context ctx = getActivity();
        final java.util.ArrayList<String> names = ru.yanus171.feedexfork.view.FontSelectPreference.GetFontNames();
        String cur = PrefUtils.getString( "font_family_title", "" );
        if ( cur.isEmpty() ) cur = PrefUtils.getString( "fontFamily", "Default" );
        final int checked = names.indexOf( cur );
        final int fg = Theme.GetChromeFgInt();
        final int bg = Theme.GetChromeBgInt();
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<String>( ctx, android.R.layout.simple_list_item_single_choice, names ) {
            @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
                android.widget.CheckedTextView tv = (android.widget.CheckedTextView) super.getView( position, convertView, parent );
                tv.setTextColor( fg );
                tv.setTypeface( ru.yanus171.feedexfork.view.FontSelectPreference.GetTypeFaceByName( getItem( position ) ) );
                return tv;
            }
        };
        AlertDialog dlg = new AlertDialog.Builder( ctx )
                .setTitle( R.string.settings_grid_title_font )
                .setSingleChoiceItems( adapter, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        PrefUtils.putString( "font_family_title", names.get( which ) );
                        if ( mEntriesCursorAdapter != null )
                            mEntriesCursorAdapter.notifyDataSetChanged();
                        dialog.dismiss();
                    }
                } )
                .setNegativeButton( android.R.string.cancel, null )
                .create();
        dlg.show();
        Theme.TintDialog( dlg );
    }

    private void ApplyOldAndReadArticleList() {
        new Thread() {
            HashSet<String> mVisibleList = null;
            ArrayList<String> mMarkAsReadList = null;
            Thread init( HashSet<String> wasVisibleList, ArrayList<String> markAsReadList ) {
                mVisibleList = (HashSet<String>) wasVisibleList.clone();
                mMarkAsReadList = markAsReadList;
                return this;
            }
            @Override public void run() {
                SetVisibleItemsAsOld( mVisibleList );
                SetItemsAsRead( mMarkAsReadList );
            }
        }.init( mWasVisibleList, TakeMarkAsReadList( true ) ).start();
        mWasVisibleList.clear();
    }

    private void shareArticleListViaText( boolean starredOnly ) {
        final Intent textIntent = new Intent(Intent.ACTION_SEND);
        textIntent.putExtra(Intent.EXTRA_TEXT, getArticlesList( starredOnly ) );
        textIntent.putExtra(Intent.EXTRA_SUBJECT, R.string.shared_favorities_article_list_mail_sugject);
        textIntent.setType(Constants.MIMETYPE_TEXT_PLAIN);
        try {
            ru.yanus171.feedexfork.sk.SkShare.show( getActivity(), textIntent );
        } catch ( ActivityNotFoundException e ) {
            UiUtils.toast( R.string.cant_open_activity );
        }
    }

    private void shareArticleListViaFile( boolean starredOnly ) {
        final Intent emailIntent = new Intent(Intent.ACTION_SEND);
        emailIntent.setType("plain/text");
        emailIntent.putExtra(Intent.EXTRA_STREAM, DebugApp.CreateFileUri(getContext().getCacheDir().getAbsolutePath(),
                                                                         getStarredArticlesListFileName(),
                                                                         getArticlesList(starredOnly)) );
        try {
            ru.yanus171.feedexfork.sk.SkShare.show( getActivity(), emailIntent );
        } catch ( ActivityNotFoundException e ) {
            UiUtils.toast( R.string.cant_open_activity );
        }
    }

    private String getStarredArticlesListFileName() {
        final String dateTimeStr = new SimpleDateFormat(FILENAME_DATETIME_FORMAT).format(new Date(System.currentTimeMillis() ) );
        String fileName = mActivity.mTitle + "_shared_article_links_" + dateTimeStr + ".txt";
        fileName = fileName.replace( " ", "_" );
        return fileName;
    }
    @NonNull
    private String getArticlesList( boolean starredOnly ) {
        if (mEntriesCursorAdapter == null)
            return "";
        StringBuilder starredList = new StringBuilder();
        final HashSet<Long> labeledArticlesID = new HashSet<>();
        final HashSet<Long> restoreLabelsID = (HashSet<Long>) mLabelsID.clone();
        if ( mLabelsID.isEmpty() ) {
            for (Label label : LabelVoc.INSTANCE.getList()) {
                SetSingleLabel(label.mID);
                StringBuilder list = new StringBuilder();
                AddArticleLinks(list, labeledArticlesID);
                if ( list.length() > 0 ) {
                    starredList.append("\n" + label.mName + ": \n");
                    starredList.append("----------------------------------------\n");
                    starredList.append( list );
                }
            }
            starredList.append("\n" + getContext().getString(R.string.withoutLabel) + ": \n");
            starredList.append("----------------------------------------\n");
            SetSingleLabel( NO_LABEL );
            String where = GetWhereSQL();
            if ( starredOnly )
                where += DB_AND + WHERE_FAVORITE;
            try (Cursor cursor = getContext().getContentResolver().query(mCurrentUri, new String[]{_ID, TITLE, LINK, DATE}, where, null,
                                                                         DATE + (IsOldestFirst() ? DB_ASC : DB_DESC))) {
                AddArticleLinks(cursor, starredList, null, labeledArticlesID);
            }
        } else
            AddArticleLinks(starredList, labeledArticlesID);
        mLabelsID = restoreLabelsID;
        return starredList.toString();
    }

    private void AddArticleLinks(StringBuilder starredList, HashSet<Long> articlesID) {
        try( Cursor cursor = getContext().getContentResolver().query(mCurrentUri, new String[]{_ID, TITLE, LINK, DATE}, GetWhereSQL(), null,
                                                                     DATE + (IsOldestFirst() ? DB_ASC : DB_DESC)) ) {
            AddArticleLinks(cursor, starredList, articlesID, null );
        }
    }
    private void AddArticleLinks(Cursor cursor, StringBuilder starredList, HashSet<Long> articlesID, HashSet<Long> articlesToIgnoreID) {
        int titlePos = cursor.getColumnIndex(TITLE);
        int linkPos = cursor.getColumnIndex(LINK);
        int idPos = cursor.getColumnIndex(_ID);
        int datePos = cursor.getColumnIndex(DATE);
        int lastDay = -1;
        while (cursor.moveToNext()) {
            if ( !cursor.isNull( datePos ) ) {
                Calendar date = Calendar.getInstance();
                date.setTimeInMillis(cursor.getLong(datePos));
                if (date.get(Calendar.DATE) != lastDay)
                    starredList.append(DATE_FORMAT.format(new Date(cursor.getLong(datePos)))).append(":\n\n");
                lastDay = date.get(Calendar.DATE);
            }
            starredList.append(cursor.getString(titlePos)).append("\n").append(cursor.getString(linkPos)).append("\n\n");
            final long id = cursor.getLong(idPos);
            if (articlesID != null && (articlesToIgnoreID == null || articlesToIgnoreID.contains( id )) )
                articlesID.add( id );
        }
    }

    @SuppressLint("PrivateResource")
    private void markVisibleArticlesAsReadUnRead(final boolean read ) {
        synchronized (mEntryIdsToCancel) {
            mEntryIdsToCancel.clear();
        }
        if (mEntriesCursorAdapter != null) {
            // The provider skips its change notifications while any other job (auto-refresh, the
            // full-text download, a silent mark-as-read) holds SetNotifyEnabled(false), and then this
            // list never reloads although the rows are updated. So notify the list's own URI directly.
            final Uri listUri = mCurrentUri;
            final View snackbarTarget = getActivity().findViewById(R.id.coordinator_layout);
            Snackbar snackbar = Snackbar.make(snackbarTarget, read ? R.string.marked_as_read : R.string.marked_as_unread, Snackbar.LENGTH_LONG)
                    .setAction(R.string.undo, v -> new Thread() {
                        @Override
                        public void run() {
                            ContentResolver cr = MainApplication.getContext().getContentResolver();
                            final String where;
                            synchronized (mEntryIdsToCancel) {
                                where = _ID + " IN (" + TextUtils.join(",", mEntryIdsToCancel) + ')';
                            }
                            cr.update(EntryColumns.CONTENT_URI, FeedData.getUnreadContentValues(), where, null);
                            if ( listUri != null )
                                cr.notifyChange( listUri, null );
                        }
                    }.start());
            UiUtils.styleSnackbar(snackbar, snackbarTarget);
            snackbar.show();

            new Thread() {
                @Override
                public void run() {
                    final String where =  (read ? WHERE_UNREAD : WHERE_READ ) + DB_AND + GetWhereSQL();
                    ContentResolver cr = MainApplication.getContext().getContentResolver();
                    Cursor cursor = cr.query(listUri, new String[]{_ID}, where, null, null);
                    if ( listUri != null && Constants.NOTIF_MGR != null  ) {
                        Constants.NOTIF_MGR.cancel( Constants.NOTIFICATION_ID_NEW_ITEMS_COUNT );
                        Constants.NOTIF_MGR.cancel( Constants.NOTIFICATION_ID_MANY_ITEMS_MARKED_STARRED );
                        if ( cursor.moveToFirst() )
                            do {
                                synchronized (mEntryIdsToCancel) {
                                    mEntryIdsToCancel.add(cursor.getInt(0));
                                }
                                Constants.NOTIF_MGR.cancel( cursor.getInt(0) );
                            } while ( cursor.moveToNext());
                    }
                    cr.update(listUri, read ? FeedData.getReadContentValues() : FeedData.getUnreadContentValues(), where , null);
                    TakeMarkAsReadList( true );
                    if ( listUri != null )
                        cr.notifyChange( listUri, null );
                }
            }.start();
        }
    }
    // 白い熊: the selection's Mark read / Mark unread, with Undo on the snackbar.
    private void markSelectedAsReadUnRead( final ArrayList<Long> ids, final boolean read ) {
        final Uri listUri = mCurrentUri;
        final View snackbarTarget = getActivity().findViewById(R.id.coordinator_layout);
        Snackbar snackbar = Snackbar.make(snackbarTarget, read ? R.string.marked_as_read : R.string.marked_as_unread, Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> writeReadState( ids, !read, listUri ));
        UiUtils.styleSnackbar(snackbar, snackbarTarget);
        snackbar.show();
        writeReadState( ids, read, listUri );
    }
    private static void writeReadState( final ArrayList<Long> ids, final boolean read, final Uri listUri ) {
        // The list keeps read states of its own (marked while scrolling, not yet written): drop the
        // selected articles from it so the rows show what is written now.
        synchronized ( EntriesCursorAdapter.class ) {
            for ( long id : ids ) {
                EntriesCursorAdapter.mMarkAsReadList.remove( EntriesCursorAdapter.EntryUri( id ).toString() );
                EntriesCursorAdapter.mDBReadMap.remove( id );
            }
        }
        new Thread() {
            @Override
            public void run() {
                final ContentResolver cr = MainApplication.getContext().getContentResolver();
                final String where = _ID + " IN (" + TextUtils.join( ",", ids ) + ')';
                cr.update( EntryColumns.CONTENT_URI, read ? FeedData.getReadContentValues() : FeedData.getUnreadContentValues(), where, null );
                if ( read && Constants.NOTIF_MGR != null )
                    for ( long id : ids )
                        Constants.NOTIF_MGR.cancel( (int) id );
                // The provider can be holding its notifications back (another job's SetNotifyEnabled(false)).
                if ( listUri != null )
                    cr.notifyChange( listUri, null );
            }
        }.start();
    }
    private void unstarAllFeedEntries(){
        int status = Status().Start("unstarAllFeedEntries", true);
        try {
            final ContentResolver cr = MainApplication.getContext().getContentResolver();
            try( final Cursor cursor = cr.query( mCurrentUri, new String[] {EntryColumns._ID}, WHERE_FAVORITE + DB_AND + GetWhereSQL(), null, null ) ) {
                SetNotifyEnabled( false ); try {
                    while (cursor.moveToNext()) {
                        Status().ChangeProgress(String.format("%d/%d", cursor.getPosition(), cursor.getCount()));
                        ContentValues values = new ContentValues();
                        values.putNull(EntryColumns.IS_FAVORITE);
                        final long entryID = cursor.getLong(0);
                        cr.update(EntryColumns.CONTENT_URI(entryID), values, null, null);
                        LabelVoc.INSTANCE.removeLabels(entryID);
                    }
                } finally {
                    SetNotifyEnabled( true );
                    notifyChangeOnAllUris( URI_ENTRIES_FOR_FEED, mCurrentUri );
                }
            }
            Status().ChangeProgress( "" );
        } finally {
            Status().End(status);
        }
    }


    private void startRefresh() {
        if ( mCurrentUri != null && !PrefUtils.getBoolean(PrefUtils.IS_REFRESHING, false)) {
            int uriMatcher = FeedDataContentProvider.URI_MATCHER.match(mCurrentUri);
            if ( uriMatcher == FeedDataContentProvider.URI_ENTRIES_FOR_FEED  ) {
                FetcherService.Start(new Intent(getActivity(), FetcherService.class)
                        .setAction(FetcherService.ACTION_REFRESH_FEEDS)
                        .putExtra(Constants.FEED_ID, mCurrentUri.getPathSegments().get(1)), true);
            } else if ( FeedDataContentProvider.URI_MATCHER.match(mCurrentUri) == FeedDataContentProvider.URI_ENTRIES_FOR_GROUP ) {
                FetcherService.Start(new Intent(getActivity(), FetcherService.class)
                        .setAction(FetcherService.ACTION_REFRESH_FEEDS)
                        .putExtra(Constants.GROUP_ID, mCurrentUri.getPathSegments().get(1)), true);
            } else {
                FetcherService.Start(new Intent(getActivity(), FetcherService.class)
                        .setAction(FetcherService.ACTION_REFRESH_FEEDS), true);
            }
        }

    }


    private boolean isAlsoSetAsRead() {
        try {
            return mOptions.has( AUTO_SET_AS_READ ) && mOptions.getBoolean( AUTO_SET_AS_READ );
        } catch (JSONException e) {
            e.printStackTrace();
            return false;
        }
    }

    private void restartLoaders() {

        LoaderManager loaderManager = LoaderManager.getInstance( this );

        //HACK: 2 times to workaround a hard-to-reproduce bug with non-refreshing loaders...
        Timer.Start( ENTRIES_LOADER_ID, "EntriesListFr.restartLoaders() mEntriesLoader" );
        loaderManager.restartLoader(ENTRIES_LOADER_ID, null, mLoader);
        if ( IsFeedUri( mCurrentUri ) )
            loaderManager.restartLoader(FILTERS_LOADER_ID, null, mLoader);
    }


    private void unstarArticles() {
        Theme.TintDialog( new AlertDialog.Builder(getContext())
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setTitle( R.string.question )
                .setMessage( R.string.unstarAllArtcilesComfirm)
                .setPositiveButton(android.R.string.yes, (dialog, which) -> Theme.TintDialog( new AlertDialog.Builder(getContext())
                        .setIcon(android.R.drawable.ic_dialog_alert)
                        .setTitle(R.string.question)
                        .setMessage(R.string.unstarAllArtcilesComfirm2)
                        .setPositiveButton(android.R.string.yes, (dialog1, which1) -> new Thread() {
                            @Override
                            public void run() {
                                unstarAllFeedEntries();
                            }
                        }.start()).setNegativeButton(android.R.string.cancel, null).show() )).setNegativeButton(android.R.string.cancel, null).show() );
    }

    private void resetFeedAndDeleteAllArticles() {
        Theme.TintDialog( new AlertDialog.Builder(getContext()) //
                .setIcon(android.R.drawable.ic_dialog_alert) //
                .setTitle( R.string.question ) //
                .setMessage( R.string.deleteAllEntries ) //
                .setPositiveButton(android.R.string.yes, (dialog, which) -> new Thread() {
                    @Override
                    public void run() {
                        FetcherService.deleteAllFeedEntries(mCurrentUri, WHERE_NOT_FAVORITE + DB_AND +  GetWhereSQL());
                        // reset feed
                        if ( FeedDataContentProvider.URI_MATCHER.match(mCurrentUri) == URI_ENTRIES_FOR_FEED ) {
                            final String feedID = mCurrentUri.getPathSegments().get( 1 );
                            ContentValues values = new ContentValues();
                            values.putNull(FeedColumns.LAST_UPDATE);
                            values.putNull(FeedColumns.ICON_URL);
                            values.putNull(FeedColumns.REAL_LAST_UPDATE);
                            final ContentResolver cr = getContext().getContentResolver();
                            cr.update(FeedColumns.CONTENT_URI(feedID), values, null, null);
                        }
                        UiUtils.RunOnGuiThread(() -> mEntriesCursorAdapter.notifyDataSetChanged());
                    }
                }.start()).setNegativeButton(android.R.string.no, null).show() );
    }

    @SuppressLint("Range")
    private static void copyFeed() {
        if ( IsFeedUri( mCurrentUri) ) {
            final String feedID = mCurrentUri.getPathSegments().get(1);
            ContentResolver cr = MainApplication.getContext().getContentResolver();
            Cursor cursor = cr.query( FeedColumns.CONTENT_URI( feedID ), null, null, null, null );
            if ( cursor != null ) {
                if ( cursor.moveToFirst() ) {
                    ContentValues values = new ContentValues();
                    values.put(FeedColumns.GROUP_ID, cursor.getLong( cursor.getColumnIndex( FeedColumns.GROUP_ID )) );
                    values.put(FeedColumns.ICON_URL, cursor.getString( cursor.getColumnIndex( FeedColumns.ICON_URL )) );
                    values.put(FeedColumns.IS_AUTO_REFRESH, cursor.getLong( cursor.getColumnIndex( FeedColumns.IS_AUTO_REFRESH )) );
                    values.put(FeedColumns.IS_IMAGE_AUTO_LOAD, cursor.getLong( cursor.getColumnIndex( FeedColumns.IS_IMAGE_AUTO_LOAD )) );
                    values.put(FeedColumns.NAME, cursor.getString( cursor.getColumnIndex( FeedColumns.NAME )) );
                    values.put(FeedColumns.OPTIONS, cursor.getString( cursor.getColumnIndex( FeedColumns.OPTIONS )) );
                    values.put(FeedColumns.RETRIEVE_FULLTEXT, cursor.getLong( cursor.getColumnIndex( FeedColumns.RETRIEVE_FULLTEXT )) );
                    values.put(FeedColumns.SHOW_TEXT_IN_ENTRY_LIST, cursor.getLong( cursor.getColumnIndex( FeedColumns.SHOW_TEXT_IN_ENTRY_LIST )) );
                    values.put(FeedColumns.URL, cursor.getString( cursor.getColumnIndex( FeedColumns.URL )) + "/" );
                    cr.insert(FeedColumns.CONTENT_URI, values);
                }
                cursor.close();
                UiUtils.toast( R.string.feed_copied );
            }
        }
    }
    public boolean atTop() {
        return mListView.getFirstVisiblePosition() == 0;
    }
    public View.OnLongClickListener getOnPageUpLongClickListener() {
        return view -> {
            if (mListView.getCount() == 0)
                return false;
            mListView.setSelection(0);
            if ( mTapActions != null )
                mTapActions.Update();
            UiUtils.styledToast(getContext(), R.string.list_was_scrolled_to_top, Toast.LENGTH_SHORT);
            return true;
        };
    }

    public View.OnLongClickListener getOnPageDownLongClickListener() {
        return view -> {
            if (mListView.getCount() == 0)
                return false;
            mListView.setSelection(mListView.getCount() - 1);
            if ( mTapActions != null )
                mTapActions.Update();
            UiUtils.styledToast(getContext(), R.string.list_was_scrolled_to_bottom, Toast.LENGTH_SHORT);
            return true;
        };
    }

    public void PageUpDown(int downOrUp) {
        View statusView =  mActivity.findViewById(R.id.statusLayout);
        final int statusHeight = statusView.isShown() ? statusView.getHeight() : 0;
        final float coeff = PrefUtils.isPageScrollOneLineOverlap() ? 0.9F : 0.98F;
        mListView.smoothScrollBy((int) (downOrUp * ( mListView.getHeight() - mActivity.getAppBarHeight() - statusHeight) * coeff), PAGE_SCROLL_DURATION_MSEC * 2 );
        if ( downOrUp > 0 )
            ( (AppBarLayout)mActivity.findViewById(R.id.appbar) ).setExpanded( false );
    }

    public void recreateTapActions() {
        if ( PrefUtils.isTapActionEnabled() )
            mTapActions = new EntriesListTapActions( this, mActivity );
        else {
            mTapActions = null;
            EntriesListTapActions.hideAll( mActivity.mRootView );
        }
    }


}
