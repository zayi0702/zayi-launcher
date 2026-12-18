package id.zayi.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.zayi.launcher.BuildConfig
import id.zayi.launcher.data.AppEntry
import id.zayi.launcher.data.AppRepository
import id.zayi.launcher.data.IconSize
import id.zayi.launcher.data.LauncherSettings
import id.zayi.launcher.data.UpdateChecker
import id.zayi.launcher.data.UpdateInfo
import id.zayi.launcher.data.batteryText
import id.zayi.launcher.data.changelogPages
import id.zayi.launcher.data.clampPage
import id.zayi.launcher.data.pageSlice
import id.zayi.launcher.data.parseChangelog
import id.zayi.launcher.data.searchApps
import id.zayi.launcher.data.updateButtonLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Updates come from this GitHub repo only. No mirror. */
const val UPDATE_REPO = "zayi0702/zayi-launcher"

// Made once. Formatters are safe to share.
private val TIME_FORMAT =
    DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val DATE_FORMAT =
    DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH)

/**
 * Paged app grid. The page size fits the space on screen.
 * One press replaces the whole page. No scroll, no swipe.
 * Cell height is fixed, so rows keep one rhythm.
 */
@Composable
fun AppGridPager(
    apps: List<AppEntry>,
    iconSize: IconSize,
    inverted: Boolean,
    repo: AppRepository,
    onLaunch: (AppEntry) -> Unit,
    onOptions: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var page by rememberSaveable(apps.size, iconSize) { mutableIntStateOf(0) }
    BoxWithConstraints(modifier) {
        // Pager bar 64dp plus one gap sits under the grid.
        val cellHeight = appCellHeightDp(iconSize)
        val gridHeight = maxHeight.value.toInt() - 64 - 12
        val rows = maxOf(1, (gridHeight + 12) / (cellHeight + 12))
        val perPage = iconSize.columns * rows
        val safePage = clampPage(page, apps.size, perPage)
        val items = pageSlice(apps, safePage, perPage)
        LaunchedEffect(perPage, safePage) {
            if (page != safePage) page = safePage
        }
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                for (rowItems in items.chunked(iconSize.columns)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Eink.Gap),
                    ) {
                        for (app in rowItems) {
                            AppCell(
                                app = app,
                                icon = remember(app.key) { repo.icon(app) },
                                iconSize = iconSize,
                                inverted = inverted,
                                onClick = { onLaunch(app) },
                                onLongClick = { onOptions(app) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(iconSize.columns - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(Eink.Gap))
            PagerBar(page = safePage, total = apps.size, perPage = perPage) {
                page = it
            }
        }
    }
}

/**
 * Home: wordmark, serif clock, date, status, rule, favorites,
 * main buttons. Left-aligned, one column, print rhythm.
 */
@Composable
fun HomeScreen(
    settings: LauncherSettings,
    favorites: List<AppEntry>,
    repo: AppRepository,
    updateBadge: String?,
    onAllApps: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onOptions: (AppEntry) -> Unit,
) {
    // Clock updates once per minute. Nothing moves between.
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            val waitMs = (60 - now.second) * 1000L -
                now.nano / 1_000_000L + 50L
            delay(waitMs.coerceAtLeast(250L))
        }
    }
    // Read only what Home shows. Hidden lines cost no work.
    val battery = remember(now, settings.showBattery) {
        if (settings.showBattery) repo.battery() else null
    }
    val wifi = remember(now, settings.showWifi) {
        if (settings.showWifi) repo.wifiLine() else null
    }
    val timeText = remember(now) { now.format(TIME_FORMAT) }
    val dateText = remember(now) { now.format(DATE_FORMAT) }

    Column(
        Modifier.fillMaxSize()
            .padding(horizontal = Eink.PagePadding, vertical = 20.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel("Zayi Launcher", Modifier.weight(1f))
            if (updateBadge != null) {
                UpdateDot()
                Spacer(Modifier.width(8.dp))
                Text(
                    "Update $updateBadge",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = timeText,
            style = MaterialTheme.typography.displayLarge,
        )
        if (settings.showDate) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        val extras = mutableListOf<String>()
        if (battery != null) {
            extras.add(batteryText(battery.first, battery.second))
        }
        if (wifi != null) extras.add(wifi)
        if (extras.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = extras.joinToString("  ·  "),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(20.dp))
        Rule(thick = true)
        Spacer(Modifier.height(16.dp))

        if (favorites.isEmpty()) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                SectionLabel("Favorites · 0")
                Spacer(Modifier.height(16.dp))
                StateBox(
                    title = "No favorite apps yet.",
                    note = "Open All apps. Press and hold an app. " +
                        "Tap Add to favorites.",
                    actionText = "Open All apps",
                    onAction = onAllApps,
                )
            }
        } else {
            SectionLabel("Favorites · ${favorites.size}")
            Spacer(Modifier.height(12.dp))
            AppGridPager(
                apps = favorites,
                iconSize = settings.iconSize,
                inverted = settings.inverted,
                repo = repo,
                onLaunch = onLaunch,
                onOptions = onOptions,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(Eink.Gap))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Eink.Gap),
        ) {
            EinkButton(
                text = "All apps",
                onClick = onAllApps,
                filled = true,
                modifier = Modifier.weight(1f),
                minHeightDp = 64,
            )
            EinkButton(
                text = "Search",
                onClick = onSearch,
                modifier = Modifier.weight(1f),
                minHeightDp = 64,
            )
            EinkButton(
                text = "Settings",
                onClick = onSettings,
                showRedDot = updateBadge != null,
                modifier = Modifier.weight(1f),
                minHeightDp = 64,
            )
        }
    }
}

