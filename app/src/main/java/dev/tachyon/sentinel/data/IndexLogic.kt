package dev.tachyon.sentinel.data

const val MAX_DOCK = 5
/** The fewest typed characters that can open an app on its own. */
const val AUTO_LAUNCH_MIN = 2
/** How long the INDEX waits after the last keystroke before opening a unique match. */
const val AUTO_LAUNCH_DELAY_MS = 400L
/** How long a query must be before a match in the middle of a name counts. */
const val AUTO_LAUNCH_ANYWHERE = 3

/** Text as search compares it: lower case, accents gone, so "camera" finds Câmera and "musica" Música. */
fun String.folded(): String = java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFD).replace(marks, "").lowercase()
private val marks = Regex("\\p{Mn}+")

/** How well [name] matches the folded query [q]: 0 the whole name, 1 its start, 2 the start of a later word, 3 anywhere; null not at all. */
fun matchRank(name: String, q: String): Int? {
    val n = name.folded()
    return when {
        n == q -> 0
        n.startsWith(q) -> 1
        n.split(' ', '-', '_', '.').drop(1).any { it.startsWith(q) } -> 2
        q in n -> 3
        else -> null
    }
}

/** The best of an app's label and its own name. */
private fun AppEntry.rank(s: Settings, q: String) = listOfNotNull(matchRank(label(s), q), matchRank(name, q)).minOrNull()

fun visibleApps(apps: List<AppEntry>, s: Settings, query: String, unlocked: Boolean, uses: Map<String, Int>): List<AppEntry> {
    val q = query.trim()
    val byLabel = compareBy<AppEntry> { it.label(s) }
    val order = when (s.sort) {
        Sort.AZ -> byLabel
        Sort.ZA -> byLabel.reversed()
        Sort.USAGE -> compareByDescending<AppEntry> { uses[it.key] ?: 0 }.then(byLabel)
        Sort.TYPE -> compareBy<AppEntry> { it.type(s).ordinal }.then(byLabel)
        Sort.CUSTOM -> s.order.withIndex().associate { it.value to it.index }.let { at -> compareBy<AppEntry> { at[it.key] ?: Int.MAX_VALUE }.then(byLabel) }
    }
    val shown = apps.filter { a ->
        a.key !in s.privateApps && (a.key !in s.hidden || (unlocked && (s.listHidden || (q.isNotEmpty() && s.hiddenSearch)))) &&
            (!s.favFilter || a.key in s.favs) && (s.catFilter == null || a.type(s) == s.catFilter)
    }
    if (q.isEmpty()) return shown.sortedWith(order)
    // searching, the best matches come first; each app is ranked once, not on every comparison
    val f = q.folded()
    return shown.mapNotNull { a -> a.rank(s, f)?.let { a to it } }.sortedWith(compareBy<Pair<AppEntry, Int>> { it.second }.thenBy(order) { it.first }).map { it.first }
}

/**
 * The app a typed query opens by itself, never a private or hidden one. The best kind of match decides ([matchRank]): an exact
 * label, then one starting with the query, then (from three letters) a later word or anywhere, so "gpt" opens ChatGPT.
 * Accents don't count: "camera" opens Câmera.
 * Two apps matching equally well open neither, so "chrome" picks Chrome over Chrome Beta but "gram" opens nothing
 * when both Instagram and Telegram are there.
 */
fun autoLaunchTarget(apps: List<AppEntry>, s: Settings, query: String): AppEntry? {
    val q = query.trim()
    if (q.length < AUTO_LAUNCH_MIN) return null
    val f = q.folded()
    val ranked = apps.filter { it.key !in s.hidden && it.key !in s.privateApps }.mapNotNull { a -> matchRank(a.label(s), f)?.let { a to it } }
        .filter { (_, r) -> r < 2 || q.length >= AUTO_LAUNCH_ANYWHERE }
    val best = ranked.minOfOrNull { it.second } ?: return null
    return ranked.filter { it.second == best }.singleOrNull()?.first
}

/** How many apps the launcher admits to: hidden ones are left out of every count, so nothing hints they exist. */
fun unitCount(apps: List<AppEntry>, s: Settings) = apps.count { it.key !in s.hidden && it.key !in s.privateApps }

