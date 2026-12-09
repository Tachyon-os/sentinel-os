package dev.tachyon.sentinel.data

const val MAX_FAVS = 5

fun visibleApps(apps: List<AppEntry>, s: Settings, query: String, unlocked: Boolean, uses: Map<String, Int>): List<AppEntry> {
    val q = query.trim()
    val byLabel = compareBy<AppEntry> { it.label(s) }
    val order = when (s.sort) {
        Sort.AZ -> byLabel
        Sort.ZA -> byLabel.reversed()
        Sort.USAGE -> compareByDescending<AppEntry> { uses[it.key] ?: 0 }.then(byLabel)
        Sort.TYPE -> compareBy<AppEntry> { it.type(s).ordinal }.then(byLabel)
        Sort.CUSTOM -> compareBy<AppEntry> { s.order.indexOf(it.key).let { i -> if (i < 0) Int.MAX_VALUE else i } }.then(byLabel)
    }
    return apps.filter { a ->
        val shown = a.key !in s.hidden || (unlocked && (s.listHidden || (q.isNotEmpty() && s.hiddenSearch)))
        shown && (!s.favFilter || a.key in s.favs) && (s.catFilter == null || a.type(s) == s.catFilter) &&
            (q.isEmpty() || a.label(s).contains(q, ignoreCase = true) || a.name.contains(q, ignoreCase = true))
    }.sortedWith(order)
}

fun dockApps(apps: List<AppEntry>, s: Settings): List<AppEntry> {
    val byKey = apps.associateBy { it.key }
    return s.favs.filter { it !in s.hidden }.mapNotNull { byKey[it] }.take(MAX_FAVS)
}

/** Drops references to apps that are no longer installed. */
fun Settings.pruned(existing: Set<String>): Settings = copy(
    favs = favs.filter { it in existing },
    hidden = hidden.filter { it in existing },
    order = order.filter { it in existing },
    labels = labels.filterKeys { it in existing },
    categories = categories.filterKeys { it in existing },
)

fun Settings.toggleFav(key: String): Settings = when {
    key in favs -> copy(favs = favs - key)
    favs.count { it !in hidden } >= MAX_FAVS -> this
    else -> copy(favs = favs + key)
}

/** Swaps [key] with its neighbour in direction [dir]; unchanged at the edges or when absent. */
fun List<String>.move(key: String, dir: Int): List<String> {
    val i = indexOf(key); val j = i + dir
    if (i < 0 || j !in indices) return this
    return toMutableList().apply { this[i] = this[j]; this[j] = key }
}
