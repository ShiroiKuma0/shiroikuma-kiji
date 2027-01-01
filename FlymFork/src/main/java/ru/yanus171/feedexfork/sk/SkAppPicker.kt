/*
 * 白い熊: the list of the installed apps, for choosing the icon of one — by name, with the search field
 * (every word in the name or the app ID; found / all; ✕) and 族, which leaves the sister apps only. The
 * names are read in the background, and so is each icon, when its row comes into view. Ported from
 * 書類管理's skui/SkAppPicker.kt.
 */
package ru.yanus171.feedexfork.sk

import android.app.Activity
import android.app.AlertDialog
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.yanus171.feedexfork.R
import ru.yanus171.feedexfork.sk.file.SkTags
import ru.yanus171.feedexfork.sk.file.skText
import ru.yanus171.feedexfork.sk.filter.FilterHead
import ru.yanus171.feedexfork.sk.filter.FilterModel
import ru.yanus171.feedexfork.sk.filter.FilterStyle
import ru.yanus171.feedexfork.sk.filter.GlowFrame
import ru.yanus171.feedexfork.utils.Theme
import java.text.Collator
import java.util.concurrent.Executors
import kotlin.concurrent.thread

internal class SkAppPicker(private val activity: Activity, private val onPicked: (icon: Drawable) -> Unit) {
    private class App(val info: ApplicationInfo, val name: String, val isSister: Boolean) {
        val words = SkTags.fold("$name\n${info.packageName}")
        var icon: Drawable? = null
    }

    private fun dp(value: Number) = SkUi.dp(activity, value.toFloat())

    private val packages = activity.packageManager
    private val iconReader = Executors.newSingleThreadExecutor()
    private var apps: List<App>? = null
    private var shown: List<App> = emptyList()
    private var isSisterOnly = false

    // Only its search line is shown: there are no groups of filters here, 族 stands alone below it.
    private val head = FilterHead(activity, "app_picker")
    private val sister = TextView(activity)
    private val adapter = Adapter()
    private val list = RecyclerView(activity)
    private val dialog: AlertDialog

