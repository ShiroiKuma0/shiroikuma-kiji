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

package ru.yanus171.feedexfork.activity;

import static ru.yanus171.feedexfork.adapter.DrawerAdapter.newNumber;
import static ru.yanus171.feedexfork.fragment.EntryFragment.IsExternalLink;
import static ru.yanus171.feedexfork.fragment.EntryFragment.NEW_TASK_EXTRA;
import static ru.yanus171.feedexfork.provider.FeedDataContentProvider.SetNotifyEnabled;
import static ru.yanus171.feedexfork.service.FetcherService.GetEntryUri;
import static ru.yanus171.feedexfork.service.FetcherService.GetExtrenalLinkFeedID;
import static ru.yanus171.feedexfork.service.FetcherService.Status;
import static ru.yanus171.feedexfork.service.LongOper.resetCancelRefresh;
import static ru.yanus171.feedexfork.utils.PrefUtils.DISPLAY_ENTRIES_FULLSCREEN;
import static ru.yanus171.feedexfork.utils.Theme.GetToolBarColorInt;
import static ru.yanus171.feedexfork.view.ImageDownloadNotifier.mImageDownloadObservable;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.res.AssetManager;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.ActionMode;
import android.view.KeyEvent;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;

import androidx.appcompat.widget.Toolbar;

import java.util.Date;
import java.util.Observable;
import java.util.Observer;
import java.util.regex.Matcher;

import ru.yanus171.feedexfork.Constants;
import ru.yanus171.feedexfork.MainApplication;
import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.adapter.DrawerAdapter;
import ru.yanus171.feedexfork.adapter.EntriesCursorAdapter;
import ru.yanus171.feedexfork.fragment.EntryFragment;
import ru.yanus171.feedexfork.provider.FeedData;
import ru.yanus171.feedexfork.provider.FeedData.EntryColumns;
import ru.yanus171.feedexfork.service.FetcherService;
import ru.yanus171.feedexfork.utils.Dog;
import ru.yanus171.feedexfork.utils.EntryUrlVoc;
import ru.yanus171.feedexfork.utils.FileUtils;
import ru.yanus171.feedexfork.utils.HtmlUtils;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.Timer;
import ru.yanus171.feedexfork.view.Entry;
import ru.yanus171.feedexfork.view.EntryView;
import ru.yanus171.feedexfork.view.ScreenOnKeeper;
import ru.yanus171.feedexfork.view.WebEntryView;

public class EntryActivity extends BaseActivity implements Observer, ru.yanus171.feedexfork.sk.SkBars.Host, ru.yanus171.feedexfork.sk.SkTabs.Listener {

    public EntryFragment mEntryFragment = null;

    public boolean mHasSelection = false;
    // 白い熊: one state with the lists: a tab must not enter or leave the full screen.
    private static final String STATE_IS_STATUSBAR_HIDDEN = HomeActivity.STATE_IS_STATUSBAR_ENTRY_LIST_HIDDEN;
    private static final String STATE_IS_ACTIONBAR_HIDDEN = "STATE_IS_ACTIONBAR_HIDDEN";
    public boolean mIsNewTask = false;
    private ScreenOnKeeper mScreenOnKeeper = null;
    // 白い熊: the tabs and the pills in the place of the toolbar, and the side bar.
    public ru.yanus171.feedexfork.sk.SkBars mBars = null;
    private ru.yanus171.feedexfork.sk.SkSidePane mSidePane = null;

    /** Opens the article of a tab; one whose number is not known, by its address. */
    public static Intent intentOf( ru.yanus171.feedexfork.sk.SkTabs.Tab tab ) {
        if ( tab.entry == 0 )
            return FetcherService.GetEntryActivityIntent( Intent.ACTION_VIEW, Uri.parse( tab.link ) );
        final Uri list = tab.uri.isEmpty() ? EntryColumns.CONTENT_URI : Uri.parse( tab.uri ).buildUpon().fragment( null ).build();
        return FetcherService.GetEntryActivityIntent( Intent.ACTION_VIEW, android.content.ContentUris.withAppendedId( list, tab.entry ) );
    }

