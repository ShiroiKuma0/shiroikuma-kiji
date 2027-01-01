package ru.yanus171.feedexfork.fragment;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.jetbrains.annotations.NotNull;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.service.FetcherService;
import ru.yanus171.feedexfork.sk.SkRole;
import ru.yanus171.feedexfork.sk.SkRoles;
import ru.yanus171.feedexfork.sk.SkTabs;
import ru.yanus171.feedexfork.sk.SkUi;
import ru.yanus171.feedexfork.view.Entry;
import ru.yanus171.feedexfork.view.EntryView;

/**
 * 白い熊: the pager of the article screen. It has three pages and one article: the shown one is always
 * in the middle, the only one with a web view, and the pages beside it hold no more than the names of
 * the next open tabs. A swipe that arrives there puts that article into the middle.
 */
class TabPagerAdapter extends BaseEntryPagerAdapter {
    static final int SHOWN = 1;

    private final EntryFragment mFragment;
    private final FrameLayout[] mPages = new FrameLayout[3];
    private Entry mEntry = null;

    TabPagerAdapter( EntryFragment fragment ) {
        super( fragment );
        mFragment = fragment;
    }

    @Override public int getCount() { return 3; }

    @Override
    Entry GetEntry( int position ) {
        return position == SHOWN ? mEntry : null;
    }

    @Override
    public void SetEntryID( int position, long entryID, String entryLink ) {
        mEntry = new Entry( entryID, entryLink );
    }

    /** Another article comes into the middle. The one there has been saved and left before. */
    void show( Entry entry ) {
        final EntryView old = GetEntryView( SHOWN );
        if ( old != null && old.mEntryId == entry.mID ) {
            mEntry = entry;
            return;
        }
        takeOut();
        mEntry = entry;
        if ( mPages[SHOWN] != null )
            putIn();
        updateNames();
    }

    private void putIn() {
        if ( mEntry == null )
            return;
        final EntryView view = mFragment.CreateWebEntryView( SHOWN, mPages[SHOWN] );
        mEntryViews.put( SHOWN, view );
        FetcherService.addActiveEntryID( mEntry.mID );
        mFragment.getLoaderManager().restartLoader( SHOWN, null, mFragment );
    }

    private void takeOut() {
        final EntryView old = GetEntryView( SHOWN );
        if ( old == null )
            return;
        FetcherService.removeActiveEntryID( old.mEntryId );
        mFragment.getLoaderManager().destroyLoader( SHOWN );
        old.onPause();
        if ( mPages[SHOWN] != null )
            mPages[SHOWN].removeAllViews();
        old.Destroy();
        mEntryViews.delete( SHOWN );
    }

    /** The names on the pages beside the article. */
    void updateNames() {
        name( 0, -1 );
        name( 2, +1 );
    }

    private void name( int position, int step ) {
        if ( mPages[position] == null )
            return;
        final SkTabs.Tab next = SkTabs.neighbour( SkTabs.active().key, step );
        final TextView t = (TextView) mPages[position].getChildAt( 0 );
        t.setText( next == null ? t.getContext().getString( R.string.sk_tab_no_more ) : next.title );
    }

    @NotNull
    @Override
    public Object instantiateItem( ViewGroup container, int position ) {
        final FrameLayout page = new FrameLayout( container.getContext() );
        page.setBackgroundColor( SkRoles.get( SkRole.TAB_GROUND ) );
        mPages[position] = page;
        container.addView( page );
        if ( position == SHOWN )
            putIn();
        else {
            final TextView t = SkUi.text( container.getContext(), "", 20, SkRoles.get( SkRole.TAB_LABEL ), true );
            t.setGravity( Gravity.CENTER );
            final int side = SkUi.dp( container.getContext(), 32 );
            t.setPadding( side, side, side, side );
            page.addView( t, new FrameLayout.LayoutParams( FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER ) );
            name( position, position - SHOWN );
        }
        return page;
    }

    @Override
    public void destroyItem( ViewGroup container, int position, @NotNull Object object ) {
        if ( position == SHOWN )
            takeOut();
        container.removeView( (View) object );
        if ( mPages[position] == object )
            mPages[position] = null;
    }
}