    init {
        head.setFiltersShown(false)
        head.useOwnField(R.string.sk_app_picker_hint).setTag(R.id.sk_styled, true)
        head.setListener(object : FilterHead.Listener {
            override fun onQuery(text: String) = refresh()
            override fun onClearAll() {}
        })
        setUpSister()
        // As high as the window lets it be: it does not jump while the list grows shorter.
        val content = object : LinearLayout(activity) {
            override fun onMeasure(w: Int, h: Int) = super.onMeasure(w,
                if (MeasureSpec.getMode(h) == MeasureSpec.AT_MOST) MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(h), MeasureSpec.EXACTLY) else h)
        }
        content.orientation = LinearLayout.VERTICAL
        content.setPadding(dp(6), dp(4), dp(6), dp(4))
        // The field is not to open the keyboard by itself.
        content.isFocusableInTouchMode = true
        content.addView(head, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        content.addView(sister)
        content.addView(list, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f).apply {
            leftMargin = dp(10)
            rightMargin = dp(10)
        })
        // The same threshold as in the share panel.
        list.layoutManager = GridLayoutManager(activity, if (activity.resources.configuration.screenWidthDp >= 600) 2 else 1)
        list.adapter = adapter
        dialog = Theme.CreateDialog(activity)
            .setTitle(R.string.sk_app_picker_title)
            .setIcon(SkUi.icon(activity, R.drawable.sk_glyph_android, SkRoles.get(SkRole.DLG_TITLE)))
            .setView(content)
            .setNegativeButton(android.R.string.cancel, null)
            .setOnDismissListener { iconReader.shutdownNow() }
            .show()
        Theme.TintDialog(dialog)
        // Two columns need the width of the share panel.
        if (activity.resources.configuration.screenWidthDp >= 600)
            Theme.SetDialogWidth(dialog, 620)
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN)
        refresh()
        load()
    }

    private fun setUpSister() {
        val side = Math.round(FilterStyle.px(activity, FilterStyle.ROUND_BUTTON) + 2 * FilterStyle.px(activity, FilterStyle.GLOW))
        sister.layoutParams = LinearLayout.LayoutParams(side, side).apply { leftMargin = dp(10) }
        sister.text = "族"
        sister.setTextSize(TypedValue.COMPLEX_UNIT_PX, FilterStyle.px(activity, FilterStyle.CHIP_TEXT) * 1.15f)
        sister.gravity = Gravity.CENTER
        sister.setTextColor(FilterStyle.color(activity, FilterStyle.BASE))
        sister.contentDescription = activity.getString(R.string.sk_fl_sister_apps)
        sister.setOnClickListener {
            isSisterOnly = !isSisterOnly
            refresh()
        }
        // Held, it says what it does, as every filter.
        sister.setOnLongClickListener {
            Theme.TintDialog(Theme.CreateDialog(activity).setTitle(R.string.sk_fl_sister_apps).setMessage(R.string.sk_fl_sister_help)
                .setPositiveButton(R.string.sk_fl_close_btn, null).show())
            true
        }
    }

    private fun load() {
        thread(name = "sk-app-picker") {
            val collator = Collator.getInstance()
            val loaded = try {
                packages.getInstalledApplications(PackageManager.GET_META_DATA)
            } catch (e: Exception) {
                emptyList<ApplicationInfo>()
            }.map { App(it, it.loadLabel(packages).toString(), isSister(it)) }
                .sortedWith { a, b -> collator.compare(a.name, b.name) }
            activity.runOnUiThread {
                if (dialog.isShowing) {
                    apps = loaded
                    refresh()
                }
            }
        }
    }

    @Suppress("NotifyDataSetChanged")
    private fun refresh() {
        val words = SkTags.fold(head.ownField?.text.toString()).split(' ', '\u3000').filter { it.isNotEmpty() }
        val all = apps
        shown = all.orEmpty().filter { app -> (!isSisterOnly || app.isSister) && words.all { it in app.words } }
        adapter.notifyDataSetChanged()
        list.scrollToPosition(0)
        head.setModel(FilterModel().apply {
            if (all != null) {
                found = shown.size
                total = all.size
            }
            queryOn = words.isNotEmpty()
        })
        val ink = FilterStyle.color(activity, FilterStyle.BASE)
        val glow = FilterStyle.px(activity, FilterStyle.GLOW)
        val thick = FilterStyle.px(activity, FilterStyle.FRAME_ON)
        val width = if (isSisterOnly) thick else FilterStyle.px(activity, FilterStyle.FRAME_OFF)
        sister.typeface = if (isSisterOnly) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        sister.background = GlowFrame(ink, width, -1f, glow + (thick - width) / 2f, if (isSisterOnly) glow else 0f,
            FilterStyle.glowOf(activity, ink), null, false)
        sister.isSelected = isSisterOnly
    }

    private fun pick(app: App) {
        val icon = app.icon ?: app.info.loadIcon(packages)
        dialog.dismiss()
        onPicked(icon)
    }

    private class Holder(val row: LinearLayout, val icon: ImageView, val name: TextView) : RecyclerView.ViewHolder(row) {
        @Volatile var app: App? = null
    }

    private inner class Adapter : RecyclerView.Adapter<Holder>() {
        override fun getItemCount(): Int = shown.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val icon = ImageView(activity)
            val name = skText(activity, 16f, SkRole.MENU_LABEL)
            name.setSingleLine()
            name.ellipsize = TextUtils.TruncateAt.END
            val row = LinearLayout(activity)
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPaddingRelative(dp(12), dp(7), dp(14), dp(7))
            row.background = SkUi.pill(activity, SkRoles.get(SkRole.MENU_FRAME), false)
            row.addView(icon, LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(10) })
            row.addView(name, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            row.layoutParams = RecyclerView.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) }
            return Holder(row, icon, name)
        }

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val app = shown[position]
            holder.app = app
            holder.name.text = app.name
            holder.icon.setImageDrawable(app.icon)
            holder.row.setOnClickListener { pick(app) }
            if (app.icon == null && !iconReader.isShutdown)
                iconReader.execute {
                    // Scrolled past in the meantime: not worth reading now.
                    if (holder.app === app) {
                        val icon = app.info.loadIcon(packages)
                        activity.runOnUiThread {
                            app.icon = icon
                            if (holder.app === app)
                                holder.icon.setImageDrawable(icon)
                        }
                    }
                }
        }
    }

    private companion object {
        /** Our apps by their app ID, and those that declare the contract for their data. */
        fun isSister(info: ApplicationInfo): Boolean =
            info.packageName.startsWith("shiroikuma.") || info.metaData?.containsKey("shiroikuma.automation.contract") == true
    }
}
