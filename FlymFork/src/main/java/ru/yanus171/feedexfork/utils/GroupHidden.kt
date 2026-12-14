package ru.yanus171.feedexfork.utils

import android.content.ContentValues
import org.json.JSONObject
import ru.yanus171.feedexfork.MainApplication
import ru.yanus171.feedexfork.provider.FeedData.FeedColumns

// 白い熊: a group can be hidden — it and its feeds leave the drawer, but stay in the Feeds screen
// (dimmed), keep their articles and go on being refreshed. Like FeedInactive, the switch is a key
// in the row's OPTIONS JSON, so it needs no database change and travels with the exports.
object GroupHidden {
    const val KEY = "HIDDEN"

    // JSONObject.toString() writes the pair without spaces, so the drawer's query can test for it.
    private const val LIKE = "'%\"$KEY\":true%'"

    // Appended to the drawer's WHERE: no hidden group, and no feed of a hidden group.
    @JvmField
    val WHERE_NOT_HIDDEN: String =
        " AND (" + FeedColumns.OPTIONS + " IS NULL OR " + FeedColumns.OPTIONS + " NOT LIKE " + LIKE + ")" +
        " AND (" + FeedColumns.GROUP_ID + " IS NULL OR " + FeedColumns.GROUP_ID + " NOT IN (SELECT " +
        FeedColumns._ID + " FROM " + FeedColumns.TABLE_NAME + " WHERE " + FeedColumns.OPTIONS + " LIKE " + LIKE + "))"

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
    fun isOn(groupId: Long): Boolean = isOn(readOptions(groupId))

    // Keeps whatever else the row's options hold.
    @JvmStatic
    fun set(groupId: Long, hidden: Boolean) {
        val json = try {
            JSONObject(readOptions(groupId) ?: "{}")
        } catch (e: Exception) {
            JSONObject()
        }
        json.put(KEY, hidden)
        val values = ContentValues()
        values.put(FeedColumns.OPTIONS, json.toString())
        MainApplication.getContext().contentResolver.update(FeedColumns.CONTENT_URI(groupId), values, null, null)
    }

    private fun readOptions(groupId: Long): String? =
        MainApplication.getContext().contentResolver.query(
            FeedColumns.CONTENT_URI(groupId), arrayOf(FeedColumns.OPTIONS), null, null, null
        )?.use { c -> if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null }
}
