package ru.yanus171.feedexfork.activity;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.widget.Toolbar;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.service.BackgroundLoads;
import ru.yanus171.feedexfork.sk.SkRole;
import ru.yanus171.feedexfork.sk.SkRoles;
import ru.yanus171.feedexfork.sk.SkUi;
import ru.yanus171.feedexfork.utils.SiteLogin;
import ru.yanus171.feedexfork.utils.WebViewPageLoader;

/**
 * 白い熊: a site's browser check, opened visibly so that it can be passed by hand. Once the article
 * stands on the page, it is handed to the full-text loader and the page closes by itself. The site's
 * pass is a cookie; the invisible loader shares the cookie store and the browser identity, so further
 * articles of the site load without asking until the pass expires.
 *
 * <p>The same page serves for logging in to a site ({@link #openLogin}). It then never closes by itself
 * and hands no page over: the article is loaded anew, with the login's cookies.</p>
 */
public class SiteCheckActivity extends BaseActivity {
    private static final String EXTRA_URL = "url";
    private static final String EXTRA_ENTRY_ID = "entryId";
    private static final String EXTRA_LOGIN = "login";
    private static final long LOOK_INTERVAL_MS = 700;

    private static long mPassedEntryId = -1;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final WebViewPageLoader.Settling mSettling = new WebViewPageLoader.Settling();
    private WebView mWebView;
    private String mUrl;
    private boolean mIsLogin;

    public static void open(Context context, String url, String entryId) {
        context.startActivity(intent(context, url, entryId));
    }

    public static Intent intent(Context context, String url, String entryId) {
        return new Intent(context, SiteCheckActivity.class)
                .setData(Uri.parse(url)) // tells the notices of two sites apart
                .putExtra(EXTRA_URL, url).putExtra(EXTRA_ENTRY_ID, entryId);
    }

    /** @param entryId the article to load again after the login, or null */
    public static void openLogin(Context context, String url, String entryId) {
        context.startActivity(new Intent(context, SiteCheckActivity.class)
                .putExtra(EXTRA_URL, url).putExtra(EXTRA_ENTRY_ID, entryId).putExtra(EXTRA_LOGIN, true));
    }

    /** True once, when the check opened for this article has been passed. */
    public static boolean takePassed(long entryId) {
        final boolean result = mPassedEntryId != -1 && mPassedEntryId == entryId;
        mPassedEntryId = -1;
        return result;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mUrl = getIntent().getStringExtra(EXTRA_URL);
        mIsLogin = getIntent().getBooleanExtra(EXTRA_LOGIN, false);
        if (mUrl == null) {
            finish();
            return;
        }
        setContentView(R.layout.activity_site_check);
        final Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(WebViewPageLoader.host(mUrl));
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        final LinearLayout root = findViewById(R.id.site_check_root);
        final int pad = SkUi.dp(this, 12);
        final TextView note = SkUi.text(this, getString(mIsLogin ? R.string.site_login_note : R.string.site_check_note), 14, SkRoles.get(SkRole.DIM), false);
        note.setPadding(pad, SkUi.dp(this, 4), pad, SkUi.dp(this, 8));
        root.addView(note);

        mWebView = new WebView(this);
        WebViewPageLoader.setup(mWebView);
        CookieManager.getInstance().setAcceptCookie(true);
        // The check itself runs in a frame of another site.
        CookieManager.getInstance().setAcceptThirdPartyCookies(mWebView, true);
        mWebView.setWebViewClient(new WebViewClient() {
            @SuppressWarnings("deprecation")
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !url.startsWith("http://") && !url.startsWith("https://"); // no other apps from here
            }
        });
        root.addView(mWebView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        final LinearLayout use = SkUi.pillButton(this, getString(mIsLogin ? R.string.site_login_done : R.string.site_check_use), R.drawable.ic_check,
                SkRoles.get(SkRole.BTN_TEXT), SkRoles.get(SkRole.BTN_FRAME), true, false);
        use.setOnClickListener(v -> {
            if (mIsLogin)
                loggedIn();
            else
                WebViewPageLoader.look(mWebView, look -> {
                    if (look != null)
                        take(look.isCheck());
                });
        });
        final LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(pad, SkUi.dp(this, 6), pad, SkUi.dp(this, 6));
        root.addView(use, lp);

        mWebView.loadUrl(mUrl);
        if (!mIsLogin)
            mHandler.postDelayed(this::look, LOOK_INTERVAL_MS);
    }

    private void loggedIn() {
        CookieManager.getInstance().flush();
        SiteLogin.add(WebViewPageLoader.host(mUrl));
        BackgroundLoads.siteOpened(mUrl);
        setPassed();
        finish();
    }

    private void setPassed() {
        try {
            mPassedEntryId = Long.parseLong(getIntent().getStringExtra(EXTRA_ENTRY_ID));
        } catch (NumberFormatException ignored) { // no article: opened from the feed's settings
        }
    }

    // A login may lead over several pages: back goes through them first.
    @Override
    public void onBackPressed() {
        if (mIsLogin && mWebView != null && mWebView.canGoBack())
            mWebView.goBack();
        else
            super.onBackPressed();
    }

    private void look() {
        if (isFinishing())
            return;
        WebViewPageLoader.look(mWebView, look -> {
            if (isFinishing())
                return;
            if (look != null && mSettling.isSettled(look))
                take(false);
            else
                mHandler.postDelayed(this::look, LOOK_INTERVAL_MS);
        });
    }

    private void take(boolean isCheck) {
        CookieManager.getInstance().flush();
        WebViewPageLoader.html(mWebView, html -> {
            if (isFinishing())
                return;
            if (!isCheck && html != null) {
                WebViewPageLoader.handOver(mUrl, html);
                BackgroundLoads.siteOpened(mUrl);
            }
            setPassed();
            finish();
        });
    }

    @Override
    public void onDestroy() {
        mHandler.removeCallbacksAndMessages(null);
        if (mWebView != null) {
            final ViewGroup parent = (ViewGroup) mWebView.getParent();
            if (parent != null)
                parent.removeView(mWebView);
            mWebView.destroy();
        }
        super.onDestroy();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