    @Override
    public void goTo( ru.yanus171.feedexfork.sk.SkTabs.Tab tab ) {
        if ( mEntryFragment == null )
            return;
        if ( !tab.isArticle() ) {
            leaveArticle();
            ru.yanus171.feedexfork.sk.SkTabs.activate( tab.key );
            mEntryFragment.mIsFinishing = true;
            // The list lives at the root of the app's own window, also when this article was opened
            // out of another app and stands in that one's.
            startActivity( new Intent( this, HomeActivity.class ) );
            super.finish();
            overridePendingTransition( 0, 0 );
        } else if ( tab.entry == 0 || tab.entry != mEntryFragment.getCurrentEntryID() )
            open( intentOf( tab ) );
    }

    private void open( Intent intent ) {
        leaveArticle();
        setIntent( intent );
        setDataFrom( intent );
    }

    @Override public void closeTab( ru.yanus171.feedexfork.sk.SkTabs.Tab tab ) { ru.yanus171.feedexfork.sk.SkBars.close( tab, this ); }

    @Override
    public boolean isOn( int itemId ) {
        final EntryView view = mEntryFragment == null ? null : mEntryFragment.GetSelectedEntryView();
        return itemId == R.id.menu_star && view != null && view.mFavorite;
    }

    @Override
    public void onTabsChanged() {
        if ( mEntryFragment != null )
            mEntryFragment.updateNeighbours();
    }

    @Override
    protected void onBarsHidden( boolean hidden ) {
        if ( mBars != null )
            mBars.setVisibility( hidden ? View.GONE : View.VISIBLE );
        if ( mSidePane != null )
            mSidePane.setHidden( hidden || mIsNewTask );
    }

    // The toolbar that would open its menu is not on the screen.
    @Override
    public void openOptionsMenu() {
        if ( mBars != null )
            mBars.postDelayed( () -> mBars.openWholeMenu( findViewById( R.id.pageUpBtn ), () -> {
                if ( mEntryFragment != null )
                    mEntryFragment.mMenu.reset();
            } ), 150 );
    }

    /** The place in the text is saved and the article is marked as read. */
    private void leaveArticle() {
        final EntryView view = mEntryFragment == null ? null : mEntryFragment.GetSelectedEntryView();
        if ( view == null )
            return;
        view.SaveScrollPos();
        final long entry = mEntryFragment.getCurrentEntryID();
        final String feed = mEntryFragment.getCurrentFeedID();
        final boolean keepUnread = mEntryFragment.mMarkAsUnreadOnFinish;
        mEntryFragment.mMarkAsUnreadOnFinish = false;
        if ( keepUnread || entry == -1 )
            return;
        final ContentResolver cr = MainApplication.getContext().getContentResolver();
        new Thread( () -> {
            if ( cr.update( EntryColumns.CONTENT_URI( entry ), FeedData.getReadContentValues(), EntryColumns.WHERE_UNREAD, null ) > 0 )
                newNumber( feed, DrawerAdapter.NewNumberOperType.Update, true );
            cr.update( EntryColumns.CONTENT_URI( entry ), FeedData.getOldContentValues(), EntryColumns.WHERE_NEW, null );
        } ).start();
    }

    // Left for good, the screen gives way to the list shown last; its tab stays open.
    @Override
    public void finish() {
        if ( !mIsNewTask ) {
            if ( ru.yanus171.feedexfork.sk.SkTabs.active().isArticle() )
                ru.yanus171.feedexfork.sk.SkTabs.activate( ru.yanus171.feedexfork.sk.SkTabs.lastList().key );
            if ( isTaskRoot() )
                startActivity( new Intent( this, HomeActivity.class ) );
        }
        super.finish();
        if ( !mIsNewTask )
            overridePendingTransition( 0, 0 );
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_entry);

