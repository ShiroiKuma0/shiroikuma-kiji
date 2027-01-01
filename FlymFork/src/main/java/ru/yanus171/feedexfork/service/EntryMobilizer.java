package ru.yanus171.feedexfork.service;

import static ru.yanus171.feedexfork.MainApplication.getContext;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.CATEGORY_LIST_SEP;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.DATE;
import static ru.yanus171.feedexfork.provider.FeedData.EntryColumns.IS_FAVORITE;
import static ru.yanus171.feedexfork.provider.FeedData.PutFavorite;
import static ru.yanus171.feedexfork.service.FetcherService.CUSTOM_KEEP_TIME;
import static ru.yanus171.feedexfork.service.FetcherService.IS_ONE_WEB_PAGE;
import static ru.yanus171.feedexfork.service.FetcherService.IS_RSS;
import static ru.yanus171.feedexfork.service.FetcherService.Status;
import static ru.yanus171.feedexfork.service.LongOper.isCancelRefresh;
import static ru.yanus171.feedexfork.utils.ArticleTextExtractor.ClearContentStepToFile;
import static ru.yanus171.feedexfork.utils.ArticleTextExtractor.SaveContentStepToFile;
import static ru.yanus171.feedexfork.utils.HtmlUtils.extractTitle;
import static ru.yanus171.feedexfork.utils.NetworkUtils.OKHTTP;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.text.Html;
import android.text.TextUtils;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.json.JSONObject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ru.yanus171.feedexfork.R;
import ru.yanus171.feedexfork.parser.FeedFilters;
import ru.yanus171.feedexfork.parser.HTMLParser;
import ru.yanus171.feedexfork.parser.RssAtomParser;
import ru.yanus171.feedexfork.provider.FeedData.EntryColumns;
import ru.yanus171.feedexfork.provider.FeedData.FeedColumns;
import ru.yanus171.feedexfork.utils.ArticleTextExtractor;
import ru.yanus171.feedexfork.utils.Connection;
import ru.yanus171.feedexfork.utils.Dog;
import ru.yanus171.feedexfork.utils.FileUtils;
import ru.yanus171.feedexfork.utils.HtmlUtils;
import ru.yanus171.feedexfork.utils.NetworkUtils;
import ru.yanus171.feedexfork.utils.Timer;
import ru.yanus171.feedexfork.utils.PrefUtils;
import ru.yanus171.feedexfork.utils.FeedImageFormat;
import ru.yanus171.feedexfork.utils.WebViewPageLoader;

/**
 * Мобилизация записи: загрузка полного текста статьи, извлечение контента,
 * извлечение даты, определение необходимости качать картинки.
 *
 * <p>Вынесено из {@link FetcherService} (шаг 3.4 волны 3).</p>
 */
public final class EntryMobilizer {

    // 白い熊: when each article was last loaded. A slower load of the same article that fails after
    // another one has succeeded must not put its message over the text.
    private static final java.util.Map<Long, Long> mLoadedAt = new java.util.concurrent.ConcurrentHashMap<>();

    // 白い熊: why the last load on this thread failed, for the queue of BackgroundLoads.
    private static final ThreadLocal<Exception> mFailure = new ThreadLocal<>();

    static Exception takeFailure() {
        final Exception result = mFailure.get();
        mFailure.remove();
        return result;
    }

    private EntryMobilizer() {
    }

