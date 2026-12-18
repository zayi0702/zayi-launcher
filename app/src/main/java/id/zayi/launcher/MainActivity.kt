package id.zayi.launcher

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import id.zayi.launcher.data.AppEntry
import id.zayi.launcher.data.AppRepository
import id.zayi.launcher.data.SettingsStore
import id.zayi.launcher.data.UpdateChecker
import id.zayi.launcher.data.favoriteApps
import id.zayi.launcher.data.hiddenApps
import id.zayi.launcher.data.toggleFavorite
import id.zayi.launcher.data.updateBadgeVersion
import id.zayi.launcher.data.updateCheckDue
import id.zayi.launcher.data.visibleApps
import id.zayi.launcher.ui.ChangelogScreen
import id.zayi.launcher.ui.DrawerScreen
import id.zayi.launcher.ui.HomeScreen
import id.zayi.launcher.ui.HiddenScreen
import id.zayi.launcher.ui.OptionsScreen
import id.zayi.launcher.ui.SearchScreen
import id.zayi.launcher.ui.SettingsScreen
import id.zayi.launcher.ui.UPDATE_REPO
import id.zayi.launcher.ui.UpdateScreen
import id.zayi.launcher.ui.ZayiLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ZayiApp : Application()

private enum class Screen {
    HOME, DRAWER, SEARCH, SETTINGS, HIDDEN, OPTIONS, UPDATE, CHANGELOG
}

