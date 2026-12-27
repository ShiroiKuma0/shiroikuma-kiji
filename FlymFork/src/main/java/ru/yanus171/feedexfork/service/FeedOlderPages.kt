package ru.yanus171.feedexfork.service

import android.content.ContentValues
import android.database.Cursor
import org.json.JSONObject
import ru.yanus171.feedexfork.MainApplication
import ru.yanus171.feedexfork.provider.FeedData.FeedColumns
import ru.yanus171.feedexfork.utils.Dog

// 白い熊: “Load older pages” — a one-off fetch of a feed's older articles.
//
// A WordPress feed gives only its newest page (10 articles at Noema), but serves the older ones as
// “<feed>?paged=2”, “?paged=3”, … until a page comes back empty or 404. The switch is the key
// OLDER_PAGES in the feed's OPTIONS JSON: the number of pages to read after the first, or ALL. The
// next refresh of the feed reads them into the same feed (an article already there is updated, not
// doubled) and then removes the key, so later refreshes read the newest page only. A refresh that
// is cancelled part-way leaves the key, and the next refresh starts again from page 2.
object FeedOlderPages {
    const val KEY = "OLDER_PAGES"
    const val ALL = -1
    // “All” still stops somewhere: 500 pages are 5000 articles at ten a page.
    private const val ALL_CAP = 500
    // A short pause between pages: sites behind Cloudflare (Noema) answer a burst with a check page.
    private const val PAUSE_MS = 700L

    @JvmStatic
    fun pages(options: JSONObject): Int = options.optInt(KEY, 0)

    /** The address of page [n] of the feed at [url]: “paged=n” added, or put in place of one there. */
    @JvmStatic
    fun pageUrl(url: String, n: Int): String {
        val existing = Regex("([?&])paged=\\d+")
        if (existing.containsMatchIn(url))
            return url.replace(existing, "$1paged=$n")
        val hash = url.indexOf('#')
        val base = if (hash >= 0) url.substring(0, hash) else url
        val tail = if (hash >= 0) url.substring(hash) else ""
        return base + (if (base.contains('?')) "&" else "?") + "paged=" + n + tail
    }

    /** Reads pages 2… of the feed; returns the number of new articles. [cursor] is the feed's row. */
    @JvmStatic
    fun load(feedUrl: String, cursor: Cursor, keepDateBorderTime: Long, feedId: String, pages: Int): Int {
        val last = if (pages == ALL || pages > ALL_CAP) ALL_CAP + 1 else pages + 1
        var newCount = 0
        var page = 2
        var finished = true
        while (page <= last) {
            if (LongOper.isCancelRefresh()) {
                finished = false
                break
            }
            FetcherService.Status().ChangeProgress("${page - 1}/${if (pages == ALL) "…" else pages.toString()}")
            val count = FeedParser.ParseRSSAndAddEntries(pageUrl(feedUrl, page), cursor, keepDateBorderTime, feedId, true)
            if (count < 0)
                break
            newCount += count
            page++
            try {
                Thread.sleep(PAUSE_MS)
            } catch (e: InterruptedException) {
                finished = false
                break
            }
        }
        FetcherService.Status().ChangeProgress("")
        Dog.v("FeedOlderPages: feed $feedId, read to page ${page - 1}, $newCount new")
        if (finished)
            clear(feedId)
        return newCount
    }

    /** Removes the switch from the feed's options, as they stand now (the editor may have saved since). */
    private fun clear(feedId: String) {
        val cr = MainApplication.getContext().contentResolver
        cr.query(FeedColumns.CONTENT_URI(feedId), arrayOf(FeedColumns.OPTIONS), null, null, null)?.use { c ->
            if (!c.moveToFirst() || c.isNull(0))
                return
            val options = try { JSONObject(c.getString(0)) } catch (e: Exception) { return }
            if (!options.has(KEY))
                return
            options.remove(KEY)
            val values = ContentValues()
            values.put(FeedColumns.OPTIONS, options.toString())
            cr.update(FeedColumns.CONTENT_URI(feedId), values, null, null)
        }
    }
}