    public static boolean mobilizeEntry(final long entryId,
                                        FeedFilters filters,
                                        final ArticleTextExtractor.MobilizeType mobilize,
                                        final FetcherService.AutoDownloadEntryImages autoDownloadEntryImages,
                                        final boolean isCorrectTitle,
                                        final boolean isShowError,
                                        final boolean isForceReload,
                                        final boolean withScripts) {
        boolean success = false;
        final long startedAt = android.os.SystemClock.elapsedRealtime();
        Timer mobilizeTimer = new Timer("mobilizeEntry " + entryId);
        ClearContentStepToFile();
        ContentResolver cr = contentResolver();
        Uri entryUri = EntryColumns.CONTENT_URI(entryId);
        String feedId = "";
        try (Cursor entryCursor = cr.query(entryUri, null, null, null, null)) {
            if (entryCursor.moveToFirst()) {
                final int titleCol = entryCursor.getColumnIndex(EntryColumns.TITLE);
                String title = entryCursor.isNull(titleCol) ? "" : entryCursor.getString(titleCol);
                feedId = entryCursor.getString(entryCursor.getColumnIndex(EntryColumns.FEED_ID));
                int status = Status().Start(feedId.equals(FetcherService.GetExtrenalLinkFeedID()) ? "" : title, isShowError);
                try {
                    int linkPos = entryCursor.getColumnIndex(EntryColumns.LINK);
                    String link = entryCursor.getString(linkPos);
                    try {
                        if (FB2.IsFB2(link))
                            return FB2.loadLocalFile(entryId, link);
                        else if (EPUB.Is(link))
                            return EPUB.loadLocalFile(entryId, link);
                        String linkToLoad = HTMLParser.INSTANCE.replaceTomorrow(link).trim();
                        linkToLoad = applyDateTemplate(linkToLoad);

                        if (isLinkToLoad(linkToLoad.toLowerCase()) && (isForceReload || !FileUtils.INSTANCE.isMobilized(link, entryCursor))) {
                            int abstractHtmlPos = entryCursor.getColumnIndex(EntryColumns.ABSTRACT);

                                                        final String contentIndicator = getContentIndicator(entryCursor, abstractHtmlPos);
                            Status().ChangeProgress(R.string.extractContent);

                            if (isCancelRefresh())
                                return false;
                            Document doc = loadPage(linkToLoad, !isShowError);
                            for (Element el : doc.getElementsByTag("meta")) {
                                if (el.hasAttr("content") &&
                                        el.hasAttr("http-equiv") &&
                                        el.attr("http-equiv").equals("refresh")) {
                                    String s = el.attr("content");
                                    if (s.contains("http")) {
                                        link = s.replaceFirst("\\d+;URL=", "");
                                        doc = loadPage(link, !isShowError);
                                    }
                                    break;
                                }
                            }

                            ClearContentStepToFile();
                            SaveContentStepToFile(doc, "Jsoup.parse.connection.getInputStream");
                            if (isCorrectTitle) {
                                Elements titleEls = doc.getElementsByTag("title");
                                if (!titleEls.isEmpty())
                                    title = titleEls.first().text();
                            }

                            ContentValues values = new ContentValues();

                            setDate(entryId, feedId, entryCursor, link, doc, values);

                            if (isCorrectTitle && title.isEmpty())
                                title = extractTitle(doc.toString());

                            ArrayList<String> categoryList = new ArrayList<>();
                            String mobilizedHtml = ArticleTextExtractor.extractContent(doc,
                                    link,
                                    contentIndicator,
                                    filters,
                                    mobilize,
                                    categoryList,
                                    !feedId.equals(FetcherService.GetExtrenalLinkFeedID()),
                                    entryCursor.getInt(entryCursor.getColumnIndex(EntryColumns.IS_WITH_TABLES)) == 1,
                                    withScripts);
                            Status().ChangeProgress("");
                            // 白い熊: the feed's "Request pictures as JPEG" switch (Deník N's 3 MB PNG og:image).
                            if (mobilizedHtml != null && isOptionsAttrOn(entryCursor, FeedImageFormat.REQUEST_JPEG))
                                mobilizedHtml = FeedImageFormat.toJpeg(mobilizedHtml);

                            if (mobilizedHtml != null) {
                                if (!categoryList.isEmpty())
                                    values.put(EntryColumns.CATEGORIES, TextUtils.join(CATEGORY_LIST_SEP, categoryList));
                                else
                                    values.putNull(EntryColumns.CATEGORIES);
                            }
                            FileUtils.INSTANCE.saveMobilizedHTML(link, mobilizedHtml, values);

                            {
                                final int favCol = entryCursor.getColumnIndex(IS_FAVORITE);
                                final boolean isFavorite = !entryCursor.isNull(favCol) && entryCursor.getInt(favCol) == 1;
                                if (!title.isEmpty() &&
                                        (entryCursor.isNull(titleCol) || isCorrectTitle || (!isFavorite && !isOptionsAttrOn(entryCursor, IS_ONE_WEB_PAGE))))
                                    values.put(EntryColumns.TITLE, title);
                            }
                            ArrayList<String> imgUrlsToDownload = new ArrayList<>();
                            if (autoDownloadEntryImages == FetcherService.AutoDownloadEntryImages.Yes && NetworkUtils.needDownloadPictures())
                                HtmlUtils.replaceImageURLs(mobilizedHtml, "", entryId, link, true, imgUrlsToDownload, null, FetcherService.mMaxImageDownloadCount, null);

                            String mainImgUrl;
                            if (!imgUrlsToDownload.isEmpty())
                                mainImgUrl = HtmlUtils.getMainImageURL(imgUrlsToDownload);
                            else
                                mainImgUrl = HtmlUtils.getMainImageURL(mobilizedHtml);

                            if (mainImgUrl != null)
                                values.put(EntryColumns.IMAGE_URL, mainImgUrl);

                            if (filters != null && filters.isEntryFiltered(title, "", link, mobilizedHtml, categoryList.toArray(new String[0]))) {
                                cr.delete(entryUri, null, null);
                            } else {
                                if (filters != null && filters.isMarkAsStarred(title, "", link, mobilizedHtml, categoryList.toArray(new String[0])))
                                    PutFavorite(values, true);
                                cr.update(entryUri, values, null, null);
                                if (!imgUrlsToDownload.isEmpty())
                                    FetcherService.addImagesToDownload(String.valueOf(entryId), imgUrlsToDownload);
                            }
                            success = true;
                            mLoadedAt.put(entryId, android.os.SystemClock.elapsedRealtime());
                            Status().ClearPageLoadError(String.valueOf(entryId));
                        } else {
                            success = true;
                        }
                    } catch (Exception e) {
                        mFailure.set(e);
                        Status().End(status);
                        e.printStackTrace();
                        final Long loadedAt = mLoadedAt.get(entryId);
                        final boolean loadedMeanwhile = loadedAt != null && loadedAt >= startedAt;
                        if (isShowError && !feedId.isEmpty() && !loadedMeanwhile) {
                            String title_ = "";
                            Cursor cursor = cr.query(FeedColumns.CONTENT_URI(feedId), new String[]{FeedColumns.NAME}, null, null, null);
                            if (cursor.moveToFirst() && !cursor.isNull(0))
                                title_ = cursor.getString(0);
                            cursor.close();
                            if (e instanceof WebViewPageLoader.PageLoadException) {
                                final WebViewPageLoader.PageLoadException pe = (WebViewPageLoader.PageLoadException) e;
                                Status().SetPageLoadError(getContext().getString(
                                        pe.mIsCheck ? R.string.site_check_not_finished : R.string.site_page_not_loaded,
                                        title_.isEmpty() ? WebViewPageLoader.host(pe.mUrl) : title_), String.valueOf(entryId), pe.mUrl, pe.mIsCheck, e);
                            } else
                                Status().SetError(title_ + ": ", "", String.valueOf(entryId), e);
                        }
                    }
                } finally {
                    Status().End(status);
                }
            }
        }
        mobilizeTimer.End();
        return success;
    }