class MainActivity : ComponentActivity() {
    private lateinit var store: SettingsStore
    private lateinit var repo: AppRepository
    private lateinit var updates: UpdateChecker
    private var homeSignal by mutableIntStateOf(0)
    private var resumeSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SettingsStore(applicationContext)
        repo = AppRepository(applicationContext)
        updates = UpdateChecker(applicationContext)
        checkUpdatesQuiet()
        setContent {
            val settings by store.settings.collectAsState()
            ZayiLauncherTheme(inverted = settings.inverted) {
                LauncherRoot(
                    store = store,
                    repo = repo,
                    updates = updates,
                    homeSignal = homeSignal,
                    resumeSignal = resumeSignal,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Home button: back to the home screen, in one update.
        homeSignal++
    }

    override fun onResume() {
        super.onResume()
        resumeSignal++
    }

    /** Quiet update check at launch when due. Badge only. */
    private fun checkUpdatesQuiet() {
        val settings = store.settings.value
        if (!updateCheckDue(
                settings.lastUpdateCheckMs, System.currentTimeMillis())) {
            return
        }
        lifecycleScope.launch {
            runCatching {
                val fresh = updates.check(UPDATE_REPO)
                store.update {
                    it.copy(
                        updateAvailableVersion = fresh?.version ?: "",
                        lastUpdateCheckMs = System.currentTimeMillis(),
                    )
                }
            }
        }
    }
}

@Composable
private fun LauncherRoot(
    store: SettingsStore,
    repo: AppRepository,
    updates: UpdateChecker,
    homeSignal: Int,
    resumeSignal: Int,
) {
    val context = LocalContext.current
    val settings by store.settings.collectAsState()
    var screen by remember { mutableStateOf(Screen.HOME) }
    var optionsApp by remember { mutableStateOf<AppEntry?>(null) }
    var optionsReturn by remember { mutableStateOf(Screen.HOME) }
    var apps by remember { mutableStateOf(repo.loadApps()) }
    var isDefaultHome by remember { mutableStateOf(repo.isDefaultHome()) }

    // Black bars on inverted screens, white bars otherwise.
    val activity = context as? ComponentActivity
    val bg = MaterialTheme.colorScheme.background
    // Only when invert changes, not on every recompose.
    LaunchedEffect(settings.inverted) {
        activity?.window?.let { window ->
            window.statusBarColor = bg.toArgb()
            window.navigationBarColor = bg.toArgb()
            val controller =
                WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = !settings.inverted
            controller.isAppearanceLightNavigationBars = !settings.inverted
        }
    }

    // Home button press goes home from any screen.
    LaunchedEffect(homeSignal) {
        if (homeSignal > 0) {
            screen = Screen.HOME
            optionsApp = null
        }
    }

    // Back from another app: only the home-app state can
    // change with no package broadcast. Installs, removals,
    // and changes arrive by broadcast below. No full reload
    // on every resume: that was a second load at cold start
    // and a stall on every return home.
    LaunchedEffect(resumeSignal) {
        if (resumeSignal > 0) {
            isDefaultHome = repo.isDefaultHome()
        }
    }
    val scope = rememberCoroutineScope()

    // Installs and removals update the list at once.
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                // Reload off the main thread. Drop only the
                // changed package's icons, not every icon.
                val pkg = intent.data?.schemeSpecificPart
                scope.launch {
                    val fresh = withContext(Dispatchers.IO) {
                        repo.clearIconCache(pkg)
                        repo.loadApps()
                    }
                    apps = fresh
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        context.registerReceiver(receiver, filter)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    fun goBack() {
        screen = when (screen) {
            Screen.OPTIONS -> optionsReturn
            Screen.HIDDEN, Screen.UPDATE, Screen.CHANGELOG -> Screen.SETTINGS
            else -> Screen.HOME
        }
        if (screen != Screen.OPTIONS) optionsApp = null
    }

    // Back on Home does nothing. A launcher must not close.
    BackHandler { if (screen != Screen.HOME) goBack() }

    fun toast(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }

    fun launch(app: AppEntry) {
        if (!repo.launch(app)) {
            toast("${app.label} could not open.")
            apps = repo.loadApps()
        }
    }

    fun openOptions(app: AppEntry, from: Screen) {
        optionsApp = app
        optionsReturn = from
        screen = Screen.OPTIONS
    }

    val badge = updateBadgeVersion(
        settings.updateAvailableVersion, BuildConfig.VERSION_NAME)
    val visible = remember(apps, settings.hidden) {
        visibleApps(apps, settings.hidden)
    }
    val favorites = remember(apps, settings.favorites) {
        favoriteApps(apps, settings.favorites)
    }
    val hidden = remember(apps, settings.hidden) {
        hiddenApps(apps, settings.hidden)
    }

    Box(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
    ) {
        when (screen) {
            Screen.HOME -> HomeScreen(
                settings = settings,
                favorites = favorites,
                repo = repo,
                updateBadge = badge,
                onAllApps = { screen = Screen.DRAWER },
                onSearch = { screen = Screen.SEARCH },
                onSettings = { screen = Screen.SETTINGS },
                onLaunch = ::launch,
                onOptions = { openOptions(it, Screen.HOME) },
            )
            Screen.DRAWER -> DrawerScreen(
                settings = settings,
                apps = visible,
                repo = repo,
                onBack = { screen = Screen.HOME },
                onSettings = { screen = Screen.SETTINGS },
                onLaunch = ::launch,
                onOptions = { openOptions(it, Screen.DRAWER) },
            )
            Screen.SEARCH -> SearchScreen(
                settings = settings,
                apps = visible,
                repo = repo,
                onBack = { screen = Screen.HOME },
                onLaunch = ::launch,
                onOptions = { openOptions(it, Screen.SEARCH) },
            )
            Screen.SETTINGS -> SettingsScreen(
                settings = settings,
                updateBadge = badge,
                isDefaultHome = isDefaultHome,
                hiddenCount = hidden.size,
                onBack = { screen = Screen.HOME },
                onUpdateSettings = { store.update(it) },
                onSetDefaultHome = {
                    if (!repo.requestDefaultHome()) {
                        toast("Home settings could not open.")
                    }
                },
                onHiddenApps = { screen = Screen.HIDDEN },
                onCheckUpdates = { screen = Screen.UPDATE },
                onChangelog = { screen = Screen.CHANGELOG },
            )
            Screen.HIDDEN -> HiddenScreen(
                settings = settings,
                hidden = hidden,
                repo = repo,
                onBack = { screen = Screen.SETTINGS },
                onUnhide = { app ->
                    store.update { it.copy(hidden = it.hidden - app.key) }
                },
            )
            Screen.OPTIONS -> {
                val app = optionsApp
                if (app == null) {
                    screen = Screen.HOME
                } else {
                    OptionsScreen(
                        app = app,
                        icon = repo.icon(app),
                        inverted = settings.inverted,
                        isFavorite = app.key in settings.favorites,
                        isHidden = app.key in settings.hidden,
                        onBack = { goBack() },
                        onToggleFavorite = {
                            store.update {
                                it.copy(
                                    favorites = toggleFavorite(
                                        it.favorites, app.key))
                            }
                            goBack()
                        },
                        onAppInfo = {
                            if (!repo.openAppInfo(app)) {
                                toast("App info could not open.")
                            }
                        },
                        onUninstall = {
                            if (!repo.uninstall(app)) {
                                toast("Uninstall could not open.")
                            }
                        },
                        onToggleHidden = {
                            store.update {
                                it.copy(
                                    hidden = if (app.key in it.hidden) {
                                        it.hidden - app.key
                                    } else {
                                        it.hidden + app.key
                                    })
                            }
                            goBack()
                        },
                    )
                }
            }
            Screen.UPDATE -> UpdateScreen(
                updates = updates,
                onBack = { screen = Screen.SETTINGS },
                onBadgeChange = { version ->
                    store.update {
                        it.copy(
                            updateAvailableVersion = version,
                            lastUpdateCheckMs = System.currentTimeMillis(),
                        )
                    }
                },
            )
            Screen.CHANGELOG -> ChangelogScreen(
                onBack = { screen = Screen.SETTINGS },
            )
        }
    }
}
