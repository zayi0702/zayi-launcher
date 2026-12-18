package id.zayi.launcher

import id.zayi.launcher.data.AppEntry
import id.zayi.launcher.data.batteryText
import id.zayi.launcher.data.changelogPages
import id.zayi.launcher.data.clampPage
import id.zayi.launcher.data.favoriteApps
import id.zayi.launcher.data.hiddenApps
import id.zayi.launcher.data.isNewerVersion
import id.zayi.launcher.data.pageCount
import id.zayi.launcher.data.pageSlice
import id.zayi.launcher.data.parseChangelog
import id.zayi.launcher.data.parseReleaseNotesSha256
import id.zayi.launcher.data.plainReleaseNotes
import id.zayi.launcher.data.searchApps
import id.zayi.launcher.data.sortApps
import id.zayi.launcher.data.toggleFavorite
import id.zayi.launcher.data.updateBadgeVersion
import id.zayi.launcher.data.updateButtonLabel
import id.zayi.launcher.data.visibleApps
import id.zayi.launcher.data.wifiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    private fun app(label: String, pkg: String = label.lowercase()) =
        AppEntry(label, "com.example.$pkg", "com.example.$pkg.Main")

    private val apps = listOf(
        app("Reader"), app("Recipes"), app("Browser"),
        app("Calendar"), app("Camera"), app("Clock"),
    )

    @Test
    fun pagingCountsAndClamps() {
        assertEquals(1, pageCount(0, 20))
        assertEquals(1, pageCount(20, 20))
        assertEquals(2, pageCount(21, 20))
        assertEquals(5, pageCount(100, 20))
        assertEquals(0, clampPage(-3, 100, 20))
        assertEquals(4, clampPage(99, 100, 20))
        assertEquals(0, clampPage(3, 0, 20))
    }

    @Test
    fun pageSliceReturnsOnePage() {
        val items = (1..25).toList()
        assertEquals((1..20).toList(), pageSlice(items, 0, 20))
        assertEquals((21..25).toList(), pageSlice(items, 1, 20))
        // Past the end clamps to the last page.
        assertEquals((21..25).toList(), pageSlice(items, 9, 20))
        assertEquals(emptyList<Int>(), pageSlice(emptyList<Int>(), 0, 20))
    }

    @Test
    fun sortIsByNameThenPackage() {
        val sorted = sortApps(listOf(app("banana"), app("Apple"), app("cherry")))
        assertEquals(listOf("Apple", "banana", "cherry"), sorted.map { it.label })
    }

    @Test
    fun searchStartsWithFirstThenHolds() {
        val found = searchApps(apps, "ca")
        assertEquals(listOf("Calendar", "Camera"), found.map { it.label })
        val holds = searchApps(apps, "ead")
        assertEquals(listOf("Reader"), holds.map { it.label })
        assertEquals(6, searchApps(apps, "  ").size)
        assertEquals(0, searchApps(apps, "zzz").size)
        // Case does not matter.
        assertEquals(
            listOf("Browser"),
            searchApps(apps, "BROW").map { it.label })
    }

    @Test
    fun favoritesKeepPickOrderAndToggle() {
        var favorites = emptyList<String>()
        favorites = toggleFavorite(favorites, apps[2].key)
        favorites = toggleFavorite(favorites, apps[0].key)
        assertEquals(listOf(apps[2].key, apps[0].key), favorites)
        assertEquals(
            listOf("Browser", "Reader"),
            favoriteApps(apps, favorites).map { it.label })
        favorites = toggleFavorite(favorites, apps[2].key)
        assertEquals(listOf(apps[0].key), favorites)
        // A gone app drops out, the rest stay.
        assertEquals(
            listOf("Reader"),
            favoriteApps(apps, listOf("gone/app", apps[0].key))
                .map { it.label })
    }

    @Test
    fun hiddenAppsLeaveDrawerAndListInSettings() {
        val hidden = setOf(apps[0].key, apps[3].key)
        assertEquals(
            listOf("Browser", "Camera", "Clock", "Recipes"),
            visibleApps(apps, hidden).map { it.label })
        assertEquals(
            listOf("Calendar", "Reader"),
            hiddenApps(apps, hidden).map { it.label })
    }

    @Test
    fun batteryAndWifiWords() {
        assertEquals("Battery 82%", batteryText(82, false))
        assertEquals("Battery 82%, charging", batteryText(82, true))
        assertEquals("Battery 100%", batteryText(140, false))
        assertEquals("Wi-Fi off", wifiText(false, false, null))
        assertEquals(
            "Wi-Fi on, not connected", wifiText(true, false, null))
        assertEquals("Wi-Fi: HomeNet", wifiText(true, true, "\"HomeNet\""))
        assertEquals("Wi-Fi on", wifiText(true, true, "<unknown ssid>"))
        assertEquals("Wi-Fi on", wifiText(true, true, null))
    }

    @Test
    fun versionCompareIsNumeric() {
        assertTrue(isNewerVersion("1.0.1", "1.0.0"))
        assertTrue(isNewerVersion("v1.10.0", "1.9.9"))
        assertFalse(isNewerVersion("1.0.0", "1.0.0"))
        assertFalse(isNewerVersion("0.9.9", "1.0.0"))
    }

    @Test
    fun badgeClearsWhenInstalledCatchesUp() {
        assertEquals("1.0.1", updateBadgeVersion("1.0.1", "1.0.0"))
        assertNull(updateBadgeVersion("1.0.0", "1.0.0"))
        assertNull(updateBadgeVersion("", "1.0.0"))
    }

    @Test
    fun updateButtonStates() {
        assertEquals(
            "Check for updates",
            updateButtonLabel(null, false, false))
        assertEquals(
            "Checking", updateButtonLabel(null, true, false))
        assertEquals(
            "Download update 1.0.1",
            updateButtonLabel("1.0.1", false, false))
        assertEquals(
            "Downloading update",
            updateButtonLabel("1.0.1", false, true))
        assertEquals(
            "Install update 1.0.1",
            updateButtonLabel("1.0.1", false, false, "1.0.1"))
    }

    @Test
    fun releaseNotesHashAndPlainText() {
        val hash = "a".repeat(64)
        assertEquals(hash, parseReleaseNotesSha256("SHA-256: $hash"))
        val plain = plainReleaseNotes(
            "## 1.0.1\n\n- Faster pages\n\nSHA-256: $hash")
        assertTrue(plain.contains("Faster pages"))
        assertFalse(plain.contains(hash))
    }

    @Test
    fun changelogParsesReleases() {
        val releases = parseChangelog(
            "# Changelog\n\n## 1.0.0 — 2026-12-07\n\nFirst release.\n\n" +
                "- Home screen.\n- All apps.\n")
        assertEquals(1, releases.size)
        assertEquals("1.0.0", releases[0].version)
        assertEquals("2026-12-07", releases[0].date)
        assertTrue(releases[0].blocks.any { it.contains("Home screen") })
    }

    @Test
    fun changelogPagesFitBudget() {
        val blocks = List(10) { "x".repeat(76) }
        val pages = changelogPages(blocks, charsPerLine = 38, lineBudget = 9)
        // Each block costs 3 lines, so 3 blocks per page.
        assertEquals(listOf(3, 3, 3, 1), pages.map { it.size })
        assertEquals(blocks, pages.flatten())
    }

    @Test
    fun changelogPagesEmptyAndLongBlock() {
        assertEquals(listOf(emptyList<String>()), changelogPages(emptyList()))
        val long = "y".repeat(38 * 40)
        val pages = changelogPages(listOf("short", long, "short"))
        assertEquals(3, pages.size)
        assertEquals(listOf(long), pages[1])
    }
}
