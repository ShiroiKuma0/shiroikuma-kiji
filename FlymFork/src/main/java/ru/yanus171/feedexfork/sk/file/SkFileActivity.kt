/*
 * 白い熊: the one file dialog — saving a file, opening one or several, choosing a directory — drawn by the
 * app itself, almost of page size. The form, every measure and every word are the same in all sister apps:
 * black-yellow-theme skill, "File dialog". Opened through SkFileDialog; the window is see-through, so the
 * app shows dimmed around the panel, and the answer comes like that of any picker, to onActivityResult.
 */
package ru.yanus171.feedexfork.sk.file

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.StatFs
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.text.format.Formatter
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.yanus171.feedexfork.R
import ru.yanus171.feedexfork.activity.BaseActivity
import ru.yanus171.feedexfork.sk.SkRole
import ru.yanus171.feedexfork.sk.SkRoles
import ru.yanus171.feedexfork.sk.SkUi
import ru.yanus171.feedexfork.sk.SkWidgets
import ru.yanus171.feedexfork.sk.filter.FilterHead
import ru.yanus171.feedexfork.sk.filter.FilterModel
import ru.yanus171.feedexfork.utils.Theme
import ru.yanus171.feedexfork.utils.UiUtils
import java.io.File
import java.util.concurrent.Executors

@RequiresApi(26)
class SkFileActivity : AppCompatActivity(), SkFileAdapter.Listener {
    private lateinit var form: SkFileForm
    private var several = false
    private lateinit var endings: Set<String>
    private lateinit var use: SkFileUse

    private lateinit var here: File
    private var listing: List<SkFileItem> = emptyList()
    private var isReadable = true
    private var isReading = true
    private var reading = 0
    private val marked = LinkedHashSet<String>()
    private val reader = Executors.newSingleThreadExecutor()

    private var session: SkFileSearch? = null
    private var searchId = -1
    private val chips = LinkedHashSet<String>()
    private var facets: SkSearchFacets? = null
    private var results: List<SkFileRow>? = null
    private var isRegex = false
    private val isSearching get() = session != null

    private lateinit var root: FrameLayout
    private lateinit var card: FrameLayout
    private lateinit var column: LinearLayout
    private lateinit var head: View
    private lateinit var headDivider: View
    private lateinit var tools: LinearLayout
    private lateinit var searchTool: ImageView
    private lateinit var orderTool: ImageView
    private lateinit var lookTool: ImageView
    private lateinit var hiddenTool: ImageView
    private lateinit var search: SkFileSearchView
    private lateinit var pathBox: LinearLayout
    private lateinit var steps: LinearLayout
    private lateinit var stepScroll: HorizontalScrollView
    private lateinit var storage: LinearLayout
    private lateinit var usedText: TextView
    private lateinit var freeText: TextView
    private lateinit var storageBar: StorageBar
    private lateinit var filters: FilterHead
    private lateinit var filterScroll: View
    private lateinit var listBox: LinearLayout
    private lateinit var countText: TextView
    private lateinit var headPill: TextView
    private lateinit var list: RecyclerView
    private lateinit var adapter: SkFileAdapter
    private lateinit var emptyText: TextView
    private var nameLabel: TextView? = null
    private var nameBox: LinearLayout? = null
    private var nameIcon: ImageView? = null
    private var nameEdit: EditText? = null
    private lateinit var mainPill: TextView
    private lateinit var menuLayer: FrameLayout
    private var menuUnder: View? = null
    private var infoPanel: View? = null
    private var isTagPanel = false

    override fun attachBaseContext(base: Context) = super.attachBaseContext(BaseActivity.InitLocale(base))

