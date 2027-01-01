/**
 * Flym
 * <p/>
 * Copyright (c) 2012-2015 Frederic Julian
 * <p/>
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * <p/>
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * <p/>
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package ru.yanus171.feedexfork.fragment;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.database.Cursor;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.Vibrator;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.pm.ShortcutInfoCompat;
import androidx.core.content.pm.ShortcutManagerCompat;
import androidx.core.graphics.drawable.IconCompat;
import androidx.fragment.app.Fragment;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.CursorLoader;
import androidx.loader.content.Loader;
import androidx.viewpager.widget.ViewPager;

import java.util.Date;

import ru.yanus171.feedexfork.Constants;
import ru.yanus171.feedexfork.MainApplication;
import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.activity.ArticleWebSearchActivity;
import ru.yanus171.feedexfork.activity.BaseActivity;
import ru.yanus171.feedexfork.activity.EntryActivity;
import ru.yanus171.feedexfork.activity.EntryActivityNewTask;
import ru.yanus171.feedexfork.activity.LocalFile;
import ru.yanus171.feedexfork.adapter.DrawerAdapter;
import ru.yanus171.feedexfork.parser.FeedFilters;
import ru.yanus171.feedexfork.provider.FeedData;
import ru.yanus171.feedexfork.provider.FeedData.EntryColumns;
import ru.yanus171.feedexfork.service.FetcherService;
import ru.yanus171.feedexfork.utils.ArticleTextExtractor;
import ru.yanus171.feedexfork.utils.Dog;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.utils.Timer;
import ru.yanus171.feedexfork.utils.UiUtils;
import ru.yanus171.feedexfork.utils.WaitDialog;
import ru.yanus171.feedexfork.view.ControlPanel;
import ru.yanus171.feedexfork.view.Entry;
import ru.yanus171.feedexfork.view.EntryView;
import ru.yanus171.feedexfork.view.EntryViewFactory;
import ru.yanus171.feedexfork.view.StatusText;
import ru.yanus171.feedexfork.view.WebEntryView;
import ru.yanus171.feedexfork.view.WebViewExtended;

import static ru.yanus171.feedexfork.Constants.DB_AND;
import static ru.yanus171.feedexfork.Constants.HTTPS_SCHEME;
import static ru.yanus171.feedexfork.Constants.HTTP_SCHEME;
import static ru.yanus171.feedexfork.Constants.VIBRATE_DURATION;
import static ru.yanus171.feedexfork.activity.EntryActivity.GetIsActionBarHidden;
import static ru.yanus171.feedexfork.activity.EntryActivity.GetIsStatusBarHidden;
import static ru.yanus171.feedexfork.adapter.DrawerAdapter.newNumber;
import static ru.yanus171.feedexfork.fragment.EntryMenu.setItemVisible;
import static ru.yanus171.feedexfork.fragment.GeneralPrefsFragment.mSetupChanged;
import static ru.yanus171.feedexfork.provider.FeedDataContentProvider.IsEntryUri;
import static ru.yanus171.feedexfork.service.FetcherService.CancelStarNotification;
import static ru.yanus171.feedexfork.utils.PrefUtils.PREF_ARTICLE_TAP_ENABLED_TEMP;
import static ru.yanus171.feedexfork.utils.PrefUtils.SHOW_PROGRESS_INFO;
import static ru.yanus171.feedexfork.utils.PrefUtils.VIBRATE_ON_ARTICLE_LIST_ENTRY_SWYPE;
import static ru.yanus171.feedexfork.utils.PrefUtils.getBoolean;
import static ru.yanus171.feedexfork.utils.PrefUtils.isTapActionEnabled;
import static ru.yanus171.feedexfork.view.EntryView.LoadIcon;
import static ru.yanus171.feedexfork.view.EntryView.TAG;


public class EntryFragment extends /*SwipeRefresh*/Fragment implements LoaderManager.LoaderCallbacks<Cursor> {


    public Uri mBaseUri;
    public BaseEntryPagerAdapter mEntryPagerAdapter;
    public StatusText mStatusText = null;
    public boolean mMarkAsUnreadOnFinish = false;
    public boolean mIsFinishing = false;
    public View mBtnEndEditing = null;
    public FeedFilters mFilters = null;
    public String mAnchor = "";
    public View mRootView = null;
    static public final String WHERE_SQL_EXTRA = "WHERE_SQL_EXTRA";

    public static final String NEW_TASK_EXTRA = "NEW_TASK_EXTRA";
    public static final String STATE_RELOAD_IMG_WITH_A_LINK = "STATE_REPLACE_IMG_WITH_A_LINK";
    public static final String STATE_RELOAD_WITH_DEBUG = "STATE_RELOAD_WITH_DEBUG";

