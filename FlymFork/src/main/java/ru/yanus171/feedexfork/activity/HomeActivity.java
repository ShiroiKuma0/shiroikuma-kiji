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

import static ru.yanus171.feedexfork.Constants.DB_IS_FALSE;
import static ru.yanus171.feedexfork.Constants.DB_IS_NULL;
import static ru.yanus171.feedexfork.Constants.DB_IS_TRUE;
import static ru.yanus171.feedexfork.Constants.DB_OR;
import static ru.yanus171.feedexfork.Constants.EXTRA_LINK;
import static ru.yanus171.feedexfork.MainApplication.mHTMLFileVoc;
import static ru.yanus171.feedexfork.MainApplication.mImageFileVoc;
import static ru.yanus171.feedexfork.activity.HomeActivity.AppBarLayoutState.COLLAPSED;
import static ru.yanus171.feedexfork.activity.HomeActivity.AppBarLayoutState.EXPANDED;
import static ru.yanus171.feedexfork.adapter.DrawerAdapter.ALL_DRAWER_POS;
import static ru.yanus171.feedexfork.adapter.DrawerAdapter.EXTERNAL_DRAWER_POS;
import static ru.yanus171.feedexfork.adapter.DrawerAdapter.FAVORITES_DRAWER_PAS;
import static ru.yanus171.feedexfork.adapter.DrawerAdapter.LABEL_GROUP_POS;
import static ru.yanus171.feedexfork.adapter.DrawerAdapter.LAST_READ_DRAWER_POS;
import static ru.yanus171.feedexfork.adapter.DrawerAdapter.UNREAD_DRAWER_POS;
import static ru.yanus171.feedexfork.fragment.EntriesListFragment.ALL_LABELS;
import static ru.yanus171.feedexfork.fragment.EntriesListFragment.LABEL_ID_EXTRA;
import static ru.yanus171.feedexfork.fragment.EntryFragment.NEW_TASK_EXTRA;
import static ru.yanus171.feedexfork.parser.OPML.AUTO_BACKUP_OPML_FILENAME;
import static ru.yanus171.feedexfork.parser.OPML.importFromOpml;
import static ru.yanus171.feedexfork.parser.OPML.mImportFileSelectDialog;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.CONTENT_URI;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.ENTRIES_FOR_FEED_CONTENT_URI;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.FAVORITES_CONTENT_URI;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.LAST_READ_CONTENT_URI;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.UNREAD_ENTRIES_CONTENT_URI;
import static ru.yanus171.feedexfork.provider.FeedData.FeedColumns.IS_GROUP_EXPANDED;
import static ru.yanus171.feedexfork.provider.FeedData.getGroupExpandedValues;
import static ru.yanus171.feedexfork.service.FetcherService.GetExtrenalLinkFeedID;
import static ru.yanus171.feedexfork.service.FetcherService.Status;
import static ru.yanus171.feedexfork.utils.FileUtils.SUB_FOLDER;
import static ru.yanus171.feedexfork.view.EntryView.TAG;

import android.Manifest;
import android.app.AlertDialog;
import android.app.LoaderManager;
import android.content.CursorLoader;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.Loader;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MenuItem;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.AppBarLayout;

import org.json.JSONObject;

import java.io.File;
import java.util.List;

import ru.yanus171.feedexfork.MainApplication;
import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.adapter.DrawerAdapter;
import ru.yanus171.feedexfork.fragment.EntriesListFragment;
import ru.yanus171.feedexfork.fragment.GeneralPrefsFragment;
import ru.yanus171.feedexfork.parser.FileSelectDialog;
import ru.yanus171.feedexfork.provider.FeedData;
import ru.yanus171.feedexfork.provider.FeedData.EntryColumns;
import ru.yanus171.feedexfork.provider.FeedData.FeedColumns;
import ru.yanus171.feedexfork.service.AutoWorker;
import ru.yanus171.feedexfork.service.FetcherService;
import ru.yanus171.feedexfork.utils.GroupHidden;
import ru.yanus171.feedexfork.utils.Dog;
import ru.yanus171.feedexfork.utils.EntryUrlVoc;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.Theme;
import ru.yanus171.feedexfork.utils.Timer;
import ru.yanus171.feedexfork.utils.UiUtils;
import ru.yanus171.feedexfork.view.TapZonePreviewPreference;

