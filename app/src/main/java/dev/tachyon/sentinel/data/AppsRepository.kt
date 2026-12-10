package dev.tachyon.sentinel.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import android.util.LruCache
import dev.tachyon.sentinel.system.IconPacks
import dev.tachyon.sentinel.data.parseIconRef
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AppsRepository(private val context: Context, private val settings: SettingsStore, private val scope: CoroutineScope) {
    private val launcher = context.getSystemService(LauncherApps::class.java)
    private val users = context.getSystemService(UserManager::class.java)
    @Volatile private var targets = emptyMap<String, Pair<ComponentName, UserHandle>>()
    private val io = Dispatchers.IO.limitedParallelism(1) // refreshes run one at a time, in order
    private val icons = LruCache<String, ImageBitmap>(300)
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(pkg: String, user: UserHandle) = refresh(prune = true)
        override fun onPackageAdded(pkg: String, user: UserHandle) = refresh()
        override fun onPackageChanged(pkg: String, user: UserHandle) = refresh()
        override fun onPackagesAvailable(pkgs: Array<out String>, user: UserHandle, replacing: Boolean) = refresh()
        override fun onPackagesUnavailable(pkgs: Array<out String>, user: UserHandle, replacing: Boolean) = refresh()
    }

    init {
        launcher.registerCallback(callback, Handler(Looper.getMainLooper()))
        refresh()
    }

    /** Re-reads the app list. Only a real uninstall prunes settings; apps that are briefly unavailable keep theirs. */
    fun refresh(prune: Boolean = false) {
        scope.launch(io) {
            val found = mutableMapOf<String, Pair<ComponentName, UserHandle>>()
            val list = launcher.profiles.flatMap { user ->
                val id = users.getSerialNumberForUser(user).toInt()
                launcher.getActivityList(null, user).filter { it.componentName.packageName != context.packageName }.map { info ->
                    val c = info.componentName
                    val key = "${c.packageName}/${c.className}#$id"
                    found[key] = c to user
                    AppEntry(key, c.packageName, info.label.toString(), id, categorize(c.packageName, info.label.toString(), info.applicationInfo.category))
                }
            }
            targets = found
            icons.evictAll()
            _apps.value = list
            if (prune) settings.update { it.pruned(found.keys) }
        }
    }

    fun close() = launcher.unregisterCallback(callback)

    private val packs = HashMap<String, IconPacks.Pack?>()

    /** Packs load once, when first asked for. */
    @Synchronized fun packFor(pkg: String): IconPacks.Pack? = if (pkg.isEmpty()) null else packs.getOrPut(pkg) { IconPacks.load(context, pkg) }

    /** One drawable from a pack, for the picker grid. Off the main thread. */
    fun packIcon(pkg: String, name: String): ImageBitmap? = icons["@$pkg/$name"]
        ?: packFor(pkg)?.named(name)?.toBitmap(144, 144)?.asImageBitmap()?.also { icons.put("@$pkg/$name", it) }

    /** The app's icon from [iconPack] when the pack has one for it, else the app's own. Call off the main thread. */
    fun icon(key: String, iconPack: String = "", picked: String? = null): ImageBitmap? = icons["$iconPack|$picked|$key"] ?: targets[key]?.let { (c, user) ->
        val drawable = picked?.let(::parseIconRef)?.let { (pkg, name) -> packFor(pkg)?.named(name) }
            ?: packFor(iconPack)?.icon("${c.packageName}/${c.className}")
            ?: launcher.resolveActivity(Intent().setComponent(c), user)?.getBadgedIcon(0)
        drawable?.toBitmap(192, 192)?.asImageBitmap()?.also { icons.put("$iconPack|$picked|$key", it) }
    }

    fun launch(key: String, bounds: Rect? = null) {
        val (c, user) = targets[key] ?: return
        try { launcher.startMainActivity(c, user, bounds, null) } catch (_: ActivityNotFoundException) { refresh() } catch (_: SecurityException) { refresh() }
    }

    fun openInfo(key: String) {
        val (c, user) = targets[key] ?: return
        runCatching { launcher.startAppDetailsActivity(c, user, null, null) }
    }

    fun uninstall(key: String) {
        val (c, user) = targets[key] ?: return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${c.packageName}"))
                .putExtra(Intent.EXTRA_USER, user).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
