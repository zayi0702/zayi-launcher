package id.zayi.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.zayi.launcher.BuildConfig
import id.zayi.launcher.data.AppEntry
import id.zayi.launcher.data.AppRepository
import id.zayi.launcher.data.IconSize
import id.zayi.launcher.data.LauncherSettings
import id.zayi.launcher.data.UpdateChecker
import id.zayi.launcher.data.UpdateInfo
import id.zayi.launcher.data.batteryText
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

/**
 * Paged app grid. The page size fits the space on screen.
 * One press replaces the whole page. No scroll, no swipe.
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Eink.Gap)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            // Cell: icon + name (two lines) + padding.
            // Keep room at the bottom for the page bar.
            val cellHeight = iconSize.iconDp + 72
            val gridHeight = maxHeight.value.toInt() - 84
            val rows = maxOf(1, gridHeight / cellHeight)
            val perPage = iconSize.columns * rows
            val safePage = clampPage(page, apps.size, perPage)
            val items = pageSlice(apps, safePage, perPage)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (rowItems in items.chunked(iconSize.columns)) {
                    Row(Modifier.fillMaxWidth()) {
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
            // Pager sits under the grid. It needs the same
            // per-page count, so it reads it from here.
            LaunchedEffect(perPage, safePage) {
                if (page != safePage) page = safePage
            }
            PagerSlot(page = safePage, total = apps.size, perPage = perPage) {
                page = it
            }
        }
    }
}

/**
 * Pager bar pinned to the bottom of the grid area.
 * Kept separate so the grid math lives in one place.
 */
@Composable
private fun PagerSlot(
    page: Int,
    total: Int,
    perPage: Int,
    onPage: (Int) -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Column {
            Spacer(Modifier.height(Eink.Gap))
            PagerBar(page = page, total = total, perPage = perPage, onPage = onPage)
        }
    }
}

/** Home: clock, date, battery, Wi-Fi, favorites, main buttons. */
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
    val battery = remember(now) { repo.battery() }
    val wifi = remember(now) { repo.wifiLine() }
    val timeText = remember(now) {
        now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH))
    }
    val dateText = remember(now) {
        now.format(
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH))
    }

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        Text(
            text = timeText,
            style = MaterialTheme.typography.displayLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (settings.showDate) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        val extras = mutableListOf<String>()
        if (settings.showBattery) {
            extras.add(batteryText(battery.first, battery.second))
        }
        if (settings.showWifi) extras.add(wifi)
        if (extras.isNotEmpty()) {
            Text(
                text = extras.joinToString("   "),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (favorites.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "No favorite apps yet.",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                NoteText(
                    "Open All apps. Press and hold an app. " +
                        "Tap Add to favorites.")
            }
        } else {
            Text("Favorites", style = MaterialTheme.typography.titleMedium)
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

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Eink.Gap),
        ) {
            EinkButton(
                text = "All apps",
                onClick = onAllApps,
                filled = true,
                modifier = Modifier.weight(1f),
            )
            EinkButton(
                text = "Search",
                onClick = onSearch,
                modifier = Modifier.weight(1f),
            )
            EinkButton(
                text = "Settings",
                onClick = onSettings,
                showRedDot = updateBadge != null,
                modifier = Modifier.weight(1f),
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
    onLaunch: (AppEntry) -> Unit,
    onOptions: (AppEntry) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        ScreenHeader(title = "All apps", onBack = onBack)
        if (apps.isEmpty()) {
            NoteText("No apps to show.")
            NoteText("Hidden apps are in Settings.")
        } else {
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
    val perPage = 7
    val safePage = clampPage(page, results.size, perPage)
    val items = pageSlice(results, safePage, perPage)
    val fg = MaterialTheme.colorScheme.onBackground
    val bg = MaterialTheme.colorScheme.background

    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        ScreenHeader(title = "Search apps", onBack = onBack)
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                page = 0
            },
            label = { Text("App name") },
            placeholder = { Text("Type an app name") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {}),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = fg,
                unfocusedTextColor = fg,
                focusedContainerColor = bg,
                unfocusedContainerColor = bg,
                cursorColor = fg,
                focusedBorderColor = fg,
                unfocusedBorderColor = fg,
                focusedLabelColor = fg,
                unfocusedLabelColor = fg,
                focusedPlaceholderColor = fg,
                unfocusedPlaceholderColor = fg,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
        )
        if (results.isEmpty()) {
            NoteText("No app has that name.")
            Spacer(Modifier.weight(1f))
        } else {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Eink.Gap),
            ) {
                for (app in items) {
                    AppRow(
                        app = app,
                        repo = repo,
                        inverted = settings.inverted,
                        onClick = { onLaunch(app) },
                        onLongClick = { onOptions(app) },
                    )
                }
            }
        }
        PagerBar(
            page = safePage,
            total = results.size,
            perPage = perPage,
            onPage = { page = it },
        )
    }
}

