package ru.yanus171.feedexfork.automation;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.ref.WeakReference;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import ru.yanus171.feedexfork.fragment.EntryFragment;
import ru.yanus171.feedexfork.provider.FeedData;
import ru.yanus171.feedexfork.view.EntryView;
import ru.yanus171.feedexfork.view.WebEntryView;
import ru.yanus171.feedexfork.view.WebViewExtended;

/**
 * HandyRss: the {@code screen_state} automation method — which article is on screen, and where on
 * the screen each of its visible words sits.
 *
 * 自由作業盤 takes a screenshot on an edge swipe; 白い熊 taps a sentence in the picture, and the
 * picture keeps the exact text and the article's address. So the places reported here must land on
 * the screenshot's own pixels: whole physical pixels, origin at the top left of the display.
 *
 * <h3>Coordinates</h3>
 * The script measures every word with a {@code Range} and {@code getClientRects()} (one rect per line
 * a word occupies), relative to the <b>visual</b> viewport, in CSS pixels. Java multiplies by
 * {@code webView.getWidth() / visualViewport.width} — the one factor that maps CSS pixels onto the
 * view whatever the density, the page's own zoom or a pinch — and adds
 * {@code getLocationOnScreen()}, which already holds the toolbar, the window's position and any
 * pager translation.
 *
 * <h3>Threads</h3>
 * {@code call()} arrives on a binder thread; a WebView only answers on the main thread. The work is
 * posted there and the binder thread waits at most {@link #TIMEOUT_MS}, then answers ERROR rather
 * than block the caller.
 */
public final class ScreenState {

    public static final String METHOD = "screen_state";
    private static final long TIMEOUT_MS = 1000;
    /** Binder transactions share ~1 MB; a full unfolded screen holds well under 1000 words. */
    private static final int MAX_WORDS = 4000;

    private static volatile WeakReference<EntryFragment> sResumed = new WeakReference<>( null );

    private ScreenState() {}

    /** EntryFragment.onResume — the article screen is the one in front. */
    public static void onResume(EntryFragment fragment) {
        sResumed = new WeakReference<>( fragment );
    }

    /** EntryFragment.onPause — forget it only if it is still the registered one. */
    public static void onPause(EntryFragment fragment) {
        if ( sResumed.get() == fragment )
            sResumed = new WeakReference<>( null );
    }

    private static final String JS =
        "(function(){" +
        "var t0=Date.now();" +
        "var vv=window.visualViewport;" +
        "var ox=vv?vv.offsetLeft:0,oy=vv?vv.offsetTop:0;" +
        "var vw=vv?vv.width:window.innerWidth,vh=vv?vv.height:window.innerHeight;" +
        "var out=[],blocks=new Map(),nb=0,MAX=" + MAX_WORDS + ";" +
        "function blockOf(e){" +
        " var chain=[];" +
        " while(e&&e!==document.body&&e.nodeType===1){" +
        "  if(blocks.has(e)){var id=blocks.get(e);chain.forEach(function(c){blocks.set(c,id);});return id;}" +
        "  var d=getComputedStyle(e).display;" +
        "  if(d.indexOf('inline')!==0&&d!=='contents'){var b=++nb;blocks.set(e,b);chain.forEach(function(c){blocks.set(c,b);});return b;}" +
        "  chain.push(e);e=e.parentNode;}" +
        " return 0;}" +
        "function vis(r){return r.width>0&&r.height>0&&r.bottom>oy&&r.top<oy+vh&&r.right>ox&&r.left<ox+vw;}" +
        "function put(t,r,b){out.push([t,r.left-ox,r.top-oy,r.right-ox,r.bottom-oy,b]);}" +
        "var skip=/^(SCRIPT|STYLE|NOSCRIPT|TEMPLATE)$/;" +
        "var w=document.createTreeWalker(document.body,NodeFilter.SHOW_TEXT,null);" +
        "var rg=document.createRange(),n;" +
        "while((n=w.nextNode())&&out.length<MAX){" +
        " var s=n.nodeValue;if(!/\\S/.test(s))continue;" +
        " var p=n.parentNode;if(!p||skip.test(p.nodeName))continue;" +
        " rg.selectNodeContents(n);if(!vis(rg.getBoundingClientRect()))continue;" +
        " var blk=-1,re=/\\S+/g,m;" +
        " while((m=re.exec(s))&&out.length<MAX){" +
        "  rg.setStart(n,m.index);rg.setEnd(n,m.index+m[0].length);" +
        "  var rs=rg.getClientRects();" +
        "  var any=false;for(var i=0;i<rs.length;i++)if(vis(rs[i]))any=true;" +
        "  if(!any)continue;" +
        "  if(blk<0)blk=blockOf(p);" +
        "  if(rs.length===1){put(m[0],rs[0],blk);continue;}" +
        // A word broken over lines: one entry per line, its own characters.
        "  var txt='',L=null,T=null;" +
        "  for(var k=0;k<m[0].length;k++){" +
        "   rg.setStart(n,m.index+k);rg.setEnd(n,m.index+k+1);" +
        "   var c=rg.getBoundingClientRect();" +
        "   if(c.width===0&&c.height===0){txt+=m[0][k];continue;}" +
        "   if(T===null||Math.abs(c.top-T.top)>c.height/2){" +
        "    if(T!==null&&vis(L))put(txt,L,blk);" +
        "    txt='';T=c;L={left:c.left,top:c.top,right:c.right,bottom:c.bottom,width:1,height:1};}" +
        "   txt+=m[0][k];L.left=Math.min(L.left,c.left);L.right=Math.max(L.right,c.right);" +
        "   L.top=Math.min(L.top,c.top);L.bottom=Math.max(L.bottom,c.bottom);}" +
        "  if(T!==null&&txt&&vis(L))put(txt,L,blk);" +
        " }" +
        "}" +
        "return {vw:vw,vh:vh,ms:Date.now()-t0,words:out};" +
        "})()";

