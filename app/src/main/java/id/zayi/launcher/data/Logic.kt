package id.zayi.launcher.data

/**
 * Pure launcher logic. No Android types here, so unit tests
 * cover paging, search, favorites, and hidden apps directly.
 */

/** One launchable app. [key] is stable across restarts. */
data class AppEntry(
    val label: String,
    val packageName: String,
    val className: String,
) {
    // Computed once. Sort and search read these many times.
    val key: String = "$packageName/$className"
    val labelLower: String = label.lowercase()
}

/** Apps in name order. Same name: package order, so pages stay put. */
fun sortApps(apps: List<AppEntry>): List<AppEntry> =
    apps.sortedWith(
        compareBy<AppEntry> { it.labelLower }
            .thenBy { it.packageName }
            .thenBy { it.className })

/** Number of pages. An empty list still has one page. */
fun pageCount(total: Int, perPage: Int): Int {
    require(perPage > 0) { "perPage must be positive" }
    if (total <= 0) return 1
    return (total + perPage - 1) / perPage
}

/** Page number kept inside the list. Pages count from 0. */
fun clampPage(page: Int, total: Int, perPage: Int): Int =
    page.coerceIn(0, pageCount(total, perPage) - 1)

/** The items on one page. The page is clamped first. */
fun <T> pageSlice(items: List<T>, page: Int, perPage: Int): List<T> {
    require(perPage > 0) { "perPage must be positive" }
    val safe = clampPage(page, items.size, perPage)
    val from = safe * perPage
    if (from >= items.size) return emptyList()
    return items.subList(from, minOf(from + perPage, items.size))
}

/**
 * Search by name. Names that start with the text come first.
 * Other names that hold the text come after. Empty text
 * returns every app, in name order.
 */
fun searchApps(apps: List<AppEntry>, query: String): List<AppEntry> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return sortApps(apps)
    val starts = mutableListOf<AppEntry>()
    val holds = mutableListOf<AppEntry>()
    for (app in sortApps(apps)) {
        val label = app.labelLower
        when {
            label.startsWith(q) -> starts.add(app)
            label.contains(q) -> holds.add(app)
        }
    }
    return starts + holds
}

/** Add a favorite at the end, or take it out. Order is kept. */
fun toggleFavorite(favorites: List<String>, key: String): List<String> =
    if (key in favorites) favorites - key else favorites + key

/** Favorite apps in the order the user picked them. Gone apps drop out. */
fun favoriteApps(
    apps: List<AppEntry>,
    favorites: List<String>,
): List<AppEntry> {
    val byKey = apps.associateBy { it.key }
    return favorites.mapNotNull { byKey[it] }
}

/** Apps for the drawer and search: hidden apps stay out. */
fun visibleApps(
    apps: List<AppEntry>,
    hidden: Set<String>,
): List<AppEntry> = sortApps(apps.filter { it.key !in hidden })

/** Hidden apps that still exist, in name order, for Settings. */
fun hiddenApps(
    apps: List<AppEntry>,
    hidden: Set<String>,
): List<AppEntry> = sortApps(apps.filter { it.key in hidden })

/** Battery line, for example "Battery 82%" or "Battery 82%, charging". */
fun batteryText(percent: Int, charging: Boolean): String {
    val safe = percent.coerceIn(0, 100)
    return if (charging) "Battery $safe%, charging" else "Battery $safe%"
}

/**
 * Wi-Fi line in plain words. A missing name is normal: Android
 * hides the name without location permission. Then the line
 * says only that Wi-Fi is on.
 */
fun wifiText(wifiOn: Boolean, connected: Boolean, ssid: String?): String {
    if (!wifiOn) return "Wi-Fi off"
    if (!connected) return "Wi-Fi on, not connected"
    val name = ssid?.trim()?.trim('"')?.takeIf {
        it.isNotBlank() && it != "<unknown ssid>"
    }
    return if (name != null) "Wi-Fi: $name" else "Wi-Fi on"
}

/** Grid columns for an icon size choice. */
enum class IconSize(val label: String, val columns: Int, val iconDp: Int) {
    NORMAL("Normal", 4, 56),
    BIG("Big", 3, 72),
}

/**
 * Split changelog blocks into pages that fit on screen.
 * No scroll on e-ink. Each block costs its wrapped lines
 * plus one blank line. A long block gets a page alone.
 */
fun changelogPages(
    blocks: List<String>,
    charsPerLine: Int = 38,
    lineBudget: Int = 24,
): List<List<String>> {
    if (blocks.isEmpty()) return listOf(emptyList())
    val pages = mutableListOf<List<String>>()
    var current = mutableListOf<String>()
    var used = 0
    for (block in blocks) {
        val lines = block.lines().sumOf { line ->
            maxOf(1, (line.length + charsPerLine - 1) / charsPerLine)
        } + 1
        if (current.isNotEmpty() && used + lines > lineBudget) {
            pages.add(current)
            current = mutableListOf()
            used = 0
        }
        current.add(block)
        used += lines
    }
    if (current.isNotEmpty()) pages.add(current)
    return pages
}
