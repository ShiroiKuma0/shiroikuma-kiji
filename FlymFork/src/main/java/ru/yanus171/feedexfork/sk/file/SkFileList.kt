/*
 * 白い熊: the list of the file dialog — its entries in five looks, the thin lines between them, and the
 * scroll grip. Ported from 白い熊 書類管理 (SkFileDialogList). The measures are 白い熊's ("make it tight") and
 * the same in every sister app; none is made larger without asking.
 */
package ru.yanus171.feedexfork.sk.file

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.format.Formatter
import android.text.style.ForegroundColorSpan
import android.util.LruCache
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.core.widget.TextViewCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import ru.yanus171.feedexfork.R
import ru.yanus171.feedexfork.sk.SkRole
import ru.yanus171.feedexfork.sk.SkRoles
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@RequiresApi(26)
@SuppressLint("NotifyDataSetChanged")
internal class SkFileAdapter(private val form: SkFileForm, private val endings: Set<String>, private val listener: Listener) :
    RecyclerView.Adapter<SkFileAdapter.Holder>() {

    interface Listener {
        fun onDirectory(directory: File)
        fun onFile(item: SkFileItem)
    }

    class Holder(place: View, val inner: LinearLayout, val markDp: Float, val name: TextView, val icon: ImageView,
                 val description: TextView?, val picture: Picture?) : RecyclerView.ViewHolder(place)

    /** The small picture over the icon of the kind, which it covers once it is there. */
    @SuppressLint("ViewConstructor")
    class Picture(context: Context, private val icon: ImageView?) : ImageView(context) {
        var shown: String? = null

        override fun setImageDrawable(drawable: Drawable?) {
            super.setImageDrawable(drawable)
            icon?.visibility = if (drawable == null) VISIBLE else INVISIBLE
        }
    }

    private var rows: List<SkFileRow> = emptyList()
    private var marked: Set<String> = emptySet()
    private val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)

    var look = SkFileLook.COLUMNS
        set(value) {
            if (field != value) {
                field = value
                notifyDataSetChanged()
            }
        }

    /** A panel of 560 dp and more: the compact look has room for the date too. */
    var isWide = false
        set(value) {
            if (field != value) {
                field = value
                notifyDataSetChanged()
            }
        }

    fun submit(rows: List<SkFileRow>) {
        this.rows = rows
        notifyDataSetChanged()
    }

    fun setMarked(paths: Set<String>) {
        val before = marked
        marked = paths.toSet()
        rows.forEachIndexed { i, row ->
            val path = row.item?.file?.path
            if (path != null && (path in before) != (path in marked))
                notifyItemChanged(i, MARK)
        }
    }

    fun isTakable(item: SkFileItem): Boolean = form == SkFileForm.OPEN && !item.isDirectory &&
        (endings.isEmpty() || item.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in endings)

    fun takable(): List<SkFileItem> = rows.mapNotNull { it.item }.filter { isTakable(it) }

    fun isHeading(position: Int): Boolean = rows.getOrNull(position)?.let { it.item == null } ?: false

    override fun getItemCount(): Int = rows.size

    override fun getItemViewType(position: Int): Int = if (isHeading(position)) HEADING else when (look) {
        SkFileLook.COLUMNS, SkFileLook.ONE_COLUMN -> ROW
        SkFileLook.COMPACT -> COMPACT
        SkFileLook.TILES -> TILE
        SkFileLook.LARGE_TILES -> LARGE_TILE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder = when (viewType) {
        COMPACT, HEADING -> compact(parent.context, viewType == HEADING)
        TILE, LARGE_TILE -> tile(parent.context, viewType == LARGE_TILE)
        else -> row(parent.context)
    }

    // The place of an entry, with the entry in it: as high as the highest of its line, which the grid sees
    // to. The mark and the touch cover the entry, the line below the whole place.
    private fun holder(c: Context, inner: LinearLayout, sideDp: Float, aboveDp: Float, markDp: Float, name: TextView,
                       icon: ImageView, description: TextView?, picture: Picture?): Holder {
        val place = FrameLayout(c)
        place.layoutParams = RecyclerView.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
        place.addView(inner, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT).apply {
            setMargins(c.px(sideDp), c.px(aboveDp), c.px(sideDp), c.px(aboveDp))
        })
        return Holder(place, inner, markDp, name, icon, description, picture)
    }

    private fun row(c: Context): Holder {
        val icon = ImageView(c)
        val name = text(c, 16f, 19f, 2)
        val description = text(c, 13f, 15f, 1)
        val inner = LinearLayout(c).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = c.px(40f)
            setPadding(c.px(10f), c.px(3f), c.px(10f), c.px(3f))
            addView(icon, LinearLayout.LayoutParams(c.px(24f), c.px(24f)))
            addView(LinearLayout(c).apply {
                orientation = LinearLayout.VERTICAL
                addView(name)
                addView(description)
            }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = c.px(12f) })
        }
        return holder(c, inner, 4f, 0f, 3f, name, icon, description, null)
    }

    // One line; also the heading of a group, which is a little higher and bold.
    private fun compact(c: Context, heading: Boolean): Holder {
        val icon = ImageView(c)
        val name = if (heading) text(c, 15f, 19f, 2) else text(c, 14f, 17f, 1)
        if (heading)
            name.typeface = Typeface.DEFAULT_BOLD
        else {
            name.isSingleLine = true
            name.ellipsize = TextUtils.TruncateAt.MIDDLE
        }
        val description = text(c, 12f, 16f, 1)
        val inner = LinearLayout(c).apply {
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = c.px(if (heading) 32f else 19f)
            val side = c.px(if (heading) 10f else 8f)
            val above = c.px(if (heading) 4f else 1f)
            setPadding(side, above, side, above)
            val s = c.px(if (heading) 20f else 16f)
            addView(icon, LinearLayout.LayoutParams(s, s))
            addView(name, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = c.px(8f) })
            addView(description, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginStart = c.px(10f) })
        }
        return holder(c, inner, 4f, 0f, 2f, name, icon, description, null)
    }

    private fun tile(c: Context, large: Boolean): Holder {
        val icon = ImageView(c)
        icon.scaleType = ImageView.ScaleType.FIT_CENTER
        val picture = Picture(c, icon)
        val ratio = if (large) 4f / 3f else 5f / 4f
        val box = object : FrameLayout(c) {
            override fun onMeasure(w: Int, h: Int) = super.onMeasure(w,
                MeasureSpec.makeMeasureSpec(Math.round(MeasureSpec.getSize(w) / ratio), MeasureSpec.EXACTLY))
        }
        box.clipToOutline = true
        box.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(v: View, outline: Outline) = outline.setRoundRect(0, 0, v.width, v.height, c.px(8f).toFloat())
        }
        box.addView(icon, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        box.addView(picture, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        val name = text(c, 13f, 15f, 2).apply { gravity = Gravity.CENTER_HORIZONTAL }
        val description = if (large) text(c, 12f, 14f, 1).apply { gravity = Gravity.CENTER_HORIZONTAL } else null
        val inner = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(c.px(4f), c.px(4f), c.px(4f), c.px(2f))
            addView(box, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            addView(name, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = c.px(1f) })
            description?.let { addView(it, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)) }
        }
        return holder(c, inner, 1f, 1f, 3f, name, icon, description, picture)
    }

    private fun text(c: Context, sp: Float, lineSp: Float, lines: Int): TextView = TextView(c).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        includeFontPadding = false
        if (Build.VERSION.SDK_INT >= 28)
            isFallbackLineSpacing = false   // another script in the name does not make the line higher
        maxLines = lines
        ellipsize = TextUtils.TruncateAt.END
        TextViewCompat.setLineHeight(this, Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, lineSp, resources.displayMetrics)))
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = onBindViewHolder(holder, position, mutableListOf())

    override fun onBindViewHolder(holder: Holder, position: Int, payloads: MutableList<Any>) {
        val row = rows[position]
        val item = row.item
        if (item == null) {
            bindHeading(holder, row)
            return
        }
        val isMarked = item.file.path in marked
        holder.inner.foreground = touch(holder.inner.context, holder.markDp, isMarked)
        holder.inner.isSelected = isMarked
        if (payloads.isNotEmpty())
            return
        val bright = item.isDirectory || isTakable(item)
        val ink = skColor(if (bright) SkRole.FILE_TEXT else SkRole.FILE_FILE_TEXT)
        holder.name.text = item.name
        holder.name.setTextColor(ink)
        holder.icon.setImageResource(item.kind.icon)
        holder.icon.imageTintList = ColorStateList.valueOf(if (item.isDirectory) skColor(SkRole.FILE_ICON_DIRECTORY) else ink)
        holder.description?.apply {
            text = describe(context, item, holder.itemViewType)
            isVisible = text.isNotEmpty()
            setTextColor(skColor(SkRole.FILE_INFO))
        }
        bindPicture(holder, item, bright)
        // When saving, a file that is there stands back and yet answers: a tap takes its name.
        val answers = bright || form == SkFileForm.SAVE
        holder.inner.isEnabled = answers
        holder.inner.setOnClickListener(if (!answers) null else View.OnClickListener {
            if (item.isDirectory) listener.onDirectory(item.file) else listener.onFile(item)
        })
        holder.inner.isClickable = answers
    }

    private fun bindHeading(holder: Holder, row: SkFileRow) {
        holder.icon.setImageResource(R.drawable.sk_fd_directory)
        holder.icon.imageTintList = ColorStateList.valueOf(skColor(SkRole.FILE_ICON_DIRECTORY))
        val text = SpannableStringBuilder(row.label)
        val start = text.length
        text.append("  ").append(row.count.toString())
        text.setSpan(ForegroundColorSpan(skColor(SkRole.FILE_INFO)), start, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        holder.name.text = text
        holder.name.setTextColor(skColor(SkRole.FILE_TEXT))
        holder.description?.isVisible = false
        holder.inner.foreground = touch(holder.inner.context, holder.markDp, false)
        holder.inner.setOnClickListener { listener.onDirectory(row.directory!!) }
    }

    private fun describe(c: Context, item: SkFileItem, viewType: Int): String {
        val size = if (item.isDirectory) null else Formatter.formatFileSize(c, item.size)
        fun date() = stamp.format(Date(item.modified))
        return when (viewType) {
            COMPACT -> if (isWide) listOfNotNull(date(), size).joinToString(" · ") else size.orEmpty()
            LARGE_TILE -> size ?: date()
            else -> listOfNotNull(date(), size).joinToString(" · ")
        }
    }

    // A picture or a video as it looks, a package by its icon, all else the icon of its kind.
    private fun bindPicture(holder: Holder, item: SkFileItem, bright: Boolean) {
        val picture = holder.picture ?: return
        // An icon is drawn with a margin inside its square; it is enlarged by just that margin.
        val scale = if (item.isDirectory) 1.5f else 1.2f
        holder.icon.scaleX = scale
        holder.icon.scaleY = scale
        Glide.with(picture).clear(picture)
        picture.setImageDrawable(null)
        picture.shown = item.file.path
        picture.alpha = if (bright) 1f else 0.45f
        when (item.kind) {
            SkFileKind.PICTURE, SkFileKind.VIDEO -> {
                picture.scaleType = ImageView.ScaleType.CENTER_CROP
                Glide.with(picture).load(item.file).diskCacheStrategy(DiskCacheStrategy.NONE).centerCrop().into(picture)
            }
            SkFileKind.PACKAGE -> {
                picture.scaleType = ImageView.ScaleType.FIT_CENTER
                packageIcon(picture, item.file.path)
            }
            else -> { }
        }
    }

    private fun packageIcon(picture: Picture, path: String) {
        icons.get(path)?.let {
            picture.setImageDrawable(it)
            return
        }
        val packages = picture.context.applicationContext.packageManager
        reader.execute {
            val icon = try {
                packages.getPackageArchiveInfo(path, 0)?.applicationInfo?.run {
                    sourceDir = path
                    publicSourceDir = path
                    loadIcon(packages)
                }
            } catch (e: Throwable) {
                null
            }
            if (icon != null) {
                icons.put(path, icon)
                main.post { if (picture.shown == path) picture.setImageDrawable(icon) }
            }
        }
    }

    // The touch feedback, and over it the frame of a marked file.
    private fun touch(c: Context, markDp: Float, isMarked: Boolean): Drawable {
        fun shape(ground: Int) = GradientDrawable().apply {
            cornerRadius = c.px(12f).toFloat()
            setColor(ground)
        }
        val ripple = RippleDrawable(ColorStateList.valueOf(SkRoles.ripple(skColor(SkRole.FILE_MARK))), null, shape(Color.WHITE))
        if (!isMarked)
            return ripple
        return LayerDrawable(arrayOf(ripple, shape(Color.TRANSPARENT).apply { setStroke(c.px(markDp), skColor(SkRole.FILE_MARK)) }))
    }

    companion object {
        private const val ROW = 0
        private const val COMPACT = 1
        private const val TILE = 2
        private const val LARGE_TILE = 3
        private const val HEADING = 4
        private val MARK = Any()
        private val icons = LruCache<String, Drawable>(120)
        private val reader = Executors.newSingleThreadExecutor()
        private val main = Handler(Looper.getMainLooper())
    }
}

