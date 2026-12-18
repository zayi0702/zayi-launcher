package id.zayi.launcher.data

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Reading the installed apps and opening them.
 * The drawer lists launchable activities. This app stays out
 * of its own drawer. Settings is one tap from Home.
 */
class AppRepository(private val context: Context) {

    // Bounded cache. 128px icons: big icon is 72dp, so 128px
    // is sharp on the B6 and uses half the memory of 192px.
    private val iconCache =
        object : LinkedHashMap<String, ImageBitmap?>(64, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: Map.Entry<String, ImageBitmap?>,
            ): Boolean = size > 96
        }

    fun loadApps(): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
        val found = runCatching {
            pm.queryIntentActivities(intent, 0)
        }.getOrDefault(emptyList())
        val apps = found.mapNotNull { info ->
            val activity = info.activityInfo ?: return@mapNotNull null
            if (activity.packageName == context.packageName) {
                return@mapNotNull null
            }
            val label = info.loadLabel(pm)?.toString()?.trim()
                ?.takeIf { it.isNotBlank() } ?: activity.packageName
            AppEntry(label, activity.packageName, activity.name)
        }.distinctBy { it.key }
        return sortApps(apps)
    }

    /** App icon as a bitmap, kept in memory. Null means no icon. */
    // Synchronized: package broadcasts clear on IO thread.
    @Synchronized
    fun icon(app: AppEntry): ImageBitmap? {
        if (iconCache.containsKey(app.key)) return iconCache[app.key]
        val bitmap = runCatching {
            val drawable = context.packageManager.getActivityIcon(
                ComponentName(app.packageName, app.className))
            val size = 128
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            bmp.asImageBitmap()
        }.getOrNull()
        iconCache[app.key] = bitmap
        return bitmap
    }

    /** Drop one package's icons, or all when package is null. */
    @Synchronized
    fun clearIconCache(packageName: String? = null) {
        if (packageName == null) {
            iconCache.clear()
        } else {
            iconCache.keys.removeAll { it.startsWith("$packageName/") }
        }
    }

    /** Open an app. False means Android could not open it. */
    fun launch(app: AppEntry): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.packageName, app.className))
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    /** System app-info page for one app. */
    fun openAppInfo(app: AppEntry): Boolean = runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${app.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    /** System uninstall ask for one app. Android confirms first. */
    fun uninstall(app: AppEntry): Boolean = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_DELETE,
                Uri.parse("package:${app.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    }.getOrDefault(false)

    /** True when this app is the home app now. */
    fun isDefaultHome(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = context.getSystemService(RoleManager::class.java)
            if (roles != null &&
                roles.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roles.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            context.packageManager.resolveActivity(
                intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        return resolved?.activityInfo?.packageName == context.packageName
    }

    /**
     * Ask Android to make this app the home app. The system
     * shows its own picker. Older Android opens Home settings.
     */
    fun requestDefaultHome(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = context.getSystemService(RoleManager::class.java)
            if (roles != null &&
                roles.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
                return runCatching {
                    context.startActivity(
                        roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    true
                }.getOrDefault(false)
            }
        }
        return runCatching {
            context.startActivity(
                Intent(Settings.ACTION_HOME_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    /** Battery percent and charging state, read once. */
    fun battery(): Pair<Int, Boolean> {
        val manager = context.getSystemService(BatteryManager::class.java)
        val percent = manager?.getIntProperty(
            BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val charging = manager?.isCharging ?: false
        return (if (percent in 0..100) percent else 0) to charging
    }

    /** Wi-Fi line in plain words. See [wifiText]. */
    fun wifiLine(): String {
        val wifi = context.applicationContext
            .getSystemService(WifiManager::class.java)
        val wifiOn = wifi?.isWifiEnabled ?: false
        var connected = false
        var ssid: String? = null
        if (wifiOn) {
            val connectivity = context.getSystemService(
                ConnectivityManager::class.java)
            val network = connectivity?.activeNetwork
            val caps = network?.let {
                connectivity.getNetworkCapabilities(it)
            }
            connected = caps?.hasTransport(
                NetworkCapabilities.TRANSPORT_WIFI) == true
            if (connected) {
                @Suppress("DEPRECATION")
                ssid = runCatching { wifi?.connectionInfo?.ssid }
                    .getOrNull()
            }
        }
        return wifiText(wifiOn, connected, ssid)
    }
}