    private fun dp(v: Float): Int = px(v)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        form = SkFileForm.valueOf(intent.getStringExtra(SkFileDialog.FORM) ?: SkFileForm.OPEN.name)
        several = form == SkFileForm.OPEN && intent.getBooleanExtra(SkFileDialog.SEVERAL, false)
        endings = intent.getStringArrayExtra(SkFileDialog.ENDINGS).orEmpty().toSet()
        use = when {
            form == SkFileForm.SAVE -> SkFileUse.SAVE
            form == SkFileForm.DIRECTORY -> SkFileUse.DIRECTORY
            endings.isNotEmpty() && endings.all { e -> SkFileKind.of("x.$e").let { it == SkFileKind.PICTURE || it == SkFileKind.VIDEO } } -> SkFileUse.PICTURES
            else -> SkFileUse.OPEN
        }
        build()
        val name = state?.getString(NAME) ?: intent.getStringExtra(SkFileDialog.NAME)
        nameEdit?.setText(name.orEmpty())
        setLook(SkFilePrefs.look(use))
        go(SkPlaces.startIn(state?.getString(HERE) ?: intent.getStringExtra(SkFileDialog.START), use))
        state?.getString(QUERY)?.let { startSearch(it, state.getBoolean(REGEX), false) }
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString(HERE, here.path)
        nameEdit?.let { out.putString(NAME, it.text.toString()) }
        if (isSearching) {
            out.putString(QUERY, search.query)
            out.putBoolean(REGEX, isRegex)
        }
    }

    override fun onDestroy() {
        session?.close()
        reader.shutdownNow()
        super.onDestroy()
    }

    // ---- the panel --------------------------------------------------------------------------------

    @Suppress("DEPRECATION")
    private fun build() {
        root = FrameLayout(this)
        root.setBackgroundColor(SkRoles.alpha(skColor(SkRole.FILE_SURROUND), 0.7f))
        // A tap beside the panel does nothing: a name that was typed is not lost by accident.
        root.isClickable = true
        card = FrameLayout(this)
        card.background = skBox(this, skColor(SkRole.FILE_GROUND), skColor(SkRole.FILE_FRAME), 3f, 24f)
        val frame = dp(3f)
        card.setPadding(frame, frame, frame, frame)
        card.clipToOutline = true
        root.addView(card, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        card.addView(column, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        menuLayer = FrameLayout(this)
        menuLayer.visibility = View.GONE
        menuLayer.setOnClickListener { closeMenu() }
        card.addView(menuLayer, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))

        buildHead()
        buildTools()
        buildSearch()
        buildPath()
        buildStorage()
        buildFilters()
        buildList()
        buildFoot()
        setContentView(root)

        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
        if (intent.getBooleanExtra(SkFileDialog.FULL, false))
            window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        if (Build.VERSION.SDK_INT >= 28)
            window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
        window.decorView.systemUiVisibility = intent.getIntExtra(SkFileDialog.BARS, 0) or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        if (Build.VERSION.SDK_INT >= 30)
            window.setDecorFitsSystemWindows(false)
        root.setOnApplyWindowInsetsListener { _, insets ->
            val m = dp(10f)
            if (Build.VERSION.SDK_INT >= 30) {
                val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
                root.setPadding(i.left + m, i.top + m, i.right + m, i.bottom + m)
            } else
                root.setPadding(insets.systemWindowInsetLeft + m, insets.systemWindowInsetTop + m, insets.systemWindowInsetRight + m, insets.systemWindowInsetBottom + m)
            insets
        }
        // An open menu stays under its line when the keyboard goes and the head comes back above it.
        column.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val box = menuLayer.getChildAt(0)
            val lp = box?.layoutParams as? FrameLayout.LayoutParams
            val under = menuUnder
            if (lp != null && under != null && under.isVisible && lp.topMargin != under.bottom) {
                lp.topMargin = under.bottom
                box.post { box.requestLayout() }
            }
        }
        card.addOnLayoutChangeListener { _, l, t, r, b, ol, ot, or, ob ->
            if (r - l != or - ol || b - t != ob - ot)
                card.post { fitRoom() }
        }
    }

    private fun wide(top: Float = 0f, bottom: Float = 0f) = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
        setMargins(dp(14f), dp(top), dp(14f), dp(bottom))
    }

    private fun divider() = View(this).apply { setBackgroundColor(skColor(SkRole.FILE_DIVIDER)) }

    private fun buildHead() {
        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        head.setPadding(dp(16f), dp(12f), dp(16f), dp(12f))
        val ink = skColor(form.role)
        head.addView(ImageView(this).apply {
            setImageResource(form.icon)
            imageTintList = ColorStateList.valueOf(ink)
            setPadding(dp(11f), dp(11f), dp(11f), dp(11f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2.5f), ink)
            }
        }, LinearLayout.LayoutParams(dp(50f), dp(50f)))
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.addView(skText(this, 22f, SkRole.FILE_TITLE, true).apply {
            setText(form.title)
            if (Build.VERSION.SDK_INT >= 28)
                isAccessibilityHeading = true
        })
        val what = intent.getIntExtra(SkFileDialog.WHAT, 0)
        if (what != 0)
            texts.addView(skText(this, 14f, SkRole.FILE_INFO).apply {
                setText(what)
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(2f) })
        head.addView(texts, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(14f) })
        this.head = head
        column.addView(head, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        headDivider = divider()
        column.addView(headDivider, LinearLayout.LayoutParams(MATCH_PARENT, dp(1f)))
    }

    private fun tool(onTap: () -> Unit) = ImageView(this).apply {
        setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
        imageTintList = ColorStateList.valueOf(skColor(SkRole.FILE_TOOL))
        background = android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(SkRoles.ripple(skColor(SkRole.FILE_TOOL))), null,
            GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.WHITE) })
        setOnClickListener { onTap() }
        tools.addView(this, LinearLayout.LayoutParams(dp(44f), dp(44f)))
    }

    private fun ImageView.shows(@DrawableRes icon: Int, @StringRes words: Int) {
        setImageResource(icon)
        contentDescription = getString(words)
        tooltipText = getString(words)
    }

    private fun buildTools() {
        tools = LinearLayout(this)
        tools.gravity = Gravity.CENTER_VERTICAL
        tools.setPadding(dp(18f), 0, dp(8f), 0)
        tools.addView(skText(this, 18f, SkRole.FILE_TITLE).apply {
            setText(if (form == SkFileForm.SAVE) R.string.sk_fd_save_in else R.string.sk_fd_location)
            maxLines = 1
        }, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        searchTool = tool { if (isSearching) endSearch() else startSearch("", false, true) }
        orderTool = tool { orderMenu() }
        lookTool = tool { lookMenu() }
        hiddenTool = tool {
            SkFilePrefs.hiddenShown = !SkFilePrefs.hiddenShown
            showTools()
            if (isSearching)
                openSession()
            show()
        }
        column.addView(tools, LinearLayout.LayoutParams(MATCH_PARENT, dp(48f)))
        showTools()
    }

    private fun showTools() {
        searchTool.shows(if (isSearching) R.drawable.sk_fd_close else R.drawable.sk_fl_search, if (isSearching) R.string.sk_fd_search_end else R.string.sk_fd_search)
        orderTool.shows(SkFilePrefs.order.icon, R.string.sk_fd_order)
        lookTool.shows(SkFilePrefs.look(use).icon, R.string.sk_fd_look)
        val shown = SkFilePrefs.hiddenShown
        hiddenTool.shows(if (shown) R.drawable.sk_fd_eye else R.drawable.sk_fd_eye_off, if (shown) R.string.sk_fd_hidden_hide else R.string.sk_fd_hidden_show)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildPath() {
        pathBox = LinearLayout(this)
        pathBox.gravity = Gravity.CENTER_VERTICAL
        pathBox.background = skBox(this, skColor(SkRole.FILE_GROUND), skColor(SkRole.FILE_BOX_FRAME), 1.25f, 14f)
        pathBox.addView(ImageView(this).apply {
            setImageResource(R.drawable.sk_fd_directory)
            imageTintList = ColorStateList.valueOf(skColor(SkRole.FILE_ICON_DIRECTORY))
        }, LinearLayout.LayoutParams(dp(22f), dp(22f)).apply { marginStart = dp(12f) })
        steps = LinearLayout(this)
        steps.gravity = Gravity.CENTER_VERTICAL
        stepScroll = HorizontalScrollView(this)
        stepScroll.isHorizontalScrollBarEnabled = false
        stepScroll.isFillViewport = true
        stepScroll.addView(steps, ViewGroup.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        pathBox.addView(stepScroll, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginEnd = dp(8f) })
        val type = View.OnLongClickListener {
            typePath()
            true
        }
        pathBox.setOnLongClickListener(type)
        steps.setOnLongClickListener(type)
        column.addView(pathBox, wide())
    }

    private fun showPath() {
        steps.removeAllViews()
        val storages = SkPlaces.storages(this)
        val at = storages.filter { SkPlaces.within(here, it.root) }.maxByOrNull { it.root.path.length }
        val top = at?.root ?: File("/")
        fun step(words: String, last: Boolean, onTap: () -> Unit): TextView = skText(this, 16f, if (last) SkRole.FILE_TEXT else SkRole.FILE_INFO).apply {
            text = words
            maxLines = 1
            setPadding(dp(8f), dp(11f), dp(4f), dp(11f))
            setOnClickListener { onTap() }
            setOnLongClickListener {
                typePath()
                true
            }
            steps.addView(this)
        }
        fun mark(@DrawableRes icon: Int, turned: Float, side: Float) = steps.addView(ImageView(this).apply {
            setImageResource(icon)
            rotation = turned
            imageTintList = ColorStateList.valueOf(skColor(SkRole.FILE_INFO))
        }, LinearLayout.LayoutParams(dp(side), dp(side)))
        step(at?.name ?: "/", here.path == top.path) { placesMenu() }.contentDescription = getString(R.string.sk_fd_places)
        mark(R.drawable.sk_fd_drop_down, 0f, 18f)
        val below = here.path.removePrefix(top.path).trim('/').split('/').filter { it.isNotEmpty() }
        var directory = top
        below.forEachIndexed { i, name ->
            directory = File(directory, name)
            val to = directory
            mark(R.drawable.sk_fl_more, -90f, 18f)
            step(name, i == below.size - 1) { if (to.path != here.path) go(to) }
        }
        stepScroll.post { stepScroll.fullScroll(View.FOCUS_RIGHT) }
        showStorage(top)
    }

    private inner class StorageBar : View(this) {
        var part = 0f
        var low = false
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: android.graphics.Canvas) {
            val r = height / 2f
            val ink = skColor(if (low) SkRole.FILE_STORAGE_LOW else SkRole.FILE_STORAGE)
            paint.color = SkRoles.mix(skColor(SkRole.FILE_GROUND), ink, 0.35f)
            canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, paint)
            paint.color = ink
            canvas.drawRoundRect(0f, 0f, width * part, height.toFloat(), r, r, paint)
        }
    }

    private fun buildStorage() {
        storage = LinearLayout(this)
        storage.orientation = LinearLayout.VERTICAL
        storage.setPadding(dp(18f), dp(8f), dp(18f), 0)
        usedText = skText(this, 12f, SkRole.FILE_INFO).apply { maxLines = 1 }
        freeText = skText(this, 12f, SkRole.FILE_INFO).apply { maxLines = 1 }
        storage.addView(LinearLayout(this).apply {
            addView(usedText, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(freeText)
        })
        storageBar = StorageBar()
        storage.addView(storageBar, LinearLayout.LayoutParams(MATCH_PARENT, dp(4f)).apply { topMargin = dp(2f) })
        column.addView(storage, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun showStorage(top: File) {
        val (total, free) = try {
            StatFs(top.path).let { it.totalBytes to it.availableBytes }
        } catch (e: Exception) {
            0L to 0L
        }
        storage.visibility = if (total > 0) View.VISIBLE else View.INVISIBLE
        if (total <= 0)
            return
        val low = free < total / 10
        usedText.text = getString(R.string.sk_fd_used, Formatter.formatFileSize(this, total - free), Formatter.formatFileSize(this, total))
        freeText.text = getString(R.string.sk_fd_free, Formatter.formatFileSize(this, free))
        freeText.setTextColor(skColor(if (low) SkRole.FILE_STORAGE_LOW else SkRole.FILE_INFO))
        storageBar.low = low
        storageBar.part = (total - free) / total.toFloat()
        storageBar.invalidate()
    }

    private fun buildList() {
        listBox = LinearLayout(this)
        listBox.orientation = LinearLayout.VERTICAL
        listBox.background = skBox(this, skColor(SkRole.FILE_GROUND), skColor(SkRole.FILE_BOX_FRAME), 1.25f, 16f)
        // Drawn again over the rows, which would otherwise cover it at the sides.
        listBox.foreground = skBox(this, Color.TRANSPARENT, skColor(SkRole.FILE_BOX_FRAME), 1.25f, 16f)
        listBox.clipToOutline = true
        val line = LinearLayout(this)
        line.gravity = Gravity.CENTER_VERTICAL
        line.setPadding(dp(16f), 0, dp(8f), 0)
        countText = skText(this, 14f, SkRole.FILE_INFO).apply {
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        line.addView(countText, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginEnd = dp(8f) })
        headPill = TextView(this)
        headPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        headPill.applySkPill()
        headPill.setPadding(dp(12f), dp(6f), dp(14f), dp(6f))
        if (form == SkFileForm.OPEN)
            headPill.setOnClickListener { markAll() }
        else {
            headPill.setText(R.string.sk_fd_new_directory)
            headPill.applySkRowIcon(R.drawable.sk_fd_directory_new, skColor(SkRole.FILE_ICON_DIRECTORY))
            headPill.setOnClickListener { newDirectory() }
        }
        line.addView(headPill)
        listBox.addView(line, LinearLayout.LayoutParams(MATCH_PARENT, dp(48f)))
        listBox.addView(divider(), LinearLayout.LayoutParams(MATCH_PARENT, dp(1f)))

        adapter = SkFileAdapter(form, endings, this)
        list = RecyclerView(this)
        list.itemAnimator = null
        list.clipToPadding = false
        list.layoutManager = GridLayoutManager(this, 1).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int) = if (adapter.isHeading(position)) spanCount else 1
            }
        }
        list.adapter = adapter
        list.addItemDecoration(SkFileLines())
        emptyText = skText(this, 16f, SkRole.FILE_INFO).apply {
            gravity = Gravity.CENTER
            setPadding(dp(16f), dp(4f), dp(16f), dp(4f))
        }
        val pane = FrameLayout(this)
        pane.addView(list, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        pane.addView(emptyText, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        pane.addView(SkFileGrip(this, list), FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        listBox.addView(pane, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        column.addView(listBox, wide(10f, 4f).apply { height = 0; weight = 1f })
    }

    private fun buildFoot() {
        val foot = LinearLayout(this)
        foot.orientation = LinearLayout.VERTICAL
        foot.setPadding(dp(14f), dp(6f), dp(14f), dp(14f))
        if (form == SkFileForm.SAVE)
            buildName(foot)
        val pills = PillRow(this)
        val cancel = TextView(this)
        cancel.setText(android.R.string.cancel)
        cancel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        cancel.applySkPill()
        cancel.applySkRowIcon(R.drawable.sk_fd_close, skColor(SkRole.BTN_TEXT))
        cancel.setOnClickListener { finish() }
        pills.addView(cancel, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        mainPill = TextView(this)
        mainPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        mainPill.applySkPill(main = true)
        mainPill.applySkRowIcon(form.icon, skColor(form.role))
        mainPill.setOnClickListener { confirm() }
        pills.addView(mainPill, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
        foot.addView(pills, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = dp(12f) })
        column.addView(foot, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        showMain()
    }

    private fun buildName(foot: LinearLayout) {
        val ink = skColor(SkRole.FILE_ICON_NAME)
        val label = skText(this, 14f, SkRole.FILE_LABEL, true)
        label.setText(R.string.sk_fd_file_name)
        label.setPadding(dp(4f), 0, 0, dp(4f))
        label.applySkRowIcon(R.drawable.sk_fd_edit, ink)
        foot.addView(label, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        nameLabel = label
        val box = LinearLayout(this)
        box.gravity = Gravity.CENTER_VERTICAL
        box.setPadding(dp(12f), dp(2f), dp(12f), dp(2f))
        val icon = ImageView(this)
        icon.imageTintList = ColorStateList.valueOf(ink)
        box.addView(icon, LinearLayout.LayoutParams(dp(24f), dp(24f)).apply { marginEnd = dp(10f) })
        val edit = EditText(this)
        edit.background = null
        edit.setPadding(0, 0, 0, 0)
        edit.minimumHeight = dp(46f)
        edit.gravity = Gravity.CENTER_VERTICAL
        edit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
        edit.setTextColor(skColor(SkRole.FILE_FIELD_TEXT))
        edit.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        edit.imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        fun frame() {
            box.background = skBox(this, skColor(SkRole.FILE_GROUND), skColor(SkRole.FILE_FIELD_FRAME), if (edit.isFocused) 2f else 1.25f, 14f)
        }
        frame()
        edit.setOnFocusChangeListener { _, _ -> frame() }
        edit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable) {
                icon.setImageResource(SkFileKind.of(s.toString()).icon)
                showMain()
            }
        })
        box.addView(edit, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        foot.addView(box, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        nameIcon = icon
        nameEdit = edit
        nameBox = box
        // The keyboard comes with a tap on the field, not by itself.
        root.isFocusableInTouchMode = true
        root.requestFocus()
    }

    /** The pills in one line at the right; where they do not fit, under each other, the main one last. */
    private inner class PillRow(context: Context) : LinearLayout(context) {
        init {
            gravity = Gravity.END
            isBaselineAligned = false
        }

        override fun onMeasure(w: Int, h: Int) {
            val gap = dp(12f)
            var needed = gap * (childCount - 1)
            for (i in 0 until childCount) {
                getChildAt(i).measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED)
                needed += getChildAt(i).measuredWidth
            }
            val stacked = needed > MeasureSpec.getSize(w)
            val to = if (stacked) VERTICAL else HORIZONTAL
            if (orientation != to)
                orientation = to
            for (i in 0 until childCount)
                (getChildAt(i).layoutParams as LayoutParams).apply {
                    marginStart = if (stacked || i == 0) 0 else gap
                    // Without this a start margin set here has no effect, and the pills touch.
                    resolveLayoutDirection(this@PillRow.layoutDirection)
                    topMargin = if (stacked && i > 0) dp(8f) else 0
                }
            super.onMeasure(w, h)
        }
    }

    // Little room, or the keyboard is open: the head and the storage bar step aside, then the tools too.
    private fun fitRoom() {
        val density = resources.displayMetrics.density
        val room = card.height / density
        if (room <= 0)
            return
        val low = room < 560
        // While the filters are open, below the height of the fully unfolded screen, the head, the path
        // and the storage bar step aside for the list.
        val filtering = isSearching && infoPanel == null && filters.isOpen && room < 1100
        val veryLow = room < 330
        val panel = infoPanel != null
        head.isVisible = !low && !filtering
        headDivider.isVisible = !low && !filtering
        tools.isVisible = !veryLow
        nameLabel?.isVisible = !veryLow
        storage.isVisible = !low && !panel && !filtering
        // While a search is typed on a low panel, its results have the room.
        pathBox.isVisible = !panel && !filtering && !(low && isSearching)
        listBox.isVisible = !panel
        filterScroll.isVisible = isSearching && !panel
        filterScroll.requestLayout()
        adapter.isWide = card.width / density >= 560
        fitColumns()
    }

    private fun fitColumns() {
        val width = card.width - 2 * dp(3f) - 2 * dp(14f)
        val n = when (adapter.look) {
            SkFileLook.COLUMNS -> width / dp(300f)
            SkFileLook.TILES -> width / dp(104f)
            SkFileLook.LARGE_TILES -> width / dp(168f)
            else -> 1
        }.coerceAtLeast(1)
        (list.layoutManager as GridLayoutManager).let { if (it.spanCount != n) it.spanCount = n }
        // 2 dp above the first row of the tiles; no gap above the rows.
        list.setPadding(0, if (adapter.look.isTiles) dp(2f) else 0, 0, dp(8f))
    }

    private fun setLook(look: SkFileLook) {
        adapter.look = look
        fitColumns()
        showTools()
    }

    // ---- the list ---------------------------------------------------------------------------------

    private fun go(directory: File) {
        closeMenu()
        if (isSearching)
            endSearch()
        here = directory
        marked.clear()
        listing = emptyList()
        isReading = true
        isReadable = true
        showPath()
        show()
        list.scrollToPosition(0)
        read()
    }

    private fun read() {
        val directory = here
        val id = ++reading
        reader.execute {
            val inside = try {
                directory.listFiles()
            } catch (e: Exception) {
                null
            }
            // What the rows show is read here, not while they are drawn.
            val items = inside.orEmpty().map { f -> SkFileItem(f, f.isDirectory).also { it.modified; it.size } }
            runOnUiThread {
                if (id == reading && !isDestroyed) {
                    listing = items
                    isReadable = inside != null
                    isReading = false
                    show()
                }
            }
        }
    }

    private fun show() {
        val all = listing.filter { SkFilePrefs.hiddenShown || !it.name.startsWith(".") }
        val found = results
        if (isSearching && isAsked()) {
            if (found != null)
                adapter.submit(found)
            val done = facets?.isDone == true
            countText.setText(if (done) R.string.sk_fd_results else R.string.sk_fd_searching)
            emptyText.text = if (done && found.isNullOrEmpty()) getString(R.string.sk_fd_nothing_found) else ""
        } else {
            adapter.submit(all.sortedWith(SkFilePrefs.order.comparator()).map { SkFileRow(it, null, "", 0) })
            countText.text = when {
                isReading -> getString(R.string.sk_fd_reading)
                !isReadable -> getString(R.string.sk_fd_unreadable)
                else -> getString(R.string.sk_fd_count, all.count { it.isDirectory }, all.count { !it.isDirectory })
            }
            emptyText.text = when {
                isReading || all.isNotEmpty() -> ""
                !isReadable -> getString(R.string.sk_fd_unreadable)
                listing.isNotEmpty() -> getString(R.string.sk_fd_hidden_only)
                else -> getString(R.string.sk_fd_empty)
            }
        }
        emptyText.isVisible = emptyText.text.isNotEmpty()
        adapter.setMarked(marked)
        showMain()
    }

    override fun onDirectory(directory: File) = go(directory)

    override fun onFile(item: SkFileItem) {
        if (form == SkFileForm.SAVE) {
            nameEdit?.setText(item.name)
            nameEdit?.setSelection(item.name.length)
            return
        }
        val path = item.file.path
        if (path in marked)
            marked.remove(path)
        else {
            if (!several)
                marked.clear()
            marked.add(path)
        }
        adapter.setMarked(marked)
        showMain()
    }

    private fun markAll() {
        val all = adapter.takable().map { it.file.path }
        if (marked.containsAll(all)) marked.clear() else marked.addAll(all)
        adapter.setMarked(marked)
        showMain()
    }

    private fun showMain() {
        val ready = when (form) {
            SkFileForm.SAVE -> !nameEdit?.text.isNullOrBlank()
            SkFileForm.DIRECTORY -> true
            SkFileForm.OPEN -> marked.isNotEmpty()
        }
        mainPill.text = when (form) {
            SkFileForm.SAVE -> getString(R.string.sk_fd_save)
            SkFileForm.DIRECTORY -> getString(R.string.sk_fd_use_directory)
            SkFileForm.OPEN -> if (several && marked.isNotEmpty()) getString(R.string.sk_fd_open_count, marked.size) else getString(R.string.sk_fd_open)
        }
        mainPill.isEnabled = ready
        mainPill.alpha = if (ready) 1f else 0.38f
        if (form == SkFileForm.OPEN) {
            val all = if (several) adapter.takable() else emptyList()
            headPill.isVisible = all.isNotEmpty()
            headPill.setText(if (all.isNotEmpty() && all.all { it.file.path in marked }) R.string.sk_fd_mark_none else R.string.sk_fd_mark_all)
        }
    }

    // ---- the end ----------------------------------------------------------------------------------

    private fun toast(words: String) = UiUtils.styledToast(this, words, Toast.LENGTH_LONG)

    private fun confirm() {
        when (form) {
            SkFileForm.OPEN -> answer(marked.map { File(it) }, File(marked.first()).parentFile ?: here)
            SkFileForm.DIRECTORY -> if (here.canWrite()) answer(listOf(here), here) else toast(getString(R.string.sk_fd_not_writable))
            SkFileForm.SAVE -> {
                val name = nameEdit!!.text.toString().trim()
                val file = File(here, name)
                when {
                    '/' in name || name == "." || name == ".." -> toast(getString(R.string.sk_fd_bad_name))
                    file.isDirectory -> toast(getString(R.string.sk_fd_exists, name))
                    !here.canWrite() -> toast(getString(R.string.sk_fd_not_writable))
                    file.exists() -> askReplace(file)
                    else -> answer(listOf(file), here)
                }
            }
        }
    }

    private fun askReplace(file: File) {
        val dialog = Theme.CreateDialog(this)
            .setTitle(R.string.sk_fd_replace_ask)
            .setMessage(getString(R.string.sk_fd_replace_text, file.name))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.sk_fd_replace) { _, _ -> answer(listOf(file), here) }
            .show()
        Theme.TintDialog(dialog)
        SkWidgets.deletePill(dialog.getButton(AlertDialog.BUTTON_POSITIVE), true)
    }

    private fun answer(files: List<File>, directory: File) {
        SkFilePrefs.finished(use, directory)
        // Named for this app: a "file:" address must not leave it.
        setResult(RESULT_OK, Intent(this, SkFileActivity::class.java).setData(Uri.fromFile(files.first()))
            .putExtra(SkFileDialog.PATHS, files.map { it.path }.toTypedArray()))
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = when {
        menuLayer.isVisible -> closeMenu()
        infoPanel != null -> closePanel()
        isSearching -> endSearch()
        else -> super.onBackPressed()
    }

    // ---- the menus, inside the panel --------------------------------------------------------------

    private fun closeMenu() {
        menuLayer.removeAllViews()
        menuLayer.visibility = View.GONE
    }

    private fun openMenu(under: View, atEnd: Boolean, mostDp: Float, fill: (LinearLayout) -> Unit) {
        search.stopTyping()
        val rows = LinearLayout(this)
        rows.orientation = LinearLayout.VERTICAL
        fill(rows)
        val box = ScrollView(this)
        box.background = skBox(this, skColor(SkRole.MENU_GROUND), skColor(SkRole.MENU_FRAME), 1.5f, 18f)
        box.clipToOutline = true
        box.isClickable = true
        box.setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
        box.addView(rows, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        menuLayer.removeAllViews()
        val room = card.width - 2 * dp(3f) - 2 * dp(14f)
        menuLayer.addView(box, FrameLayout.LayoutParams(minOf(dp(mostDp), room), WRAP_CONTENT, if (atEnd) Gravity.TOP or Gravity.END else Gravity.TOP or Gravity.START).apply {
            setMargins(dp(14f), under.bottom, dp(14f), dp(14f))
        })
        menuUnder = under
        menuLayer.visibility = View.VISIBLE
    }

    private fun menuHeading(rows: LinearLayout, @StringRes words: Int) {
        rows.addView(skText(this, 13f, SkRole.FILE_INFO, true).apply {
            setText(words)
            setPadding(dp(4f), if (rows.childCount == 0) 0 else dp(10f), 0, 0)
        })
    }

    private fun menuRow(rows: LinearLayout, @DrawableRes icon: Int, color: Int, words: String, below: String?, chosen: Boolean, onTap: () -> Unit) {
        val ink = skColor(SkRole.MENU_LABEL)
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        row.minimumHeight = dp(42f)
        row.background = SkUi.pill(this, ink, chosen)
        row.setPadding(dp(14f), dp(4f), dp(14f), dp(4f))
        row.addView(ImageView(this).apply {
            setImageResource(icon)
            imageTintList = ColorStateList.valueOf(color)
        }, LinearLayout.LayoutParams(dp(22f), dp(22f)))
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.addView(skText(this, 16f, SkRole.MENU_LABEL, chosen).apply {
            text = words
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.MIDDLE
        })
        if (below != null)
            texts.addView(skText(this, 12f, SkRole.FILE_INFO).apply {
                text = below
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.MIDDLE
            })
        row.addView(texts, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { marginStart = dp(10f) })
        if (chosen)
            row.addView(ImageView(this).apply {
                setImageResource(R.drawable.ic_check)
                imageTintList = ColorStateList.valueOf(ink)
            }, LinearLayout.LayoutParams(dp(20f), dp(20f)))
        row.isSelected = chosen
        row.setOnClickListener {
            closeMenu()
            onTap()
        }
        rows.addView(row, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { if (rows.childCount > 0) topMargin = dp(8f) })
    }

    private fun orderMenu() = openMenu(tools, true, 250f) { rows ->
        for (order in SkFileOrder.values())
            menuRow(rows, order.icon, skColor(SkRole.FILE_TOOL), getString(order.label), null, order == SkFilePrefs.order) {
                SkFilePrefs.order = order
                showTools()
                lookAgain()
                show()
                list.scrollToPosition(0)
            }
    }

    private fun lookMenu() = openMenu(tools, true, 250f) { rows ->
        for (look in SkFileLook.values())
            menuRow(rows, look.icon, skColor(SkRole.FILE_TOOL), getString(look.label), null, look == SkFilePrefs.look(use)) {
                SkFilePrefs.setLook(use, look)
                setLook(look)
            }
    }

    private fun placesMenu() = openMenu(pathBox, false, 360f) { rows ->
        val blue = skColor(SkRole.FILE_ICON_DIRECTORY)
        menuHeading(rows, R.string.sk_fd_storages)
        val storages = SkPlaces.storages(this)
        val at = storages.filter { SkPlaces.within(here, it.root) }.maxByOrNull { it.root.path.length }
        for (s in storages)
            menuRow(rows, R.drawable.sk_fd_storage, blue, s.name, null, s === at) { go(s.root) }
        val used = SkFilePrefs.used(here)
        if (used.isNotEmpty()) {
            menuHeading(rows, R.string.sk_fd_used_last)
            for (d in used)
                menuRow(rows, R.drawable.sk_fd_directory, blue, storages.firstOrNull { it.root.path == d.path }?.name ?: d.name, d.path, false) { go(d) }
        }
        rows.addView(divider(), LinearLayout.LayoutParams(MATCH_PARENT, dp(1f)).apply { topMargin = dp(8f) })
        menuRow(rows, R.drawable.sk_fd_keyboard, skColor(SkRole.FILE_TOOL), getString(R.string.sk_fd_type_path), null, false) { typePath() }
    }

    // ---- the two questions with a field -----------------------------------------------------------

    // [act] says what is wrong, or null when it is done and the question can close.
    private fun ask(@StringRes title: Int, @StringRes label: Int, text: String, @StringRes yes: Int, act: (String) -> String?) {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(20f), dp(8f), dp(20f), 0)
        box.addView(skText(this, 14f, SkRole.DLG_TEXT, true).apply { setText(label) })
        val edit = EditText(this)
        edit.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        edit.setText(text)
        edit.setSelection(text.length)
        Theme.StyleEntryField(edit)
        box.addView(edit, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        val fault = skText(this, 14f, SkRole.DELETE)
        fault.visibility = View.GONE
        box.addView(fault)
        val dialog = Theme.CreateDialog(this).setTitle(title).setView(box)
            .setNegativeButton(android.R.string.cancel, null).setPositiveButton(yes, null).create()
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog.show()
        Theme.TintDialog(dialog)
        fun go() {
            val wrong = act(edit.text.toString().trim())
            if (wrong == null)
                dialog.dismiss()
            else {
                fault.text = wrong
                fault.visibility = View.VISIBLE
            }
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { go() }
        edit.imeOptions = EditorInfo.IME_ACTION_DONE
        edit.setOnEditorActionListener { _, _, _ ->
            go()
            true
        }
        edit.requestFocus()
    }

    private fun typePath() {
        closeMenu()
        ask(R.string.sk_fd_go_to_path, R.string.sk_fd_path, here.path, R.string.sk_fd_go) { typed ->
            val to = if (typed.isEmpty()) null else SkPlaces.tidy(typed)
            val directory = if (to == null || !to.exists()) null else if (to.isDirectory) to else to.parentFile
            if (directory != null)
                go(directory)
            if (directory == null) getString(R.string.sk_fd_no_path) else null
        }
    }

    private fun newDirectory() = ask(R.string.sk_fd_new_directory, R.string.sk_fd_way_name, "", R.string.sk_fd_create) { name ->
        val made = File(here, name)
        when {
            name.isEmpty() || '/' in name || name == "." || name == ".." -> getString(R.string.sk_fd_bad_name)
            made.exists() -> getString(R.string.sk_fd_exists, name)
            !made.mkdir() -> getString(R.string.sk_fd_not_made)
            else -> {
                go(made)
                null
            }
        }
    }

    // ---- the search -------------------------------------------------------------------------------

    private fun buildSearch() {
        search = SkFileSearchView(this)
        search.isVisible = false
        search.onQuery = { _, regex ->
            isRegex = regex
            lookAgain()
            show()
        }
        search.onEnd = { endSearch() }
        search.onInfo = { if (infoPanel != null && !isTagPanel) closePanel() else openPanel(false) }
        search.onAllTags = { if (infoPanel != null && isTagPanel) closePanel() else openPanel(true) }
        // The info belongs to the way in use; the tags belong to one way only.
        search.onWayChanged = {
            if (infoPanel != null)
                if (isTagPanel) { if (search.way != SkFileSearchView.Way.TAGS) closePanel() } else openPanel(false)
        }
        column.addView(search, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun buildFilters() {
        filters = FilterHead(this, SkFileFilters.SCREEN)
        filters.countInRow()
        var wasOpen = filters.isOpen
        filters.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (filters.isOpen != wasOpen) {
                wasOpen = filters.isOpen
                filters.post { fitRoom() }
            }
        }
        filters.setListener(object : FilterHead.Listener {
            override fun onClearAll() = narrow { chips.clear() }
            override fun onState(stateId: String?) = narrow {
                chips.removeAll { it.startsWith(SkSearchChip.KIND) }
                stateId?.let { chips.add(it) }
            }
            override fun onChip(group: FilterModel.Group, chip: FilterModel.Chip) = narrow {
                if (!chips.remove(chip.id)) chips.add(chip.id)
            }
            override fun onTokenRemoved(group: FilterModel.Group, chip: FilterModel.Chip) = narrow { chips.remove(chip.id) }
        })
        // Unfolded to all its lines it may be long: it takes at most two fifths of the panel.
        val scroll = object : ScrollView(this) {
            override fun onMeasure(w: Int, h: Int) = super.onMeasure(w, MeasureSpec.makeMeasureSpec(card.height * 2 / 5, MeasureSpec.AT_MOST))
        }
        scroll.addView(filters, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        scroll.isVisible = false
        filterScroll = scroll
        column.addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    private fun narrow(change: () -> Unit) {
        change()
        lookAgain()
        filters.setModel(SkFileFilters.model(this, facets, chips))
        show()
    }

    private fun startSearch(query: String, regex: Boolean, typing: Boolean) {
        chips.clear()
        isRegex = regex
        search.isVisible = true
        search.begin(query, regex)
        openSession()
        showTools()
        fitRoom()
        show()
        if (typing)
            search.startTyping()
    }

    private fun openSession() {
        session?.close()
        facets = null
        results = null
        var mine: SkFileSearch? = null
        val s = SkFileSearch(here, SkFilePrefs.hiddenShown, { tags ->
            runOnUiThread { if (session === mine) search.allTags = tags }
        }) { id, rows, facts ->
            runOnUiThread {
                if (session != null && session === mine && id == searchId) {
                    facets = facts
                    if (rows != null)
                        results = rows
                    search.setError(facts.error?.let { getString(R.string.sk_fd_regex_error, it) })
                    filters.setModel(SkFileFilters.model(this, facts, chips))
                    show()
                }
            }
        }
        mine = s
        session = s
        filters.setModel(SkFileFilters.model(this, null, chips))
        lookAgain()
    }

    private fun isAsked() = search.query.isNotBlank() || chips.isNotEmpty()

    private fun lookAgain() {
        val s = session ?: return
        marked.clear()
        // The old results stay until the new ones are there; the facets of the old search do not count.
        facets = null
        searchId = s.look(SkSearchSpec(search.query, isRegex, chips.toSet(), SkFilePrefs.order))
    }

    private fun endSearch() {
        session?.close()
        session = null
        facets = null
        results = null
        chips.clear()
        marked.clear()
        closePanel()
        search.stopTyping()
        search.allTags = null
        search.isVisible = false
        showTools()
        fitRoom()
        show()
    }

    // "How to search" and "All tags" take the place of the path and the list, under the pills.
    private fun openPanel(tags: Boolean) {
        val scrolled = if (tags && isTagPanel) (infoPanel as? SkFileSearchView.Panel)?.scroll?.scrollY ?: 0 else 0
        infoPanel?.let { column.removeView(it) }
        val panel = if (tags) search.buildTagPanel({ closePanel() }, { openPanel(true) })
            else search.buildInfo(card.width / resources.displayMetrics.density >= 560) { closePanel() }
        isTagPanel = tags
        infoPanel = panel
        column.addView(panel, column.indexOfChild(listBox), wide(0f, 4f).apply { height = 0; weight = 1f })
        if (scrolled > 0)
            panel.scroll.post { panel.scroll.scrollTo(0, scrolled) }
        search.isInfoOpen = !tags
        search.isTagPanelOpen = tags
        fitRoom()
    }

    private fun closePanel() {
        val panel = infoPanel ?: return
        column.removeView(panel)
        infoPanel = null
        isTagPanel = false
        search.isInfoOpen = false
        search.isTagPanelOpen = false
        fitRoom()
    }

    companion object {
        private const val HERE = "here"
        private const val NAME = "name"
        private const val QUERY = "query"
        private const val REGEX = "regex"
    }
}