/** All apps drawer: paged grid, Previous and Next only. */
@Composable
fun DrawerScreen(
    settings: LauncherSettings,
    apps: List<AppEntry>,
    repo: AppRepository,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onOptions: (AppEntry) -> Unit,
) {
    Column(
        Modifier.fillMaxSize()
            .padding(horizontal = Eink.PagePadding, vertical = 20.dp),
    ) {
        ScreenHeader(title = "All apps", onBack = onBack)
        Spacer(Modifier.height(16.dp))
        if (apps.isEmpty()) {
            SectionLabel("Apps · 0")
            Spacer(Modifier.height(16.dp))
            StateBox(
                title = "No apps to show.",
                note = "Hidden apps stay out of this list. " +
                    "Show them again in Settings.",
                actionText = "Open Settings",
                onAction = onSettings,
            )
            Spacer(Modifier.weight(1f))
        } else {
            SectionLabel("Apps · ${apps.size}")
            Spacer(Modifier.height(12.dp))
            AppGridPager(
                apps = apps,
                iconSize = settings.iconSize,
                inverted = settings.inverted,
                repo = repo,
                onLaunch = onLaunch,
                onOptions = onOptions,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

/** Search: type a name, tap a big row. Results page too. */
@Composable
fun SearchScreen(
    settings: LauncherSettings,
    apps: List<AppEntry>,
    repo: AppRepository,
    onBack: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onOptions: (AppEntry) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val results = remember(apps, query) { searchApps(apps, query) }

    Column(
        Modifier.fillMaxSize()
            .padding(horizontal = Eink.PagePadding, vertical = 20.dp),
    ) {
        ScreenHeader(title = "Search apps", onBack = onBack)
        Spacer(Modifier.height(20.dp))
        SectionLabel("App name")
        Spacer(Modifier.height(8.dp))
        SearchField(
            query = query,
            onQueryChange = {
                query = it
                page = 0
            },
        )
        Spacer(Modifier.height(16.dp))
        if (results.isEmpty()) {
            SectionLabel("Results · 0")
            Spacer(Modifier.height(16.dp))
            StateBox(
                title = "No app has that name.",
                note = "Check the spelling, or clear the search " +
                    "to see every app.",
                actionText = "Clear search",
                onAction = {
                    query = ""
                    page = 0
                },
            )
            Spacer(Modifier.weight(1f))
        } else {
            SectionLabel(
                if (query.isBlank()) {
                    "All apps · ${results.size}"
                } else {
                    "Results · ${results.size}"
                },
            )
            Spacer(Modifier.height(8.dp))
            // Rows per page from real height. A fixed count
            // clipped the last row on shorter screens.
            BoxWithConstraints(Modifier.weight(1f)) {
                val perPage = maxOf(1, (maxHeight.value.toInt() - 76) / 77)
                val safePage = clampPage(page, results.size, perPage)
                Column {
                    for (app in pageSlice(results, safePage, perPage)) {
                        AppRow(
                            app = app,
                            repo = repo,
                            inverted = settings.inverted,
                            onClick = { onLaunch(app) },
                            onLongClick = { onOptions(app) },
                        )
                    }
                }
                LaunchedEffect(perPage, safePage) {
                    if (page != safePage) page = safePage
                }
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    PagerBar(
                        page = safePage,
                        total = results.size,
                        perPage = perPage,
                        onPage = { page = it },
                    )
                }
            }
            return@Column
        }
        Spacer(Modifier.height(Eink.Gap))
        PagerBar(
            page = 0,
            total = results.size,
            perPage = 1,
            onPage = { page = it },
        )
    }
}

/**
 * Search field, e-ink style: one 2dp border, 4dp when focused,
 * big text, a Clear button when text is present. No floating
 * label. The label sits above the field, once.
 */
@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val fg = MaterialTheme.colorScheme.onBackground
    val bg = MaterialTheme.colorScheme.background
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp)
            .background(bg)
            .border(
                if (focused) Eink.FocusBorder else Eink.Border,
                fg,
                RoundedCornerShape(Eink.Radius),
            )
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(color = fg),
            cursorBrush = SolidColor(fg),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {}),
            modifier = Modifier.weight(1f)
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = "App name" },
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            "Type an app name",
                            style = MaterialTheme.typography.bodyLarge
                                .copy(fontSize = MaterialTheme.typography
                                    .titleLarge.fontSize),
                            color = muted,
                        )
                    }
                    inner()
                }
            },
        )
        if (query.isNotEmpty()) {
            EinkButton(
                text = "Clear",
                onClick = { onQueryChange("") },
            )
        }
    }
}

