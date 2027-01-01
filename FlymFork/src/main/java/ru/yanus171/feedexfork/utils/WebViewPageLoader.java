package ru.yanus171.feedexfork.utils;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import ru.yanus171.feedexfork.MainApplication;

/**
 * Loads a page in an invisible WebView, for sites that answer a plain request with a browser check.
 *
 * <p>白い熊 (+017): the article is taken once its own text stands still, whatever adverts and counters do
 * around it; the WebView introduces itself as what it is; a check that is still running gets more time;
 * and what fails is a {@link PageLoadException}, which the article screen answers with an offer to open
 * the page visibly ({@link ru.yanus171.feedexfork.activity.SiteCheckActivity}).</p>
 */
public final class WebViewPageLoader {

    private static final long POLL_INTERVAL_MS = 500;
    private static final int MIN_HTML_LENGTH = 20000;
    // The text of the longer paragraphs: this much makes a page an article ...
    private static final int MIN_ARTICLE_TEXT = 500;
    // ... and this much proves that a page with a wall's marker in it is not the wall.
    private static final int MIN_TEXT_NOT_WALL = 1500;
    // A page that never finishes loading (adverts) is taken after this many equal looks.
    private static final int EQUAL_LOOKS_WHILE_LOADING = 4;
    // How long a running browser check is waited for.
    private static final int CHECK_TIMEOUT_MS = 25000;
    // A background load, for which nobody is waiting, ends by then in any case.
    private static final int BACKGROUND_MAX_MS = 28000;
    // Pages the visible check page has read, by address, until the article load takes them.
    private static final LinkedHashMap<String, String> mHandedOver = new LinkedHashMap<>();

    /** The page could not be had: its site's browser check did not finish, or the time ran out. */
    public static final class PageLoadException extends IOException {
        public final String mUrl;
        public final boolean mIsCheck;

        public PageLoadException(String url, boolean isCheck) {
            super((isCheck ? "browser check not finished: " : "page not loaded in time: ") + url);
            mUrl = url;
            mIsCheck = isCheck;
        }
    }

    private WebViewPageLoader() {}

    /** One look at a page; the page itself is not in it, see {@link #html}. */
    public static final class Look {
        final String mText;
        final int mHtmlLength; // measured only while there is no article
        final boolean mHasMarker; // likewise
        final boolean mComplete;

        Look(String text, int htmlLength, boolean hasMarker, boolean complete) {
            mText = text;
            mHtmlLength = htmlLength;
            mHasMarker = hasMarker;
            mComplete = complete;
        }

        public boolean isCheck() {
            return mText.length() < MIN_TEXT_NOT_WALL && mHasMarker;
        }
        boolean isArticle() {
            return mText.length() >= MIN_ARTICLE_TEXT && !isCheck();
        }
    }

    // 白い熊: markers that appear only on a challenge page, never on an article behind the same wall
    // (Cloudflare also injects /cdn-cgi/challenge-platform/ into ordinary pages, so that one is no marker).
    static final String[] CHALLENGE_MARKERS = {
            "_cf_chl_opt", "cf-chl-", "Performing security verification", "Verifying you are human",
            "Just a moment...", "__qrator", "qauth.js", "DDoS-Guard", "captcha-delivery.com" };

    // The text of the longer paragraphs is what is compared from look to look: the rest of the page
    // (adverts, counters, clocks) may go on changing for ever.
    private static final String LOOK_JS =
            "(function(){var p=document.querySelectorAll('p'),s=[];"
            + "for(var i=0;i<p.length;i++){var t=p[i].textContent.trim();if(t.length>=40)s.push(t);}"
            // The page itself is not handed out at every look (a megabyte, twice a second); while there is no
            // article yet, the page looks at itself: its length, and whether it carries a check's marker.
            + "var t=s.join('\\n'),n=0,m=false;"
            + "if(t.length<" + MIN_TEXT_NOT_WALL + "){var h=document.documentElement.outerHTML,k=" + new JSONArray(Arrays.asList(CHALLENGE_MARKERS)) + ";"
            + "n=h.length;for(var j=0;j<k.length;j++)if(h.indexOf(k[j])>=0){m=true;break;}}"
            + "return JSON.stringify({c:document.readyState==='complete',t:t,n:n,m:m});})()";