    private boolean mIgnoreNextLoading = false;
    // 白い熊: the article is always the middle page (TabPagerAdapter).
    private int mCurrentPagerPos = TabPagerAdapter.SHOWN;
    private int mLastPagerPos = -1;
    private long mInitialEntryId = -1;
    private ViewPager mEntryPager;
    private View mStarFrame = null;
    @SuppressLint("StaticFieldLeak")
    private static EntryView mLeakEntryView = null;
    private String mWhereSQL;
    EntryOrientation mOrientation;
    private static final String STATE_BASE_URI = "STATE_BASE_URI";
    private static final String STATE_CURRENT_PAGER_POS = "STATE_CURRENT_PAGER_POS";
    private static final String STATE_INITIAL_ENTRY_ID = "STATE_INITIAL_ENTRY_ID";
    public EntryTapZones mTapZones = null;
    public ControlPanel mControlPanel = null;
    public EntryMenu mMenu = null;
    /** Force full-text reload once after the entry loads (set via intent extra). */
    public static final String FORCE_FULLTEXT_EXTRA = "FORCE_FULLTEXT";
    private boolean mForceFullTextReload = false;
    public void setForceFullTextReload(boolean value) {
        mForceFullTextReload = value;
        Dog.v( TAG, "setForceFullTextReload = " + value );
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        setHasOptionsMenu( true );
        mMenu = new EntryMenu( getActivity() );
        mForceFullTextReload = getActivity().getIntent().getBooleanExtra(FORCE_FULLTEXT_EXTRA, false);
        Dog.v( TAG, "mForceFullTextReload = " + mForceFullTextReload );
        mOrientation = new EntryOrientation( this );
        mEntryPagerAdapter = new TabPagerAdapter( this );

        mWhereSQL = getActivity().getIntent().getStringExtra( WHERE_SQL_EXTRA );
        if ( savedInstanceState != null ) {
            mBaseUri = savedInstanceState.getParcelable(STATE_BASE_URI);
            //outState.putLongArray(STATE_ENTRIES_IDS, mEntriesIds);
            mInitialEntryId = savedInstanceState.getLong(STATE_INITIAL_ENTRY_ID, -1);
        }

        super.onCreate(savedInstanceState);
    }

    public static boolean IsExternalLink( Uri uri ) {
        return uri == null ||
            uri.toString().startsWith( HTTP_SCHEME ) ||
            uri.toString().startsWith( HTTPS_SCHEME ) ||
            LocalFile.Is( uri ) ;
    }

    private BaseActivity getBaseActivity() {
        return (BaseActivity) getActivity();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        getBaseActivity().mRootView = inflater.inflate(R.layout.fragment_entry, container, true);
        mRootView = getBaseActivity().mRootView;
        if ( PrefUtils.isTapActionEnabled() )
            mTapZones = new EntryTapZones( this );
        else {
            mTapZones = null;
            EntryTapZones.hideAll( mRootView );
        }
        mControlPanel = new ControlPanel( mRootView, this );
        if ( mTapZones != null )
            mRootView.findViewById(R.id.entryCenterBtn).setOnClickListener(v -> {
                mTapZones.Hide();
                if ( mControlPanel.isVisible() )
                    mControlPanel.hide();
                else {
                    mControlPanel.show(GetSelectedEntryView());
                    setupControlPanelButtonActions();
                }
            });

        mStatusText = new StatusText( mRootView.findViewById(R.id.statusText ),
                                      mRootView.findViewById(R.id.errorText ),
                                      mRootView.findViewById(R.id.progressBarLoader),
                                      mRootView.findViewById(R.id.progressText),
                                      FetcherService.Status() );

        setupEndEditingButton();

        mEntryPager = mRootView.findViewById(R.id.pager);
        if (savedInstanceState != null) {
            mBaseUri = savedInstanceState.getParcelable(STATE_BASE_URI);
            mInitialEntryId = savedInstanceState.getLong(STATE_INITIAL_ENTRY_ID);
        }

        setupPageChangeListener();

        mRootView.findViewById(R.id.statusText).setVisibility(View.GONE);
        if ( mTapZones != null ) {
            mRootView.findViewById(R.id.leftTopBtn).setOnClickListener(v -> {
                getEntryActivity().setFullScreen(!GetIsStatusBarHidden(), GetIsActionBarHidden());
                mControlPanel.hide();
            });
            mRootView.findViewById(R.id.leftTopBtn).setOnLongClickListener(view -> {
                if (!isTapActionEnabled())
                    return true;
                GetSelectedEntryView().OpenLabelSetup();
                return true;
            });

            mRootView.findViewById(R.id.entryLeftBottomBtn).setOnClickListener(v -> {
                GetSelectedEntryView().leftBottomBtnClick();
                mControlPanel.hide();
            });
            mRootView.findViewById(R.id.entryLeftBottomBtn).setOnLongClickListener(view -> {
                if (GetSelectedEntryWebView() == null)
                    return true;
                GetSelectedEntryWebView().DownloadAllImages();
                UiUtils.toast(R.string.downloadAllImagesStarted);
                return true;
            });

            mRootView.findViewById(R.id.entryRightBottomBtn).setOnClickListener(v -> {
                GetSelectedEntryView().rightBottomBtnClick();
                mControlPanel.hide();
            });
            mRootView.findViewById(R.id.entryRightBottomBtn).setOnLongClickListener(view -> {
                if (GetSelectedEntryWebView() == null)
                    return true;
                GetSelectedEntryWebView().ReloadFullText();
                UiUtils.toast(R.string.fullTextReloadStarted);
                return true;
            });

            TextView.OnClickListener listener = view -> {
                PageDown();
                mControlPanel.hide();
            };

            mRootView.findViewById(R.id.pageDownBtn).setOnClickListener(listener);
            //rootView.findViewById(R.id.pageDownBtnVert).setOnClickListener(listener);
            mRootView.findViewById(R.id.pageDownBtn).setOnLongClickListener(v -> {
                GetSelectedEntryView().longClickOnBottom();
                return true;
            });
        }

        mScrollBar = ru.yanus171.feedexfork.sk.SkScrollBar.over( (ViewGroup) mEntryPager.getParent(), mEntryPager,
                mRootView.findViewById( R.id.statusLayout ), new ArticleScroll() );
        setupUpStarSwipe();

        SetStarFrameWidth(0);
        UpdateHeader();

        return mRootView;
    }

