/*
 * 白い熊: the colour picker of the share pill editor — at the top what is being coloured, as it will look,
 * then swatches, three sliders for red, green and blue with their values, and a hex field. All of them
 * follow each other. Ported from 書類管理's skui/SkColorPickerDialog.kt.
 */
package ru.yanus171.feedexfork.sk

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import ru.yanus171.feedexfork.R
import ru.yanus171.feedexfork.sk.file.skFlow
import ru.yanus171.feedexfork.sk.file.skText
import ru.yanus171.feedexfork.utils.Theme

internal class SkColorPicker(
    private val activity: Activity,
    initial: Int,
    title: Int,
    /** What is coloured, drawn in a colour. */
    private val previewOf: (color: Int) -> View,
    /** Null for the colours it has by itself. */
    private val onResult: (color: Int?) -> Unit
) {
    private fun dp(value: Number) = SkUi.dp(activity, value.toFloat())

    private var color = initial

    // While one control is being followed, the others do not answer.
    private var isFollowing = false

    private val preview = FrameLayout(activity)
    private val hex = EditText(activity)
    private val channels = listOf(Channel(R.string.red, 16), Channel(R.string.green, 8), Channel(R.string.blue, 0))

    init {
        val swatches = skFlow(activity, dp(12))
        for (each in SWATCHES)
            swatches.addView(View(activity).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(each)
                    setStroke(maxOf(1, dp(1)), SkRoles.get(SkRole.DIVIDER))
                }
                setOnClickListener { follow(each) }
            }, ViewGroup.LayoutParams(dp(40), dp(40)))
        hex.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        hex.hint = "#RRGGBB"
        hex.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                // Half a code is no colour yet: the last whole one stays.
                if (!isFollowing)
                    parse(s.toString())?.let { follow(it, true) }
            }
        })
        val controls = LinearLayout(activity)
        controls.orientation = LinearLayout.VERTICAL
        controls.setPadding(dp(20), dp(6), dp(20), 0)
        // The hex field is not to open the keyboard by itself.
        controls.isFocusableInTouchMode = true
        controls.addView(swatches, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        channels.forEach { controls.addView(it.row, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }
        controls.addView(hex, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        // The preview stays in sight when the controls scroll.
        val content = LinearLayout(activity)
        content.orientation = LinearLayout.VERTICAL
        preview.setPadding(dp(20), dp(10), dp(20), dp(4))
        content.addView(preview, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        content.addView(ScrollView(activity).apply { addView(controls) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        follow(initial)
        Theme.TintDialog(Theme.CreateDialog(activity)
            .setTitle(title)
            .setIcon(SkUi.icon(activity, R.drawable.ic_sk_palette, SkRoles.get(SkRole.DLG_TITLE)))
            .setView(content)
            .setPositiveButton(android.R.string.ok) { _, _ -> onResult(color) }
            .setNegativeButton(android.R.string.cancel, null)
            .setNeutralButton(R.string.sk_colour_default) { _, _ -> onResult(null) }
            .show())
    }

    private fun follow(to: Int, isTyped: Boolean = false) {
        color = to or 0xFF000000.toInt()
        isFollowing = true
        // Not under the hand that is typing.
        if (!isTyped) {
            hex.setText(String.format("#%06X", color and 0xFFFFFF))
            hex.setSelection(hex.length())
        }
        channels.forEach { it.show() }
        isFollowing = false
        preview.removeAllViews()
        preview.addView(previewOf(color), FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
    }

    private fun parse(typed: String): Int? =
        typed.trim().removePrefix("#").takeIf { it.length == 6 }?.toIntOrNull(16)

    /** One slider, from 0 to 255: the eight bits of the colour above the shift. */
    private inner class Channel(label: Int, private val shift: Int) {
        private val value = skText(activity, 14f, SkRole.DLG_TEXT).apply { gravity = Gravity.END }
        private val slider = SeekBar(activity).apply {
            max = 255
            contentDescription = activity.getString(label)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    if (!isFollowing)
                        follow((color and (0xFF shl shift).inv()) or (progress shl shift))
                }
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
        }
        val row = LinearLayout(activity).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
            addView(skText(activity, 14f, SkRole.DLG_TEXT).apply {
                setText(label)
                maxLines = 1
            }, LinearLayout.LayoutParams(dp(48), WRAP_CONTENT))
            addView(slider, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(value, LinearLayout.LayoutParams(dp(32), WRAP_CONTENT))
        }

        fun show() {
            val part = (color ushr shift) and 0xFF
            slider.progress = part
            value.text = part.toString()
        }
    }

    private companion object {
        val SWATCHES = longArrayOf(
            0xFF000000, 0xFFFFFFFF, 0xFFFFFF00, 0xFFFFEB3B, 0xFFF44336, 0xFFE91E63, 0xFF9C27B0, 0xFF673AB7,
            0xFF3F51B5, 0xFF2196F3, 0xFF03A9F4, 0xFF00BCD4, 0xFF009688, 0xFF4CAF50, 0xFF8BC34A, 0xFFCDDC39,
            0xFFFFC107, 0xFFFF9800, 0xFFFF5722, 0xFF795548, 0xFF9E9E9E, 0xFF607D8B
        ).map { it.toInt() }
    }
}