/** One big app row for search and hidden apps. */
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
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(Eink.Radius))
            .border(Eink.Border, fg, RoundedCornerShape(Eink.Radius))
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        AppIcon(
            app = app,
            icon = remember(app.key) { repo.icon(app) },
            sizeDp = 48,
            inverted = inverted,
        )
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (trailingText != null && onTrailing != null) {
            EinkButton(text = trailingText, onClick = onTrailing)
        }
    }
}

/** Press-and-hold options. Full screen. Big bordered buttons. */
@Composable
fun OptionsScreen(
    app: AppEntry,
    isFavorite: Boolean,
    isHidden: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onToggleHidden: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        ScreenHeader(title = app.label, onBack = onBack)
        EinkButton(
            text = if (isFavorite) {
                "Remove from favorites"
            } else {
                "Add to favorites"
            },
            onClick = onToggleFavorite,
            modifier = Modifier.fillMaxWidth(),
        )
        EinkButton(
            text = "App info",
            onClick = onAppInfo,
            modifier = Modifier.fillMaxWidth(),
        )
        EinkButton(
            text = "Uninstall",
            onClick = onUninstall,
            modifier = Modifier.fillMaxWidth(),
        )
        EinkButton(
            text = if (isHidden) "Show app" else "Hide app",
            onClick = onToggleHidden,
            modifier = Modifier.fillMaxWidth(),
        )
        if (isHidden) {
            NoteText("This app is hidden. Show app puts it back.")
        } else {
            NoteText(
                "Hide app takes it out of All apps and Search. " +
                    "You can show it again in Settings.")
        }
    }
}

/** Settings: toggles, home app, hidden apps, version, updates. */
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
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        ScreenHeader(title = "Settings", onBack = onBack)

        ToggleRow(
            title = "White on black",
            note = "Inverted screen. Off is black on white.",
            checked = settings.inverted,
            onCheckedChange = { value ->
                onUpdateSettings { it.copy(inverted = value) }
            },
        )

        Text("Icon size", style = MaterialTheme.typography.titleMedium)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Eink.Gap),
        ) {
            for (size in IconSize.entries) {
                EinkButton(
                    text = size.label,
                    onClick = {
                        onUpdateSettings { it.copy(iconSize = size) }
                    },
                    filled = settings.iconSize == size,
                    modifier = Modifier.weight(1f),
                )
            }
        }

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

        Text("Home app", style = MaterialTheme.typography.titleMedium)
        NoteText(
            if (isDefaultHome) {
                "Zayi Launcher is your home app."
            } else {
                "Zayi Launcher is not your home app yet."
            })
        EinkButton(
            text = "Set as home app",
            onClick = onSetDefaultHome,
            modifier = Modifier.fillMaxWidth(),
        )

        EinkButton(
            text = "Hidden apps ($hiddenCount)",
            onClick = onHiddenApps,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("App", style = MaterialTheme.typography.titleMedium)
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
                Box(
                    Modifier.size(14.dp).clip(CircleShape)
                        .background(Eink.Red))
                Text(
                    "Update $updateBadge waits",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        EinkButton(
            text = "Check for updates",
            onClick = onCheckUpdates,
            showRedDot = updateBadge != null,
            modifier = Modifier.fillMaxWidth(),
        )
        EinkButton(
            text = "Changelog",
            onClick = onChangelog,
            modifier = Modifier.fillMaxWidth(),
        )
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
    val perPage = 7
    val safePage = clampPage(page, hidden.size, perPage)
    val items = pageSlice(hidden, safePage, perPage)
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        ScreenHeader(title = "Hidden apps", onBack = onBack)
        if (hidden.isEmpty()) {
            NoteText("No hidden apps.")
            NoteText(
                "Press and hold an app in All apps to hide it.")
            Spacer(Modifier.weight(1f))
        } else {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Eink.Gap),
            ) {
                for (app in items) {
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
        }
        PagerBar(
            page = safePage,
            total = hidden.size,
            perPage = perPage,
            onPage = { page = it },
        )
    }
}