    public interface HtmlListener {
        void onHtml(@Nullable String html);
    }

    /** Takes the page as it stands, once it is wanted; the listener is called on the main thread. */
    public static void html(WebView view, HtmlListener listener) {
        view.evaluateJavascript("document.documentElement.outerHTML", value -> {
            Object text = null;
            try {
                text = new JSONTokener(value).nextValue();
            } catch (Exception e) {
                Dog.v("WebViewPageLoader: unreadable page: " + e);
            }
            listener.onHtml(text instanceof String ? (String) text : null);
        });
    }

    public interface LookListener {
        void onLook(@Nullable Look look);
    }

    /** Reads the page as it stands; the listener is called on the main thread. */
    public static void look(WebView view, LookListener listener) {
        view.evaluateJavascript(LOOK_JS, value -> {
            Look look = null;
            try {
                // The callback gets the returned string as a JSON literal; the string is JSON itself.
                final Object text = new JSONTokener(value).nextValue();
                if (text instanceof String) {
                    final JSONObject o = new JSONObject((String) text);
                    look = new Look(o.optString("t"), o.optInt("n"), o.optBoolean("m"), o.optBoolean("c"));
                }
            } catch (Exception e) {
                Dog.v("WebViewPageLoader: unreadable look: " + e);
            }
            listener.onLook(look);
        });
    }

    /** Compares the looks at one page and says when the article can be taken. */
    public static final class Settling {
        private Look mLast = null;
        private int mEqualCount = 0;

        public boolean isSettled(Look look) {
            final boolean usable = !look.isCheck() && (look.isArticle() || look.mHtmlLength >= MIN_HTML_LENGTH);
            // A page without an article's paragraphs is judged by the whole of it, as before.
            final boolean equal = usable && mLast != null && (look.isArticle() ?
                    look.mText.equals(mLast.mText) : look.mHtmlLength == mLast.mHtmlLength && look.mText.equals(mLast.mText));
            mEqualCount = equal ? mEqualCount + 1 : 0;
            mLast = look;
            return mEqualCount >= (look.mComplete ? 1 : EQUAL_LOOKS_WHILE_LOADING);
        }
    }

    /** The settings of both the invisible and the visible page: one browser, one identity, one cookie store. */
    public static void setup(WebView view) {
        // No user agent of our own: a claim to be another browser contradicts what the site can see,
        // and the pass of a browser check holds only for the identity it was given to.
        final WebSettings settings = view.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
    }

    /** @param background a load nobody is waiting for: it gives up earlier */
    public static String load(String url, int timeoutMs, boolean background) throws Exception {
        return new Loading(url, timeoutMs, background).run();
    }

    private static final class Loading {
        private final String mUrl;
        private final int mTimeoutMs;
        private final int mMaxMs;
        private final Handler mMain = new Handler(Looper.getMainLooper());
        private final CountDownLatch mLatch = new CountDownLatch(1);
        // Everything below is used on the main thread, and by the caller after the latch.
        private final Settling mSettling = new Settling();
        private WebView mWebView;
        private boolean mFinished = false;
        private Look mLastLook = null;
        private long mStart;
        private long mCheckSeenAt = 0;
        private String mHtml = null;
        private Exception mError = null;

        Loading(String url, int timeoutMs, boolean background) {
            mUrl = url;
            mTimeoutMs = timeoutMs;
            final int patient = Math.max(timeoutMs, CHECK_TIMEOUT_MS) + timeoutMs;
            mMaxMs = background ? Math.min(patient, BACKGROUND_MAX_MS) : patient;
        }

