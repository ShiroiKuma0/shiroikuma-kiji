package ru.yanus171.feedexfork.utils

import android.content.ContentValues
import org.json.JSONObject
import ru.yanus171.feedexfork.MainApplication
import ru.yanus171.feedexfork.provider.FeedData.EntryColumns
import ru.yanus171.feedexfork.provider.FeedData.FeedColumns

// 白い熊: “Keep out of Unread and All” — a feed (or a whole group) whose articles do not appear in
// the Unread and All lists, nor in their counts, so that “mark all as read” there cannot reach them
// (Noēma's long reads among the day's news). They are read in their own feed or group, where
// everything works as usual. Like FeedInactive and GroupHidden, the switch is a key in the row's
// OPTIONS JSON: no database change, and it travels with the exports.
object FeedOutOfUnread {
    const val KEY = "OUT_OF_UNREAD"

    // JSONObject.toString() writes the pair without spaces, so SQL can test for it.
    private const val LIKE = "'%\"$KEY\":true%'"

    // The ids of the feeds kept out: those switched themselves, and those of a group switched.
    private val OUT_FEED_IDS: String =
        "SELECT " + FeedColumns._ID + " FROM " + FeedColumns.TABLE_NAME + " WHERE " + FeedColumns.OPTIONS + " LIKE " + LIKE +
        " OR " + FeedColumns.GROUP_ID + " IN (SELECT " + FeedColumns._ID + " FROM " + FeedColumns.TABLE_NAME +
        " WHERE " + FeedColumns.OPTIONS + " LIKE " + LIKE + ")"

    // A condition on the entries table: the article's feed is not kept out.
    @JvmField
    val WHERE_IN_UNREAD_AND_ALL: String = "(" + EntryColumns.FEED_ID + " NOT IN (" + OUT_FEED_IDS + "))"

    @JvmStatic
    fun isOn(optionsJson: String?): Boolean {
        if (optionsJson.isNullOrEmpty())
            return false
        return try {
            JSONObject(optionsJson).optBoolean(KEY, false)
        } catch (e: Exception) {
            false
        }
    }

    @JvmStatic
    fun isOn(feedOrGroupId: Long): Boolean = isOn(readOptions(feedOrGroupId))

    // For a group (a feed's switch is written by the feed editor with the rest of its options).
    // Keeps whatever else the row's options hold.
    @JvmStatic
    fun set(groupId: Long, on: Boolean) {
        val json = try {
            JSONObject(readOptions(groupId) ?: "{}")
        } catch (e: Exception) {
            JSONObject()
        }
        json.put(KEY, on)
        val values = ContentValues()
        values.put(FeedColumns.OPTIONS, json.toString())
        MainApplication.getContext().contentResolver.update(FeedColumns.CONTENT_URI(groupId), values, null, null)
    }

    private fun readOptions(id: Long): String? =
        MainApplication.getContext().contentResolver.query(
            FeedColumns.CONTENT_URI(id), arrayOf(FeedColumns.OPTIONS), null, null, null
        )?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null }
}