        mEntryFragment = (EntryFragment) getSupportFragmentManager().findFragmentById(R.id.entry_fragment);

        setDataFrom(getIntent());

        Toolbar toolbar = findViewById(R.id.toolbar);

        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        mBars = ru.yanus171.feedexfork.sk.SkBars.install( this, toolbar, ru.yanus171.feedexfork.sk.SkPills.Place.ARTICLE, !mIsNewTask, this );
        final ru.yanus171.feedexfork.sk.SkSideBar sideBar = new ru.yanus171.feedexfork.sk.SkSideBar( this, this );
        mSidePane = ru.yanus171.feedexfork.sk.SkSidePane.wrap( this, sideBar );
        mSidePane.setHidden( mIsNewTask );
        mSidePane.setPinch( new ru.yanus171.feedexfork.sk.SkSidePane.Pinch() {
            private ru.yanus171.feedexfork.sk.SkZoom.Article mArticle = null;
            @Override public void onPinchBegin( boolean overSide, float x, float y ) {
                mArticle = null;
                final android.webkit.WebView page = mEntryFragment == null ? null : mEntryFragment.GetSelectedEntryWebViewExtended();
                if ( overSide )
                    sideBar.pinchBegin();
                else if ( page != null ) {
                    final int[] at = new int[2], pane = new int[2];
                    page.getLocationInWindow( at );
                    mSidePane.getLocationInWindow( pane );
                    final float inPage = y * mSidePane.getHeight() + pane[1] - at[1];
                    mArticle = new ru.yanus171.feedexfork.sk.SkZoom.Article( page, x, Math.max( 0, Math.min( 1, inPage / Math.max( 1, page.getHeight() ) ) ) );
                }
            }
            @Override public void onPinch( boolean overSide, float factor ) {
                if ( overSide )
                    sideBar.pinch( factor );
                else if ( mArticle != null )
                    mArticle.by( factor );
            }
            @Override public void onPinchEnd( boolean overSide ) {
                if ( mArticle != null )
                    mArticle.end();
            }
        } );
        toolbar.setNavigationOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });


        getWindow().getDecorView().setOnSystemUiVisibilityChangeListener
                (new View.OnSystemUiVisibilityChangeListener() {
                    @Override
                    public void onSystemUiVisibilityChange(int visibility) {
                        // Note that system bars will only be "visible" if none of the
                        // LOW_PROFILE, HIDE_NAVIGATION, or FULLSCREEN flags are set.
                        //setFullScreen( (visibility & View.SYSTEM_UI_FLAG_FULLSCREEN) == 0, GetIsActionBarHidden() );
                        //PrefUtils.putBoolean(STATE_IS_STATUSBAR_HIDDEN, (visibility & View.SYSTEM_UI_FLAG_FULLSCREEN) != 0);
                    }
                });

        if (PrefUtils.getBoolean(DISPLAY_ENTRIES_FULLSCREEN, false))
            setFullScreen(true, true, STATE_IS_STATUSBAR_HIDDEN, STATE_IS_ACTIONBAR_HIDDEN);
         else
            setFullScreen(GetIsStatusBarHidden(), false, STATE_IS_STATUSBAR_HIDDEN, STATE_IS_ACTIONBAR_HIDDEN);

        mScreenOnKeeper = new ScreenOnKeeper();
    }

    public static final String MOBILIZE_ALL_EXTRA = "MOBILIZE_ALL";
    private void setDataFrom(final Intent intent) {
        mIsNewTask = intent != null && intent.getBooleanExtra( NEW_TASK_EXTRA, false );
        if ( intent != null && intent.getBooleanExtra( MOBILIZE_ALL_EXTRA, false ) )
            FetcherService.Start( FetcherService.GetIntent( FetcherService.ACTION_MOBILIZE_FEEDS ), true );
        if ( mEntryFragment != null )
            mEntryFragment.setForceFullTextReload( intent != null && intent.getBooleanExtra( EntryFragment.FORCE_FULLTEXT_EXTRA, false ) );

        final String TEXT = MainApplication.getContext().getString(R.string.loadingLink) + "...";
        if (intent.getAction() != null && intent.getAction().equals(Intent.ACTION_SEND) && intent.hasExtra(Intent.EXTRA_TEXT)) {
            final String text = intent.getStringExtra(Intent.EXTRA_TEXT);
            final Matcher m = HtmlUtils.HTTP_PATTERN.matcher(text);
            if (m.find()) {
                final String url = text.substring(m.start(), m.end());
                String title = text.substring(0, m.start());
                if ( title.isEmpty() )
                    title = url;
                LoadAndOpenLink(url, title, TEXT);
            }
        } else if (intent.getScheme() != null && IsExternalLink( intent.getData() ) ){
            final String url = intent.getDataString();
            final String title = intent.getDataString();
            LoadAndOpenLink(url, title, TEXT);
        }

        ru.yanus171.feedexfork.sk.SkDiag.article( "activity opened " + ( intent != null ? intent.getData() : null ) );
        mEntryFragment.setData(intent != null ? intent.getData() : null);
        resetCancelRefresh();
    }


    @Override
    public void onDestroy() {
        ru.yanus171.feedexfork.sk.SkDiag.article( "activity destroyed" );
        mEntryFragment = null;
        super.onDestroy();
    }

    @Override
    protected void onStart() {
        super.onStart();
        ru.yanus171.feedexfork.sk.SkTabs.addListener( this );
        mBrightness.mTapAction = () -> mEntryFragment.PageDown();
        mScreenOnKeeper.start();
    }

    @Override
    protected void onStop() {
        ru.yanus171.feedexfork.sk.SkTabs.removeListener( this );
        mScreenOnKeeper.stop();
        super.onStop();
    }


    private void LoadAndOpenLink(final String urlParam, String title, final String text) {
        final ContentResolver cr = MainApplication.getContext().getContentResolver();

        String url = urlParam;
        if ( urlParam.indexOf('#') > -1 ) {
            final String anchor = urlParam.substring(urlParam.indexOf('#') + 1);
            url = url.replace("#" + anchor, "");
            mEntryFragment.mAnchor = anchor;
        }
        ContentValues values = new ContentValues();

        if (LocalFile.Is(url)) {
            url = LocalFile.processOnFirstLoad(Uri.parse(url)).toString();
            title = FileUtils.INSTANCE.getFileName( Uri.parse(url) );
        }

        String finalUrl = url;
        Uri entryUri = GetEntryUri(finalUrl);
        boolean needToLoadLink = false;
        final String feedID = GetExtrenalLinkFeedID();
        if (entryUri == null) {
            Timer timer = new Timer("LoadAndOpenLink insert");
            values.put(EntryColumns.TITLE, title);
            values.put(EntryColumns.SCROLL_POS, 0);
            values.put(EntryColumns.DATE, (new Date()).getTime());
            values.put(EntryColumns.ABSTRACT, text);
            values.put(EntryColumns.IS_WITH_TABLES, 1);
            values.put(EntryColumns.IS_SCROLL_ZOOM, 1);
            values.put(EntryColumns.IMAGES_SIZE, 0);
            FileUtils.INSTANCE.saveMobilizedHTML(finalUrl, text, values );
            entryUri = cr.insert(EntryColumns.ENTRIES_FOR_FEED_CONTENT_URI(feedID), values);
            SetEntryID(entryUri, finalUrl);
            EntryUrlVoc.INSTANCE.set(finalUrl, entryUri );
            entryUri = Uri.withAppendedPath(EntryColumns.ENTRIES_FOR_FEED_CONTENT_URI(feedID), entryUri.getLastPathSegment());
            if ( !mIsNewTask )
                PrefUtils.putString(PrefUtils.LAST_ENTRY_URI, entryUri.toString());//FetcherService.OpenLink(entryUri);
            timer.End();
            needToLoadLink = true;
        } else
            SetEntryID(entryUri, finalUrl);
        mEntryFragment.SetEntryReadTime( entryUri );
        if ( needToLoadLink ) {
            final String finalTitle = title;
            new Thread() {
                @Override
                public void run() {
                    FetcherService.LoadLink(feedID, finalUrl, finalTitle, null, FetcherService.ForceReload.Yes, true, false, FetcherService.AutoDownloadEntryImages.Yes, true, false);
                    // 白い熊: the activity may be gone when the link has loaded (crash of 2026-12-17).
                    final EntryFragment fragment = mEntryFragment;
                    if ( fragment != null )
                        fragment.RestartSingleEntryViewLoader();
                    else
                        ru.yanus171.feedexfork.sk.SkDiag.article( "link loaded, the article screen is gone: " + finalUrl );
                }
            }.start();
        } else
            mEntryFragment.RestartSingleEntryViewLoader();
    }




    private void SetEntryID(Uri entryUri, String entryLink) {
        final long entryID = Long.parseLong( entryUri.getLastPathSegment() );
        mEntryFragment.showLink( entryID, entryLink );
        FetcherService.addActiveEntryID(entryID);
    }

    
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        if (hasFocus)
            setFullScreen( GetIsStatusBarHidden(), GetIsActionBarHidden() );
    }

    //public boolean mIsStatusBarHidden, mIsActionBarHidden;

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            Bundle b = getIntent().getExtras();
            if (b != null && b.getBoolean(Constants.INTENT_FROM_WIDGET, false)) {
                Intent intent = new Intent(this, HomeActivity.class);
                startActivity(intent);
            }
            finish();
            return true;
        }

        return false;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        leaveArticle();
        setIntent( intent );
        setDataFrom(intent);
    }

    @Override
    public void onBackPressed() {
        /*SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(MainApplication.getContext()).edit();
        editor.putLong(PrefUtils.LAST_ENTRY_ID, 0);
        editor.putString(PrefUtils.LAST_ENTRY_URI, "");
        editor.commit();*/

        mEntryFragment.mIsFinishing = true;
        //if ( mEntryFragment.GetSelectedEntryView() != null && mEntryFragment.GetSelectedEntryView().onBackPressed()  )
        //    return;
        if ( !mIsNewTask )
            PrefUtils.putString(PrefUtils.LAST_ENTRY_URI, "");

        FetcherService.clearActiveEntryID();
        // 白い熊: the values are taken before the thread starts, another article may be shown by then.
        final long entry = mEntryFragment.getCurrentEntryID();
        leaveArticle();
        new Thread() {
            @Override
            public void run() {
                SetNotifyEnabled( false ); try {
                    MainApplication.getContext().getContentResolver().delete(FeedData.TaskColumns.CONTENT_URI, FeedData.TaskColumns.ENTRY_ID + " = " + entry, null);
                    FetcherService.setDownloadImageCursorNeedsRequery(true);
                } finally {
                    SetNotifyEnabled( true );
                }
            }
        }.start();

        //mEntryFragment.mEntryPagerAdapter.GetEntryView( mEntryFragment.mEntryPager.getCurrentItem() ).SaveScrollPos();
        super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {

//        outState.putBoolean(STATE_IS_ACTIONBAR_HIDDEN, mIsActionBarHidden);
//        outState.putBoolean(STATE_IS_STATUSBAR_HIDDEN, mIsStatusBarHidden);

        super.onSaveInstanceState(outState);
    }

    @Override
    public void onPause() {
        mImageDownloadObservable.deleteObserver( this );
        mScreenOnKeeper.stop();
        super.onPause();
    }

    @Override
    //protected void onRestoreInstanceState(Bundle savedInstanceState) {
    protected void onResume() {
//        setFullScreen(savedInstanceState.getBoolean(STATE_IS_STATUSBAR_HIDDEN),
//                savedInstanceState.getBoolean(STATE_IS_ACTIONBAR_HIDDEN));

        //super.onRestoreInstanceState(savedInstanceState);
        super.onResume();

        setFullScreen();
        getSupportActionBar().setBackgroundDrawable( new ColorDrawable(GetToolBarColorInt() ) );
        mImageDownloadObservable.addObserver( this );

        Status().End( EntriesCursorAdapter.mEntryActivityStartingStatus );
        EntriesCursorAdapter.mEntryActivityStartingStatus = 0;

        mScreenOnKeeper.start();
    }

    public void setFullScreen() {
        setFullScreen( GetIsStatusBarHidden(), GetIsActionBarHidden());
        if (mEntryFragment != null)
            mEntryFragment.UpdateHeader();
    }



    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        Dog.d("onKeyDown isTracking = " + event.isTracking());
        boolean accepted = true;
        String pref = PrefUtils.getString("volume_buttons_action", PrefUtils.VOLUME_BUTTONS_ACTION_DEFAULT);
        if ( mEntryFragment.hasVideo() )
            accepted = false;
        else if (pref.equals(PrefUtils.VOLUME_BUTTONS_ACTION_PAGE_UP_DOWN)) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
                mEntryFragment.PageDown();
            else if (keyCode == KeyEvent.KEYCODE_VOLUME_UP)
                mEntryFragment.PageUp();
            else
                accepted = false;
        } else if (pref.equals(PrefUtils.VOLUME_BUTTONS_ACTION_SWITCH_ENTRY)) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
                mEntryFragment.NextEntry();
            else if (keyCode == KeyEvent.KEYCODE_VOLUME_UP)
                mEntryFragment.PreviousEntry();
            else
                accepted = false;
        } else
            accepted = false;
        if (accepted)
            event.startTracking();
        return accepted || super.onKeyDown(keyCode, event);

    }

    @Override
    public boolean  onKeyLongPress(int keyCode, KeyEvent event) {
        Dog.d("onKeyDown isTracking = " + event.isTracking());
        return false;
    }

    @Override
    public AssetManager getAssets() {
        return getResources().getAssets();
    }

    @Override
    public void onActionModeStarted (ActionMode mode) {
        super.onActionModeStarted(mode);
        mHasSelection = true;
    }

    @Override
    public void onActionModeFinished (ActionMode mode) {
        super.onActionModeFinished(mode);
        mHasSelection = false;
    }

    public void setFullScreen( boolean statusBarHidden, boolean actionBarHidden ) {
        setFullScreen( statusBarHidden, actionBarHidden,
                       STATE_IS_STATUSBAR_HIDDEN, STATE_IS_ACTIONBAR_HIDDEN );
    }
    static public boolean GetIsStatusBarHidden() {
        return PrefUtils.getBoolean(STATE_IS_STATUSBAR_HIDDEN, false);
    }
    static public boolean GetIsActionBarHidden() {
        return PrefUtils.getBoolean(STATE_IS_ACTIONBAR_HIDDEN, false);
    }
    @Override
    public void update(Observable observable, Object data) {
        if ( data == null || mEntryFragment == null )
            return;
        EntryView view = mEntryFragment.mEntryPagerAdapter.GetEntryView( (Entry) data );
        if ( view == null )
            return;
        if ( !(view instanceof WebEntryView ) )
            return;
        ((WebEntryView)view).UpdateImagesAndLinks( false );
        Dog.v("EntryView", "EntryView.update() " + view.mEntryId );
    }
    @Override
    public void applyOrientation() {
        super.applyOrientation();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getAction() == MotionEvent.ACTION_DOWN)
            mScreenOnKeeper.resetTimer();
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public void onUserInteraction() {
        super.onUserInteraction();
        mScreenOnKeeper.resetTimer();
    }
}