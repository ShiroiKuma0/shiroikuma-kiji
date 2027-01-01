/*
 * 白い熊: the file dialog (SkFileActivity) — its files, kinds of file, places and settings, and the
 * intents that open it. The form is the one of every sister app: black-yellow-theme skill, "File dialog".
 */
package ru.yanus171.feedexfork.sk.file

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.view.WindowManager
import android.webkit.MimeTypeMap
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.documentfile.provider.DocumentFile
import ru.yanus171.feedexfork.MainApplication
import ru.yanus171.feedexfork.R
import ru.yanus171.feedexfork.sk.SkRole
import ru.yanus171.feedexfork.utils.PrefUtils
import java.io.File
import java.util.Locale

enum class SkFileForm(@StringRes val title: Int, @DrawableRes val icon: Int, val role: SkRole) {
    SAVE(R.string.sk_fd_save_title, R.drawable.ic_sk_save, SkRole.FILE_ICON_SAVE),
    DIRECTORY(R.string.sk_fd_directory_title, R.drawable.sk_fd_directory, SkRole.FILE_ICON_DIRECTORY),
    OPEN(R.string.sk_fd_open_title, R.drawable.sk_fd_file, SkRole.FILE_ICON_FILE)
}

/** The kinds of file: the icon of an entry, the order "By kind", and the filters of the search. */
enum class SkFileKind(@DrawableRes val icon: Int, val group: SkFileGroup) {
    DIRECTORY(R.drawable.sk_fd_directory, SkFileGroup.DIRECTORIES),
    PICTURE(R.drawable.sk_fd_picture, SkFileGroup.PICTURES),
    VIDEO(R.drawable.sk_fd_video, SkFileGroup.VIDEOS),
    AUDIO(R.drawable.sk_fd_audio, SkFileGroup.AUDIO),
    PACKAGE(R.drawable.sk_fd_package, SkFileGroup.APPS),
    ARCHIVE(R.drawable.sk_fd_archive, SkFileGroup.ARCHIVES),
    PDF(R.drawable.ic_sk_pdf, SkFileGroup.DOCUMENTS),
    FONT(R.drawable.ic_sk_font, SkFileGroup.OTHER),
    TEXT(R.drawable.sk_fd_text, SkFileGroup.DOCUMENTS),
    DOCUMENT(R.drawable.sk_fd_document, SkFileGroup.DOCUMENTS),
    OTHER(R.drawable.sk_fd_file, SkFileGroup.OTHER);

    companion object {
        private val ENDINGS = HashMap<String, SkFileKind>().apply {
            fun put(kind: SkFileKind, endings: String) = endings.split(' ').forEach { put(it, kind) }
            put(PICTURE, "jpg jpeg png gif webp bmp heic heif avif svg tif tiff ico jxl")
            put(VIDEO, "mp4 mkv webm avi mov m4v 3gp ts mpg mpeg flv wmv")
            put(AUDIO, "mp3 m4a aac ogg oga opus flac wav wma mid midi amr m4b")
            put(PACKAGE, "apk apks apkm xapk")
            put(ARCHIVE, "zip 7z rar tar gz tgz bz2 xz zst lz4 jar xpi")
            put(PDF, "pdf")
            put(FONT, "ttf otf ttc woff woff2")
            put(TEXT, "txt org md log json xml opml html htm css js kt java py sh el csv tsv yaml yml ini conf")
            put(DOCUMENT, "epub mobi azw3 fb2 djvu doc docx odt rtf xls xlsx ods ppt pptx odp")
        }

        fun of(name: String): SkFileKind {
            val ending = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            if (ending.isEmpty())
                return OTHER
            ENDINGS[ending]?.let { return it }
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ending) ?: return OTHER
            return when (mime.substringBefore('/')) {
                "image" -> PICTURE
                "video" -> VIDEO
                "audio" -> AUDIO
                "text" -> TEXT
                else -> OTHER
            }
        }
    }
}