/**
 * One big app row for search and hidden apps. Hairline under,
 * icon tile left, name 17sp. Press inverts the whole row.
 */
@Composable
fun AppRow(
    app: AppEntry,
    repo: AppRepository,
    inverted: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    trailingText: String? = null,
    onTrailing: (() -> Unit)? = null,
) {
    val fg = MaterialTheme.colorScheme.onBackground
    val bg = MaterialTheme.colorScheme.background
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    Column {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = 76.dp)
                .background(if (pressed) fg else bg)
                .border(
                    if (focused) Eink.FocusBorder else 0.dp,
                    if (focused) fg else Color.Transparent,
                )
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onLongClick,
                )
                .semantics { contentDescription = app.label }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppIconTile(
                app = app,
                icon = remember(app.key) { repo.icon(app) },
                iconDp = 40,
                inverted = inverted,
                pressed = pressed,
            )
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (pressed) bg else fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (trailingText != null && onTrailing != null) {
                EinkButton(text = trailingText, onClick = onTrailing)
            }
        }
        Rule()
    }
}

/**
 * Press-and-hold options. Full screen. Icon and name first,
 * main action filled, Uninstall last under a rule.
 */
@Composable
fun OptionsScreen(
    app: AppEntry,
    icon: ImageBitmap?,
    inverted: Boolean,
    isFavorite: Boolean,
    isHidden: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onToggleHidden: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize()
            .padding(horizontal = Eink.PagePadding, vertical = 20.dp),
    ) {
        ScreenHeader(title = "App options", onBack = onBack)
        Spacer(Modifier.height(24.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            AppIconTile(
                app = app,
                icon = icon,
                iconDp = 64,
                inverted = inverted,
            )
            Column(Modifier.weight(1f)) {
                Text(
                    app.label,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                val state = listOfNotNull(
                    if (isFavorite) "Favorite" else null,
                    if (isHidden) "Hidden" else null,
                )
                SectionLabel(
                    if (state.isEmpty()) {
                        "Not a favorite"
                    } else {
                        state.joinToString(" · ")
                    },
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        EinkButton(
            text = if (isFavorite) {
                "Remove from favorites"
            } else {
                "Add to favorites"
            },
            onClick = onToggleFavorite,
            filled = !isFavorite,
            modifier = Modifier.fillMaxWidth(),
            minHeightDp = 64,
        )
        Spacer(Modifier.height(Eink.Gap))
        EinkButton(
            text = "App info",
            onClick = onAppInfo,
            modifier = Modifier.fillMaxWidth(),
            minHeightDp = 64,
        )
        Spacer(Modifier.height(Eink.Gap))
        EinkButton(
            text = if (isHidden) "Show app" else "Hide app",
            onClick = onToggleHidden,
            modifier = Modifier.fillMaxWidth(),
            minHeightDp = 64,
        )
        Spacer(Modifier.height(8.dp))
        NoteText(
            if (isHidden) {
                "This app is hidden. Show app puts it back in " +
                    "All apps and Search."
            } else {
                "Hide app takes it out of All apps and Search. " +
                    "You can show it again in Settings."
            },
        )
        Spacer(Modifier.weight(1f))
        Rule()
        Spacer(Modifier.height(16.dp))
        SectionLabel("Remove")
        Spacer(Modifier.height(12.dp))
        EinkButton(
            text = "Uninstall",
            onClick = onUninstall,
            modifier = Modifier.fillMaxWidth(),
            minHeightDp = 64,
        )
        Spacer(Modifier.height(8.dp))
        NoteText("Android asks you to confirm before it removes the app.")
    }
}

/**
 * Settings in two pages. No scroll on e-ink.
 * Page 1: display. Page 2: home app, hidden apps, updates.
 */
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    updateBadge: String?,
    isDefaultHome: Boolean,
    hiddenCount: Int,
    onBack: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onSetDefaultHome: () -> Unit,
    onHiddenApps: () -> Unit,
    onCheckUpdates: () -> Unit,
    onChangelog: () -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    Column(
        Modifier.fillMaxSize()
            .padding(horizontal = Eink.PagePadding, vertical = 20.dp),
    ) {
        ScreenHeader(title = "Settings", onBack = onBack)
        Spacer(Modifier.height(20.dp))
        Column(Modifier.weight(1f)) {
            if (page == 0) {
                SectionLabel("Display")
                Spacer(Modifier.height(8.dp))
                Rule()
                ToggleRow(
                    title = "White on black",
                    note = "Inverted screen. Off is black on white.",
                    checked = settings.inverted,
                    onCheckedChange = { value ->
                        onUpdateSettings { it.copy(inverted = value) }
                    },
                )
                Spacer(Modifier.height(20.dp))
                SectionLabel("Icon size")
                Spacer(Modifier.height(8.dp))
                SegmentedControl(
                    options = IconSize.entries.map { it.label },
                    selectedIndex = IconSize.entries.indexOf(settings.iconSize),
                    onSelect = { index ->
                        onUpdateSettings {
                            it.copy(iconSize = IconSize.entries[index])
                        }
                    },
                )
                Spacer(Modifier.height(20.dp))
                SectionLabel("Home screen")
                Spacer(Modifier.height(8.dp))
                Rule()
                ToggleRow(
                    title = "Show date",
                    note = "Under the clock on Home.",
                    checked = settings.showDate,
                    onCheckedChange = { value ->
                        onUpdateSettings { it.copy(showDate = value) }
                    },
                )
                ToggleRow(
                    title = "Show battery",
                    note = "Battery percent on Home.",
                    checked = settings.showBattery,
                    onCheckedChange = { value ->
                        onUpdateSettings { it.copy(showBattery = value) }
                    },
                )
                ToggleRow(
                    title = "Show Wi-Fi",
                    note = "Wi-Fi name or Off on Home.",
                    checked = settings.showWifi,
                    onCheckedChange = { value ->
                        onUpdateSettings { it.copy(showWifi = value) }
                    },
                )
            } else {
                SectionLabel("Home app")
                Spacer(Modifier.height(12.dp))
                NoteText(
                    if (isDefaultHome) {
                        "Zayi Launcher is your home app. " +
                            "The Home button comes here."
                    } else {
                        "Zayi Launcher is not your home app yet."
                    },
                )
                Spacer(Modifier.height(12.dp))
                EinkButton(
                    text = if (isDefaultHome) {
                        "Home app is set"
                    } else {
                        "Set as home app"
                    },
                    onClick = onSetDefaultHome,
                    filled = !isDefaultHome,
                    enabled = !isDefaultHome,
                    modifier = Modifier.fillMaxWidth(),
                    minHeightDp = 64,
                )
                Spacer(Modifier.height(24.dp))
                SectionLabel("Apps")
                Spacer(Modifier.height(12.dp))
                EinkButton(
                    text = "Hidden apps · $hiddenCount",
                    onClick = onHiddenApps,
                    modifier = Modifier.fillMaxWidth(),
                    minHeightDp = 64,
                )
                Spacer(Modifier.height(24.dp))
                SectionLabel("App")
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Version ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    if (updateBadge != null) {
                        UpdateDot()
                        Text(
                            "Update $updateBadge waits",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                EinkButton(
                    text = "Check for updates",
                    onClick = onCheckUpdates,
                    filled = updateBadge != null,
                    showRedDot = updateBadge != null,
                    modifier = Modifier.fillMaxWidth(),
                    minHeightDp = 64,
                )
                Spacer(Modifier.height(Eink.Gap))
                EinkButton(
                    text = "What changed",
                    onClick = onChangelog,
                    modifier = Modifier.fillMaxWidth(),
                    minHeightDp = 64,
                )
            }
        }
        Spacer(Modifier.height(Eink.Gap))
        PagerBar(page = page, total = 2, perPage = 1, onPage = { page = it })
    }
}

/** Hidden apps. Show puts an app back in All apps. */
@Composable
fun HiddenScreen(
    settings: LauncherSettings,
    hidden: List<AppEntry>,
    repo: AppRepository,
    onBack: () -> Unit,
    onUnhide: (AppEntry) -> Unit,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    Column(
        Modifier.fillMaxSize()
            .padding(horizontal = Eink.PagePadding, vertical = 20.dp),
    ) {
        ScreenHeader(title = "Hidden apps", onBack = onBack)
        Spacer(Modifier.height(16.dp))
        if (hidden.isEmpty()) {
            SectionLabel("Hidden · 0")
            Spacer(Modifier.height(16.dp))
            StateBox(
                title = "No hidden apps.",
                note = "Press and hold an app in All apps, " +
                    "then tap Hide app.",
            )
            Spacer(Modifier.weight(1f))
        } else {
            SectionLabel("Hidden · ${hidden.size}")
            Spacer(Modifier.height(8.dp))
            BoxWithConstraints(Modifier.weight(1f)) {
                val perPage = maxOf(1, (maxHeight.value.toInt() - 76) / 77)
                val safePage = clampPage(page, hidden.size, perPage)
                Column {
                    for (app in pageSlice(hidden, safePage, perPage)) {
                        AppRow(
                            app = app,
                            repo = repo,
                            inverted = settings.inverted,
                            onClick = { onUnhide(app) },
                            onLongClick = { onUnhide(app) },
                            trailingText = "Show",
                            onTrailing = { onUnhide(app) },
                        )
                    }
                }
                LaunchedEffect(perPage, safePage) {
                    if (page != safePage) page = safePage
                }
                Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    PagerBar(
                        page = safePage,
                        total = hidden.size,
                        perPage = perPage,
                        onPage = { page = it },
                    )
                }
            }
            return@Column
        }
        Spacer(Modifier.height(Eink.Gap))
        PagerBar(
            page = 0,
            total = hidden.size,
            perPage = 1,
            onPage = { page = it },
        )
    }
}

/**
 * Update page: check, read what changed, download, install.
 * Checking shows a segmented bar. Download shows percent.
 * Error shows the reason and a Retry button. Installing
 * names the step. No spinner. No silent state.
 */
@Composable
fun UpdateScreen(
    updates: UpdateChecker,
    onBack: () -> Unit,
    onBadgeChange: (String) -> Unit,
) {
    var checking by remember { mutableStateOf(true) }
    var info by remember { mutableStateOf<UpdateInfo?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var installing by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var downloadedVersion by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(attempt) {
        checking = true
        error = null
        try {
            val fresh = updates.check(UPDATE_REPO)
            info = fresh
            onBadgeChange(fresh?.version ?: "")
            val ready = updates.downloadedUpdate(fresh?.version)
            downloadedVersion = ready?.version
            message = if (fresh == null) {
                "You have the newest version."
            } else {
                null
            }
        } catch (e: Exception) {
            error = e.message ?: "Could not check for updates."
        } finally {
            checking = false
        }
    }

    Column(
        Modifier.fillMaxSize()
            .padding(horizontal = Eink.PagePadding, vertical = 20.dp),
    ) {
        ScreenHeader(title = "App update", onBack = onBack)
        Spacer(Modifier.height(20.dp))
        SectionLabel("Installed · ${BuildConfig.VERSION_NAME}")
        Spacer(Modifier.height(16.dp))

        when {
            checking -> EinkProgress("Checking for updates", null)
            error != null -> StateBox(
                title = "Update check failed.",
                note = error!!,
                actionText = "Try again",
                onAction = { attempt++ },
            )
            info != null -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    UpdateDot()
                    Text(
                        "Version ${info!!.version} is ready.",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                if (info!!.changelog.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        info!!.changelog,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            message != null -> StateBox(
                title = "Up to date.",
                note = message!!,
            )
        }

        if (downloading) {
            Spacer(Modifier.height(20.dp))
            EinkProgress("Downloading update", progress)
        }
        if (!downloading && message != null && info != null) {
            Spacer(Modifier.height(16.dp))
            NoteText(message!!)
        }

        Spacer(Modifier.weight(1f))

        val current = info
        if (current != null && !checking && error == null) {
            EinkButton(
                text = when {
                    installing -> "Opening installer"
                    downloading -> "Downloading"
                    else -> updateButtonLabel(
                        current.version, checking, downloading,
                        downloadedVersion,
                    )
                },
                filled = true,
                enabled = !downloading && !installing,
                loading = downloading || installing,
                modifier = Modifier.fillMaxWidth(),
                minHeightDp = 64,
                onClick = {
                    if (downloadedVersion == current.version) {
                        installing = true
                        scope.launch {
                            try {
                                val ready = updates
                                    .downloadedUpdate(current.version)
                                if (ready == null) {
                                    message = "The saved file is gone. " +
                                        "Download again."
                                    downloadedVersion = null
                                } else if (!updates.canInstall()) {
                                    context.startActivity(
                                        updates.installPermissionIntent())
                                    message = "Allow installs for " +
                                        "Zayi Launcher, then tap " +
                                        "Install again."
                                } else if (!updates.install(ready.file)) {
                                    message = "The installer did not " +
                                        "open. Try again."
                                } else {
                                    message = "Follow the Android " +
                                        "installer to finish."
                                }
                            } finally {
                                installing = false
                            }
                        }
                    } else {
                        downloading = true
                        progress = 0f
                        message = null
                        scope.launch {
                            try {
                                updates.download(current) { done, total ->
                                    progress = if (total > 0) {
                                        done.toFloat() / total
                                    } else {
                                        0f
                                    }
                                }
                                downloadedVersion = current.version
                                message = "Downloaded and checked. " +
                                    "Tap Install."
                            } catch (e: Exception) {
                                message = e.message
                                    ?: "Download failed. Try again."
                            } finally {
                                downloading = false
                            }
                        }
                    }
                },
            )
            Spacer(Modifier.height(Eink.Gap))
        }
        EinkButton(
            text = "Close",
            onClick = onBack,
            enabled = !downloading,
            modifier = Modifier.fillMaxWidth(),
            minHeightDp = 64,
        )
    }
}

/** Changelog, paged by block lines. No scroll. */
@Composable
fun ChangelogScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val pages = remember {
        val releases = runCatching {
            val text = context.assets.open("CHANGELOG.md")
                .bufferedReader().readText()
            parseChangelog(text)
        }.getOrDefault(emptyList())
        releases.flatMap { release ->
            changelogPages(release.blocks).map { blocks ->
                release to blocks
            }
        }
    }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val safePage = clampPage(page, pages.size, 1)
    Column(
        Modifier.fillMaxSize()
            .padding(horizontal = Eink.PagePadding, vertical = 20.dp),
    ) {
        ScreenHeader(title = "What changed", onBack = onBack)
        Spacer(Modifier.height(20.dp))
        if (pages.isEmpty()) {
            StateBox(
                title = "No changelog in this build.",
                note = "This build carries no release notes.",
            )
            Spacer(Modifier.weight(1f))
        } else {
            val (release, blocks) = pages[safePage]
            Column(Modifier.weight(1f)) {
                SectionLabel(
                    "Version ${release.version}" +
                        if (release.date.isNotBlank()) {
                            " · ${release.date}"
                        } else {
                            ""
                        },
                )
                Spacer(Modifier.height(16.dp))
                for (block in blocks) {
                    Text(
                        block,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
        }
        Spacer(Modifier.height(Eink.Gap))
        PagerBar(
            page = safePage,
            total = pages.size,
            perPage = 1,
            onPage = { page = it },
        )
    }
}