        String run() throws Exception {
            mMain.post(this::start);
            if (!mLatch.await(mMaxMs + 5000L, TimeUnit.MILLISECONDS)) {
                mMain.post(() -> finish(null, null)); // the main thread was held up
                throw new PageLoadException(mUrl, false);
            }
            if (mError != null)
                throw mError;
            return mHtml;
        }

        private void start() {
            if (mFinished)
                return;
            try {
                mStart = SystemClock.elapsedRealtime();
                mWebView = new WebView(MainApplication.getContext());
                setup(mWebView);
                mWebView.getSettings().setLoadsImagesAutomatically(false);
                mWebView.getSettings().setBlockNetworkImage(true);
                mWebView.setWebViewClient(new WebViewClient() {
                    @Override
                    public void onPageFinished(WebView view, String finishedUrl) {
                        mMain.postDelayed(() -> {
                            if (!mFinished)
                                view.evaluateJavascript("(function(){window.scrollTo(0,document.body.scrollHeight);})()", null);
                        }, 100);
                    }
                    @SuppressWarnings("deprecation")
                    @Override
                    public void onReceivedError(WebView view, int errorCode, String description, String failingUrl) {
                        if (mUrl.equals(failingUrl))
                            finish(null, new IOException("WebView error " + errorCode + ": " + description));
                    }
                });
                mWebView.loadUrl(mUrl);
                mMain.postDelayed(this::poll, 1000);
                mMain.postDelayed(this::watch, POLL_INTERVAL_MS);
            } catch (Exception e) {
                finish(null, e);
            }
        }

        private void poll() {
            if (mFinished)
                return;
            look(mWebView, look -> {
                if (mFinished)
                    return;
                if (look != null) {
                    mLastLook = look;
                    if (look.isCheck())
                        mCheckSeenAt = SystemClock.elapsedRealtime();
                    if (mSettling.isSettled(look)) {
                        takePage();
                        return;
                    }
                }
                mMain.postDelayed(this::poll, POLL_INTERVAL_MS);
            });
        }

        // Apart from the polling, which stands still when the page does not answer.
        private void watch() {
            if (mFinished)
                return;
            final long now = SystemClock.elapsedRealtime();
            final boolean checking = mLastLook != null && mLastLook.isCheck();
            final long limit = Math.min(mStart + mMaxMs,
                    checking ? mStart + Math.max(mTimeoutMs, CHECK_TIMEOUT_MS) :
                    mCheckSeenAt > 0 ? mCheckSeenAt + mTimeoutMs : // passed: the article gets its own time
                    mStart + mTimeoutMs);
            if (now < limit)
                mMain.postDelayed(this::watch, POLL_INTERVAL_MS);
            else if (mLastLook != null && mLastLook.isArticle())
                takePage(); // still moving, but the article is there
            else
                finish(null, new PageLoadException(mUrl, checking));
        }

        private void takePage() {
            html(mWebView, html -> {
                if (html == null)
                    finish(null, new PageLoadException(mUrl, false));
                else
                    finish(html, null);
            });
        }

        private void finish(String html, Exception error) {
            if (mFinished)
                return;
            mFinished = true;
            mHtml = html;
            mError = error;
            if (mWebView != null)
                try { mWebView.destroy(); } catch (Exception ignored) {}
            mLatch.countDown();
        }
    }

    /** The visible page has passed the check and read the article: the next load of the address takes it. */
    public static void handOver(String url, String html) {
        synchronized (mHandedOver) {
            mHandedOver.put(url, html);
            if (mHandedOver.size() > 5)
                mHandedOver.remove(mHandedOver.keySet().iterator().next());
        }
    }

    @Nullable
    public static String takeHandedOver(String url) {
        synchronized (mHandedOver) {
            return mHandedOver.remove(url);
        }
    }

    public static String host(String url) {
        final String host = Uri.parse(url).getHost();
        return host == null ? "" : host.startsWith("www.") ? host.substring(4) : host;
    }

    public static boolean isChallengePage(String html) {
        if (html == null)
            return false;
        for (String marker : CHALLENGE_MARKERS)
            if (html.contains(marker))
                return true;
        return false;
    }
}