enum class SkFileGroup(@StringRes val label: Int, @DrawableRes val icon: Int, val role: SkRole) {
    PICTURES(R.string.sk_fd_kind_pictures, R.drawable.sk_fd_picture, SkRole.FL_ROSE),
    VIDEOS(R.string.sk_fd_kind_videos, R.drawable.sk_fd_video, SkRole.FL_ORANGE),
    AUDIO(R.string.sk_fd_kind_audio, R.drawable.sk_fd_audio, SkRole.FL_GREEN),
    DOCUMENTS(R.string.sk_fd_kind_documents, R.drawable.sk_fd_document, SkRole.FL_LIGHT_BLUE),
    ARCHIVES(R.string.sk_fd_kind_archives, R.drawable.sk_fd_archive, SkRole.FL_VIOLET),
    APPS(R.string.sk_fd_kind_apps, R.drawable.sk_fd_package, SkRole.FL_RED),
    DIRECTORIES(R.string.sk_fd_kind_directories, R.drawable.sk_fd_directory, SkRole.FL_BLUE),
    OTHER(R.string.sk_fd_kind_other, R.drawable.sk_fd_file, SkRole.FL_BASE)
}

/** An entry of the list. Size and date are asked for once, when they are first needed. */
class SkFileItem(val file: File, val isDirectory: Boolean) {
    val name: String = file.name
    val kind: SkFileKind = if (isDirectory) SkFileKind.DIRECTORY else SkFileKind.of(name)
    val size: Long by lazy { if (isDirectory) 0L else file.length() }
    val modified: Long by lazy { file.lastModified() }
}

enum class SkFileOrder(@StringRes val label: Int, @DrawableRes val icon: Int) {
    NAME(R.string.sk_fd_order_name, R.drawable.sk_fd_order_name),
    NEWEST(R.string.sk_fd_order_newest, R.drawable.sk_fd_order_newest),
    LARGEST(R.string.sk_fd_order_largest, R.drawable.sk_fd_order_size),
    KIND(R.string.sk_fd_order_kind, R.drawable.sk_fd_order_kind);

    /** Directories always come first. */
    fun comparator(): Comparator<SkFileItem> {
        val names = Comparator<SkFileItem> { a, b -> naturally(a.name, b.name) }
        val by = when (this) {
            NAME -> names
            NEWEST -> compareByDescending<SkFileItem> { it.modified }.then(names)
            LARGEST -> compareByDescending<SkFileItem> { it.size }.then(names)
            KIND -> compareBy<SkFileItem> { it.kind.ordinal }
                .thenBy { it.name.substringAfterLast('.', "").lowercase(Locale.ROOT) }.then(names)
        }
        return compareBy<SkFileItem> { !it.isDirectory }.then(by)
    }

    companion object {
        /** Case is ignored, and a number counts as a number: 2 stands before 10. */
        fun naturally(a: String, b: String): Int {
            var i = 0
            var j = 0
            while (i < a.length && j < b.length) {
                if (a[i] in '0'..'9' && b[j] in '0'..'9') {
                    val from = i
                    val other = j
                    while (i < a.length && a[i] in '0'..'9') i++
                    while (j < b.length && b[j] in '0'..'9') j++
                    val one = a.substring(from, i).trimStart('0')
                    val two = b.substring(other, j).trimStart('0')
                    val c = if (one.length != two.length) one.length - two.length else one.compareTo(two)
                    if (c != 0) return c
                } else {
                    val c = a[i].lowercaseChar().compareTo(b[j].lowercaseChar())
                    if (c != 0) return c
                    i++
                    j++
                }
            }
            val rest = (a.length - i) - (b.length - j)
            return if (rest != 0) rest else a.compareTo(b)
        }
    }
}

enum class SkFileLook(@StringRes val label: Int, @DrawableRes val icon: Int) {
    COLUMNS(R.string.sk_fd_look_columns, R.drawable.sk_fd_look_columns),
    ONE_COLUMN(R.string.sk_fd_look_one_column, R.drawable.sk_fd_look_list),
    COMPACT(R.string.sk_fd_look_compact, R.drawable.sk_fd_look_compact),
    TILES(R.string.sk_fd_look_tiles, R.drawable.sk_fd_look_tiles),
    LARGE_TILES(R.string.sk_fd_look_large_tiles, R.drawable.sk_fd_look_large_tiles);

