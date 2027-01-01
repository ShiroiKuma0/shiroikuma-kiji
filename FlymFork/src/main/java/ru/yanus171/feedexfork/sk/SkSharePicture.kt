/*
 * 白い熊: the small pictures a share pill can wear — the icon of any app, or the middle square of a picture
 * of one's own. Both are drawn once into a PNG of 96 x 96 px and kept with the pill as Base64 text, so that
 * they stay when the app or the picture is gone, and travel in the export. Ported from 書類管理's
 * skui/SkSharePicture.kt; the platform's own ExifInterface does here.
 */
package ru.yanus171.feedexfork.sk

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import java.io.ByteArrayOutputStream

internal object SkSharePicture {
    private const val SIZE = 96

    private fun encode(bitmap: Bitmap): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun decode(context: Context, picture: String): Drawable? =
        try {
            val bytes = Base64.decode(picture, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { BitmapDrawable(context.resources, it) }
        } catch (e: IllegalArgumentException) {
            null
        }

    fun ofIcon(icon: Drawable): String {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        icon.setBounds(0, 0, SIZE, SIZE)
        icon.draw(Canvas(bitmap))
        return encode(bitmap)
    }

    /** Reads the file, so not on the main thread. Null when it is no picture we can read. */
    fun ofFile(context: Context, file: Uri): String? =
        try {
            fun open() = context.contentResolver.openInputStream(file)!!
            // The size first: a photo is never decoded whole for a small square.
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            open().use { BitmapFactory.decodeStream(it, null, options) }
            val shorter = minOf(options.outWidth, options.outHeight)
            if (shorter <= 0)
                null
            else {
                options.inJustDecodeBounds = false
                options.inSampleSize = 1
                while (shorter / (options.inSampleSize * 2) >= SIZE)
                    options.inSampleSize *= 2
                val turned = try {
                    if (Build.VERSION.SDK_INT >= 24)
                        open().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
                    else 1
                } catch (e: Exception) {
                    1
                }
                open().use { BitmapFactory.decodeStream(it, null, options) }?.let { encode(middleSquare(it, turned)) }
            }
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }

    // A camera says in the EXIF data which way up the picture is. The middle square is the same one
    // however it is turned.
    private fun middleSquare(source: Bitmap, orientation: Int): Bitmap {
        val scale = SIZE.toFloat() / minOf(source.width, source.height)
        val matrix = Matrix()
        matrix.postTranslate(-source.width / 2f, -source.height / 2f)
        matrix.postScale(scale, scale)
        if (orientation == ExifInterface.ORIENTATION_FLIP_HORIZONTAL || orientation == ExifInterface.ORIENTATION_FLIP_VERTICAL ||
            orientation == ExifInterface.ORIENTATION_TRANSPOSE || orientation == ExifInterface.ORIENTATION_TRANSVERSE)
            matrix.postScale(-1f, 1f)
        matrix.postRotate(when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180f
            ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSVERSE -> 90f
            ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSPOSE -> 270f
            else -> 0f
        })
        matrix.postTranslate(SIZE / 2f, SIZE / 2f)
        val square = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        Canvas(square).drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return square
    }
}
