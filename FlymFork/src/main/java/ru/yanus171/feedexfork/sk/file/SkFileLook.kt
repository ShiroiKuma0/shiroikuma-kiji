/* 白い熊: the small drawing helpers of the file dialog; every colour is a role. */
package ru.yanus171.feedexfork.sk.file

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import androidx.annotation.DrawableRes
import ru.yanus171.feedexfork.sk.SkRole
import ru.yanus171.feedexfork.sk.SkRoles
import ru.yanus171.feedexfork.sk.SkUi
import ru.yanus171.feedexfork.sk.filter.FlowLayout

internal fun skColor(role: SkRole): Int = SkRoles.get(role)

internal fun Context.px(dp: Float): Int = Math.round(dp * resources.displayMetrics.density)

internal var View.isVisible: Boolean
    get() = visibility == View.VISIBLE
    set(value) {
        val to = if (value) View.VISIBLE else View.GONE
        if (visibility != to)
            visibility = to
    }

/** An outlined pill, never filled: the frame thick and the words bold where it is the main one or in use. */
internal fun TextView.applySkPill(main: Boolean = false, text: Int = skColor(SkRole.BTN_TEXT), frame: Int = skColor(SkRole.BTN_FRAME)) {
    background = SkUi.pill(context, frame, main)
    setTextColor(text)
    typeface = if (main) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    gravity = Gravity.CENTER
    maxLines = 1
    setPadding(context.px(16f), context.px(9f), context.px(18f), context.px(9f))
}

/** The icon at the left of a label, as high as its line. */
internal fun TextView.applySkRowIcon(@DrawableRes icon: Int, color: Int, gapDp: Float = 8f) {
    val d = SkUi.icon(context, icon, color) ?: return
    val side = SkUi.iconSize(this)
    d.setBounds(0, 0, side, side)
    setCompoundDrawablesRelative(d, null, null, null)
    compoundDrawablePadding = context.px(gapDp)
}

internal fun skBox(context: Context, ground: Int, frame: Int, widthDp: Float, radiusDp: Float): Drawable =
    GradientDrawable().apply {
        cornerRadius = radiusDp * context.resources.displayMetrics.density
        setColor(ground)
        setStroke(maxOf(1, context.px(widthDp)), frame)
    }

internal fun skText(context: Context, sp: Float, role: SkRole, bold: Boolean = false): TextView =
    TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        setTextColor(skColor(role))
        if (bold)
            typeface = Typeface.DEFAULT_BOLD
    }

internal fun skFlow(context: Context, gap: Int): FlowLayout =
    FlowLayout(context).apply {
        setChildSpacing(gap)
        setLineSpacing(gap)
    }

private fun View.keyboard() = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager

internal fun EditText.showSoftInput() {
    keyboard().showSoftInput(this, 0)
}

internal fun EditText.hideSoftInput() {
    keyboard().hideSoftInputFromWindow(windowToken, 0)
}