    val isTiles: Boolean get() = this == TILES || this == LARGE_TILES
}

/** The uses whose look is remembered separately. */
enum class SkFileUse { DIRECTORY, OPEN, PICTURES, SAVE }

/**
 * What the dialog remembers. The order, the hidden ones, the looks and the path of the tag list travel in
 * the export (the default preferences); the directories used last belong to this phone and do not.
 */
object SkFilePrefs {
    private const val ORDER = "sk_ui_fd_order"
    private const val HIDDEN = "sk_ui_fd_hidden"
    private const val LOOK = "sk_ui_fd_look_"
    const val TAG_LIST = "sk_ui_fd_tag_list"
    private const val USED = "used"
    private const val LAST = "last_"
    private const val USED_MOST = 6

    private val own by lazy { MainApplication.getContext().getSharedPreferences("sk_file_dialog", Context.MODE_PRIVATE) }

    var order: SkFileOrder
        get() = PrefUtils.getString(ORDER, "").let { s -> SkFileOrder.values().firstOrNull { it.name == s } } ?: SkFileOrder.NAME
        set(value) = PrefUtils.putString(ORDER, value.name)

    var hiddenShown: Boolean
        get() = PrefUtils.getBoolean(HIDDEN, false)
        set(value) = PrefUtils.putBoolean(HIDDEN, value)

    fun look(use: SkFileUse): SkFileLook =
        PrefUtils.getString(LOOK + use.name, "").let { s -> SkFileLook.values().firstOrNull { it.name == s } }
            ?: if (use == SkFileUse.PICTURES) SkFileLook.TILES else SkFileLook.COLUMNS

    fun setLook(use: SkFileUse, look: SkFileLook) = PrefUtils.putString(LOOK + use.name, look.name)

    fun last(use: SkFileUse): File? = own.getString(LAST + use.name, null)?.let { File(it) }?.takeIf { it.isDirectory }

    /** Up to six directories the dialog was finished in, without the open one and those that are gone. */
    fun used(here: File): List<File> =
        own.getString(USED, "").orEmpty().split('\n').filter { it.isNotEmpty() && it != here.path }
            .map { File(it) }.filter { it.isDirectory }.take(USED_MOST)

    fun finished(use: SkFileUse, directory: File) {
        val before = own.getString(USED, "").orEmpty().split('\n').filter { it.isNotEmpty() && it != directory.path }
        // One more than is shown: the open one is left out of the menu.
        own.edit().putString(LAST + use.name, directory.path)
            .putString(USED, (listOf(directory.path) + before).take(USED_MOST + 1).joinToString("\n")).apply()
    }
}

/** The tag list: an Org file whose path is a setting, read again when it has changed. */
object SkTagStore {
    private var cached: List<SkTag> = emptyList()
    private var cachedOf = ""

    @JvmStatic
    var path: String
        get() = PrefUtils.getString(SkFilePrefs.TAG_LIST, "")
        set(value) = PrefUtils.putString(SkFilePrefs.TAG_LIST, value.trim())

    @Synchronized
    fun tags(): List<SkTag> {
        val path = path
        if (path.isEmpty())
            return emptyList()
        val file = File(path)
        val state = "$path|${file.length()}|${file.lastModified()}"
        if (state != cachedOf) {
            cached = try {
                SkTagList.parse(file.readText())
            } catch (e: Exception) {
                emptyList()
            }
            cachedOf = state
        }
        return cached
    }
}

object SkPlaces {
    class Storage(val root: File, val name: String, val isInternal: Boolean)

    val internal: File get() = Environment.getExternalStorageDirectory()

    fun storages(context: Context): List<Storage> {
        val out = arrayListOf(Storage(internal, context.getString(R.string.sk_fd_internal), true))
        if (Build.VERSION.SDK_INT >= 30)
            for (v in (context.getSystemService(Context.STORAGE_SERVICE) as StorageManager).storageVolumes) {
                val root = v.directory
                if (root != null && !v.isPrimary && root.path != internal.path)
                    out.add(Storage(root, v.getDescription(context) ?: root.name, false))
            }
        return out
    }