    void setupControlPanelButtonActions() {
        mOrientation.setupControlPanelButtonActions( mControlPanel, getUri() );
    }

    public void PageUp() {
        if ( GetSelectedEntryView() != null )
            GetSelectedEntryView().scrollOneScreen(-1);
    }

    public void PageDown() {
        if ( GetSelectedEntryView() != null )
            GetSelectedEntryView().scrollOneScreen(1);
    }

    public void NextEntry() {
        mEntryPager.setCurrentItem( mCurrentPagerPos + 1, true );
    }
    public void PreviousEntry() {
        mEntryPager.setCurrentItem( mCurrentPagerPos - 1, true );
    }

    @Override
    public void onSaveInstanceState(Bundle outState) {
        outState.putParcelable(STATE_BASE_URI, mBaseUri);
        //outState.putLongArray(STATE_ENTRIES_IDS, mEntriesIds);
        outState.putLong(STATE_INITIAL_ENTRY_ID, mInitialEntryId);
        outState.putInt(STATE_CURRENT_PAGER_POS, mCurrentPagerPos);

        super.onSaveInstanceState(outState);
    }



    @Override
    public void onAttach(Activity activity) {
        super.onAttach(activity);
        ru.yanus171.feedexfork.sk.SkDiag.article( "screen attached" );

        ( (EntryActivity) getActivity() ).setFullScreen();
    }

    @Override
    public void onDetach() {
        ru.yanus171.feedexfork.sk.SkDiag.article( "screen detached" );
        ( (EntryActivity) getActivity() ).setFullScreen();

        super.onDetach();
    }

