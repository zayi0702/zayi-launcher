package id.zayi.launcher.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Every choice, on this device only. No account. No server.
 * Toggles hide, they do not remove.
 */
data class LauncherSettings(
    /** White on black instead of black on white. */
    val inverted: Boolean = false,
    val iconSize: IconSize = IconSize.NORMAL,
    val showDate: Boolean = true,
    val showBattery: Boolean = true,
    val showWifi: Boolean = true,
    /** Favorite app keys, in the order the user picked them. */
    val favorites: List<String> = emptyList(),
    /** Hidden app keys. */
    val hidden: Set<String> = emptySet(),
    val updateAvailableVersion: String = "",
    val lastUpdateCheckMs: Long = 0,
)

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("zayi_launcher_settings",
            Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private fun load(): LauncherSettings = LauncherSettings(
        inverted = prefs.getBoolean("inverted", false),
        iconSize = runCatching {
            IconSize.valueOf(prefs.getString("icon_size", "NORMAL") ?: "NORMAL")
        }.getOrDefault(IconSize.NORMAL),
        showDate = prefs.getBoolean("show_date", true),
        showBattery = prefs.getBoolean("show_battery", true),
        showWifi = prefs.getBoolean("show_wifi", true),
        // Keys hold a slash, never a newline, so one per line is safe.
        favorites = prefs.getString("favorites", "")
            ?.lines()?.filter { it.isNotBlank() } ?: emptyList(),
        hidden = prefs.getStringSet("hidden", emptySet()) ?: emptySet(),
        updateAvailableVersion = prefs.getString("update_version", "") ?: "",
        lastUpdateCheckMs = prefs.getLong("last_update_check", 0),
    )

    fun update(transform: (LauncherSettings) -> LauncherSettings) {
        val next = transform(_settings.value)
        if (next == _settings.value) return
        _settings.value = next
        prefs.edit()
            .putBoolean("inverted", next.inverted)
            .putString("icon_size", next.iconSize.name)
            .putBoolean("show_date", next.showDate)
            .putBoolean("show_battery", next.showBattery)
            .putBoolean("show_wifi", next.showWifi)
            .putString("favorites", next.favorites.joinToString("\n"))
            .putStringSet("hidden", next.hidden)
            .putString("update_version", next.updateAvailableVersion)
            .putLong("last_update_check", next.lastUpdateCheckMs)
            .apply()
    }
}