/** The thin line under each entry and between two columns; the tiles have none, their headings do. */
@RequiresApi(26)
internal class SkFileLines : RecyclerView.ItemDecoration() {
    private val paint = Paint()

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val adapter = parent.adapter as SkFileAdapter
        val spans = (parent.layoutManager as GridLayoutManager).spanCount
        val thick = max(1f, parent.resources.displayMetrics.density)
        paint.color = skColor(SkRole.FILE_ROW_LINE)
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val position = parent.getChildAdapterPosition(child)
            if (adapter.look.isTiles && !(position >= 0 && adapter.isHeading(position)))
                continue
            val right = child.right.toFloat()
            val bottom = child.bottom.toFloat()
            canvas.drawRect(child.left.toFloat(), bottom - thick, right, bottom, paint)
            val at = child.layoutParams as GridLayoutManager.LayoutParams
            if (at.spanIndex + at.spanSize < spans)
                canvas.drawRect(right - thick, child.top.toFloat(), right, bottom, paint)
        }
    }
}

/**
 * The scroll grip over the right edge of the list: a grip on a thin line. Only the grip is
 * dragged, every other touch goes through to the list. Nothing is drawn where everything fits.
 */
@SuppressLint("ViewConstructor")
internal class SkFileGrip(context: Context, private val list: RecyclerView) : View(context) {
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val box = RectF()