    // 白い熊: the answer of 書類管理's "Save file" dialog
    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        if ( !ru.yanus171.feedexfork.view.ArticleSaver.onResult( this, requestCode, resultCode, data ) )
            super.onActivityResult( requestCode, resultCode, data );
    }

    @Override
    public void onDestroy() {
        FetcherService.Status().deleteObserver(mStatusText);
        if ( mEntryPagerAdapter != null )
            mEntryPagerAdapter.DestroyAll();
        ArticleTextExtractor.mLastLoadedAllDoc = "";
        PrefUtils.putBoolean(PREF_ARTICLE_TAP_ENABLED_TEMP, true);
        super.onDestroy();
    }

    @Override
    public void onResume() {
        mIsFinishing = false;
        super.onResume();
        mEntryPagerAdapter.onResume();
        mMarkAsUnreadOnFinish = false;
        if ( mSetupChanged && GetSelectedEntryView() != null ) {
            mSetupChanged = false;
            GetSelectedEntryView().update( true );
        }
        mOrientation.onResume();
        if ( mTapZones != null )
            mTapZones.onResume();
        update();
        markPrevArticleAsRead();
        // 白い熊: back from the site's browser check, passed: load the article now.
        if ( ru.yanus171.feedexfork.activity.SiteCheckActivity.takePassed( getCurrentEntryID() ) && GetSelectedEntryWebView() != null )
            GetSelectedEntryWebView().LoadFullTextAfterCheck();
        ru.yanus171.feedexfork.automation.ScreenState.onResume( this );
    }

    @Override
    public void onStart() {
        super.onStart();
        if (GetSelectedEntryView() != null )
            GetSelectedEntryView().onStart();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if ( mOrientation.onConfigurationChanged( newConfig, GetSelectedEntryView() ) ) {
            mEntryPager.setAdapter(mEntryPagerAdapter);
            mEntryPager.setCurrentItem(mCurrentPagerPos);
        }
    }


    Uri getUri(){
        return ContentUris.withAppendedId(mBaseUri, getCurrentEntryID());
    }

    @Override
    public void onPause() {
        ru.yanus171.feedexfork.automation.ScreenState.onPause( this );
        EntryView entryView = mEntryPagerAdapter.GetEntryView( mCurrentPagerPos );
        if (entryView != null)
            entryView.SaveScrollPos();

        mEntryPagerAdapter.onPause();
        super.onPause();
    }

    // -------------------------------------------------------------------------
    public static int DpToPx(float dp) {
        Resources r = MainApplication.getContext().getResources();
        float px = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, r.getDisplayMetrics());
        return (int) px;
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        mMenu.onCreateOptionsMenu(menu, inflater);
        final EntryView view = GetSelectedEntryView();
        if ( view != null )
            view.onCreateOptionsMenu(menu);
        mOrientation.onCreateOptionsMenu( menu );
        super.onCreateOptionsMenu(menu, inflater);
    }

    @Override
    public void onPrepareOptionsMenu (Menu menu) {
        if ( GetSelectedEntryView() != null )
            GetSelectedEntryView().onPrepareOptionsMenu( menu );
        setItemVisible( menu, R.id.menu_actionbar_visible, PrefUtils.isTapActionEnabled() );
        mOrientation.onPrepareOptionsMenu( menu );
        if ( getEntryActivity().mBars != null )
            getEntryActivity().mBars.bindMenu( menu );
    }

    private void ShowReadingSliderDialog(final String prefKey, int titleResId, int defVal, final int min, final int max) {
        final android.content.Context ctx = getActivity();
        int stored = PrefUtils.getIntFromText( prefKey, 0 );
        int cur = Math.max( min, Math.min( max, stored > 0 ? stored : defVal ) );
        final int fg = Theme.GetChromeFgInt();
        final int bg = Theme.GetChromeBgInt();
        android.widget.LinearLayout root = new android.widget.LinearLayout( ctx );
        root.setOrientation( android.widget.LinearLayout.VERTICAL );
        int pad = UiUtils.dpToPixel( 20 );
        root.setPadding( pad, pad, pad, pad );
        final TextView valueView = new TextView( ctx );
        valueView.setTextColor( fg );
        valueView.setTextSize( TypedValue.COMPLEX_UNIT_DIP, 22 );
        valueView.setText( String.valueOf( cur ) );
        root.addView( valueView );
        final android.widget.SeekBar bar = new android.widget.SeekBar( ctx );
        bar.setMax( max - min );
        bar.setProgress( cur - min );
        root.addView( bar );
        bar.setOnSeekBarChangeListener( new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar s, int progress, boolean fromUser) {
                int v = min + progress;
                valueView.setText( String.valueOf( v ) );
                PrefUtils.putString( prefKey, String.valueOf( v ) );
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar s) {}
            @Override public void onStopTrackingTouch(android.widget.SeekBar s) {
                WebEntryView wv = GetSelectedEntryWebView();
                if ( wv != null ) wv.ForceContentReload();
            }
        } );
        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder( ctx )
                .setTitle( titleResId )
                .setView( root )
                .setPositiveButton( android.R.string.ok, null )
                .create();
        dlg.show();
        Theme.TintDialog( dlg );
        android.widget.Button okBtn = dlg.getButton( android.app.AlertDialog.BUTTON_POSITIVE );
        if ( okBtn != null ) okBtn.setTextColor( fg );
    }

    private void ShowBodyFontPickerDialog() {
        final android.content.Context ctx = getActivity();
        final java.util.ArrayList<String> names = ru.yanus171.feedexfork.view.FontSelectPreference.GetFontNames();
        String cur = PrefUtils.getString( "font_family_body", "" );
        if ( cur.isEmpty() ) cur = PrefUtils.getString( "fontFamily", "Default" );
        final int checked = names.indexOf( cur );
        final int fg = Theme.GetChromeFgInt();
        final int bg = Theme.GetChromeBgInt();
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<String>( ctx, android.R.layout.simple_list_item_single_choice, names ) {
            @Override public android.view.View getView(int position, android.view.View convertView, android.view.ViewGroup parent) {
                android.widget.CheckedTextView tv = (android.widget.CheckedTextView) super.getView( position, convertView, parent );
                tv.setTextColor( fg );
                tv.setTypeface( ru.yanus171.feedexfork.view.FontSelectPreference.GetTypeFaceByName( getItem( position ) ) );
                return tv;
            }
        };
        android.app.AlertDialog dlg = new android.app.AlertDialog.Builder( ctx )
                .setTitle( R.string.settings_read_text_font )
                .setSingleChoiceItems( adapter, checked, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface dialog, int which) {
                        PrefUtils.putString( "font_family_body", names.get( which ) );
                        WebEntryView wv = GetSelectedEntryWebView();
                        if ( wv != null ) wv.ForceContentReload();
                        dialog.dismiss();
                    }
                } )
                .setNegativeButton( android.R.string.cancel, null )
                .create();
        dlg.show();
        Theme.TintDialog( dlg );
    }

    @SuppressLint("NonConstantResourceId")
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case R.id.menu_read_text_size: {
                ShowReadingSliderDialog( "font_size_body", R.string.settings_read_text_size, 16, 8, 40 );
                return true;
            }
            case R.id.menu_read_title_size: {
                ShowReadingSliderDialog( "font_size_heading", R.string.settings_read_title_size, 22, 10, 48 );
                return true;
            }
            case R.id.menu_read_text_font: {
                ShowBodyFontPickerDialog();
                return true;
            }
            case R.id.menu_close: {
                close();
                return true;
            }
            case R.id.menu_full_screen: {
                getEntryActivity().setFullScreen(!GetIsStatusBarHidden(), GetIsActionBarHidden() );
                item.setChecked( GetIsStatusBarHidden() );
                return true; // 白い熊: without it the article was marked unread and closed
            }
            case R.id.menu_actionbar_visible: {
                getEntryActivity().setFullScreen( GetIsStatusBarHidden(), !GetIsActionBarHidden() );
                item.setChecked( !GetIsActionBarHidden() );
                return true;
            }
            case R.id.menu_mark_as_unread: {
                mMarkAsUnreadOnFinish = true;
                CloseEntry();
                final Uri uri = GetSelectedEntryView().getUri();
                new Thread() {
                    @Override
                    public void run() {
                        ContentResolver cr = MainApplication.getContext().getContentResolver();
                        cr.update(uri, FeedData.getUnreadContentValues(), null, null);
                    }
                }.start();
                UiUtils.toast( R.string.entry_marked_unread );
                break;
            }

            case R.id.menu_show_progress_info: {
                PrefUtils.toggleBoolean( SHOW_PROGRESS_INFO, false ) ;
                item.setChecked( PrefUtils.getBoolean( SHOW_PROGRESS_INFO, false ) );
                break;
            }
            case R.id.menu_article_web_search: {
                getActivity().startActivity( new Intent(Intent.ACTION_WEB_SEARCH)
                        .setPackage(getActivity().getPackageName())
                        .setClass(getActivity(), ArticleWebSearchActivity.class) );
                break;
            }
        }
        mOrientation.onOptionsItemSelected( item, getUri());
        GetSelectedEntryView().onOptionsItemSelected(item);

        return true;
    }


    public void close() {
        getActivity().runOnUiThread(() -> {
            if ( getActivity() != null )
                getActivity().onBackPressed();
        });
    }

    public EntryActivity getEntryActivity() {
        return (EntryActivity) getActivity();
    }

    public void CloseEntry() {
        if ( !getEntryActivity().mIsNewTask )
            PrefUtils.putString(PrefUtils.LAST_ENTRY_URI, "");
        getActivity().finish();
    }

    public long getCurrentEntryID() {
        Entry entry = mEntryPagerAdapter.GetEntry( mCurrentPagerPos );
        if ( entry != null )
            return entry.mID;
        else
            return -1;
    }
    public String getCurrentFeedID() {
        if ( GetSelectedEntryView() != null )
            return GetSelectedEntryView().getFeedID();
        else
            return "";
    }
    /** 白い熊: shows an article of the database; a link has been shown by the activity already. */
    @SuppressLint("StaticFieldLeak")
    public void setData(final Uri uri) {
        if ( IsExternalLink( uri ) )
            return;
        Dog.v( TAG, "setData " + uri );
        final Uri base = Uri.parse( FeedData.EntryColumns.PARENT_URI(uri.getPath()).toString().replaceAll( "-1$", "" ) );
        long id = -1;
        try {
            id = Long.parseLong( uri.getLastPathSegment() );
        } catch ( RuntimeException ignored ) { }
        final long entryId = id;
        mWantedEntryId = entryId;
        new AsyncTask<Void, Void, Void>() {
            private Entry mEntry = null;
            private String mTitle = "";
            private FeedFilters mEntryFilters = null;

            @Override
            protected Void doInBackground(Void... voids) {
                Timer timer = new Timer( "EntryFr.setData" );
                SetEntryReadTime( uri );
                try ( Cursor c = MainApplication.getContext().getContentResolver().query( EntryColumns.CONTENT_URI( entryId ),
                        new String[]{EntryColumns.LINK, EntryColumns.TITLE, EntryColumns.FEED_ID}, null, null, null ) ) {
                    if ( c != null && c.moveToFirst() ) {
                        mEntry = new Entry( entryId, c.isNull( 0 ) ? "" : c.getString( 0 ) );
                        mTitle = c.isNull( 1 ) ? "" : c.getString( 1 );
                        mEntryFilters = new FeedFilters( c.getString( 2 ) );
                    }
                }
                timer.End();
                return null;
            }

            @Override
            protected void onPostExecute(Void result) {
                if ( getActivity() == null || getActivity().isFinishing() || mWantedEntryId != entryId )
                    return; // left meanwhile, or another article was asked for
                if ( mEntry == null )
                    openMissing( entryId );
                else {
                    mFilters = mEntryFilters;
                    show( mEntry, base, mTitle );
                }
            }
        }.execute();
    }
    private long mWantedEntryId = -1;

    /** The article is no longer in the database: it is loaded again by its address, if that is known. */
    private void openMissing( long entryId ) {
        final ru.yanus171.feedexfork.sk.SkTabs.Tab tab = ru.yanus171.feedexfork.sk.SkTabs.article( entryId );
        if ( tab != null && !tab.link.isEmpty() ) {
            tab.entry = 0;
            getEntryActivity().goTo( tab );
        } else if ( tab != null )
            getEntryActivity().closeTab( tab );
        else
            getActivity().finish();
    }

    public void showLink( long entryId, String link ) {
        mWantedEntryId = entryId;
        show( new Entry( entryId, link ), EntryColumns.ENTRIES_FOR_FEED_CONTENT_URI( FetcherService.GetExtrenalLinkFeedID() ), "" );
    }

    private void show( Entry entry, Uri base, String title ) {
        mBaseUri = base;
        mInitialEntryId = entry.mID;
        mLastPagerPos = -1;
        if ( !getEntryActivity().mIsNewTask ) {
            ru.yanus171.feedexfork.sk.SkTabs.Tab tab = ru.yanus171.feedexfork.sk.SkTabs.article( entry.mID );
            ru.yanus171.feedexfork.sk.SkTabs.openArticle( entry.mID, entry.mLink,
                    title.isEmpty() && ( tab == null || tab.title.isEmpty() ) ? entry.mLink : title, base.toString(), true );
            PrefUtils.putString( PrefUtils.LAST_ENTRY_URI, getUriOf( entry.mID ).toString() );
        }
        CancelStarNotification( entry.mID );
        final boolean isSame = GetSelectedEntryView() != null && GetSelectedEntryView().mEntryId == entry.mID;
        ( (TabPagerAdapter) mEntryPagerAdapter ).show( entry );
        if ( isSame && mForceFullTextReload )
            restartCurrentEntryLoader();
        if ( mEntryPager.getAdapter() == null )
            mEntryPager.setAdapter( mEntryPagerAdapter );
        mEntryPager.setCurrentItem( mCurrentPagerPos, false );
        if ( !isSame && GetSelectedEntryView() != null && isResumed() ) {
            GetSelectedEntryView().onResume();
            GetSelectedEntryView().onPageSelected();
        }
        update();
    }
    private Uri getUriOf( long entryId ) { return ContentUris.withAppendedId( mBaseUri, entryId ); }

    /** The names on the pages beside the article follow the tabs. */
    public void updateNeighbours() {
        ( (TabPagerAdapter) mEntryPagerAdapter ).updateNames();
    }

    public void SetEntryReadTime(Uri entryUri) {
        if ( !IsEntryUri( entryUri ) )
            return;
        ContentValues values = new ContentValues();
        values.put(EntryColumns.READ_DATE, new Date().getTime());
        final ContentResolver cr = MainApplication.getContext().getContentResolver();
        cr.update( entryUri, values, null, null );
    }

    public void UpdateHeader() {
        if ( mScrollBar != null )
            mScrollBar.update();
    }

    // 白い熊: the scroll bar of the article, and how far it is read.
    private ru.yanus171.feedexfork.sk.SkScrollBar mScrollBar = null;
    private class ArticleScroll implements ru.yanus171.feedexfork.sk.SkScrollBar.Source {
        private ru.yanus171.feedexfork.view.WebViewExtended web() {
            final EntryView view = GetSelectedEntryView();
            return view != null && view.mView instanceof ru.yanus171.feedexfork.view.WebViewExtended
                    ? (ru.yanus171.feedexfork.view.WebViewExtended) view.mView : null;
        }
        private double room( ru.yanus171.feedexfork.view.WebViewExtended web ) { return web.GetContentHeight() - web.getHeight(); }
        @Override public float part() {
            final ru.yanus171.feedexfork.view.WebViewExtended web = web();
            if ( web == null || room( web ) < 2 )
                return -1;
            return !web.canScrollVertically( 1 ) ? 1 : (float) Math.max( 0, Math.min( 1, web.getScrollY() / room( web ) ) );
        }
        @Override public void scrollTo( float part ) {
            final ru.yanus171.feedexfork.view.WebViewExtended web = web();
            if ( web != null && room( web ) >= 2 )
                web.scrollTo( 0, (int) Math.round( part * room( web ) ) );
        }
        @Override public String count() {
            final float part = part();
            return part < 0 ? "" : Math.round( part * 100 ) + "%";
        }
        @Override public View corner() { return null; }
    }

    @NonNull
    @Override
    public Loader<Cursor> onCreateLoader(int id, Bundle args) {
        Timer.Start( id, "EntryFr.onCreateLoader" );
        Entry entry = mEntryPagerAdapter.GetEntry( mCurrentPagerPos );
        CursorLoader cursorLoader = new CursorLoader(getActivity(), EntryColumns.CONTENT_URI(entry.mID), null, null, null, null);
        cursorLoader.setUpdateThrottle(100);
        return cursorLoader;
    }

    public void onNewIntent() {
        mIgnoreNextLoading = true;
    }
    @Override
    public void onLoadFinished(@NonNull Loader<Cursor> loader, Cursor cursor) {
        if ( mIsFinishing )
            return;
        if ( mIgnoreNextLoading ) {
            mIgnoreNextLoading = false;
            return;
        }
        final EntryView view = mEntryPagerAdapter.GetEntryView(loader.getId() );
        if ( ru.yanus171.feedexfork.sk.SkDiag.articleOn() )
            ru.yanus171.feedexfork.sk.SkDiag.article( "load finished, page " + loader.getId() + ", entry " + ( view == null ? "no view" : String.valueOf( view.mEntryId ) )
                    + ", cursor " + ( cursor == null ? "null" : cursor.isClosed() ? "closed" : cursor.getCount() + " row(s)" ) );
        if ( view != null ) {
            view.setCursor( cursor );
            view.loadingDataFinished();
            if ( !getEntryActivity().mIsNewTask && getCurrentEntryID() == view.mEntryId )
                ru.yanus171.feedexfork.sk.SkTabs.setTitle( view.mEntryId, view.mTitle, getCurrentEntryLink() );
            if ( view == GetSelectedEntryView() )
                mOrientation.loadingDataFinished( view );
            if ( mForceFullTextReload && view == GetSelectedEntryView()
                    && GetSelectedEntryWebView() != null ) {
                mForceFullTextReload = false;
                Dog.v( TAG, "force ReloadFullText for entry " + view.mEntryId );
                UiUtils.RunOnGuiThread( () -> GetSelectedEntryWebView().ReloadFullText() );
            }
        }
    }

    @Override
    public void onLoaderReset(Loader<Cursor> loader) {
        final EntryView view = mEntryPagerAdapter.GetEntryView( loader.getId() );
        ru.yanus171.feedexfork.sk.SkDiag.article( "loader reset, page " + loader.getId() );
        if (view != null )
            view.setCursor(null);
    }

    public EntryView GetSelectedEntryView()  {
        return mEntryPagerAdapter.GetEntryView(mCurrentPagerPos);
    }
    public WebEntryView GetSelectedEntryWebView()  {
        final EntryView entryView = GetSelectedEntryView();
        if ( entryView instanceof WebEntryView )
            return ( WebEntryView )entryView;
        return null;
    }
    public WebViewExtended GetSelectedEntryWebViewExtended() {
        final EntryView entryView = GetSelectedEntryView();
        if ( entryView == null )
            return null;
        if ( !(entryView instanceof WebEntryView) )
            return null;
        return ((WebEntryView)entryView).mWebView;
    }

    private void update() {
        mBtnEndEditing.setVisibility( View.GONE );
        mBtnEndEditing.setBackgroundColor( Theme.GetToolBarColorInt() );
        EntryView view = GetSelectedEntryView();
        if (view != null && view.mCursor != null ) {
            getEntryActivity().SetTaskTitle( view.mTitle );
            getEntryActivity().invalidateOptionsMenu();
            mStatusText.SetEntryID( view.mEntryId );
            startMobilizationTask( view.mEntryId );
        }
    }
    public void restartCurrentEntryLoader() {
        UiUtils.RunOnGuiThread(() -> {
            // 白い熊: a background load can end after the article was left; a detached screen
            // has no loaders to restart (crashes of 2026-12-18, "detached fragment").
            if ( !isAttachedForLoaders() ) {
                ru.yanus171.feedexfork.sk.SkDiag.article( "restart loader skipped: the article screen is gone, page " + mCurrentPagerPos );
                return;
            }
            ru.yanus171.feedexfork.sk.SkDiag.article( "restart loader, page " + mCurrentPagerPos );
            getLoaderManager().restartLoader(mCurrentPagerPos, null, EntryFragment.this);
        });
    }

    @NonNull
    public EntryView CreateWebEntryView(int position, ViewGroup container ) {
        final Entry entry = mEntryPagerAdapter.GetEntry(position);
        final EntryView view = EntryViewFactory.Create( entry.mLink, entry.mID, this, container, position );
        view.mView.setTag(view);

        if ( mLeakEntryView == null )
            mLeakEntryView  = view;
        view.StatusStartPageLoading();
        return view;
    }
    public boolean hasVideo() {
        final WebEntryView view = GetSelectedEntryWebView();
        if ( view != null )
            return view.hasVideo();
        return false;
    }

    public static void addArticleShortcut( final Activity activity, final String name, final long entryID, final Uri uri, String iconUrl ) {
        if ( ShortcutManagerCompat.isRequestPinShortcutSupported(activity) ) {
            //Adding shortcut for MainActivity on Home screen
            new WaitDialog(activity, R.string.downloadImage, () -> {
                final IconCompat icon = LoadIcon(iconUrl, FeedData.EntryColumns.CONTENT_URI(entryID));

                UiUtils.RunOnGuiThread(() -> {
                    final Intent intent = new Intent(activity, EntryActivityNewTask.class)
                            .setAction(Intent.ACTION_VIEW)
                            .setData(uri)
                            .putExtra(NEW_TASK_EXTRA, true);
                    ShortcutInfoCompat pinShortcutInfo = new ShortcutInfoCompat.Builder(activity, String.valueOf(entryID))
                            .setIcon(icon)
                            .setShortLabel(name)
                            .setIntent(intent)
                            .build();


                    ShortcutManagerCompat.requestPinShortcut(activity, pinShortcutInfo, null);
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O)
                        UiUtils.toast(R.string.new_entry_shortcut_added);
                });
            }).execute();
        } else
            UiUtils.toast( R.string.new_feed_shortcut_add_failed );
    }

    public boolean isCurrentPage( int position ) {
        return mCurrentPagerPos == position;
    }
    private void setupEndEditingButton() {
        mBtnEndEditing = mRootView.findViewById(R.id.btnEndEditing);
        mBtnEndEditing.setVisibility( View.GONE );
        mBtnEndEditing.setOnClickListener(view -> {
            GetSelectedEntryWebView().ReloadFullText();
            UiUtils.toast( R.string.fullTextReloadStarted );
            mControlPanel.hide();
        });
    }


    private void setupPageChangeListener() {
        mEntryPager.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {

            private int mSelected = TabPagerAdapter.SHOWN;

            @Override public void onPageScrolled(int i, float v, int i2) {}
            @Override public void onPageSelected(int i) { mSelected = i; }

            // 白い熊: a swipe goes to the next open tab. Once the pager rests on the page beside the
            // article, that tab's article is opened, and it is shown in the middle again.
            @Override
            public void onPageScrollStateChanged(int state) {
                if ( state != ViewPager.SCROLL_STATE_IDLE || mSelected == TabPagerAdapter.SHOWN )
                    return;
                final ru.yanus171.feedexfork.sk.SkTabs.Tab next = getEntryActivity() == null || getEntryActivity().mIsNewTask ? null :
                        ru.yanus171.feedexfork.sk.SkTabs.neighbour( ru.yanus171.feedexfork.sk.SkTabs.active().key, mSelected - TabPagerAdapter.SHOWN );
                if ( next == null )
                    mEntryPager.setCurrentItem( TabPagerAdapter.SHOWN, true );
                else
                    getEntryActivity().goTo( next );
            }
        });
    }

    private void setupUpStarSwipe() {
        final Vibrator vibrator = (Vibrator) getContext().getSystemService( Context.VIBRATOR_SERVICE );
        mStarFrame = mRootView.findViewById(R.id.frameStar);
        final ImageView frameStarImage  = mRootView.findViewById(R.id.frameStarImage);
        final boolean prefVibrate = getBoolean(VIBRATE_ON_ARTICLE_LIST_ENTRY_SWYPE, true);
        mRootView.findViewById(R.id.pageUpBtn).setOnTouchListener(new View.OnTouchListener() {
            private int initialY = 0;
            private boolean mWasVibrate = false;
            private boolean mWasSwipe = false;
            private final int MAX_HEIGHT = UiUtils.mmToPixel( 12 );
            private final int MIN_HEIGHT = UiUtils.mmToPixel( 1 );
            private long downTime = 0;
            private boolean wasUp = false;

            @SuppressLint("ClickableViewAccessibility")
            @Override
            public boolean onTouch(final View view, MotionEvent event) {
                if ( event.getAction() == MotionEvent.ACTION_DOWN) {
                    //Dog.v( "onTouch ACTION_DOWN " );
                    initialY = (int) event.getY();
                    mWasVibrate = false;
                    mWasSwipe = false;
                    downTime = SystemClock.elapsedRealtime();
                    wasUp = false;
                    UiUtils.RunOnGuiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (!wasUp && !mWasSwipe) {
                                GetSelectedEntryView().goTop();
                                UiUtils.toast( R.string.list_was_scrolled_to_top );
                            }
                        }
                    }, ViewConfiguration.getLongPressTimeout() );
                    return true;
                } else if ( event.getAction() == MotionEvent.ACTION_MOVE) {
                    //Dog.v("onTouch ACTION_MOVE " + (event.getY() - initialY));
                    int w = Math.max(0, (int) (event.getY() - initialY));
                    SetStarFrameWidth(Math.min(w, MAX_HEIGHT));
                    if (prefVibrate && w >= MAX_HEIGHT && !mWasVibrate) {
                        mWasVibrate = true;
                        vibrator.vibrate(VIBRATE_DURATION);
                    } else if (w < MAX_HEIGHT)
                        mWasVibrate = false;
                    if (w >= MIN_HEIGHT) {
                        mWasSwipe = true;
                        downTime = SystemClock.elapsedRealtime();
                    }
                    frameStarImage.setImageResource((w >= MAX_HEIGHT) == GetSelectedEntryView().mFavorite ? R.drawable.ic_star_border_yellow : R.drawable.ic_star_yellow);
                    return true;
                } else if ( event.getAction() == MotionEvent.ACTION_UP) {
                    //Dog.v( "onTouch ACTION_UP " );
                    if ( !mWasSwipe ) {
                        if ( !IsLong() )
                            PageUp();
                    } else if ( event.getY() - initialY >= MAX_HEIGHT ) {
                        GetSelectedEntryView().SetIsFavorite( !GetSelectedEntryView().mFavorite, true );
                    }
                    SetStarFrameWidth(0);
                    wasUp = true;
                    return true;
                } else
                    SetStarFrameWidth(0);
                return false;
            }

            private boolean IsLong() {
                return SystemClock.elapsedRealtime() - downTime > ViewConfiguration.getLongPressTimeout();
            }
        });
    }


    private void SetStarFrameWidth(int w) {
        mStarFrame.setLayoutParams( new FrameLayout.LayoutParams( FrameLayout.LayoutParams.FILL_PARENT, w));
    }





    private String getCurrentEntryLink() {
        Entry entry = mEntryPagerAdapter.GetEntry( mCurrentPagerPos );
        if ( entry != null )
            return entry.mLink;
        else
            return "";
    }

    private boolean IsFeedUri( Uri uri ) {
        boolean result = false;
        if ( uri != null && uri.getPathSegments().size() > 1 )
            try {
                Long.parseLong(uri.getPathSegments().get(1));
                result = true;
            } catch ( NumberFormatException ignored ) { }
        return result;
    }

    private void markPrevArticleAsRead() {
        // Mark the previous opened article as read
        EntryView view = GetSelectedEntryView();
        final EntryView prevView = mEntryPagerAdapter.GetEntryView( mLastPagerPos );
        if ( !mMarkAsUnreadOnFinish && mLastPagerPos != -1 && prevView != null && prevView.mCursor != null ) {
            new Thread() {
                private String mFeedID;
                private boolean mSetAsRead;
                private int mPagerPos;
                private Thread init(int pagerPos, boolean setAsRead, String feedID) {
                    mPagerPos = pagerPos;
                    mSetAsRead = setAsRead;
                    mFeedID = feedID;
                    return this;
                }
                @Override
                public void run() {
                    final Uri uri = ContentUris.withAppendedId(mBaseUri, mEntryPagerAdapter.GetEntry( mPagerPos ).mID);
                    ContentResolver cr = MainApplication.getContext().getContentResolver();
                    if ( mSetAsRead ) {
                        if ( cr.update(uri, FeedData.getReadContentValues(), EntryColumns.WHERE_UNREAD, null) > 0 )
                            newNumber(mFeedID, DrawerAdapter.NewNumberOperType.Update, true );
                    }
                    cr.update(uri, FeedData.getOldContentValues(), EntryColumns.WHERE_NEW, null);
                }
            }.init( mLastPagerPos,
                    prevView.getIsUnReadFromCursor(),
                    getCurrentFeedID() ).start();
        }
    }
    private void startMobilizationTask(long currentEntryID) {
        new Thread() {
            long mID;
            @Override
            public void run() {
                if (FetcherService.hasMobilizationTask(currentEntryID)) {
                    //--showSwipeProgress();
                    // If the service is not started, start it here to avoid an infinite loading
                    if (!PrefUtils.getBoolean(PrefUtils.IS_REFRESHING, false))
                        FetcherService.Start(new Intent(MainApplication.getContext(), FetcherService.class)
                                .setAction(FetcherService.ACTION_MOBILIZE_FEEDS), true);
                }
            }
            Thread SetID( long id ) {
                mID = id;
                return this;
            }
        }.SetID(currentEntryID).start();
    }
    public void RestartSingleEntryViewLoader() {
        UiUtils.RunOnGuiThread(() -> {
            // 白い熊: see restartCurrentEntryLoader.
            if ( !isAttachedForLoaders() ) {
                ru.yanus171.feedexfork.sk.SkDiag.article( "restart single loader skipped: the article screen is gone" );
                return;
            }
            ru.yanus171.feedexfork.sk.SkDiag.article( "restart single loader" );
            if ( GetSelectedEntryView() != null )
                GetSelectedEntryView().InvalidateContentCache();
            getLoaderManager().restartLoader(mCurrentPagerPos, null, this);
        });
    }

    // 白い熊: true while the loaders of this screen can be reached.
    private boolean isAttachedForLoaders() {
        return isAdded() && !isDetached() && getActivity() != null && !mIsFinishing;
    }
}
