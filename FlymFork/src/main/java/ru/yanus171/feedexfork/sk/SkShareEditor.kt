/*
 * 白い熊: the editor of a pill of the share panel — "Edit…" in the menu of a long press. The form was chosen
 * by 白い熊 on 2026-12-31 and is the same in every sister app (black-yellow-theme skill, "The editor of a
 * share pill"); ported from 書類管理's skui/SkShareEditor.kt.
 *
 * It opens by itself, on a target that is not saved yet, when the app that was asked for a destination says
 * that it is a protected one: Cancel then keeps nothing of it. Nothing is written before Save. "Reset" puts
 * the form back to how the pill is by itself.
 */
package ru.yanus171.feedexfork.sk

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import ru.yanus171.feedexfork.R
import ru.yanus171.feedexfork.sk.file.SkFileDialog
import ru.yanus171.feedexfork.sk.file.applySkPill
import ru.yanus171.feedexfork.sk.file.applySkRowIcon
import ru.yanus171.feedexfork.sk.file.isVisible
import ru.yanus171.feedexfork.sk.file.skBox
import ru.yanus171.feedexfork.sk.file.skFlow
import ru.yanus171.feedexfork.sk.file.skText
import ru.yanus171.feedexfork.utils.Theme
import ru.yanus171.feedexfork.utils.UiUtils
import ru.yanus171.feedexfork.view.MenuPills
import kotlin.concurrent.thread