    private var hasGrip = false
    private var gripHeight = 0f
    private var gripTop = 0f
    private var isDown = false
    private var isHeld = false
    private var downY = 0f
    private var heldAt = 0f
    private var heldPart = 0f

    init {
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                invalidate()
            }
        })
        list.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> invalidate() }
    }

    private fun px(value: Float): Float = value * density

    private fun measureGrip() {
        val more = list.computeVerticalScrollRange() - list.computeVerticalScrollExtent()
        hasGrip = isHeld || (more > 0 && (list.canScrollVertically(1) || list.canScrollVertically(-1)))
        gripHeight = min(px(72f), height / 3f)
        val part = when {
            isHeld -> heldPart
            more <= 0 -> 0f
            !list.canScrollVertically(1) -> 1f
            else -> (list.computeVerticalScrollOffset() / more.toFloat()).coerceIn(0f, 1f)
        }
        gripTop = part * (height - gripHeight)
    }

    override fun onDraw(canvas: Canvas) {
        measureGrip()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects = if (hasGrip) {
                listOf(
                    Rect(
                        (width - px(20f)).toInt(), (gripTop - px(10f)).toInt(), width,
                        (gripTop + gripHeight + px(10f)).toInt()
                    )
                )
            } else {
                emptyList()
            }
        }
        if (!hasGrip) {
            return
        }
        val right = width - px(2f)
        val middle = right - px(3f)
        paint.color = skColor(SkRole.FILE_DIVIDER)
        canvas.drawRect(
            middle - px(0.625f), 0f, middle + px(0.625f), height.toFloat(), paint
        )
        val wide = px(if (isHeld) 8f else 6f)
        paint.color = skColor(SkRole.FILE_GRIP)
        box.set(right - wide, gripTop, right, gripTop + gripHeight)
        canvas.drawRoundRect(box, wide / 2, wide / 2, paint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                measureGrip()
                if (!hasGrip || event.x < width - px(20f) || event.y < gripTop - px(10f) ||
                    event.y > gripTop + gripHeight + px(10f)) {
                    return false
                }
                isDown = true
                downY = event.y
                parent?.requestDisallowInterceptTouchEvent(true)
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isDown) {
                    return false
                }
                if (!isHeld) {
                    if (abs(event.y - downY) < px(4f)) {
                        return true
                    }
                    measureGrip()
                    // From here on, so that the grip does not jump.
                    heldAt = event.y - gripTop
                    isHeld = true
                }
                heldPart = ((event.y - heldAt) / max(1f, height - gripHeight)).coerceIn(0f, 1f)
                scrollToPart(heldPart)
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDown = false
                isHeld = false
                invalidate()
            }
        }
        return true
    }

    private fun scrollToPart(part: Float) {
        val manager = list.layoutManager as GridLayoutManager
        val total = list.adapter?.itemCount ?: 0
        val shown = manager.findLastVisibleItemPosition() - manager.findFirstVisibleItemPosition()
        val more = total - max(0, shown)
        if (more <= 0) {
            return
        }
        list.stopScroll()
        if (part >= 1f) {
            list.scrollToPosition(total - 1)
        } else {
            manager.scrollToPositionWithOffset(Math.round(part * more), 0)
        }
    }
}
