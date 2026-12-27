package com.glasslauncher.data

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Process
import android.os.Build
import android.util.Log
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.runtime.mutableStateMapOf
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.glasslauncher.model.AppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads launchable apps from the package manager and caches their icons. */
class AppRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    /**
     * The screen of the launcher, while it is there. An app is started from it,
     * so the app comes to the front the way the user expects.
     */
    @Volatile
    var activityContext: Context? = null
    private val settings = SettingsStore(context)

    /** The intents of the quick actions that were read, so they can be started. */
    private val shortcutIntents = mutableMapOf<String, Intent>()

    /** The apps that were opened last. */
    private val launchStore = LaunchStore(context)

    /** The quick actions the user made. */
    private val customShortcutStore = CustomShortcutStore(context)

    /**
     * Icon decoding is CPU heavy, so every decode (tile or prewarm) shares this small
     * pool. Without it a screen full of tiles starts dozens of decodes at once and the
     * launcher stutters on the way in.
     */
    private val decodeDispatcher = Dispatchers.IO.limitedParallelism(3)

    init {
        // An install, an update or a removal invalidates the cached app list. The
        // receiver is registered once per process, not once per launcher instance.
        if (!receiverRegistered) {
            receiverRegistered = true
            ContextCompat.registerReceiver(
                context.applicationContext,
                object : BroadcastReceiver() {
                    override fun onReceive(context: Context?, intent: Intent?) {
                        cachedApps = emptyList()
                    }
                },
                IntentFilter().apply {
                    addAction(Intent.ACTION_PACKAGE_ADDED)
                    addAction(Intent.ACTION_PACKAGE_REMOVED)
                    addAction(Intent.ACTION_PACKAGE_REPLACED)
                    addAction(Intent.ACTION_PACKAGE_CHANGED)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
    }

    /**
     * Snapshot-state map: each tile subscribes only to its own key, so a newly decoded
     * icon recomposes exactly one tile instead of the whole grid.
     */
    val iconCache = mutableStateMapOf<String, ImageBitmap>()

    private val iconSizePx: Int =
        (ICON_TARGET_DP * context.resources.displayMetrics.density).toInt().coerceAtLeast(96)

    suspend fun loadApps(): List<AppEntry> {
        // Reading the package manager is slow, and pressing Home should not wait for
        // it: the cached list is reused until a package is added, changed or removed.
        cachedApps.takeIf { it.isNotEmpty() }?.let { return it }
        return withContext(Dispatchers.IO) {
            val apps = readWithPackageManager()
            // Some phones answer the package manager with nothing, for example when
            // the launcher is not the home app yet. The launcher service usually
            // still answers, so it is asked as well before giving up.
            val result = if (apps.isNotEmpty()) apps else readWithLauncherApps()
            if (result.isEmpty()) {
                throw IllegalStateException("No launchable apps could be read from the system")
            }
            result.also { cachedApps = it }
        }
    }

    /** The launchable apps, as the package manager sees them. */
    private fun readWithPackageManager(): List<AppEntry> = try {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        packageManager.queryIntentActivities(intent, 0)
            .asSequence()
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                val component = ComponentName(info.activityInfo.packageName, info.activityInfo.name)
                AppEntry(
                    key = component.flattenToShortString(),
                    label = runCatching { info.loadLabel(packageManager).toString() }
                        .getOrNull().orEmpty()
                        .ifBlank { info.activityInfo.packageName },
                    packageName = info.activityInfo.packageName,
                    componentName = component,
                )
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
            .toList()
    } catch (error: Exception) {
        Log.w(TAG, "The package manager did not answer", error)
        emptyList()
    }

    /**
     * The launchable apps, as the launcher service sees them. This is the way a
     * launcher asks for the apps, and it keeps working on phones where the package
     * manager stays quiet.
     */
    private fun readWithLauncherApps(): List<AppEntry> = try {
        val launcherApps = context.getSystemService(LauncherApps::class.java)
            ?: return emptyList()
        launcherApps.getActivityList(null, Process.myUserHandle())
            .asSequence()
            .filter { it.componentName.packageName != context.packageName }
            .map { info ->
                AppEntry(
                    key = info.componentName.flattenToShortString(),
                    label = info.label?.toString().orEmpty()
                        .ifBlank { info.componentName.packageName },
                    packageName = info.componentName.packageName,
                    componentName = info.componentName,
                )
            }
            .distinctBy { it.key }
            .sortedBy { it.label.lowercase() }
            .toList()
    } catch (error: Exception) {
        Log.w(TAG, "The launcher service did not answer", error)
        emptyList()
    }

    /**
     * Icons are decoded once, downscaled to the largest size the launcher ever draws,
     * and kept in memory. Small bitmaps mean smooth drawer scrolling and far less GC.
     */
    suspend fun loadIcon(entry: AppEntry): ImageBitmap? = withContext(decodeDispatcher) {
        // A folder is not an app: it has no icon to look up.
        if (entry.isFolder || entry.isGap) return@withContext null
        iconCache[entry.key]?.let { return@withContext it }
        // A single broken icon must never take the launcher down, so every step of
        // it is guarded. An app with a strange icon simply gets no icon.
        val bitmap = runCatching {
            // A pinned quick action wears the icon of the app it belongs to.
            val themed = if (settings.load().useIconPack) {
                themedDrawable(entry.packageName)
            } else {
                null
            }
            // Double-checked: two tiles can race on the same app.
            val drawable = themed ?: runCatching {
                packageManager.getActivityIcon(entry.componentName)
            }.getOrNull() ?: return@runCatching null
            drawable.toImageBitmap(iconSizePx)
        }.getOrNull()
        if (bitmap != null) iconCache[entry.key] = bitmap
        bitmap
    }

    /**
     * The shortcuts an app publishes for launchers, for example WhatsApp's
     * "New chat". Android only hands them to the default launcher.
     */
    suspend fun loadShortcuts(packageName: String): List<AppShortcut> = withContext(Dispatchers.IO) {
        val manager = context.getSystemService(ShortcutManager::class.java)
            ?: return@withContext emptyList()
        // Only the default launcher may read the shortcuts of other apps, and only
        // from Android 11 on. Before that there is no public way to ask for them.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return@withContext emptyList()
        val flags = ShortcutManager.FLAG_MATCH_DYNAMIC or
            ShortcutManager.FLAG_MATCH_MANIFEST or
            ShortcutManager.FLAG_MATCH_PINNED
        val shortcuts = runCatching { manager.getShortcuts(flags) }.getOrNull()
            ?: return@withContext emptyList()
        shortcuts
            .filter { it.intent?.component?.packageName == packageName }
            .map { shortcut ->
                AppShortcut(
                    id = shortcut.id,
                    label = shortcut.shortLabel?.toString().orEmpty(),
                    longLabel = shortcut.longLabel?.toString().orEmpty(),
                    intent = shortcut.intent,
                    packageName = packageName,
                ).also { loaded ->
                    shortcut.intent?.let { shortcutIntents[shortcut.id] = it }
                }
            }
            .filter { it.label.isNotEmpty() && it.intent != null }
    }

    /**
     * The icon pack that is installed, if there is one. The pack publishes its icons
     * through a content provider, the way every icon pack on Android does.
     */
    suspend fun iconPackPackage(): String? = withContext(Dispatchers.IO) {
        cachedIconPack?.let { return@withContext it }
        val intent = Intent("org.adw.launcher.THEMES")
        val pack = runCatching {
            packageManager.queryIntentActivities(intent, 0)
                .firstOrNull { it.activityInfo.packageName != context.packageName }
                ?.activityInfo?.packageName
        }.getOrNull()
        cachedIconPack = pack ?: ""
        pack
    }

    /**
     * The icon the icon pack has for an app. Only an exact match is used, so a pack
     * that names its icons differently simply leaves the real icon in place.
     */
    private suspend fun themedDrawable(targetPackage: String): Drawable? {
        val pack = iconPackPackage() ?: return null
        if (targetPackage.isEmpty()) return null
        val authority = "$pack.provider"
        val uri = Uri.parse("content://$authority/launcher Icons")
        val cursor = runCatching {
            context.contentResolver.query(uri, arrayOf("_id", "drawableName"), null, null, null)
        }.getOrNull() ?: return null
        cursor.use {
            val idIndex = it.getColumnIndex("_id")
            val nameIndex = it.getColumnIndex("drawableName")
            if (idIndex < 0 || nameIndex < 0) return null
            while (it.moveToNext()) {
                val name = it.getString(nameIndex) ?: continue
                if (name != targetPackage && name != "$targetPackage.png") continue
                val iconId = it.getLong(idIndex)
                return openPackIcon(authority, iconId)
            }
        }
        return null
    }

    private fun openPackIcon(authority: String, iconId: Long): Drawable? = runCatching {
        val stream = context.contentResolver.openInputStream(Uri.parse("content://$authority/$iconId"))
            ?: return null
        val bitmap = BitmapFactory.decodeStream(stream)
        stream.close()
        bitmap?.let { BitmapDrawable(context.resources, it) }
    }.getOrNull()

    /**
     * The apps Android reports as games, used by the auto-tidy button.
     */
    suspend fun gamePackages(): Set<String> = withContext(Dispatchers.IO) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addCategory("android.intent.category.GAME")
        runCatching {
            packageManager.queryIntentActivities(intent, 0)
                .map { it.activityInfo.packageName }
                .toSet()
        }.getOrDefault(emptySet())
    }

    /**
     * Starts an app. Returns null when it worked, or the reason it did not, so the
     * launcher can say what happened instead of doing nothing at all.
     */
    fun launch(entry: AppEntry): String? {
        // A quick action the user made does its own thing.
        if (entry.customShortcutId != null) {
            val shortcut = customShortcutStore.load()
                .firstOrNull { it.id == entry.customShortcutId }
            return if (shortcut != null) launchCustom(shortcut) else "The quick action is gone"
        }
        launchStore.record(entry.key)
        // A pinned quick action starts the shortcut, not the app.
        if (entry.shortcutId != null) {
            val shortcut = shortcutIntents[entry.shortcutId]
            if (shortcut != null) {
                val error = runCatching {
                    start(
                        Intent(shortcut).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }.exceptionOrNull()
                if (error == null) return null
                Log.w(TAG, "Could not start the quick action of " + entry.packageName, error)
                // The quick action is gone, so the app itself is started instead.
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = entry.componentName
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        val error = runCatching { start(intent) }.exceptionOrNull()
        if (error == null) return null
        Log.w(TAG, "Could not start " + entry.packageName, error)
        // The icon can point at an activity that is gone, for example after the app
        // changed it. The app itself is started instead, so the icon still works.
        val fallback = runCatching {
            packageManager.getLaunchIntentForPackage(entry.packageName)
        }.getOrNull()
        if (fallback != null) {
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val fallbackError = runCatching { start(fallback) }.exceptionOrNull()
            if (fallbackError == null) return null
            Log.w(TAG, "Could not start " + entry.packageName + " either", fallbackError)
            return LoadError.describe(fallbackError)
        }
        return LoadError.describe(error)
    }

    /**
     * Starts an activity. The screen of the launcher is used when it is there, so the
     * app comes to the front the way the user expects.
     */
    private fun start(intent: Intent) {
        val from = activityContext ?: context
        // Only the application context needs the flag that starts a new task.
        if (from !is android.app.Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        from.startActivity(intent)
    }

    /**
     * Starts a second icon of an app: the app itself, one of its quick actions, or a
     * website.
     */
    fun launchPair(pair: AppPair): String? {
        val intent = when (val target = pair.target) {
            is AppPair.Target.App -> Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName.unflattenFromString(target.componentName)
            }
            is AppPair.Target.Shortcut -> shortcutIntents[target.shortcutId]
                ?.let { Intent(it) }
            is AppPair.Target.Website -> Intent(Intent.ACTION_VIEW, Uri.parse(target.url))
        } ?: return "The shortcut is gone"
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val error = runCatching { start(intent) }.exceptionOrNull()
        if (error == null) return null
        Log.w(TAG, "Could not start the second icon", error)
        return LoadError.describe(error)
    }

    /**
     * Starts a quick action the user made: open a website, open a page of the system
     * settings, take a photo or call a number.
     */
    fun launchCustom(shortcut: CustomShortcut): String? {
        val intent = when (shortcut.kind) {
            CustomShortcut.Kind.WEBSITE ->
                Intent(Intent.ACTION_VIEW, Uri.parse(shortcut.value))
            CustomShortcut.Kind.SETTINGS -> settingsIntent(shortcut.value)
            CustomShortcut.Kind.CAMERA -> Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            CustomShortcut.Kind.CALL ->
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + shortcut.value))
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val error = runCatching { start(intent) }.exceptionOrNull()
        if (error == null) return null
        Log.w(TAG, "Could not start the quick action", error)
        return LoadError.describe(error)
    }

    /** The pages of the system settings a quick action can open. */
    private fun settingsIntent(name: String): Intent = when (name) {
        "wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
        "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
        "display" -> Intent(Settings.ACTION_DISPLAY_SETTINGS)
        "sound" -> Intent(Settings.ACTION_SOUND_SETTINGS)
        "battery" -> Intent("android.settings.BATTERY_SAVER_SETTINGS")
        "storage" -> Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
        "location" -> Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        "apps" -> Intent(Settings.ACTION_APPLICATION_SETTINGS)
        "airplane" -> Intent("android.settings.AIRPLANE_MODE_SETTINGS")
        else -> Intent(Settings.ACTION_SETTINGS)
    }

    fun openAppInfo(entry: AppEntry) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", entry.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun uninstall(entry: AppEntry) {
        val intent = Intent(
            Intent.ACTION_DELETE,
            Uri.fromParts("package", entry.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrNull()
        return resolved?.activityInfo?.packageName == context.packageName
    }

    /**
     * Auto dock = the system default phone / messages / browser / camera apps when they
     * exist, topped up with the first pinned apps and then alphabetical order, so the
     * dock always holds exactly [count] apps (one per grid column).
     */
    suspend fun dockApps(
        apps: List<AppEntry>,
        pinned: List<AppEntry>,
        count: Int,
    ): List<AppEntry> =
        withContext(Dispatchers.IO) {
            if (apps.isEmpty() || count <= 0) return@withContext emptyList()

            val byPackage = apps.groupBy { it.packageName }
            val preferred = listOf(
                Intent(Intent.ACTION_DIAL),
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
                Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
                Intent(MediaStore.ACTION_IMAGE_CAPTURE),
            ).mapNotNull { intent ->
                runCatching { packageManager.resolveActivity(intent, 0) }
                    .getOrNull()
                    ?.activityInfo
                    ?.packageName
            }

            val picked = LinkedHashSet<AppEntry>()
            preferred.forEach { pkg -> byPackage[pkg]?.firstOrNull()?.let(picked::add) }
            pinned.forEach { entry -> if (picked.size < count) picked.add(entry) }
            apps.forEach { entry -> if (picked.size < count) picked.add(entry) }
            picked.take(count)
        }

    private fun Drawable.toImageBitmap(targetPx: Int): ImageBitmap? {
        val size = targetPx.coerceAtLeast(16)
        val source = runCatching { constantState?.newDrawable()?.mutate() }.getOrNull() ?: this
        val existing = (source as? BitmapDrawable)?.bitmap
        if (existing != null) {
            val scaled = runCatching {
                Bitmap.createScaledBitmap(existing, size, size, true)
            }.getOrNull()
            if (scaled != null) return scaled.asImageBitmap()
        }
        // A drawable that cannot be drawn into a bitmap simply gets no icon.
        val bitmap = runCatching {
            Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        }.getOrNull() ?: return null
        val canvas = Canvas(bitmap)
        runCatching {
            source.setBounds(0, 0, size, size)
            source.draw(canvas)
        }
        return bitmap.asImageBitmap()
    }

    companion object {
        /** The name that shows up in the log when something goes wrong. */
        const val TAG = "GlassLauncher"
        private const val ICON_TARGET_DP = 64

        /** The app list is expensive to read, so it is cached until a package changes. */
        @Volatile
        private var cachedApps: List<AppEntry> = emptyList()

        /** The package receiver only has to exist once per process. */
        private var receiverRegistered = false

        /** The icon pack that is installed, looked up once. */
        @Volatile
        private var cachedIconPack: String? = null
    }
}