@SuppressWarnings("ConstantConditions")
public class HomeActivity extends BaseActivity implements LoaderManager.LoaderCallbacks<Cursor>,
        ru.yanus171.feedexfork.sk.SkBars.Host, ru.yanus171.feedexfork.sk.SkTabs.Listener, ru.yanus171.feedexfork.sk.SkLists.Listener {

    public boolean mIsNewTask = false;
    public EntriesListFragment mEntriesFragment;
    public ListView mDrawerList;
    public String mTitle;
    public AppBarLayoutState mAppBarLayoutState = AppBarLayoutState.IDLE;

    private static final String STATE_CURRENT_DRAWER_POS = "STATE_CURRENT_DRAWER_POS";
    static final String STATE_IS_STATUSBAR_ENTRY_LIST_HIDDEN = "STATE_IS_STATUSBAR_ENTRY_LIST_HIDDEN";
    private static final String STATE_IS_ACTIONBAR_ENTRY_LIST_HIDDEN = "STATE_IS_ACTIONBAR_ENTRY_LIST_HIDDEN";
    private int mStatus = 0;

    //private static final String FEED_ALL_NUMBER = "(SELECT " + DB_COUNT + " FROM " + EntryColumns.TABLE_NAME + " WHERE " +
    //        EntryColumns.FEED_ID + '=' + FeedColumns.TABLE_NAME + '.' + FeedColumns._ID + ')';

    private static final int LOADER_ID = 0;
    private static final int PERMISSIONS_REQUEST_IMPORT_FROM_OPML = 1;
    private DrawerLayout mDrawerLayout;
    private View mLeftDrawer;
    private DrawerAdapter mDrawerAdapter = null;
    private ActionBarDrawerToggle mDrawerToggle;
    private int mCurrentDrawerPos;
    // 白い熊: the side bar, and the address of the list on the screen (SkLists).
    private ru.yanus171.feedexfork.sk.SkSidePane mSidePane = null;
    private ru.yanus171.feedexfork.sk.SkSideBar mSideBar = null;
    private String mShownList = "";
    enum AppBarLayoutState {
        EXPANDED,
        COLLAPSED,
        IDLE

    }

    static public boolean GetIsActionBarEntryListHidden() {
        return PrefUtils.getBoolean(STATE_IS_ACTIONBAR_ENTRY_LIST_HIDDEN, false);
    }
    static public boolean GetIsStatusBarEntryListHidden() {
        return PrefUtils.getBoolean(STATE_IS_STATUSBAR_ENTRY_LIST_HIDDEN, false);
    }

    public void setFullScreen( boolean statusBarHidden, boolean actionBarHidden ) {
        setFullScreen( statusBarHidden, actionBarHidden && PrefUtils.isTapActionEnabled(), STATE_IS_STATUSBAR_ENTRY_LIST_HIDDEN, STATE_IS_ACTIONBAR_ENTRY_LIST_HIDDEN );
    }

    @Override
    public void onPause() {
        //EntriesCursorAdapter.mMarkAsReadList.clear();
        super.onPause();
        ru.yanus171.feedexfork.sk.SkTabs.keepView();
    }

    @Override
    public void onResume() {
        super.onResume();
        ru.yanus171.feedexfork.sk.SkTabs.spreadSettings();
        Timer timer = new Timer("HomeActivity.onResume");
        final Intent intent = getIntent();
        setIntent( new Intent() );

        if ( intent.getData() != null ) {
            mEntriesFragment.ClearSingleLabel();
            if ( intent.hasExtra(LABEL_ID_EXTRA) ) {
                mEntriesFragment.SetSingleLabel(intent.getLongExtra(LABEL_ID_EXTRA, 0));
                PrefUtils.putBoolean( DrawerAdapter.PREF_IS_LABEL_GROUP_EXPANDED, true );
                notifyDrawableAdapter();
            }
            if ( intent.getData().equals( FAVORITES_CONTENT_URI ) )
                selectDrawerItem(FAVORITES_DRAWER_PAS);
            else if ( intent.getData().equals( UNREAD_ENTRIES_CONTENT_URI ) )
                selectDrawerItem( 0 );
            else if ( !mEntriesFragment.mIsSingleLabel && intent.getData().equals(CONTENT_URI ) )
                selectDrawerItem( 1 );
            else if ( intent.getData().equals( ENTRIES_FOR_FEED_CONTENT_URI( FetcherService.GetExtrenalLinkFeedID() ) ) )
                selectDrawerItem( 3 );
            else if ( intent.getData().equals( LAST_READ_CONTENT_URI ) )
                selectDrawerItem( LAST_READ_DRAWER_POS );
            else {
                if ( mEntriesFragment.mIsSingleLabel ) {
                    PrefUtils.putBoolean( DrawerAdapter.PREF_IS_LABEL_GROUP_EXPANDED, true );
                    notifyDrawableAdapter();
                    if ( mDrawerAdapter != null )
                        selectDrawerItem(DrawerAdapter.getParentLabelPositionByID(mEntriesFragment.GetSingleLabelID()));
                    mNewFeedUri = CONTENT_URI;
                } else {
                    final long feedID;
                    if ( intent.hasExtra( EXTRA_LINK ) ) {
                        feedID = EntryUrlVoc.INSTANCE.get( intent.getStringExtra( EXTRA_LINK ) );
                    } else
                        feedID = GetFeedID(intent.getData());
                    Log.v( TAG, "HomeActivity feedID = "  + feedID );
                    if ( expandFeedGroup(feedID) )
                        getLoaderManager().restartLoader(LOADER_ID, null, this);
                    else if ( mDrawerAdapter != null )
                        selectDrawerItem(mDrawerAdapter.getItemPosition(feedID));
                    if ( mDrawerAdapter == null )
                        mNewFeedUri = FeedData.EntryColumns.ENTRIES_FOR_FEED_CONTENT_URI(feedID);
                }

            }
            if ( IsRememberLast()  )
                PrefUtils.putString(PrefUtils.LAST_ENTRY_URI, "");
        } else if ( IsRememberLast()  ) {
            String lastUri = PrefUtils.getString(PrefUtils.LAST_ENTRY_URI, "");
            if ( ru.yanus171.feedexfork.sk.SkTabs.active().isArticle() )
                goTo( ru.yanus171.feedexfork.sk.SkTabs.active() );
            else if ( !ru.yanus171.feedexfork.sk.SkTabs.articles().isEmpty() || !ru.yanus171.feedexfork.sk.SkTabs.main().uri.isEmpty() )
                showActiveList( false );
            else if (!lastUri.isEmpty() && !lastUri.contains("-1")) { // the article open before there were tabs
                startActivity(FetcherService.GetEntryActivityIntent(Intent.ACTION_VIEW, Uri.parse(lastUri) ));
            }
        } else if ( !mIsNewTask ) {
            if ( ru.yanus171.feedexfork.sk.SkTabs.active().isArticle() )
                ru.yanus171.feedexfork.sk.SkTabs.activate( ru.yanus171.feedexfork.sk.SkTabs.lastList().key );
            showActiveList( false );
        }
        recount();

        if ( GeneralPrefsFragment.mSetupChanged ) {
            Timer.Start( LOADER_ID, "HomeActivity.restartLoader LOADER_ID" );
            getLoaderManager().restartLoader(LOADER_ID, null, this);
            TapZonePreviewPreference.SetupZones(findViewById(R.id.layout_root), false);
            mEntriesFragment.recreateTapActions();

        }
        if ( mLeftDrawer != null )
            mLeftDrawer.setBackgroundColor(Theme.GetFeedListColorInt());
        setFullScreen( GetIsStatusBarEntryListHidden(), GetIsActionBarEntryListHidden() );
        if ( mDrawerLayout != null )
            mDrawerLayout.findViewById( R.id.drawer_header ).setBackgroundColor( Theme.GetToolBarColorInt() );
        if ( mDrawerLayout != null )
            mDrawerLayout.findViewById( R.id.left_drawer ).setBackgroundColor( Theme.GetChromeBgInt() );
        if ( mDrawerLayout != null ) {
            View settingsBtn = mDrawerLayout.findViewById( R.id.btn_settings_drawer );
            if ( settingsBtn != null )
                settingsBtn.setOnLongClickListener( v -> {
                    startActivity( new Intent( this, ru.yanus171.feedexfork.sk.SkUiActivity.class ) );
                    return true;
                } );
        }
        SetTaskTitle( mTitle );
        timer.End();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Timer timer = new Timer( "HomeActivity.onCreate" );
        //requestWindowFeature(Window.FEATURE_INDETERMINATE_PROGRESS );
        super.onCreate(savedInstanceState);
        mIsNewTask = getIntent() != null && getIntent().getBooleanExtra( NEW_TASK_EXTRA, false );

        if ( getIntent().hasCategory( "LoadLinkLater" ) )
            finish();
        else {
            setContentView(R.layout.activity_home);
            mSidePane = ru.yanus171.feedexfork.sk.SkSidePane.wrap( this, mSideBar = new ru.yanus171.feedexfork.sk.SkSideBar( this, this ) );
            mSidePane.setHidden( mIsNewTask ); // a window of its own has no tabs to open lists in
            mSidePane.setPinch( new ru.yanus171.feedexfork.sk.SkSidePane.Pinch() {
                @Override public void onPinchBegin( boolean overSide, float x, float y ) {
                    if ( overSide )
                        mSideBar.pinchBegin();
                    else if ( mEntriesFragment != null )
                        mEntriesFragment.pinchBegin();
                }
                @Override public void onPinch( boolean overSide, float factor ) {
                    if ( overSide )
                        mSideBar.pinch( factor );
                    else if ( mEntriesFragment != null )
                        mEntriesFragment.pinch( factor );
                }
                @Override public void onPinchEnd( boolean overSide ) {}
            } );
        }

        if ( PrefUtils.getLong( PrefUtils.FIRST_LAUNCH_TIME, -1 ) == -1 )
            PrefUtils.putLong( PrefUtils.FIRST_LAUNCH_TIME, System.currentTimeMillis() );

        mEntriesFragment = (EntriesListFragment) getSupportFragmentManager().findFragmentById(R.id.entries_list_fragment);
        mEntriesFragment.recreateTapActions();
        mTitle = getTitle().toString();

        mLeftDrawer = findViewById(R.id.left_drawer);

        mDrawerList = findViewById(R.id.drawer_list);
        mDrawerList.setBackgroundColor(ru.yanus171.feedexfork.utils.Theme.GetBackgroundColorInt());
        mDrawerList.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
        mDrawerList.setOnItemClickListener((parent, view, position, id) -> {
            selectDrawerItem(position);
            CloseDrawer();
        });
        mDrawerList.setOnItemLongClickListener((parent, view, position, id) -> {
            if ( position == DrawerAdapter.LABEL_GROUP_POS ) {
                startActivity(new Intent(getApplicationContext(), LabelListActivity.class ));
                return true;
            } else if ( DrawerAdapter.isLabelPos( position ) ) {

            } else if (id > 0) {
                startActivity(new Intent(Intent.ACTION_EDIT).setData(FeedColumns.CONTENT_URI(id)));
                return true;
            }
            return false;
        });

        mCurrentDrawerPos = 0;
        if ( IsRememberLast() )
            mCurrentDrawerPos = PrefUtils.getInt(STATE_CURRENT_DRAWER_POS, mCurrentDrawerPos);


        // 白い熊: no drawer any more: the side bar (SkSideBar) shows the lists. The drawer's list stays,
        // unseen: it counts the articles and knows the place of each feed.
        mDrawerLayout = null;
        if (mDrawerLayout != null) {
            mDrawerLayout.setDrawerShadow(R.drawable.drawer_shadow, GravityCompat.START);

            mDrawerToggle = new ActionBarDrawerToggle(this, mDrawerLayout, R.string.drawer_open, R.string.drawer_close);
            mDrawerLayout.setDrawerListener(mDrawerToggle);
            mDrawerLayout.addDrawerListener(new DrawerLayout.DrawerListener() {
                @Override
                public void onDrawerSlide(@NonNull View drawerView, float slideOffset) {

                }

                @Override
                public void onDrawerOpened(@NonNull View drawerView) {
                    Dog.v(String.format( "newNumber onDrawerOpened" ) );
                    if ( mDrawerAdapter != null ) {
                        mDrawerAdapter.mFormattedDateCache.clear();
                        mDrawerAdapter.notifyDataSetChanged();
                        mDrawerAdapter.updateNumbersAsync();
                    }
                }

                @Override
                public void onDrawerClosed(@NonNull View drawerView) {

                }

                @Override
                public void onDrawerStateChanged(int newState) {

                }
            });
        }

        //if (!PrefUtils.getBoolean(PrefUtils.REMEBER_LAST_ENTRY, true))
        //    selectDrawerItem(0);

        Timer.Start( LOADER_ID, "HomeActivity.initLoader" );
        getLoaderManager().initLoader(LOADER_ID, null, this);

        if (Build.VERSION.SDK_INT >= 21 )
            AutoWorker.Companion.init();


        if (PrefUtils.getBoolean(PrefUtils.REFRESH_ON_OPEN_ENABLED, false)) {
            if (!PrefUtils.getBoolean(PrefUtils.IS_REFRESHING, false)) {
                // 白い熊: the app finishes starting first.
                new android.os.Handler( android.os.Looper.getMainLooper() ).postDelayed( () ->
                    FetcherService.Start(new Intent(MainApplication.getContext(), FetcherService.class).setAction(FetcherService.ACTION_REFRESH_FEEDS), true), 8000 );
            }
        }

        // Ask the permission to import the feeds
        if ( ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED  ) {
            ru.yanus171.feedexfork.sk.SkFileAccess.setWaits( this, true ); // 白い熊: one question at a time
            // Should we show an explanation?
            if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)) {

                AlertDialog.Builder builder = new AlertDialog.Builder(this);
                builder.setMessage(R.string.storage_request_explanation).setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        ActivityCompat.requestPermissions(HomeActivity.this, new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, PERMISSIONS_REQUEST_IMPORT_FROM_OPML);
                    }
                });
                builder.setOnCancelListener( d -> ru.yanus171.feedexfork.sk.SkFileAccess.setWaits( HomeActivity.this, false ) );
                Theme.TintDialog( builder.show() );
            } else {
                // No explanation needed, we can request the permission.
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, PERMISSIONS_REQUEST_IMPORT_FROM_OPML);
            }
        }


        ( (AppBarLayout)mEntriesFragment.getView().findViewById(R.id.appbar) ).addOnOffsetChangedListener(new AppBarLayout.OnOffsetChangedListener() {
            // State

            @Override
            public final void onOffsetChanged(AppBarLayout appBarLayout, int i) {
                if (i == 0) {
                    mAppBarLayoutState = EXPANDED;
                } else if (Math.abs(i) >= appBarLayout.getTotalScrollRange()) {
                    mAppBarLayoutState = COLLAPSED;
                } else {
                    mAppBarLayoutState = AppBarLayoutState.IDLE;
                }
            }

        });
        timer.End();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        //outState.putInt(STATE_CURRENT_DRAWER_POS, mCurrentDrawerPos);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        ru.yanus171.feedexfork.sk.SkFileAccess.onNewIntent( intent );
        // We reset the current drawer position
        // selectDrawerItem(0);
        setIntent( intent );
    }



    public void onBackPressed() {
        // 白い熊: Back ends a selection of articles first.
        if (mEntriesFragment != null && mEntriesFragment.selectionBack())
            return;
        // Before exiting from app the navigation drawer is opened
        if (mDrawerLayout != null && !mDrawerLayout.isDrawerOpen(GravityCompat.START)) {
            mDrawerLayout.openDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        return mDrawerToggle != null && mDrawerToggle.onOptionsItemSelected(item) || super.onOptionsItemSelected(item);
    }

    public void onClickEditFeeds(View view) {
        startActivity(new Intent(this, EditFeedsListActivity.class));
    }
    public void onClickArticleWebSearch(View view) {
        startActivity( new Intent( Intent.ACTION_WEB_SEARCH )
                .setPackage( this.getPackageName() )
                .setClass( this, ArticleWebSearchActivity.class) );
    }

    public void onClickAdd(View view) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        startActivity(new Intent(Intent.ACTION_INSERT).setData(FeedColumns.CONTENT_URI));
    }


    public void onClickSettings(View view) {
        startActivity(new Intent(this, GeneralPrefsActivity.class));
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        // Sync the toggle state after onRestoreInstanceState has occurred.
        if (mDrawerToggle != null) {
            mDrawerToggle.syncState();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (mDrawerToggle != null) {
            mDrawerToggle.onConfigurationChanged(newConfig);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        mImportFileSelectDialog.onActivityResult(this, requestCode, resultCode, data);
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public Loader<Cursor> onCreateLoader(int i, Bundle bundle) {
        Timer.Start( LOADER_ID, "HomeActivity.onCreateLoader" );
        CursorLoader cursorLoader =
                new CursorLoader(this,
                        FeedColumns.GROUPED_FEEDS_CONTENT_URI,
                        new String[]{FeedColumns._ID, FeedColumns.URL, FeedColumns.NAME,
                                FeedColumns.IS_GROUP, FeedColumns.ICON_URL, FeedColumns.LAST_UPDATE,
                                FeedColumns.ERROR, FeedColumns.SHOW_TEXT_IN_ENTRY_LIST,
                                IS_GROUP_EXPANDED, FeedColumns.IS_AUTO_REFRESH, FeedColumns.OPTIONS, FeedColumns.IMAGES_SIZE},
                        "(" + FeedColumns.WHERE_GROUP + DB_OR +
                                FeedColumns.GROUP_ID + DB_IS_NULL + DB_OR +
                                FeedColumns.GROUP_ID + "=0" + DB_OR +
                                FeedColumns.GROUP_ID + " IN (SELECT " + FeedColumns._ID +
                                " FROM " + FeedColumns.TABLE_NAME +
                                " WHERE " + IS_GROUP_EXPANDED + DB_IS_TRUE + "))" + FeedData.getWhereNotExternal()
                                + GroupHidden.WHERE_NOT_HIDDEN, // 白い熊: hidden groups leave the drawer
                        null,
                        null);
        //cursorLoader.setUpdateThrottle(Constants.UPDATE_THROTTLE_DELAY);
        mStatus = Status().Start( R.string.feed_list_loading, true );
        return cursorLoader;
    }


    public static Uri mNewFeedUri = Uri.EMPTY;
    @Override
    public void onLoadFinished(Loader<Cursor> cursorLoader, Cursor cursor) {
        Timer.End( LOADER_ID );
        Timer timer = new Timer( "HomeActivity.onLoadFinished" );

        boolean needSelect = false;
        final boolean hasTarget = !mNewFeedUri.equals( Uri.EMPTY ), mustRedraw = GeneralPrefsFragment.mSetupChanged;
        if (mDrawerAdapter != null ) {
            mDrawerAdapter.setCursor(cursor);
        } else {
            mDrawerAdapter = new DrawerAdapter(this, cursor, findViewById( R.id.progressBarDrawer ) );
            mDrawerList.setAdapter(mDrawerAdapter);
            // We don't have any menu yet, we need to display it
            needSelect = true;
        }
        if ( GeneralPrefsFragment.mSetupChanged ) {
            GeneralPrefsFragment.mSetupChanged = false;
            needSelect = true;
        }

        //Dog.v( TAG, "onLoadFinished mNewFeedUri = " + mNewFeedUri.toString() );

        if ( !mNewFeedUri.equals( Uri.EMPTY ) ) {
            if ( mEntriesFragment.IsAllLabels() ) {
                mCurrentDrawerPos = LABEL_GROUP_POS;
            } else if ( mEntriesFragment.mIsSingleLabel ) {
                mCurrentDrawerPos = DrawerAdapter.getParentLabelPositionByID(mEntriesFragment.GetSingleLabelID());
            } else {
                final long feedID = GetFeedID(mNewFeedUri);
                //Dog.v( TAG, "onLoadFinished feedID = " + feedID + ", mNewFeedUri = " + mNewFeedUri.toString() );
                if ( expandFeedGroup(feedID) ) {
                    getLoaderManager().restartLoader(LOADER_ID, null, this);
                    return;
                }
                mCurrentDrawerPos = mDrawerAdapter.getItemPosition(feedID);
            }
            needSelect = true;
            mDrawerList.smoothScrollToPosition( mCurrentDrawerPos );
            CloseDrawer();
            mNewFeedUri = Uri.EMPTY;
        }

        if ( needSelect )
            mDrawerList.post(() -> {
                if ( hasTarget || mIsNewTask || ru.yanus171.feedexfork.sk.SkTabs.lastList().uri.isEmpty() ) {
                    final ru.yanus171.feedexfork.sk.SkTabs.Tab shown = ru.yanus171.feedexfork.sk.SkTabs.active();
                    selectDrawerItem(mCurrentDrawerPos);
                    if ( !hasTarget && !mIsNewTask && shown.isArticle() ) // the article stands before this list
                        ru.yanus171.feedexfork.sk.SkTabs.activate( shown.key );
                }
                else if ( !ru.yanus171.feedexfork.sk.SkTabs.active().isArticle() )
                    showActiveList( mustRedraw );
            });
        recount();
        ru.yanus171.feedexfork.sk.SkLists.refresh();

        timer.End();
        Status().End( mStatus );
    }

    public int getAppBarHeight() {
        return 0; // 白い熊: the bars do not scroll away, so the list is never under them
    }

    @Override
    public void onLoaderReset(Loader<Cursor> cursorLoader) {
        mDrawerAdapter.setCursor(null);
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        mImageFileVoc.init1();
        mHTMLFileVoc.init1();
        //OPML.OnRequestPermissionResult(this, requestCode, grantResults);

        //if (requestCode == PERMISSIONS_REQUEST_IMPORT_FROM_OPML ) {
        // If request is cancelled, the result arrays are empty.
        if ( grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED &&
                new File(FileSelectDialog.Companion.getPublicDir().getAbsolutePath() + "/" + SUB_FOLDER, AUTO_BACKUP_OPML_FILENAME).exists() )
            Theme.TintDialog( Theme.CreateDialog( this )
                    .setOnDismissListener( d -> ru.yanus171.feedexfork.sk.SkFileAccess.setWaits( this, false ) )
                    .setMessage( R.string.import_from_backup_after_permission_granted )
                    .setPositiveButton(android.R.string.yes, (dialogInterface, i) -> importFromOpml( HomeActivity.this, FileSelectDialog.Companion.getPublicDir().getAbsolutePath() + "/" + SUB_FOLDER ) )
                    .setNegativeButton(android.R.string.no, null )
                    .show() );
        else
            ru.yanus171.feedexfork.sk.SkFileAccess.setWaits( this, false );
        //}
    }

    @Override
    public void onStart() {
        super.onStart();
        ru.yanus171.feedexfork.sk.SkTabs.addListener( this );
        ru.yanus171.feedexfork.sk.SkLists.addListener( this );
        onTabsChanged();
        mBrightness.mTapAction = () -> mEntriesFragment.PageUpDown(1);
    }

    @Override
    public void onStop() {
        ru.yanus171.feedexfork.sk.SkTabs.removeListener( this );
        ru.yanus171.feedexfork.sk.SkLists.removeListener( this );
        super.onStop();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if ( hasFocus && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP )
            setFullScreen( GetIsStatusBarEntryListHidden(), GetIsActionBarEntryListHidden() );
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if ( PrefUtils.getBoolean("volume_buttons_action_page_in_article_list", true) ) {
            if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                mEntriesFragment.PageUpDown(+1);
                event.startTracking();
                return true;
            } else if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                mEntriesFragment.PageUpDown(-1);
                event.startTracking();
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }
    //-----------------------PRIVATE MEMBERS----------------------------

    private boolean IsRememberLast() {
        return !mIsNewTask && PrefUtils.getBoolean( PrefUtils.REMEBER_LAST_ENTRY, true );
    }

    private void CloseDrawer() {
        if (mDrawerLayout != null) {
            mDrawerLayout.postDelayed(new Runnable() {
                @Override
                public void run() {
                    mDrawerLayout.closeDrawer(mLeftDrawer);
                }
            }, 50);
        }
    }


    private boolean expandFeedGroup(long feedID) {
        boolean result = false;
        Cursor cur = getContentResolver().query(FeedColumns.CONTENT_URI(feedID), new String[]{ FeedColumns.GROUP_ID }, null, null, null );
        if ( cur.moveToNext() ) {
            final long groupID = cur.getLong(0 );
            if ( groupID > 0 ) {
                int records = getContentResolver().update( FeedColumns.CONTENT_URI(groupID),
                                                           getGroupExpandedValues(),
                                                           IS_GROUP_EXPANDED + DB_IS_FALSE  + DB_OR + IS_GROUP_EXPANDED + DB_IS_NULL,
                                                           null);
                result = records > 0;
            }
        }
        cur.close();
        return result;
    }

    private void notifyDrawableAdapter() {
        if ( mDrawerAdapter != null )
            mDrawerAdapter.notifyDataSetChanged();
    }

    private long GetFeedID(Uri uri) {
        final String result = GetSecondLastSegment(uri);
        return Long.parseLong( result );
    }


    private String GetSecondLastSegment( final Uri uri) {
        List<String> list = uri.getPathSegments();
        if ( list.size() == 3 )
            return list.get(list.size() - 2);
        else
            return "";
    }


    // ---- 白い熊: the tabs and the side bar ------------------------------------------------------

    /** The list an intent asked for gets its tab. */
    private void rememberList( String uri, int position ) {
        if ( position == LABEL_GROUP_POS )
            uri = ru.yanus171.feedexfork.sk.SkLists.allLabelsUri();
        else if ( DrawerAdapter.isLabelPos( position ) )
            uri = DrawerAdapter.isChildLabelPosition( position )
                    ? ru.yanus171.feedexfork.sk.SkLists.childLabelUri( DrawerAdapter.getParentLabelID( position ), DrawerAdapter.getLabelIDByPosition( position ) )
                    : ru.yanus171.feedexfork.sk.SkLists.labelUri( DrawerAdapter.getLabelIDByPosition( position ) );
        mShownList = uri;
        if ( mIsNewTask )
            return;
        ru.yanus171.feedexfork.sk.SkTabs.openList( uri, mTitle );
        mEntriesFragment.enterTab( uri );
    }

    private void showActiveList( boolean again ) {
        final ru.yanus171.feedexfork.sk.SkTabs.Tab tab = ru.yanus171.feedexfork.sk.SkTabs.lastList();
        if ( tab.uri.isEmpty() || !again && tab.uri.equals( mShownList ) )
            return;
        showList( tab.uri, tab.title );
    }

    private void showList( String address, String title ) {
        mShownList = address;
        mTitle = title;
        final Uri full = Uri.parse( address );
        final Uri uri = full.buildUpon().fragment( null ).build();
        final String label = full.getFragment();
        mEntriesFragment.ClearSingleLabel();
        try {
            if ( "labels".equals( label ) )
                mEntriesFragment.SetSingleLabel( ALL_LABELS );
            else if ( label != null && label.startsWith( "label=" ) )
                mEntriesFragment.SetSingleLabel( Long.parseLong( label.substring( 6 ) ) );
            else if ( label != null && label.startsWith( "child=" ) ) {
                final String[] ids = label.substring( 6 ).split( "," );
                mEntriesFragment.SetChildLabel( Long.parseLong( ids[0] ), Long.parseLong( ids[1] ) );
            }
        } catch ( RuntimeException e ) {
            e.printStackTrace();
        }
        if ( !mIsNewTask )
            mEntriesFragment.enterTab( address );
        final JSONObject[] options = new JSONObject[1];
        final boolean showText = ru.yanus171.feedexfork.sk.SkLists.showsText( this, uri.toString(), options );
        final boolean oneFeed = uri.getPathSegments().size() == 3 && "feeds".equals( uri.getPathSegments().get( 0 ) );
        mEntriesFragment.setData( uri, !oneFeed, showText, options[0] );
        SetTaskTitle( mTitle );
        invalidateOptionsMenu();
    }

    @Override
    public void goTo( ru.yanus171.feedexfork.sk.SkTabs.Tab tab ) {
        if ( tab.isArticle() ) {
            startActivity( EntryActivity.intentOf( tab ) );
            return;
        }
        if ( mIsNewTask ) {
            showList( tab.uri, tab.title );
            return;
        }
        ru.yanus171.feedexfork.sk.SkTabs.activate( tab.key );
        showActiveList( false );
    }

    @Override public void closeTab( ru.yanus171.feedexfork.sk.SkTabs.Tab tab ) { ru.yanus171.feedexfork.sk.SkBars.close( tab, this ); }
    @Override public boolean isOn( int itemId ) { return mEntriesFragment != null && mEntriesFragment.isPillOn( itemId ); }

    private int mOpenShown = 0;
    @Override
    public void onTabsChanged() {
        final int open = ru.yanus171.feedexfork.sk.SkTabs.entryIds().hashCode();
        if ( open != mOpenShown && mEntriesFragment != null )
            mEntriesFragment.redrawCards();
        mOpenShown = open;
    }
    @Override public void onListsChanged() { recount(); }

    // The totals are counted in the database: at most every ten seconds.
    private boolean mRecountWaits = false;
    private void recount() {
        if ( mRecountWaits || mDrawerAdapter == null )
            return;
        mRecountWaits = true;
        mDrawerAdapter.updateNumbersAsync();
        mDrawerList.postDelayed( () -> {
            mRecountWaits = false;
            if ( DrawerAdapter.mIsNeedUpdateNumbers && !isDestroyed() )
                recount();
        }, 10000 );
    }

    @Override
    protected void onBarsHidden( boolean hidden ) {
        if ( mEntriesFragment != null && mEntriesFragment.mBars != null )
            mEntriesFragment.mBars.setVisibility( hidden || mEntriesFragment.isSelecting() ? View.GONE : View.VISIBLE );
        if ( mSidePane != null )
            mSidePane.setHidden( hidden || mIsNewTask );
    }

    private void selectDrawerItem(int position) {
        Timer timer = new Timer( "HomeActivity.selectDrawerItem" );
        mCurrentDrawerPos = position;
        Uri newUri;
        mEntriesFragment.ClearSingleLabel();
        boolean showFeedInfo = true;

        switch (position) {
            case 0:
                newUri = UNREAD_ENTRIES_CONTENT_URI;
                mTitle = getString( R.string.unread_entries );
                break;
            case 1:
                newUri = CONTENT_URI;
                mTitle = getString( R.string.all_entries );
                break;
            case FAVORITES_DRAWER_PAS:
                newUri = FAVORITES_CONTENT_URI;
                mTitle = getString( R.string.favorites );
                break;
            case LAST_READ_DRAWER_POS:
                newUri = LAST_READ_CONTENT_URI;
                mTitle = getString( R.string.last_read );
                break;
            case EXTERNAL_DRAWER_POS:
                newUri = ENTRIES_FOR_FEED_CONTENT_URI( GetExtrenalLinkFeedID() );
                mTitle = getString( R.string.externalLinks );
                showFeedInfo = false;
                break;
            case LABEL_GROUP_POS:
                newUri = CONTENT_URI;
                mTitle = getString( R.string.labels_group_title );
                mEntriesFragment.SetSingleLabel( ALL_LABELS );
                showFeedInfo = true;
                break;
            default:
                if ( DrawerAdapter.isLabelPos( position )) {
                    newUri = CONTENT_URI;
                    //PrefUtils.putString( STATE_LABEL_FILTER_LIST + mEntriesFragment.mCurrentUri, "" );
                    if ( DrawerAdapter.isChildLabelPosition(position ) )
                        mEntriesFragment.SetChildLabel( DrawerAdapter.getParentLabelID( position), DrawerAdapter.getLabelIDByPosition( position ) );
                    else
                        mEntriesFragment.SetSingleLabel( DrawerAdapter.getLabelIDByPosition( position ) );
                    showFeedInfo = true;
                } else {
                    long feedOrGroupId = mDrawerAdapter.getItemId(position);
                    if (feedOrGroupId != -1) {
                        if (mDrawerAdapter.isItemAGroup(position)) {
                            newUri = EntryColumns.ENTRIES_FOR_GROUP_CONTENT_URI(feedOrGroupId);
                        } else {
                            newUri = ENTRIES_FOR_FEED_CONTENT_URI(feedOrGroupId);
                            showFeedInfo = false;
                        }
                    } else
                        newUri = UNREAD_ENTRIES_CONTENT_URI;
                }
                mTitle = mDrawerAdapter.getItemName(position);

                break;

        }
        //if (!newUri.equals(mEntriesFragment.getUri()))
        rememberList( newUri.toString(), position ); // first: it takes out the tab's own filters and look
        mEntriesFragment.setData(newUri,
                showFeedInfo,
                mDrawerAdapter != null && mDrawerAdapter.isShowTextInEntryList(position),
                                 mDrawerAdapter != null ? mDrawerAdapter.getOptions(position) : new JSONObject());

        //mDrawerList.setSelection( position );
        mDrawerList.setItemChecked(position, true);
        //mDrawerList.smoothScrollToPositionFromTop(mFirstVisibleItem, 0, 0);

        // First open => we open the drawer for you
        if (PrefUtils.getBoolean(PrefUtils.FIRST_OPEN, true)) {
            PrefUtils.putBoolean(PrefUtils.FIRST_OPEN, false);
            if (mDrawerLayout != null) {
                mDrawerLayout.postDelayed(() -> mDrawerLayout.openDrawer(mLeftDrawer), 500);
            }
        }

        // Set title
        {
            SetTaskTitle( mTitle );
            if ( mEntriesFragment.getView() != null )
                ( (AppBarLayout)mEntriesFragment.getView().findViewById(R.id.appbar) ).setExpanded( true );
        }
        if ( !mIsNewTask )
            PrefUtils.putInt(STATE_CURRENT_DRAWER_POS, mCurrentDrawerPos);

        // Put the good menu
        invalidateOptionsMenu();
        timer.End();
    }
}
