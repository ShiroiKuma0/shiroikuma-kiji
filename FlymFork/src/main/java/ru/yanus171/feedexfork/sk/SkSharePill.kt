/*
 * 白い熊: how a pill of the share panel looks — what it is by itself (SkSharePill) and what was changed on
 * it in its editor (SkShareLinks.Edit), put together. The panel, its menu and the editor's preview all draw
 * from here. Ported from 書類管理's skui/SkSharePill.kt; the glyph keys are the same in every app.
 *
 * A colour changes the glyph only, unless the frame and the text were switched on too. An app's own icon
 * and a picture are never tinted. The small icon of the app at the lower right
 * says where the item goes, wherever the pill does not show that icon itself.
 */
package ru.yanus171.feedexfork.sk

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import ru.yanus171.feedexfork.R

/** A pill as it is without any change. */
internal class SkSharePill(
    /** Under which its place in the order, its edits and whether it is hidden are kept. */
    val key: String,
    val name: String,
    /** The icon of the app behind it; null when the app is gone. */
    val appIcon: Drawable?,
    /** For a direct target only. */
    val link: SkShareLinks.Link?
) {
    fun shownName(edit: SkShareLinks.Edit?): String = edit?.name ?: name

    fun icon(context: Context, edit: SkShareLinks.Edit?): Drawable {
        val chosen = edit?.picture?.let { SkSharePicture.decode(context, it) }
        val glyph = edit?.icon
        val picture = if (chosen == null && glyph == null) picture(context) else null
        val base = when {
            chosen != null -> chosen
            glyph != null -> glyph(context, glyphRes(glyph), edit.color)
            picture != null -> picture
            else -> return ownIcon(context)   // the app's own already: nothing to add
        }
        return if (appIcon == null) base else SkShareIconDrawable(base, appIcon.fresh(), SkRoles.get(SkRole.DLG_GROUND))
    }

    /** The first icon the editor offers. */
    fun ownIcon(context: Context): Drawable = picture(context) ?: appIcon?.fresh() ?: glyph(context, R.drawable.ic_share, null)

    fun appIconOr(context: Context): Drawable = appIcon?.fresh() ?: glyph(context, R.drawable.ic_share, null)

    private fun picture(context: Context): Drawable? = link?.picture?.let { SkSharePicture.decode(context, it) }

    fun frameColor(edit: SkShareLinks.Edit?): Int = edit?.color?.takeIf { edit.colorsFrame } ?: SkRoles.get(SkRole.MENU_FRAME)

    fun textColor(edit: SkShareLinks.Edit?): Int = edit?.color?.takeIf { edit.colorsText } ?: SkRoles.get(SkRole.MENU_LABEL)

    companion object {
        /** The glyphs of the quick targets of 書類管理. The keys are kept, and never change. */
        val GLYPHS: List<Pair<String, Int>> = listOf(
            "folder" to R.drawable.sk_glyph_directory,
            "move" to R.drawable.sk_glyph_move,
            "send" to R.drawable.sk_glyph_send,
            "terminal" to R.drawable.sk_glyph_terminal,
            "movie" to R.drawable.sk_glyph_movie,
            "video" to R.drawable.sk_glyph_video,
            "image" to R.drawable.sk_glyph_image,
            "camera" to R.drawable.sk_glyph_camera,
            "audio" to R.drawable.sk_glyph_audio,
            "book" to R.drawable.sk_glyph_book,
            "document" to R.drawable.sk_glyph_document,
            "archive" to R.drawable.sk_glyph_archive,
            "android" to R.drawable.sk_glyph_android,
            "download" to R.drawable.sk_glyph_download,
            "cloud" to R.drawable.sk_glyph_cloud,
            "computer" to R.drawable.sk_glyph_computer,
            "sd" to R.drawable.sk_glyph_sd,
            "lock" to R.drawable.sk_glyph_lock,
            "home" to R.drawable.sk_glyph_home,
            "work" to R.drawable.sk_glyph_work,
            "star" to R.drawable.sk_glyph_star,
            "heart" to R.drawable.sk_glyph_heart,
            "bookmark" to R.drawable.sk_glyph_bookmark,
            "person" to R.drawable.sk_glyph_person,
            "bolt" to R.drawable.sk_glyph_bolt
        )

        /** The colours the editor offers: a choice of 白い熊's own, the same in every app. */
        val COLORS: IntArray = intArrayOf(
            0xFF3399FF.toInt(), 0xFFFFFF00.toInt(), 0xFF8C8C00.toInt(), 0xFFFF2222.toInt(), 0xFFFF8800.toInt(),
            0xFF33DD33.toInt(), 0xFF00DDEE.toInt(), 0xFFFFFFFF.toInt()
        )

        /** The colour of a glyph with "Own colours". */
        val glyphColor: Int get() = SkRoles.get(SkRole.MENU_LABEL)

        fun glyphRes(key: String): Int = GLYPHS.firstOrNull { it.first == key }?.second ?: R.drawable.sk_glyph_directory

        fun glyph(context: Context, res: Int, color: Int?): Drawable = SkUi.icon(context, res, color ?: glyphColor)

        // Each place an icon is drawn at sets its bounds.
        private fun Drawable.fresh(): Drawable = constantState?.newDrawable()?.mutate() ?: this
    }
}

/** An icon with the small icon of an app at its lower right, on a disc of the ground. */
internal class SkShareIconDrawable(private val base: Drawable, private val app: Drawable, ground: Int) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ground }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val size = minOf(b.width(), b.height())
        if (size <= 0)
            return
        // The icon a little smaller than the bounds, so that the small one can stand out of it.
        val iconSize = Math.round(size * 0.86f)
        base.setBounds(b.left, b.top, b.left + iconSize, b.top + iconSize)
        base.draw(canvas)
        val diameter = size * 0.54f
        val left = b.left + size - diameter
        val top = b.top + size - diameter
        canvas.drawCircle(left + diameter / 2, top + diameter / 2, diameter / 2, fill)
        val inset = diameter * 0.08f
        app.setBounds(Math.round(left + inset), Math.round(top + inset), Math.round(left + diameter - inset), Math.round(top + diameter - inset))
        app.draw(canvas)
    }

    override fun setAlpha(alpha: Int) {
        base.alpha = alpha
        app.alpha = alpha
        fill.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {}

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