    /** Runs on the binder thread. */
    public static Bundle call(Context ctx) {
        final long start = SystemClock.uptimeMillis();
        final CountDownLatch done = new CountDownLatch( 1 );
        final AtomicReference<Bundle> answer = new AtomicReference<>();
        final AtomicReference<String> feedId = new AtomicReference<>();

        new Handler( Looper.getMainLooper() ).post( () -> {
            try {
                final EntryFragment fragment = sResumed.get();
                final EntryView view = fragment == null || !fragment.isResumed() ? null : fragment.GetSelectedEntryView();
                if ( !( view instanceof WebEntryView ) || ( (WebEntryView) view ).mWebView == null
                     || !( (WebEntryView) view ).mWebView.isAttachedToWindow() ) {
                    answer.set( none() );
                    done.countDown();
                    return;
                }
                final WebViewExtended web = ( (WebEntryView) view ).mWebView;
                final String url = view.mEntryLink == null ? "" : view.mEntryLink;
                final String title = view.mTitle == null ? "" : view.mTitle;
                feedId.set( view.getFeedID() );
                web.evaluateJavascript( JS, value -> {
                    try {
                        answer.set( convert( web, value, url, title ) );
                    } catch ( Throwable t ) {
                        answer.set( error( "script: " + t.getClass().getSimpleName() ) );
                    }
                    done.countDown();
                } );
            } catch ( Throwable t ) {
                answer.set( error( "main: " + t.getClass().getSimpleName() ) );
                done.countDown();
            }
        } );

        try {
            if ( !done.await( TIMEOUT_MS, TimeUnit.MILLISECONDS ) )
                return error( "timeout" );
        } catch ( InterruptedException e ) {
            return error( "interrupted" );
        }
        final Bundle out = answer.get();
        if ( "article".equals( out.getString( "kind" ) ) ) {
            out.putString( "feed", feedName( ctx, feedId.get() ) );
            out.putLong( "ms", SystemClock.uptimeMillis() - start );
        }
        return out;
    }

    /** Main thread: CSS pixels of the visual viewport → whole physical screen pixels. */
    private static Bundle convert(WebViewExtended web, String value, String url, String title) throws Exception {
        if ( value == null || "null".equals( value ) )
            return error( "script returned nothing" );
        final JSONObject res = new JSONObject( value );
        final double vw = res.getDouble( "vw" );
        if ( vw <= 0 || web.getWidth() <= 0 )
            return error( "no viewport" );
        final double f = web.getWidth() / vw;
        final int[] loc = new int[2];
        web.getLocationOnScreen( loc );

        // What of the WebView is really on screen (a parent may clip it), in screen pixels.
        final Rect visible = new Rect();
        final boolean shown = web.getGlobalVisibleRect( visible );
        final int[] inWindow = new int[2];
        web.getLocationInWindow( inWindow );
        visible.offset( loc[0] - inWindow[0], loc[1] - inWindow[1] );

        final JSONArray in = res.getJSONArray( "words" );
        final JSONArray words = new JSONArray();
        for ( int i = 0; i < in.length(); i++ ) {
            final JSONArray w = in.getJSONArray( i );
            final int l = loc[0] + (int) Math.floor( w.getDouble( 1 ) * f );
            final int t = loc[1] + (int) Math.floor( w.getDouble( 2 ) * f );
            final int r = loc[0] + (int) Math.ceil( w.getDouble( 3 ) * f );
            final int b = loc[1] + (int) Math.ceil( w.getDouble( 4 ) * f );
            if ( !shown || !Rect.intersects( visible, new Rect( l, t, r, b ) ) )
                continue;
            final JSONArray o = new JSONArray();
            o.put( w.getString( 0 ) ).put( l ).put( t ).put( r ).put( b ).put( w.getInt( 5 ) );
            words.put( o );
        }

        final Bundle out = new Bundle();
        out.putString( AutomationProvider.KEY_RESULT, "OK" );
        out.putString( "kind", "article" );
        out.putString( "url", url );
        out.putString( "title", title );
        out.putString( "words", words.toString() );
        out.putLong( "js_ms", res.optLong( "ms" ) );
        return out;
    }

    private static String feedName(Context ctx, String feedId) {
        if ( feedId == null || feedId.isEmpty() )
            return "";
        try ( Cursor c = ctx.getContentResolver().query( FeedData.FeedColumns.CONTENT_URI( feedId ),
                new String[]{ FeedData.FeedColumns.NAME }, null, null, null ) ) {
            if ( c != null && c.moveToFirst() && !c.isNull( 0 ) )
                return c.getString( 0 );
        } catch ( Exception ignored ) {
        }
        return "";
    }

    private static Bundle none() {
        final Bundle out = new Bundle();
        out.putString( AutomationProvider.KEY_RESULT, "OK" );
        out.putString( "kind", "none" );
        return out;
    }

    private static Bundle error(String why) {
        final Bundle out = new Bundle();
        out.putString( AutomationProvider.KEY_RESULT, "ERROR:" + why );
        return out;
    }
}