fun dockApps(apps: List<AppEntry>, s: Settings): List<AppEntry> {
    val byKey = apps.associateBy { it.key }
    return s.dockKeys.filter { it !in s.hidden && it !in s.privateApps }.mapNotNull { byKey[it] }.take(MAX_DOCK)
}

/** Drops references to apps that are no longer installed. */
fun Settings.pruned(existing: Set<String>): Settings = copy(
    favs = favs.filter { it in existing },
    dock = dock?.filter { it in existing },
    customIcons = customIcons.filterKeys { it in existing },
    hidden = hidden.filter { it in existing },
    privateApps = privateApps.filter { it in existing },
    order = order.filter { it in existing },
    labels = labels.filterKeys { it in existing },
    categories = categories.filterKeys { it in existing },
)

/** The dock's own list, or the first favorites when none was set yet. */
val Settings.dockKeys: List<String> get() = dock ?: favs

private val Settings.dockFull get() = dockKeys.count { it !in hidden } >= MAX_DOCK

/** Favorites have no limit and never touch the dock (the dock's list is pinned first, so it cannot follow them). */
fun Settings.toggleFav(key: String): Settings = copy(favs = if (key in favs) favs - key else favs + key, dock = dockKeys)

/** Adds to or removes from the dock only; favorites stay as they are. Unchanged when the dock is full. */
fun Settings.toggleDock(key: String): Settings = when {
    key in dockKeys -> copy(dock = dockKeys - key)
    dockFull -> this
    else -> copy(dock = dockKeys + key)
}

fun Settings.moveInDock(key: String, dir: Int) = copy(dock = dockKeys.move(key, dir))

/** Puts [new] in [old]'s slot; [old] leaves the dock but stays a favorite. */
fun Settings.replaceInDock(old: String, new: String) = copy(dock = dockKeys.map { if (it == old) new else it }.distinct())

/** Swaps [key] with its neighbour in direction [dir]; unchanged at the edges or when absent. */
fun List<String>.move(key: String, dir: Int): List<String> {
    val i = indexOf(key); val j = i + dir
    if (i < 0 || j !in indices) return this
    return toMutableList().apply { this[i] = this[j]; this[j] = key }
}

/** The INDEX as it opens: filters cleared unless the user chose to keep them. Sort is a preference and stays. */
fun Settings.freshIndex() = if (keepFilters) this else copy(catFilter = null, favFilter = false)

/** The letter an app files under: accents dropped, anything that is not A–Z goes under '#'. */
fun letterOf(label: String): Char =
    java.text.Normalizer.normalize(label.trim().take(1), java.text.Normalizer.Form.NFD).firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'

/** The units whose name starts with [letter], in list order, for FOCUS SEARCH. */
fun underLetter(list: List<AppEntry>, s: Settings, letter: Char) = list.filter { letterOf(it.label(s)) == letter }

/** Each letter's first position in the list, for the alphabet strip. */
fun letterIndex(labels: List<String>): Map<Char, Int> = buildMap { labels.forEachIndexed { i, l -> putIfAbsent(letterOf(l), i) } }

/** Moves a unit into PRIVATE or back out. */
fun Settings.togglePrivate(key: String) = copy(privateApps = if (key in privateApps) privateApps - key else privateApps + key)

/** The private units, in name order. */
fun privateUnits(apps: List<AppEntry>, s: Settings) = apps.filter { it.key in s.privateApps }.sortedBy { it.label(s) }

/**
 * The INDEX's apps split into runs, each with the header over it (null for none): by kind when sorted by TYPE, by first letter
 * with LETTER HEADERS on an A–Z or Z–A sort, otherwise one run with no header.
 */
fun runsOf(apps: List<AppEntry>, s: Settings): List<Pair<String?, List<AppEntry>>> = when {
    s.sort == Sort.TYPE -> apps.groupConsecutive { "// ${it.type(s).title}" }
    s.idx.letterHeads && (s.sort == Sort.AZ || s.sort == Sort.ZA) -> apps.groupConsecutive { "${letterOf(it.label(s))}" }
    else -> listOf(null to apps)
}

private fun List<AppEntry>.groupConsecutive(head: (AppEntry) -> String): List<Pair<String?, List<AppEntry>>> {
    val out = mutableListOf<Pair<String?, MutableList<AppEntry>>>()
    for (a in this) { val h = head(a); if (out.lastOrNull()?.first != h) out += h to mutableListOf(); out.last().second += a }
    return out
}
