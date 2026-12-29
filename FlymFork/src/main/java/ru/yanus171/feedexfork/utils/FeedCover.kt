package ru.yanus171.feedexfork.utils

import android.content.ContentValues
import android.util.LruCache
import org.json.JSONObject
import ru.yanus171.feedexfork.MainApplication
import ru.yanus171.feedexfork.provider.FeedData.FeedColumns
import java.io.File

// 白い熊: the per-feed “Cover for articles without a picture” switch. A podcast feed often carries one
// picture only, the show's cover in the channel (In Moscow's Shadows: no picture and no page address
// on any of its 299 episodes), so its tiles were empty. With the switch on, a refresh downloads the
// cover once and the article list draws it wherever an article has no downloaded picture of its own.
// Nothing is written to the articles, so it covers those already loaded, and switching it off undoes it.
//
// Both keys live in the feed's OPTIONS JSON: the switch, and the address of the cover last downloaded.
object FeedCover {
    const val KEY = "FEED_COVER"
    const val URL_KEY = "FEED_COVER_URL"

    // OPTIONS text → path of the cover ("" = none): the list asks for it on every row it binds.
    private val mPathCache = LruCache<String, String>(100)

    @JvmStatic
    fun isOn(feedId: String?): Boolean =
        !feedId.isNullOrEmpty() && parse(readOptions(feedId)).optBoolean(KEY, false)

    /** The cover's file for a feed with these options, or null when it is off or not yet known. */
    @JvmStatic
    fun path(optionsJson: String?): String? {
        if (optionsJson.isNullOrEmpty() || !optionsJson.contains(URL_KEY))
            return null
        val path = mPathCache.get(optionsJson) ?: run {
            val options = parse(optionsJson)
            val url = options.optString(URL_KEY, "")
            (if (options.optBoolean(KEY, false) && url.isNotEmpty()) file(url).path else "")
                .also { mPathCache.put(optionsJson, it) }
        }
        return path.ifEmpty { null }
    }

    /** After a refresh: downloads the cover the feed names, if the switch is on and it is not here yet. */
    @JvmStatic
    fun update(feedId: String, coverUrl: String?) {
        if (coverUrl.isNullOrEmpty() || !isOn(feedId))
            return
        try {
            if (!file(coverUrl).exists() && NetworkUtils.needDownloadPictures())
                // No size limit: one file for the whole feed, and covers run to 3000 × 3000.
                NetworkUtils.downloadImage(-1, coverUrl, coverUrl, false, false)
        } catch (e: Exception) {
            Dog.e("FeedCover: feed $feedId, $coverUrl", e)
        }
        if (!file(coverUrl).exists())
            return
        // Read again: the editor may have saved during the download.
        val options = parse(readOptions(feedId))
        if (!options.optBoolean(KEY, false) || options.optString(URL_KEY, "") == coverUrl)
            return
        options.put(URL_KEY, coverUrl)
        val values = ContentValues()
        values.put(FeedColumns.OPTIONS, options.toString())
        MainApplication.getContext().contentResolver.update(FeedColumns.CONTENT_URI(feedId), values, null, null)
    }

    /** The names of all covers in use: they belong to no article, so the image clean-up must spare them. */
    @JvmStatic
    fun fileNames(): Set<String> {
        val result = HashSet<String>()
        MainApplication.getContext().contentResolver.query(
            FeedColumns.CONTENT_URI, arrayOf(FeedColumns.OPTIONS), null, null, null
        )?.use { c ->
            while (c.moveToNext())
                path(c.getString(0))?.let { result.add(File(it).name) }
        }
        return result
    }

    private fun file(url: String): File = NetworkUtils.GetImageFile(url, url)

    private fun parse(optionsJson: String?): JSONObject = try {
        JSONObject(optionsJson ?: "{}")
    } catch (e: Exception) {
        JSONObject()
    }

    private fun readOptions(feedId: String): String? =
        MainApplication.getContext().contentResolver.query(
            FeedColumns.CONTENT_URI(feedId), arrayOf(FeedColumns.OPTIONS), null, null, null
        )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
}