    public static FetcherService.AutoDownloadEntryImages IsAutoDownloadImages(String feedId) {
        final ContentResolver cr = contentResolver();
        FetcherService.AutoDownloadEntryImages result = FetcherService.AutoDownloadEntryImages.Yes;
        try (Cursor curFeed = cr.query(FeedColumns.CONTENT_URI(feedId), new String[]{FeedColumns.IS_IMAGE_AUTO_LOAD}, null, null, null)) {
            if (curFeed.moveToFirst())
                result = curFeed.isNull(0) || curFeed.getInt(0) == 1 ? FetcherService.AutoDownloadEntryImages.Yes : FetcherService.AutoDownloadEntryImages.No;
        }
        return result;
    }

    static boolean isOptionsAttrOn(Cursor entryCursor, String attrName) {
        boolean result = false;
        final int optionsCol = entryCursor.getColumnIndex(FeedColumns.OPTIONS);
        final String jsonText = entryCursor.isNull(optionsCol) ? "" : entryCursor.getString(optionsCol);
        if (!jsonText.isEmpty())
            try {
                JSONObject jsonOptions = new JSONObject(jsonText);
                result = jsonOptions.has(attrName) && jsonOptions.getBoolean(attrName);
            } catch (Exception e) {
                e.printStackTrace();
            }
        return result;
    }

