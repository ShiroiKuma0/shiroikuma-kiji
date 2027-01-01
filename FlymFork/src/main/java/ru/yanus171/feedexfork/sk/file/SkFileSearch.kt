/*
 * 白い熊: one search of a directory tree — walked once, filtered many times. Ported from 白い熊 書類管理
 * (SkSearchSession, SkSearchFilters), with plain files. The names under the directory are read once and
 * kept in memory; every further key and chip filters that list, and results appear while it still reads.
 * The rules of names and queries are in SkTagNames.kt.
 */
package ru.yanus171.feedexfork.sk.file

import android.content.Context
import ru.yanus171.feedexfork.R
import ru.yanus171.feedexfork.sk.SkRole
import ru.yanus171.feedexfork.sk.SkRoles
import ru.yanus171.feedexfork.sk.filter.FilterHead
import ru.yanus171.feedexfork.sk.filter.FilterLookPrefs
import ru.yanus171.feedexfork.sk.filter.FilterModel
import java.io.File
import java.util.concurrent.Executors

/** A line of the list: an entry, or the heading of what a search found in one directory. */
class SkFileRow(val item: SkFileItem?, val directory: File?, val label: String, val count: Int)

data class SkSearchSpec(val query: String, val isRegex: Boolean, val chips: Set<String>, val order: SkFileOrder)

object SkSearchChip {
    const val KIND = "k:"
    const val TAG = "t:"
    const val UNTAGGED = "u"
}

class SkSearchFacets(
    val found: Int,
    val total: Int,
    val isDone: Boolean,
    val error: String?,
    /** Counted before a kind is chosen: they are the shares of the bar. */
    val kinds: IntArray,
    val codes: List<Pair<String, Int>>,
    val years: List<Pair<String, Int>>,
    val tags: List<Pair<String, Int>>,
    val untagged: Int
)

/** The tags of all names under the directory, whatever is looked for: the most used first. */
class SkAllTags(val codes: List<Pair<String, Int>>, val years: List<Pair<String, Int>>, val words: List<Pair<String, Int>>)