/**
 * Update page: check, read what changed, download, install.
 * Download and Install are separate states. The file is
 * size-checked and hash-checked before install.
 * No spinner. Plain text says what happens.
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
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var downloadedVersion by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val fg = MaterialTheme.colorScheme.onBackground

    LaunchedEffect(Unit) {
        checking = true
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
            message = e.message ?: "Could not check for updates."
        } finally {
            checking = false
        }
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        ScreenHeader(title = "App update", onBack = onBack)
        NoteText("Installed version ${BuildConfig.VERSION_NAME}.")
        when {
            checking -> NoteText("Checking for updates.")
            info != null -> {
                Text(
                    "Version ${info!!.version} is ready.",
                    style = MaterialTheme.typography.titleMedium,
                )
                if (info!!.changelog.isNotBlank()) {
                    Text(
                        info!!.changelog,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        if (downloading) {
            // Static bar. It moves only when new bytes land.
            Box(
                Modifier.fillMaxWidth().height(24.dp)
                    .border(Eink.Border, fg, RoundedCornerShape(Eink.Radius)),
            ) {
                Box(
                    Modifier.fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(24.dp)
                        .background(fg))
            }
            NoteText("Downloading. ${(progress * 100).toInt()}%.")
        }
        if (message != null) NoteText(message!!)

        val current = info
        if (current != null && !checking) {
            EinkButton(
                text = updateButtonLabel(
                    current.version, checking, downloading,
                    downloadedVersion),
                filled = true,
                enabled = !downloading,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (downloadedVersion == current.version) {
                        scope.launch {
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
        }
        EinkButton(
            text = "Close",
            onClick = onBack,
            enabled = !downloading,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Changelog, one release per page. */
@Composable
fun ChangelogScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val releases = remember {
        runCatching {
            val text = context.assets.open("CHANGELOG.md")
                .bufferedReader().readText()
            parseChangelog(text)
        }.getOrDefault(emptyList())
    }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val safePage = clampPage(page, releases.size, 1)
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(Eink.Gap),
    ) {
        ScreenHeader(title = "What changed", onBack = onBack)
        if (releases.isEmpty()) {
            NoteText("No changelog in this build.")
            Spacer(Modifier.weight(1f))
        } else {
            val release = releases[safePage]
            Column(
                Modifier.weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Version ${release.version}" +
                        if (release.date.isNotBlank()) {
                            " · ${release.date}"
                        } else {
                            ""
                        },
                    style = MaterialTheme.typography.titleMedium,
                )
                for (block in release.blocks) {
                    Text(
                        block,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        PagerBar(
            page = safePage,
            total = releases.size,
            perPage = 1,
            onPage = { page = it },
        )
    }
}