    @Nullable
    private static String getContentIndicator(Cursor entryCursor, int abstractHtmlPos) {
        String contentIndicator = null;
        String text = entryCursor.getString(abstractHtmlPos);
        if (!TextUtils.isEmpty(text)) {
            text = Html.fromHtml(text).toString();
            if (text.length() > 60) {
                contentIndicator = text.substring(20, 40);
            }
        }
        return contentIndicator;
    }

    @NotNull
    private static String applyDateTemplate(String linkToLoad) {
        Pattern rx = Pattern.compile("\\{(.+)\\}");
        final Matcher matcher = rx.matcher(linkToLoad);
        if (matcher.find()) {
            Calendar date = Calendar.getInstance();
            linkToLoad = linkToLoad.replace(matcher.group(0), new SimpleDateFormat(matcher.group(1)).format(new Date(date.getTimeInMillis())));
        }
        return linkToLoad;
    }

    private static void setDate(long entryId, String feedId, Cursor entryCursor, String link, Document doc, ContentValues values) {
        String dateText = "";
        if (isOptionsAttrOn(entryCursor, IS_RSS) || feedId.equals(FetcherService.GetExtrenalLinkFeedID()))
            return;
        Element element = ArticleTextExtractor.getDateElementFromPref(doc, link);
        if (element != null) {
            for (Element el : element.getAllElements())
                if (el.hasText())
                    dateText += el.ownText() + " ";
            dateText = dateText.trim();
        } else {
            try {
                dateText = doc.getElementsByTag("time").first().attr("datetime");
            } catch (Exception ignored) {
            }
        }
        if (dateText.isEmpty())
            return;
        Date date = null;
        final String format = ArticleTextExtractor.getDataForUrlFromPref(link, PrefUtils.getString(PrefUtils.DATE_EXTRACT_RULES, ""));
        if (!format.isEmpty()) {
            try {
                date = new SimpleDateFormat(format, Locale.getDefault()).parse(dateText);
            } catch (ParseException e) {
                Status().SetError(format, feedId, String.valueOf(entryId), e);
            }
        } else
            date = RssAtomParser.parseDate(dateText, 0);
        if (date != null)
            values.put(DATE, date.getTime());
        Dog.v("date = " + dateText);
    }

