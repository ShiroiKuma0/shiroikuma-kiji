package ru.yanus171.feedexfork.utils

import org.json.JSONObject

// 白い熊: a feed can be set inactive — kept with its settings and articles, shown dimmed in the
// Feeds screen, and skipped by every refresh that covers more than this one feed (refresh all,
// refresh a group, the automatic refresh). The switch lives in the feed's OPTIONS JSON, so it
// travels with the OPML and state exports and needs no database change.
object FeedInactive {
    const val KEY = "INACTIVE"

    // How far an inactive feed's row is dimmed, in the Feeds screen and in the drawer.
    const val DIM_ALPHA = 0.45f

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
}