/** [rows] is null while so much is found that only the finished list is worth sorting. */
class SkFileSearch(
    private val root: File,
    private val hidden: Boolean,
    private val onAllTags: (SkAllTags) -> Unit,
    private val onResult: (id: Int, rows: List<SkFileRow>?, facets: SkSearchFacets) -> Unit
) {
    private val lock = Any()
    private val directories = ArrayList<File>()
    private val names = ArrayList<String>()
    // The number of the directory, times two, and one more for a directory.
    private var marks = IntArray(1024)
    private var walked = false

    private val filter = Executors.newSingleThreadExecutor()
    @Volatile private var wanted = 0
    @Volatile private var closed = false
    private var running = -1
    private var spec: SkSearchSpec? = null
    private var query: SkTagQuery? = null
    private var tagChips = emptyList<String>()
    private var kindChips = emptySet<String>()
    private var scanned = 0
    private val found = ArrayList<SkFileItem>()
    private var counts = SkTagCounts()
    private val kindCounts = IntArray(SkFileGroup.values().size)
    private var allCounts = SkTagCounts()
    private var counted = 0
    private var countDone = false

    init {
        Thread({ walk() }, "sk-file-walk").apply { priority = Thread.MIN_PRIORITY }.start()
    }

    /** Look for this from now on; the number says in the results which search they belong to. */
    fun look(spec: SkSearchSpec): Int {
        val id = ++wanted
        filter.execute {
            this.spec = spec
            query = SkTagQuery.parse(spec.query, spec.isRegex, SkTagStore.tags())
            tagChips = spec.chips.filter { it.startsWith(SkSearchChip.TAG) }.map { SkTags.fold(it.substring(SkSearchChip.TAG.length)) }
            kindChips = spec.chips.filter { it.startsWith(SkSearchChip.KIND) }.toSet()
            running = id
            scanned = 0
            found.clear()
            counts = SkTagCounts()
            kindCounts.fill(0)
            advance()
        }
        return id
    }

    fun close() {
        closed = true
        filter.shutdownNow()
    }

    private fun walk() {
        val open = ArrayDeque<File>()
        open.add(root)
        var last = System.currentTimeMillis()
        while (open.isNotEmpty() && !closed) {
            val directory = open.removeLast()
            val inside = try {
                directory.list()
            } catch (e: Exception) {
                null
            } ?: continue
            val here = ArrayList<String>(inside.size)
            val isDirectory = ArrayList<Boolean>(inside.size)
            for (name in inside) {
                if (closed)
                    return
                if (!hidden && name.startsWith("."))
                    continue
                val file = File(directory, name)
                val d = file.isDirectory
                here.add(name)
                isDirectory.add(d)
                if (d)
                    open.add(file)
            }
            synchronized(lock) {
                val number = directories.size
                directories.add(directory)
                for (i in here.indices) {
                    if (names.size == marks.size)
                        marks = marks.copyOf(marks.size * 2)
                    marks[names.size] = number * 2 + if (isDirectory[i]) 1 else 0
                    names.add(here[i])
                }
            }
            if (System.currentTimeMillis() - last > INTERVAL_MS) {
                last = System.currentTimeMillis()
                wake()
            }
        }
        synchronized(lock) { walked = true }
        wake()
    }

    private fun wake() {
        if (!closed)
            try {
                filter.execute { advance() }
            } catch (ignored: Exception) {
                // Closed in between.
            }
    }

    private fun advance() {
        val query = query ?: return
        val spec = spec ?: return
        // A newer search is waiting: it starts over anyway.
        if (running != wanted)
            return
        val newNames: List<String>
        val newMarks: IntArray
        val where: List<File>
        val done: Boolean
        synchronized(lock) {
            newNames = names.subList(scanned, names.size).toList()
            newMarks = marks.copyOfRange(scanned, names.size)
            where = directories.toList()
            done = walked
        }
        for (i in newNames.indices) {
            if (i and 0x3FF == 0 && (running != wanted || closed))
                return
            val name = newNames[i]
            if (!query.matchesName(name))
                continue
            val facts = SkNameFacts(name)
            if (SkSearchChip.UNTAGGED in spec.chips && facts.parts.tags.isNotEmpty() || !tagChips.all { facts.hasTag(it) })
                continue
            val item = SkFileItem(File(where[newMarks[i] / 2], name), newMarks[i] and 1 == 1)
            val group = item.kind.group
            ++kindCounts[group.ordinal]
            if (kindChips.isNotEmpty() && SkSearchChip.KIND + group.name !in kindChips)
                continue
            found.add(item)
            counts.add(facts.parts, true)
        }
        scanned += newNames.size
        // With nothing asked for, the list stays the open directory; only the filters are shown.
        val asked = spec.query.isNotBlank() || spec.chips.isNotEmpty()
        val rows = if (asked && (done || found.size <= SOON_MOST)) rows(spec.order) else null
        if (closed || running != wanted)
            return
        onResult(running, rows, SkSearchFacets(found.size, scanned, done, query.error, kindCounts.clone(),
            SkTagCounts.sorted(counts.codes), SkTagCounts.sorted(counts.years), SkTagCounts.sorted(counts.words), counts.untagged))
        countAllTags()
    }

    private fun rows(order: SkFileOrder): List<SkFileRow> {
        val by = order.comparator()
        return found.groupBy { it.file.parentFile ?: root }.map { (directory, items) ->
            val label = if (directory.path == root.path) "/"
                else directory.path.substring(root.path.trimEnd('/').length + 1).split('/').joinToString(" ") { "/ $it" }
            SkFileRow(null, directory, label, items.size) to items
        }.sortedWith { a, b -> SkFileOrder.naturally(a.first.label, b.first.label) }
            .flatMap { (heading, items) -> listOf(heading) + items.sortedWith(by).map { SkFileRow(it, null, "", 0) } }
    }

    private fun countAllTags() {
        val newNames: List<String>
        synchronized(lock) {
            if (countDone)
                return
            newNames = names.subList(counted, names.size).toList()
            countDone = walked
        }
        counted += newNames.size
        for (name in newNames)
            if (name.contains(SkTags.SEPARATOR))
                allCounts.add(SkTagName.split(name), true)
        onAllTags(SkAllTags(SkTagCounts.sorted(allCounts.codes), SkTagCounts.sorted(allCounts.years), SkTagCounts.sorted(allCounts.words)))
    }

    companion object {
        private const val INTERVAL_MS = 400L
        private const val SOON_MOST = 3000
    }
}