    fun within(file: File, root: File): Boolean = file.path == root.path || file.path.startsWith(root.path.trimEnd('/') + "/")

    /** The present directory, or the nearest one above it that is there. */
    fun startIn(wanted: String?, use: SkFileUse): File {
        if (!wanted.isNullOrEmpty()) {
            var f: File? = tidy(wanted)
            while (f != null && f.path != "/" && !f.isDirectory)
                f = f.parentFile
            if (f != null && f.path != "/" && f.canRead())
                return f
        }
        return SkFilePrefs.last(use) ?: internal
    }

    /** A typed path: "/sdcard" and "~" are the phone's own storage. */
    fun tidy(typed: String): File {
        val p = typed.trim()
        val rest = listOf("/sdcard", "/mnt/sdcard", "/storage/self/primary", "~")
            .firstOrNull { p == it || p.startsWith("$it/") }?.let { p.substring(it.length) }
        val full = if (rest != null) internal.path + rest else p
        return File(if (full.length > 1) full.trimEnd('/') else full)
    }
}

/** Opens the dialog; the answer comes to onActivityResult as a "file:" address in the data. */
object SkFileDialog {
    const val FORM = "form"
    const val WHAT = "what"
    const val START = "start"
    const val NAME = "name"
    const val ENDINGS = "endings"
    const val SEVERAL = "several"
    const val BARS = "bars"
    const val FULL = "full"
    /** Every path that was chosen, where several may be. */
    const val PATHS = "paths"

    /** Without the access to all files the dialog cannot read them: then Android's picker is asked. */
    @JvmStatic
    fun canUse(context: Context): Boolean = when {
        Build.VERSION.SDK_INT >= 30 -> Environment.isExternalStorageManager()
        Build.VERSION.SDK_INT >= 26 -> context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        else -> false
    }

    private fun intent(activity: Activity, form: SkFileForm, @StringRes what: Int, start: String?): Intent =
        Intent(activity, SkFileActivity::class.java)
            .putExtra(FORM, form.name)
            .putExtra(WHAT, what)
            .putExtra(START, start)
            // The bars of the screen stay as they are behind the dialog.
            .putExtra(BARS, activity.window.decorView.systemUiVisibility)
            .putExtra(FULL, activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_FULLSCREEN != 0)

    @JvmStatic
    fun save(activity: Activity, @StringRes what: Int, name: String, start: String?): Intent =
        intent(activity, SkFileForm.SAVE, what, start).putExtra(NAME, name)

    @JvmStatic
    fun directory(activity: Activity, @StringRes what: Int, start: String?): Intent =
        intent(activity, SkFileForm.DIRECTORY, what, start)

    /** The files that can be taken are those with one of the endings; without any, all. */
    @JvmStatic
    fun open(activity: Activity, @StringRes what: Int, start: String?, several: Boolean, vararg endings: String): Intent =
        intent(activity, SkFileForm.OPEN, what, start).putExtra(SEVERAL, several).putExtra(ENDINGS, endings)

    /** The path of a "file:" address or of a stored path; null for an address of Android's picker. */
    @JvmStatic
    fun pathOf(address: String?): String? = when {
        address.isNullOrEmpty() -> null
        address.startsWith("/") -> address
        address.startsWith("file:") -> Uri.parse(address).path
        else -> null
    }

    /** A chosen directory, whichever dialog it was chosen in: a path, or the address of a tree. */
    @JvmStatic
    fun directoryOf(context: Context, address: String): DocumentFile? =
        pathOf(address)?.let { DocumentFile.fromFile(File(it)) } ?: DocumentFile.fromTreeUri(context, Uri.parse(address))

    /** A new file under exactly this name: a type that is known would append an ending of its own. */
    @JvmStatic
    fun create(directory: DocumentFile, name: String): DocumentFile? =
        directory.createFile(if (directory.uri.scheme == "file") "" else "application/octet-stream", name)
}
