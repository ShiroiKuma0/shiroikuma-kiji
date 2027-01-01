package ru.yanus171.feedexfork.utils;

import android.text.TextUtils;
import android.webkit.CookieManager;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import okhttp3.Cookie;
import okhttp3.CookieJar;
import okhttp3.HttpUrl;

/**
 * 白い熊: the sites that were logged in to on the visible page (SiteCheckActivity). The login itself is
 * the site's cookie in the WebView's store; only the names of the sites are kept here, never a user
 * name or a password. A plain request to such a site carries the same cookies as the WebView does.
 */
public final class SiteLogin {
    private static final String KEY = "site_login_hosts";

    private SiteLogin() {}

    public static synchronized void add(String host) {
        if (host.isEmpty())
            return;
        final Set<String> hosts = hosts();
        if (hosts.add(host.toLowerCase(Locale.ROOT)))
            PrefUtils.putString(KEY, TextUtils.join(" ", hosts));
    }

    private static Set<String> hosts() {
        final String hosts = PrefUtils.getString(KEY, "");
        return hosts.isEmpty() ? new HashSet<>() : new HashSet<>(Arrays.asList(hosts.split(" ")));
    }

    private static boolean isKnown(HttpUrl url) {
        // Never over an open connection, where anybody could read the login.
        if (!url.isHttps())
            return false;
        final String host = url.host();
        for (String known : hosts())
            if (host.equals(known) || host.endsWith("." + known))
                return true;
        return false;
    }

    /** Asked anew for every redirect, so the cookies of one site never go to another. */
    public static final CookieJar COOKIES = new CookieJar() {
        @NotNull
        @Override
        public List<Cookie> loadForRequest(@NotNull HttpUrl url) {
            final List<Cookie> result = new ArrayList<>();
            if (!isKnown(url))
                return result;
            try {
                final String cookies = CookieManager.getInstance().getCookie(url.toString());
                if (cookies != null)
                    for (String pair : cookies.split(";")) {
                        final Cookie cookie = Cookie.parse(url, pair.trim());
                        if (cookie != null)
                            result.add(cookie);
                    }
            } catch (Exception e) {
                Dog.e("SiteLogin", e); // the system WebView is being updated
            }
            return result;
        }

        @Override
        public void saveFromResponse(@NotNull HttpUrl url, @NotNull List<Cookie> cookies) {
            if (!isKnown(url))
                return;
            try {
                // A site that renews the login while we read must find the renewed one next time.
                for (Cookie cookie : cookies)
                    CookieManager.getInstance().setCookie(url.toString(), cookie.toString());
            } catch (Exception e) {
                Dog.e("SiteLogin", e);
            }
        }
    };
}