internal class SkShareEditor(
    private val activity: ComponentActivity,
    private var pill: SkSharePill,
    /** A direct target that is not in the panel yet. */
    private val isNew: Boolean,
    isProtected: Boolean,
    private val onSaved: SavedListener
) {
    fun interface SavedListener { fun onSaved(link: SkShareLinks.Link?) }

    private fun dp(value: Number) = SkUi.dp(activity, value.toFloat())

    private val oldKey = pill.key
    private var icon: String? = null
    private var color: Int? = null

    // The icon of some app or a picture of one's own (SkSharePicture), in the place of the icon.
    private var picture: String? = null
    private var isAppIcon = false

    private val note = skText(activity, 14f, SkRole.DLG_CAUTION)
    private val preview = FrameLayout(activity)
    private val sendTo = FrameLayout(activity)
    private val nameEdit = EditText(activity)
    private val icons = skFlow(activity, dp(6))
    private val otherIcons = skFlow(activity, dp(8))
    private val colors = LinearLayout(activity)
    private val frameSwitch = CheckBox(activity)
    private val textSwitch = CheckBox(activity)
    private val frameRow = switchRow(frameSwitch, R.string.sk_share_color_frame)
    private val textRow = switchRow(textSwitch, R.string.sk_share_color_text)
    private val resetPill = TextView(activity)
    private val dialog: AlertDialog

    init {
        val edit = if (isNew) null else SkShareLinks.edits()[pill.key]
        icon = edit?.icon
        color = edit?.color
        picture = edit?.picture
        isAppIcon = edit?.isAppIcon ?: false

        note.setText(R.string.sk_share_protected)
        note.setPadding(dp(12), dp(8), dp(12), dp(8))
        note.background = box(SkRole.DLG_CAUTION, 1.25f)
        note.applySkRowIcon(R.drawable.sk_glyph_lock, SkRoles.get(SkRole.DLG_CAUTION))
        note.isVisible = isProtected

        nameEdit.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        nameEdit.setSingleLine()
        nameEdit.textSize = 17f
        nameEdit.setTextColor(SkRoles.get(SkRole.FIELD_TEXT))
        nameEdit.setHintTextColor(SkRoles.get(SkRole.TEXT_HINT))
        nameEdit.setPadding(dp(12), dp(9), dp(12), dp(9))
        nameEdit.background = box(SkRole.FIELD_FRAME, 1.25f)
        nameEdit.setOnFocusChangeListener { _, focused -> nameEdit.background = box(SkRole.FIELD_FRAME, if (focused) 2f else 1.25f) }
        // Dressed here, not by Theme.TintDialog.
        nameEdit.setTag(R.id.sk_styled, true)
        nameEdit.setText(pill.shownName(edit))
        nameEdit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) = refresh()
        })
        frameSwitch.isChecked = edit?.colorsFrame ?: false
        textSwitch.isChecked = edit?.colorsText ?: false
        frameSwitch.setOnCheckedChangeListener { _, _ -> refresh() }
        textSwitch.setOnCheckedChangeListener { _, _ -> refresh() }

        colors.gravity = Gravity.CENTER_VERTICAL
        val form = LinearLayout(activity)
        form.orientation = LinearLayout.VERTICAL
        form.setPadding(dp(20), dp(4), dp(20), dp(8))
        // The field is not to open the keyboard by itself.
        form.isFocusableInTouchMode = true
        form.addView(note, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        form.addView(preview)
        if (pill.link != null) {
            form.addView(caption(R.string.sk_share_send_to))
            form.addView(sendTo, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        }
        form.addView(caption(R.string.sk_share_name))
        form.addView(nameEdit, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        form.addView(caption(R.string.sk_share_icon))
        form.addView(icons, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        form.addView(otherIcons, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(8) })
        form.addView(caption(R.string.sk_share_color))
        form.addView(HorizontalScrollView(activity).apply {
            isHorizontalScrollBarEnabled = false
            addView(colors)
        })
        form.addView(frameRow)
        form.addView(textRow)
        // What does not fit scrolls, the foot stays.
        val content = LinearLayout(activity)
        content.orientation = LinearLayout.VERTICAL
        content.addView(ScrollView(activity).apply { addView(form) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        content.addView(buildFoot(), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        rebuildSendTo()
        rebuildIcons()
        rebuildColors()
        refresh()
        dialog = Theme.CreateDialog(activity)
            .setTitle(R.string.sk_share_editor_title)
            .setIcon(SkUi.icon(activity, R.drawable.sk_fd_edit, SkRoles.get(SkRole.DLG_TITLE)))
            .setView(content)
            .show()
        Theme.TintDialog(dialog)
    }

    // --- Parts ---

    private fun box(frame: SkRole, widthDp: Float): Drawable = skBox(activity, Color.TRANSPARENT, SkRoles.get(frame), widthDp, 14f)

    private fun caption(textRes: Int) = skText(activity, 13f, SkRole.DIM).apply {
        setText(textRes)
        setPadding(0, dp(12), 0, dp(4))
    }

    private fun switchRow(switch: CheckBox, textRes: Int): View {
        val row = LinearLayout(activity)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(4), 0, dp(4))
        // This id gives the bare switch, without room for a label (SkWidgets).
        switch.id = android.R.id.checkbox
        SkWidgets.style(switch)
        row.addView(switch)
        row.addView(skText(activity, 16f, SkRole.DLG_TEXT).apply {
            setText(textRes)
            setPaddingRelative(dp(12), 0, 0, 0)
        })
        row.setOnClickListener { if (switch.isEnabled) switch.toggle() }
        return row
    }

    private fun buildFoot(): View {
        resetPill.setText(R.string.sk_share_reset)
        val cancelPill = TextView(activity).apply { setText(android.R.string.cancel) }
        val savePill = TextView(activity).apply { setText(if (isNew) R.string.sk_share_editor_add else R.string.sk_fd_save) }
        for (each in listOf(resetPill, cancelPill, savePill)) {
            each.textSize = 14f
            each.applySkPill(each === savePill, SkRoles.get(SkRole.DLG_BTN_TEXT), SkRoles.get(SkRole.DLG_BTN_FRAME))
        }
        resetPill.setOnClickListener { reset() }
        cancelPill.setOnClickListener { dialog.dismiss() }
        savePill.setOnClickListener { save() }
        return Foot(activity, resetPill, cancelPill, savePill).apply { setPadding(dp(20), dp(8), dp(20), dp(16)) }
    }

    private fun rebuildSendTo() {
        val link = pill.link ?: return
        val row = LinearLayout(activity)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPaddingRelative(dp(12), dp(7), dp(14), dp(7))
        row.background = SkUi.pill(activity, SkRoles.get(SkRole.MENU_FRAME), false)
        row.addView(ImageView(activity).apply { setImageDrawable(pill.appIconOr(activity)) },
            LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(8) })
        row.addView(skText(activity, 15f, SkRole.MENU_LABEL).apply {
            text = link.name
            setSingleLine()
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(ImageView(activity).apply { setImageDrawable(MenuPills.chevron(activity, SkRoles.get(SkRole.MENU_LABEL))) })
        row.setOnClickListener { chooseDestination(link) }
        sendTo.removeAllViews()
        sendTo.addView(row, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun rebuildIcons() {
        icons.removeAllViews()
        for (key in listOf<String?>(null) + SkSharePill.GLYPHS.map { it.first }) {
            val isChosen = picture == null && key == icon
            icons.addView(ImageView(activity).apply {
                setImageDrawable(if (key == null) pill.ownIcon(activity) else SkSharePill.glyph(activity, SkSharePill.glyphRes(key), color))
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(9), dp(9), dp(9), dp(9))
                background = skBox(activity, Color.TRANSPARENT, SkRoles.get(if (isChosen) SkRole.ACCENT else SkRole.DIVIDER), if (isChosen) 3f else 1f, 10f)
                isSelected = isChosen
                setOnClickListener {
                    icon = key
                    picture = null
                    rebuildIcons()
                    rebuildColors()
                    refresh()
                }
            }, ViewGroup.LayoutParams(dp(44), dp(44)))
        }
        otherIcons.removeAllViews()
        otherIcons.addView(otherIcon(R.string.sk_share_app_icon, R.drawable.sk_glyph_android, isAppIcon) {
            SkAppPicker(activity) { takePicture(SkSharePicture.ofIcon(it), true) }
        })
        otherIcons.addView(otherIcon(R.string.sk_share_picture, R.drawable.sk_glyph_image, !isAppIcon) { choosePicture() })
    }

    // The one in use wears what was chosen.
    private fun otherIcon(textRes: Int, iconRes: Int, isItsKind: Boolean, onClick: () -> Unit): View {
        val chosen = if (isItsKind) picture?.let { SkSharePicture.decode(activity, it) } else null
        val ink = SkRoles.get(SkRole.MENU_LABEL)
        val row = LinearLayout(activity)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPaddingRelative(dp(12), dp(7), dp(14), dp(7))
        row.background = SkUi.pill(activity, SkRoles.get(if (chosen != null) SkRole.ACCENT else SkRole.MENU_FRAME), chosen != null)
        row.addView(ImageView(activity).apply { setImageDrawable(chosen ?: SkSharePill.glyph(activity, iconRes, ink)) },
            LinearLayout.LayoutParams(dp(22), dp(22)).apply { marginEnd = dp(8) })
        row.addView(skText(activity, 15f, SkRole.MENU_LABEL, chosen != null).apply { setText(textRes) })
        row.addView(ImageView(activity).apply { setImageDrawable(MenuPills.chevron(activity, ink)) })
        row.isSelected = chosen != null
        row.setOnClickListener { onClick() }
        return row
    }

    private fun takePicture(taken: String, isOfApp: Boolean) {
        picture = taken
        isAppIcon = isOfApp
        icon = null
        rebuildIcons()
        rebuildColors()
        refresh()
    }

    private fun choosePicture() {
        var launcher: ActivityResultLauncher<Intent>? = null
        launcher = activity.activityResultRegistry.register("sk_share_picture_" + System.nanoTime(), ActivityResultContracts.StartActivityForResult()) { result ->
            launcher?.unregister()
            val file = result.data?.data
            if (result.resultCode == Activity.RESULT_OK && file != null)
                thread(name = "sk-share-picture") {
                    val taken = SkSharePicture.ofFile(activity, file)
                    activity.runOnUiThread {
                        if (dialog.isShowing)
                            if (taken != null) takePicture(taken, false) else UiUtils.toast(R.string.sk_share_picture_unreadable)
                    }
                }
        }
        try {
            // Android's picker only without the access to all files.
            launcher.launch(if (SkFileDialog.canUse(activity))
                SkFileDialog.open(activity, R.string.sk_fd_what_share_icon, null, false, "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif")
            else Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"))
        } catch (e: ActivityNotFoundException) {
            launcher.unregister()
        }
    }

    private fun disc(fill: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fill)
        setStroke(maxOf(1, dp(1)), SkRoles.get(SkRole.DIVIDER))
    }

    // The chosen one has a ring around it with the ground between, so that yellow shows it too.
    private fun swatch(fill: Drawable, isChosen: Boolean): Drawable {
        if (!isChosen)
            return fill
        val ring = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setStroke(dp(3), SkRoles.get(SkRole.ACCENT))
        }
        return LayerDrawable(arrayOf(ring, InsetDrawable(fill, dp(5))))
    }

    private fun rebuildColors() {
        colors.removeAllViews()
        val own = color
        // First: the colours the icon has by itself; several, where it is an app's icon or a picture.
        val ownFill = if (icon != null) disc(SkSharePill.glyphColor) else GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(SkRoles.get(SkRole.MENU_BLOCK), SkRoles.get(SkRole.MENU_SHARE), SkRoles.get(SkRole.MENU_CONTACT), SkRoles.get(SkRole.MENU_MARK))
        ).apply {
            shape = GradientDrawable.OVAL
            setStroke(maxOf(1, dp(1)), SkRoles.get(SkRole.DIVIDER))
        }
        val first = LinearLayout(activity)
        first.gravity = Gravity.CENTER_VERTICAL
        first.setPaddingRelative(dp(4), dp(4), dp(12), dp(4))
        first.background = SkUi.pill(activity, SkRoles.get(if (own == null) SkRole.ACCENT else SkRole.MENU_FRAME), own == null)
        first.addView(View(activity).apply { background = ownFill }, LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(6) })
        first.addView(skText(activity, 14f, SkRole.DLG_TEXT, own == null).apply { setText(R.string.sk_share_own_colors) })
        first.setOnClickListener { pickColor(null) }
        colors.addView(first, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = dp(8) })
        for (each in SkSharePill.COLORS)
            colors.addView(View(activity).apply {
                background = swatch(disc(each), own == each)
                setOnClickListener { pickColor(each) }
            }, LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(6) })
        // Last: any other colour. It shows the one in use when that is none of the swatches.
        val other = own?.takeIf { it !in SkSharePill.COLORS }
        colors.addView(skText(activity, 16f, SkRole.DLG_TEXT).apply {
            text = "…"
            gravity = Gravity.CENTER
            background = swatch(disc(other ?: Color.TRANSPARENT), other != null)
            setOnClickListener { anyColor() }
        }, LinearLayout.LayoutParams(dp(34), dp(34)))
    }

    // With the pill itself as the preview.
    private fun anyColor() {
        SkColorPicker(activity, color ?: SkSharePill.glyphColor, R.string.sk_share_color, { pillView(edit(it)) }, { pickColor(it) })
    }

    private fun pickColor(value: Int?) {
        color = value
        rebuildColors()
        rebuildIcons()
        refresh()
    }

    // --- State ---

    /** What differs from the pill as it is by itself; null for nothing. */
    private fun edit(color: Int? = this.color): SkShareLinks.Edit? {
        val name = nameEdit.text.toString().trim().takeIf { it.isNotEmpty() && it != pill.name }
        if (name == null && icon == null && color == null && picture == null)
            return null
        return SkShareLinks.Edit(name, icon, color, color != null && frameSwitch.isChecked, color != null && textSwitch.isChecked, picture, isAppIcon)
    }

    private fun refresh() {
        val edit = edit()
        nameEdit.hint = pill.name
        resetPill.isVisible = edit != null
        for ((row, switch) in listOf(frameRow to frameSwitch, textRow to textSwitch)) {
            switch.isEnabled = color != null
            row.alpha = if (color != null) 1f else 0.38f
        }
        preview.removeAllViews()
        preview.addView(pillView(edit), FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { topMargin = dp(8) })
    }

    /** The pill as it looks with the edit. */
    private fun pillView(edit: SkShareLinks.Edit?): View {
        val shown = LinearLayout(activity)
        shown.gravity = Gravity.CENTER_VERTICAL
        shown.setPadding(dp(12), dp(7), dp(14), dp(7))
        shown.background = SkUi.pill(activity, pill.frameColor(edit), true)
        shown.addView(ImageView(activity).apply { setImageDrawable(pill.icon(activity, edit)) },
            LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(10) })
        shown.addView(TextView(activity).apply {
            text = pill.shownName(edit)
            textSize = 16f
            setSingleLine()
            ellipsize = TextUtils.TruncateAt.END
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(pill.textColor(edit))
        })
        return shown
    }

    private fun reset() {
        icon = null
        picture = null
        color = null
        frameSwitch.isChecked = false
        textSwitch.isChecked = false
        nameEdit.setText(pill.name)
        nameEdit.setSelection(nameEdit.length())
        rebuildIcons()
        rebuildColors()
        refresh()
    }

    private fun chooseDestination(link: SkShareLinks.Link) = SkShareLinks.pick(activity, link.app, link.destination) { newLink, isProtected ->
        if (newLink.key() != oldKey && SkShareLinks.all().any { it.key() == newLink.key() }) {
            UiUtils.toast(R.string.sk_share_link_exists)
            return@pick
        }
        // A name of one's own stays, the name of the old destination does not.
        val hadOwnName = edit()?.name != null
        newLink.form = link.form
        pill = SkSharePill(newLink.key(), newLink.name, pill.appIcon, newLink)
        if (!hadOwnName)
            nameEdit.setText(newLink.name)
        note.isVisible = isProtected
        rebuildSendTo()
        rebuildIcons()
        refresh()
    }

    private fun save() {
        val link = pill.link
        if (link == null)
            SkShareLinks.setEdit(pill.key, edit())
        else if (!SkShareLinks.save(if (isNew) null else oldKey, link, edit())) {
            UiUtils.toast(R.string.sk_share_link_exists)
            return
        }
        dialog.dismiss()
        onSaved.onSaved(link)
    }

    /** Reset at the left, the others at the right; Reset on a line of its own when too narrow. */
    @SuppressLint("ViewConstructor")
    private inner class Foot(context: Context, private val reset: View, private val cancel: View, private val save: View) : ViewGroup(context) {
        private val gap = dp(8)
        private var isStacked = false

        init {
            addView(reset)
            addView(cancel)
            addView(save)
        }

        override fun onMeasure(w: Int, h: Int) {
            val width = MeasureSpec.getSize(w)
            val inner = width - paddingLeft - paddingRight
            val free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            for (each in listOf(reset, cancel, save))
                each.measure(MeasureSpec.makeMeasureSpec(inner, MeasureSpec.AT_MOST), free)
            isStacked = reset.isVisible && reset.measuredWidth + cancel.measuredWidth + save.measuredWidth + 2 * gap > inner
            setMeasuredDimension(width, paddingTop + (if (isStacked) reset.measuredHeight + gap else 0) +
                maxOf(cancel.measuredHeight, save.measuredHeight) + paddingBottom)
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            fun place(view: View, x: Int, y: Int) {
                val left = if (layoutDirection == LAYOUT_DIRECTION_RTL) width - x - view.measuredWidth else x
                view.layout(left, y, left + view.measuredWidth, y + view.measuredHeight)
            }
            val y = paddingTop + if (isStacked) reset.measuredHeight + gap else 0
            if (reset.isVisible)
                place(reset, paddingLeft, paddingTop)
            val saveX = width - paddingRight - save.measuredWidth
            place(save, saveX, y)
            place(cancel, saveX - gap - cancel.measuredWidth, y)
        }
    }
}