/** The filters above the results: the kinds as the exclusive states, then codes, years and tags. */
object SkFileFilters {
    /** The key of this screen in FilterLookPrefs. Stored: never rename. */
    const val SCREEN = "files"
    private const val CHIPS_MOST = 80

    fun model(context: Context, facets: SkSearchFacets?, on: Set<String>): FilterModel {
        val model = FilterModel()
        val pins = FilterLookPrefs.pins(context, SCREEN).orEmpty()
        fun pinned(group: String): List<String> =
            (group + FilterLookPrefs.PIN_SEP).let { p -> pins.filter { it.startsWith(p) }.map { it.substring(p.length) } }
        if (facets != null) {
            model.found = facets.found
            model.total = facets.total
        }
        model.allColor = SkRoles.get(SkRole.FL_BASE)
        model.chosenState = on.firstOrNull { it.startsWith(SkSearchChip.KIND) }
        val pinnedKinds = pinned(FilterHead.GROUP_STATE)
        for (kind in SkFileGroup.values()) {
            val id = SkSearchChip.KIND + kind.name
            val count = facets?.kinds?.get(kind.ordinal) ?: 0
            if (count > 0 || id == model.chosenState || id in pinnedKinds)
                model.states.add(FilterModel.State(id, context.getString(kind.label), kind.icon, SkRoles.get(kind.role), count))
        }

        fun group(id: String, label: Int, icon: Int, role: SkRole, counted: List<Pair<String, Int>>, belongs: (String) -> Boolean, untagged: Boolean) {
            val ink = SkRoles.get(role)
            val group = FilterModel.Group(id, context.getString(label), icon, ink)
            val pinnedHere = pinned(id)
            if (untagged && ((facets?.untagged ?: 0) > 0 || SkSearchChip.UNTAGGED in on || SkSearchChip.UNTAGGED in pinnedHere))
                group.add(FilterModel.Chip(SkSearchChip.UNTAGGED, context.getString(R.string.sk_fd_untagged), icon, ink)
                    .count(facets?.untagged ?: 0).on(SkSearchChip.UNTAGGED in on)
                    .help(context.getString(R.string.sk_fd_untagged_help)).apply { movable = false })
            val counts = counted.toMap()
            val keys = LinkedHashSet<String>()
            counted.take(CHIPS_MOST).forEach { keys += SkSearchChip.TAG + it.first }
            // A chip that is on or pinned is always there, else it could not be switched off.
            on.filterTo(keys) { it.startsWith(SkSearchChip.TAG) && belongs(it.substring(SkSearchChip.TAG.length)) }
            pinnedHere.filterTo(keys) { it.startsWith(SkSearchChip.TAG) }
            for (key in keys) {
                val tag = key.substring(SkSearchChip.TAG.length)
                group.add(FilterModel.Chip(key, tag, icon, ink).count(counts[tag] ?: 0).on(key in on)
                    .help(context.getString(R.string.sk_fd_tag_help, tag)).apply { movable = false })
            }
            if (group.chips.isNotEmpty())
                model.groups.add(group)
        }
        group("codes", R.string.sk_fd_codes, R.drawable.sk_fd_code, SkRole.FL_ORANGE, facets?.codes.orEmpty(), { SkTags.isCode(it) }, false)
        group("years", R.string.sk_fd_years, R.drawable.sk_fd_year, SkRole.FL_GREEN, facets?.years.orEmpty(), { !SkTags.isCode(it) && SkTags.isYear(it) }, false)
        group("tags", R.string.sk_fd_way_tags, R.drawable.sk_fd_tag, SkRole.FILE_TAGS, facets?.tags.orEmpty(), { !SkTags.isCode(it) && !SkTags.isYear(it) }, true)
        return model
    }
}