    @NotNull
    private static Document loadPage(@NotNull String url, boolean background) throws Exception {
        // 白い熊: the page the visible browser check has just read (SiteCheckActivity).
        final String handedOver = WebViewPageLoader.takeHandedOver(url);
        if (handedOver != null && !isStillWall(handedOver))
            return Jsoup.parse(handedOver, url);
        // 白い熊: the queue has made the plain request already.
        if (background && BackgroundLoads.isPage())
            return loadInWebView(url, true);
        final long deadline = background ? android.os.SystemClock.elapsedRealtime() + Connection.BACKGROUND_LIMIT_MS : Long.MAX_VALUE;
        Connection connection = new Connection(url, OKHTTP, null, background ? Connection.BACKGROUND_LIMIT_MS : 0);
        try {
            byte[] bytes = readAllBytes(connection.getInputStream(), deadline);
            int code = connection.getCode();
            Dog.v("loadPage " + url + " code=" + code + " size=" + bytes.length);
            if (isAntibotPage(code, bytes)) {
                Dog.v("antibot page (HTTP " + code + "), retrying via WebView: " + url);
                connection.disconnect();
                connection = null;
                // 白い熊: pages in the background take turns, see BackgroundLoads.
                if (background)
                    throw new BackgroundLoads.NeedsPageException(url);
                return loadInWebView(url, false);
            }
            // 白い熊: never save an HTTP error page as the article — fail instead, so the entry keeps
            // the feed's own text. 401/403 and the known bot walls were retried in the WebView above.
            if (code >= 400)
                throw new IOException("HTTP " + code);
            return Jsoup.parse(new ByteArrayInputStream(bytes), null, url);
        } finally {
            if (connection != null)
                connection.disconnect();
        }
    }

    @NotNull
    private static Document loadInWebView(@NotNull String url, boolean background) throws Exception {
        final String html = WebViewPageLoader.load(url, PrefUtils.getPageLoadTimeoutMs(), background);
        Dog.v("WebViewPageLoader returned " + html.length() + " chars for " + url
                + " head=" + html.substring(0, Math.min(100, html.length())).replace("\n", " ").replace("\t", " "));
        // 白い熊: the WebView may be stopped by the wall too (a CAPTCHA). Its page is never
        // saved as the article — fail instead, so the entry keeps the feed's own text.
        if (isStillWall(html))
            throw new WebViewPageLoader.PageLoadException(url, hasWallMarker(html));
        if (!background)
            BackgroundLoads.siteOpened(url);
        return Jsoup.parse(html, url);
    }

    private static boolean hasWallMarker(String html) {
        if (WebViewPageLoader.isChallengePage(html))
            return true;
        for (String marker : WALL_MARKERS)
            if (html.contains(marker))
                return true;
        return false;
    }

    // 白い熊: what a WebView shows when the wall did not let it through. The WebView's own HTTP
    // code cannot be read, so this goes by content: a known marker, or next to no text.
    private static final String[] WALL_MARKERS = {
            "__qrator", "qauth.js", "Just a moment", "DDoS-Guard",
            "captcha-delivery.com", "Please enable JS", "geo.captcha-delivery", "datadome" };

    static boolean isStillWall(@Nullable String html) {
        if (html == null || html.trim().isEmpty())
            return true;
        // 白い熊: the WebView loader returns only pages of 20 000 characters or more, so the old test
        // (a marker AND a page under 20 000) never fired and Cloudflare's "Performing security
        // verification" page was saved as the article. Judge by the visible text instead: a wall
        // carries a marker and next to no text of its own; an article that merely names one does not.
        final int textLength = Jsoup.parse(html).text().trim().length();
        if (textLength < 200)
            return true;
        return textLength < 1500 && hasWallMarker(html);
    }

    private static boolean isAntibotPage(int code, @Nullable byte[] bytes) {
        if (code == 401 || code == 403)
            return true;
        if (bytes == null || bytes.length == 0)
            return true;
        final int sample = Math.min(bytes.length, 4000);
        final String head = new String(bytes, 0, sample, StandardCharsets.UTF_8);
        return head.contains("__qrator")
                || head.contains("qauth.js")
                || head.contains("Just a moment")
                || head.contains("DDoS-Guard")
                || (bytes.length < 2000 && head.contains("challenge"));
    }

    @NotNull
    private static byte[] readAllBytes(@NotNull InputStream in, long deadline) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(8192);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
            // A server that drips never runs into the read timeout.
            if (android.os.SystemClock.elapsedRealtime() > deadline)
                throw new java.net.SocketTimeoutException("too slow");
        }
        return out.toByteArray();
    }

    private static ContentResolver contentResolver() {
        return getContext().getContentResolver();
    }

    private static boolean isLinkToLoad(String link) {
        return FetcherService.isLinkToLoad(link);
    }
}
