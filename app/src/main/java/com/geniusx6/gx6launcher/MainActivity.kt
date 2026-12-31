// Aura GX6 v3.0 — premium-look home screen for any Android phone,
// even cheap 2-3GB RAM ones, free. By GeniusX6 (Adhip Pandey).
// Clean/elegant zero-setup default; deep pro customisation in Settings.
// No heavy libraries or animations, no background services draining battery.
// Free and unlimited, MIT. Original code, icons and layout. Generic
// launcher features (grid, dock, drawer, folders, widgets, gestures)
// implemented from scratch; not affiliated with, endorsed by, or
// copied from Apple, Samsung, Google, Huawei or any other launcher.
package com.geniusx6.gx6launcher

import android.app.Activity
import android.app.ActivityOptions
import android.app.AlertDialog
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.ShortcutInfo
import android.database.Cursor
import android.hardware.camera2.CameraManager
import android.os.Process
import android.view.ScaleGestureDetector
import android.view.VelocityTracker
import java.util.zip.ZipInputStream
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.DragEvent
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.HapticFeedbackConstants
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.ListView
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.lang.ref.WeakReference

data class AppEntry(val key: String, val label: String, val pkg: String, val cls: String, val category: Int)

class MainActivity : Activity() {
    companion object {
        const val VERSION = "3.0.0"
        const val REPO = "Geniusx6techtips/gx6-launcher"
        private const val REQ_BIND_WIDGET = 41
        private const val REQ_CONFIG_WIDGET = 42
        private const val REQ_EXPORT = 43
        private const val REQ_IMPORT = 44
        private const val REQ_HOME_ROLE = 45
        private const val REQ_IMPORT_FOREIGN = 46
        private const val REQ_PERM = 47
        const val WHATS_NEW = "Aura GX6 3.0.0 — best-in-class pass: pages follow your finger with edge resistance, drag icons onto each other to make folders (drop on a folder to add, drag to screen edge to change page, drop on the dock), edit-mode jiggle, press/launch/folder animations with haptics, A–Z scrubber rail and smarter instant search in the drawer, one-tap presets (Clean/Pro/Compact/Large), wallpaper-dynamic accent, hexagon/diamond icon shapes, frosted/clear drawer, settings search, page management with a chosen home page, widget size presets, landscape/tablet grids. Same layout, settings, backup, signer and safe mode — installs over 2.0.0.\nAura GX6 2.0.0 — stability rebuild: icons and the app list load in the background, the drawer/library recycle cells instead of building every app at once, returning home no longer reloads or redraws everything, layout saves are atomic and off the UI thread, widgets are reused, page changes animate in place, and gestures ignore the screen edges so Samsung back/home gestures win. Same layout, settings, backup and safe mode.\nAura GX6 1.1.0 — professional home redesign: clear wallpaper (no white wash), normal-size icons, slim search, elegant clock, frosted dock, tiny page dots. Bottom button bar, page arrows and Dock label removed — swipe up for apps, swipe past last page for library, long-press empty space for edit/settings.\nAura GX6 1.0.2 — crash fix: safe-mode fallback home, crash log in Settings (view/share), every optional startup feature guarded so one bad icon/widget/card cannot close the launcher.\nAura GX6 1.0.1 — Play Protect install fix: accessibility lock, notification badges, contacts/calendar permissions removed so the app installs clean. Core launcher unchanged.\nAura GX6 1.0 — premium look for any cheap Android phone, free. First release.\n" +
            "• Copy your old launcher layout where Android allows (setup wizard,\n" +
            "  permitted favorites, or import its exported backup file)\n" +
            "• Multi-page home + dock pages, large/small folders, app library\n" +
            "• Themes: light/dark/AMOLED/auto, accents, custom colours, icon\n" +
            "  shapes + icon packs, fonts, dock/drawer/folder styles\n" +
            "• Icon resize per area (home/dock/drawer/folder), grid, padding, labels\n" +
            "• Gestures: swipe, double-tap, pinch, two-finger, per-icon swipe\n" +
            "• Drawer tabs, recent/frequent, search apps/settings/actions\n" +
            "• Widgets with resize + stack, lock layout, hide/rename,\n" +
            "  custom icons, app shortcuts, quick toggles, clock/weather/calendar cards\n" +
            "• Full backup/restore + auto backup, share and restore points\n" +
            "Free and unlimited. Created by GeniusX6 (Adhip Pandey)."
    }

    private lateinit var state: LauncherState
    private var apps: List<AppEntry> = emptyList()
    private var byKey: Map<String, AppEntry> = emptyMap()
    // v2.0: icons load/decode on background threads into a byte-bounded
    // LRU bitmap cache (~12MB). The UI thread only ever sets a ready
    // bitmap or a placeholder — no package-manager IPC or bitmap drawing
    // while scrolling. Each ImageView gets its own BitmapDrawable wrapper
    // (sharing one Drawable across views caused vanishing icons).
    private val iconCache = Core.ByteLruCache<Bitmap>(12L * 1024 * 1024) {
        it.allocationByteCount.toLong()
    }
    private val iconInFlight = mutableMapOf<String, MutableList<WeakReference<ImageView>>>()
    private val iconExecutor = Executors.newFixedThreadPool(3) { r ->
        Thread(r, "aura-icons").apply { isDaemon = true; priority = Thread.NORM_PRIORITY - 1 }
    }
    private val workExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "aura-work").apply { isDaemon = true }
    }
    private val saveCoalescer = Core.SaveCoalescer()
    private var appsSignature = 0
    private var appsLoaded = false
    private var appsLoading = false
    private var renderedOnce = false
    private var packageReceiver: BroadcastReceiver? = null
    private var packageReload: Runnable? = null
    private val widgetViews = mutableMapOf<Int, AppWidgetHostView>()
    private var currentScroll: ScrollView? = null
    private var homeGridHost: FrameLayout? = null
    private var homeDots: TextView? = null
    private var placeholderIcon: Bitmap? = null
    private var screen = "home" // home|drawer|library|settings
    private var dragPageFlipAt = 0L
    private var dragDropped = false
    private var pageDragActive = false
    private var editMode = false
    private var drawerQuery = ""
    private var drawerFocusSearch = false
    private var drawerTab = "all" // all|recent|frequent|hidden|categories
    private var torchOn = false
    private var iconPackMap: Map<String, String>? = null // component -> drawable name
    private var iconPackFor = ""
    private lateinit var root: FrameLayout
    private var widgetManager: AppWidgetManager? = null
    private var widgetHost: AppWidgetHost? = null
    private var resumed = false
    private var safeMode = false
    private var safeReason = ""

    private var pendingWidgetId = -1
    // internal (not private): the flavour Updater.kt extensions use it.
    internal val handler = Handler(Looper.getMainLooper())
    private var clockTick: Runnable? = null
    private var clockTimeView: TextView? = null
    private var clockDateView: TextView? = null

    // GX design tokens (gx-design-system/DESIGN.md), light + dark.
    private var densityCache = 0f
    private var colourCacheKey = ""
    private var cachedBg = 0; private var cachedCard = 0; private var cachedCard2 = 0
    private var cachedText = 0; private var cachedSub = 0; private var cachedStroke = 0
    private var cachedAccent = 0; private var cachedDark = false
    private fun refreshColours() {
        if (!::state.isInitialized) return
        val key = listOf(state.theme, state.accent, state.customAccent, state.customBg,
            state.customText, resources.configuration.uiMode.toString()).joinToString("|")
        if (key == colourCacheKey) return
        colourCacheKey = key
        cachedDark = when (state.theme) {
            "dark", "amoled" -> true; "light" -> false
            else -> (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
        cachedBg = parseColour(state.customBg,
            if (state.theme == "amoled") Color.BLACK else if (cachedDark) Color.parseColor("#070A12") else Color.parseColor("#F7F8FA"))
        cachedCard = if (cachedDark) Color.parseColor("#11161F") else Color.WHITE
        cachedCard2 = if (cachedDark) Color.parseColor("#1A2230") else Color.parseColor("#EEF1F5")
        cachedText = parseColour(state.customText,
            if (cachedDark) Color.parseColor("#F2F5F9") else Color.parseColor("#111827"))
        cachedSub = if (cachedDark) Color.parseColor("#A8B3C2") else Color.parseColor("#475569")
        cachedStroke = if (cachedDark) Color.parseColor("#232D3D") else Color.parseColor("#D9DEE7")
        cachedAccent = when (state.accent) {
            "sky" -> Color.parseColor("#0284C7"); "green" -> Color.parseColor("#15803D")
            "violet" -> Color.parseColor("#7C3AED"); "amber" -> Color.parseColor("#D97706")
            "pink" -> Color.parseColor("#DB2777")
            "custom" -> parseColour(state.customAccent, Color.parseColor("#D81F26"))
            "dynamic" -> wallpaperAccent()
            else -> Color.parseColor("#D81F26")
        }
    }
    /** Accent from the current wallpaper (Android 8.1+ colours API; no
     *  permission, no image access). Falls back to GX red. Cached above,
     *  so this IPC never runs in a draw/touch path. */
    private fun wallpaperAccent(): Int {
        if (Build.VERSION.SDK_INT < 27) return Color.parseColor("#D81F26")
        return try {
            val colors = WallpaperManager.getInstance(this)
                .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            colors?.primaryColor?.toArgb() ?: Color.parseColor("#D81F26")
        } catch (t: Throwable) { Color.parseColor("#D81F26") }
    }
    private val dark: Boolean get() { refreshColours(); return cachedDark }
    private fun parseColour(hex: String, fallback: Int): Int =
        try { if (hex.isBlank()) fallback else Color.parseColor(hex) } catch (e: Exception) { fallback }
    private val cBg: Int get() { refreshColours(); return cachedBg }
    private val cCard: Int get() { refreshColours(); return cachedCard }
    private val cCard2: Int get() { refreshColours(); return cachedCard2 }
    private val cText: Int get() { refreshColours(); return cachedText }
    private val cSub: Int get() { refreshColours(); return cachedSub }
    private val cStroke: Int get() { refreshColours(); return cachedStroke }
    private val cRed: Int get() { refreshColours(); return cachedAccent }
    private fun appLabel(key: String): String =
        state.renames[key]?.ifBlank { null } ?: byKey[key]?.label ?: key.substringBefore('/')
    private fun fontFor(bold: Boolean): Typeface {
        val family = when (state.fontFamily) {
            "serif" -> Typeface.SERIF; "mono" -> Typeface.MONOSPACE
            "condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
            else -> Typeface.DEFAULT
        }
        return if (bold) Typeface.create(family, Typeface.BOLD) else family
    }
    private val cGreen get() = if (dark) Color.parseColor("#22C55E") else Color.parseColor("#15803D")
    // Home sits on the wallpaper: white labels + shadow read on any photo.
    private val cHomeText get() = Color.WHITE

    private fun dp(v: Int): Int {
        if (densityCache == 0f) densityCache = resources.displayMetrics.density
        return (v * densityCache).toInt()
    }
    private fun haptic(view: View, kind: Int = HapticFeedbackConstants.LONG_PRESS) {
        if (!::state.isInitialized || !state.haptics) return
        try { view.performHapticFeedback(kind) } catch (t: Throwable) {}
    }
    private fun animMs(full: Long): Long = when (state.animations) {
        "off" -> 0L; "reduced" -> full / 2; else -> full
    }
    /** Press feedback: quick scale-down/up, no allocation in touch path. */
    private fun pressFeedback(view: View) {
        if (state.animations == "off") return
        view.animate().cancel()
        view.animate().scaleX(0.90f).scaleY(0.90f).setDuration(animMs(70))
            .withEndAction {
                view.animate().scaleX(1f).scaleY(1f).setDuration(animMs(110))
                    .setInterpolator(OvershootInterpolator(1.6f)).start()
            }.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        installCrashHandler()
        root = FrameLayout(this)
        try { setContentView(root) } catch (t: Throwable) { logCrash("setContentView", t) }
        // If the previous launch died with an uncaught crash, come up in
        // safe mode first: a working home beats a crash loop.
        try {
            val flag = File(filesDir, "crash.flag")
            if (flag.exists()) {
                safeMode = true
                safeReason = "Aura GX6 closed unexpectedly last time, so it opened in safe mode."
                flag.delete()
            }
        } catch (t: Throwable) { logCrash("crash-flag", t) }
        try { state = loadState() } catch (t: Throwable) {
            logCrash("loadState", t); state = LauncherState()
        }
        try { if (Core.migrateDesign(state)) save() } catch (t: Throwable) { logCrash("migrateDesign", t) }
        try { Core.clampState(state) } catch (t: Throwable) {
            logCrash("clampState", t); state = LauncherState()
        }
        try { widgetManager = AppWidgetManager.getInstance(this) } catch (t: Throwable) { logCrash("widgetManager", t) }
        try { widgetHost = AppWidgetHost(this, 1024) } catch (t: Throwable) { logCrash("widgetHost", t) }
        // Fast start: last known app list from disk (labels ready instantly),
        // then a background refresh. Package-manager queries never block
        // the first frame or a return to home.
        try { loadCachedApps() } catch (t: Throwable) { logCrash("loadCachedApps", t) }
        if (appsLoaded) {
            try { if (!state.seeded) seedHome() } catch (t: Throwable) { logCrash("seedHome", t); state.seeded = true }
            try { pruneMissing() } catch (t: Throwable) { logCrash("pruneMissing", t) }
        }
        render()
        registerPackageReceiver()
        loadAppsAsync(force = true)
        if (!safeMode) {
            handler.postDelayed({
                if (resumed && !isFinishing && !isDestroyed) {
                    try {
                        if (!state.wizardDone) showSetupWizard()
                        else if (!state.tipsSeen) showTips()
                    } catch (t: Throwable) { logCrash("welcome-dialog", t) }
                }
            }, 900)
        }
    }

    override fun onStart() {
        super.onStart()
        try { widgetHost?.startListening() } catch (t: Throwable) { logCrash("widgetStartListening", t) }
    }
    override fun onStop() {
        try { widgetHost?.stopListening() } catch (t: Throwable) { logCrash("widgetStopListening", t) }
        super.onStop()
    }
    override fun onResume() {
        super.onResume(); resumed = true
        if (!::state.isInitialized || !::root.isInitialized) return
        // v2.0: returning home does NOT reload apps or rebuild the screen.
        // That full reload+redraw on every resume was the main source of
        // flicker/jank. Package changes arrive via the receiver instead.
        if (!renderedOnce) render() else startClockTick()
        try { maybeAutoBackup() } catch (t: Throwable) { logCrash("autoBackup", t) }
        // Quiet update check at most once a day, never in safe mode.
        // F-Droid flavour: SELF_UPDATE_ENABLED is false and the updater
        // is a no-network stub, so this never runs there.
        if (!safeMode && BuildConfig.SELF_UPDATE_ENABLED) try {
            val prefs = getSharedPreferences("gx6launcher", MODE_PRIVATE)
            if (System.currentTimeMillis() - prefs.getLong("lastUpdateCheck", 0) > 24 * 3600_000L) {
                prefs.edit().putLong("lastUpdateCheck", System.currentTimeMillis()).apply()
                checkForUpdates(manual = false)
            }
        } catch (t: Throwable) { logCrash("update-check-schedule", t) }
    }
    override fun onPause() {
        resumed = false
        try { clockTick?.let { handler.removeCallbacks(it) } } catch (t: Throwable) {}
        clockTick = null
        flushSave()
        super.onPause()
    }

    override fun onDestroy() {
        try { packageReceiver?.let { unregisterReceiver(it) } } catch (t: Throwable) {}
        packageReceiver = null
        try { packageReload?.let { handler.removeCallbacks(it) } } catch (t: Throwable) {}
        widgetViews.clear()
        super.onDestroy()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Shed icon bitmaps under memory pressure instead of being killed.
        when {
            level >= TRIM_MEMORY_RUNNING_CRITICAL -> iconCache.trimToFraction(0.15)
            level >= TRIM_MEMORY_RUNNING_LOW -> iconCache.trimToFraction(0.4)
            level >= TRIM_MEMORY_UI_HIDDEN -> iconCache.trimToFraction(0.6)
        }
    }
    override fun onLowMemory() { super.onLowMemory(); iconCache.trimToFraction(0.15) }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        densityCache = 0f; colourCacheKey = ""
        // Rotation / font-size / dark-mode change: one clean re-layout,
        // icon cache and app list are kept.
        if (::state.isInitialized && ::root.isInitialized) render()
    }

    /** Installs/uninstalls/updates refresh the app list in the background,
     *  debounced, instead of reloading on every resume. */
    private fun registerPackageReceiver() {
        if (packageReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val pkg = intent?.data?.schemeSpecificPart ?: ""
                if (pkg.isNotBlank()) iconCache.removeMatching { it.startsWith("$pkg/") || it.contains("|$pkg") }
                packageReload?.let { handler.removeCallbacks(it) }
                val r = Runnable { loadAppsAsync(force = true) }
                packageReload = r
                handler.postDelayed(r, 900)
            }
        }
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            }
            if (Build.VERSION.SDK_INT >= 33)
                registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            else @Suppress("UnspecifiedRegisterReceiverFlag") registerReceiver(receiver, filter)
            packageReceiver = receiver
        } catch (t: Throwable) { logCrash("packageReceiver", t) }
    }

    // ---------- crash log + safe mode (v1.0.2) ----------
    private fun crashLogFile() = File(filesDir, "crash.log")
    private fun logCrash(where: String, t: Throwable) {
        try {
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val entry = buildString {
                append("[").append(stamp).append("] Aura GX6 v").append(VERSION)
                append(" Android ").append(Build.VERSION.RELEASE)
                append(" (API ").append(Build.VERSION.SDK_INT).append(") ")
                append(Build.MANUFACTURER).append(" ").append(Build.MODEL)
                append(" at ").append(where).append("\n")
                append(t.javaClass.name).append(": ").append(t.message ?: "").append("\n")
                for (el in t.stackTrace.take(25)) append("  at ").append(el.toString()).append("\n")
                t.cause?.let { append("Caused by ").append(it.javaClass.name)
                    .append(": ").append(it.message ?: "").append("\n") }
                append("\n")
            }
            val f = crashLogFile()
            val old = if (f.exists() && f.length() < 200_000) f.readText() else ""
            f.writeText((old + entry).takeLast(200_000))
        } catch (ignored: Throwable) { /* logging must never crash the launcher */ }
    }
    private fun installCrashHandler() {
        try {
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, t ->
                try {
                    logCrash("uncaught:" + thread.name, t)
                    File(filesDir, "crash.flag").writeText(
                        System.currentTimeMillis().toString())
                } catch (ignored: Throwable) {}
                if (previous != null) previous.uncaughtException(thread, t)
                else { android.os.Process.killProcess(android.os.Process.myPid()); System.exit(10) }
            }
        } catch (ignored: Throwable) {}
    }
    private fun crashLogText(): String = try {
        val f = crashLogFile()
        if (f.exists()) f.readText().takeLast(60_000) else "No crashes recorded. Aura GX6 v$VERSION."
    } catch (t: Throwable) { "Crash log could not be read: ${t.message}" }
    private fun shareCrashLog() {
        try {
            val dir = File(cacheDir, "backups").apply { mkdirs() }
            val file = File(dir, "aura-gx6-crash.log")
            file.writeText(crashLogText())
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, ApkProvider.uriFor(file))
                putExtra(Intent.EXTRA_SUBJECT, "Aura GX6 crash log v$VERSION")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Share Aura GX6 crash log"))
        } catch (t: Throwable) { toast("Could not share crash log") }
    }
    private fun resetLayoutKeepSettings() {
        try { writeAutoBackup() } catch (t: Throwable) { logCrash("reset-backup", t) }
        val keep = state
        state = LauncherState(
            theme = keep.theme, accent = keep.accent, columns = keep.columns,
            rows = keep.rows, dockCount = keep.dockCount, seeded = false,
            wizardDone = true, tipsSeen = true)
        try { seedHome() } catch (t: Throwable) { logCrash("reset-seed", t); state.seeded = true }
        save(); screen = "home"; render()
        toast("Layout reset — restore point saved in Settings")
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            editMode -> { editMode = false; render() }
            screen != "home" -> { screen = "home"; render() }
            else -> { /* Home button behaviour: stay. */ }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        if (!::state.isInitialized || !::root.isInitialized) return
        // Home press: go to first page / leave drawer, otherwise do
        // nothing at all — no flicker, no rebuild.
        val changed = screen != "home" || editMode || state.currentPage != state.homePage
        screen = "home"; editMode = false
        if (state.currentPage != state.homePage) { state.currentPage = state.homePage; save() }
        if (changed) render()
    }

    // ---------- persistence ----------
    private fun stateFile() = File(filesDir, "layout.json")
    private fun loadState(): LauncherState {
        return try {
            val f = stateFile()
            when {
                !f.exists() -> LauncherState()
                f.length() > 2_000_000 -> {
                    // Corrupt/oversized layout must not take the launcher down.
                    try { f.copyTo(File(filesDir, "layout-corrupt.json"), overwrite = true) }
                    catch (ignored: Throwable) {}
                    LauncherState()
                }
                else -> Core.fromJson(f.readText()) ?: LauncherState()
            }
        } catch (t: Throwable) { logCrash("loadState-read", t); LauncherState() }
    }
    /** Coalesced, atomic, off-UI-thread save. Rapid changes (page swipes,
     *  launches, slider drags) collapse into one write of the newest
     *  snapshot; tmp-file + rename means a kill mid-write can never
     *  corrupt layout.json. */
    private fun save() {
        Core.clampState(state)
        val json = try { Core.toJson(state) } catch (t: Throwable) { logCrash("toJson", t); return }
        val seq = saveCoalescer.next()
        val auto = state.autoBackup && state.backupSchedule == "on-change"
        workExecutor.execute {
            if (!saveCoalescer.shouldWrite(seq)) return@execute
            try {
                val tmp = File(filesDir, "layout.json.tmp")
                tmp.writeText(json)
                if (!tmp.renameTo(stateFile())) { stateFile().writeText(json); tmp.delete() }
                saveCoalescer.markWritten(seq)
            } catch (t: Throwable) { logCrash("save-write", t) }
            if (auto) writeAutoBackup(throttleMs = 60_000)
        }
    }
    private fun flushSave() { if (saveCoalescer.pending()) save() }

    /** Rotating on-device restore points (files/backups, keep newest 5). No background service:
     *  daily/weekly schedules are checked when Aura GX6 opens. */
    private fun writeAutoBackup(throttleMs: Long = 0) {
        // Always on the work thread; callers on UI just queue it.
        if (Thread.currentThread().name != "aura-work") {
            workExecutor.execute { writeAutoBackup(throttleMs) }; return
        }
        val now = System.currentTimeMillis()
        if (throttleMs > 0 && now - state.lastAutoBackup < throttleMs) return
        try {
            val dir = File(filesDir, "backups").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now))
            File(dir, "aura-gx6-auto-$stamp.json").writeText(Core.toJson(state))
            state.lastAutoBackup = now
            dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
        } catch (e: Exception) {}
    }

    private fun maybeAutoBackup() {
        if (!state.autoBackup) return
        val interval = when (state.backupSchedule) {
            "daily" -> 24 * 3600_000L; "weekly" -> 7 * 24 * 3600_000L; else -> return
        }
        if (System.currentTimeMillis() - state.lastAutoBackup >= interval) writeAutoBackup()
    }

    // ---------- apps (background load, disk cache, diff render) ----------
    private fun appsCacheFile() = File(filesDir, "apps-cache.tsv")

    private fun loadCachedApps() {
        val f = appsCacheFile()
        if (!f.exists() || f.length() > 2_000_000) return
        val list = mutableListOf<AppEntry>()
        for (line in f.readLines()) {
            val parts = line.split("\t")
            if (parts.size < 5) continue
            list.add(AppEntry(parts[0], parts[1], parts[2], parts[3], parts[4].toIntOrNull() ?: -1))
        }
        if (list.isEmpty()) return
        apps = list; byKey = list.associateBy { it.key }
        appsSignature = Core.appSignature(list.map { it.key }, list.map { it.label })
        appsLoaded = true
    }

    private fun loadAppsAsync(force: Boolean = false) {
        if (appsLoading && !force) return
        appsLoading = true
        workExecutor.execute {
            val fresh = try { queryApps() } catch (t: Throwable) {
                logCrash("queryApps", t); emptyList()
            }
            handler.post {
                appsLoading = false
                if (fresh.isEmpty()) return@post
                val sig = Core.appSignature(fresh.map { it.key }, fresh.map { it.label })
                val changed = sig != appsSignature || !appsLoaded
                apps = fresh; byKey = fresh.associateBy { it.key }
                appsSignature = sig; appsLoaded = true
                workExecutor.execute {
                    try {
                        appsCacheFile().writeText(fresh.joinToString("\n") {
                            listOf(it.key, it.label.replace("\t", " ").replace("\n", " "),
                                it.pkg, it.cls, it.category.toString()).joinToString("\t")
                        })
                    } catch (t: Throwable) { logCrash("appsCache-write", t) }
                }
                if (!state.seeded) {
                    try { seedHome() } catch (t: Throwable) { logCrash("seedHome-async", t); state.seeded = true }
                    render()
                } else if (changed) {
                    val before = state.home.size + state.dock.size
                    try { pruneMissing() } catch (t: Throwable) { logCrash("prune-async", t) }
                    if (state.home.size + state.dock.size != before) save()
                    // Only redraw when the visible screen shows apps and the
                    // user is not mid-search/edit — no surprise rebuilds.
                    if (resumed && !editMode && drawerQuery.isBlank()) render()
                }
                prefetchHomeIcons()
            }
        }
    }

    /** Package-manager query + label loading. Background thread only.
     *  Category comes from the already-resolved ApplicationInfo — no extra
     *  per-app IPC round-trip. */
    private fun queryApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = try {
            packageManager.queryIntentActivities(intent, 0)
        } catch (t: Throwable) { logCrash("queryLauncherApps", t); emptyList() }
        val seen = mutableSetOf<String>()
        val list = mutableListOf<AppEntry>()
        for (ri in resolved) {
            try {
                val info = ri.activityInfo ?: continue
                val pkg = info.packageName ?: continue
                val cls = info.name ?: continue
                val key = "$pkg/$cls"
                if (!seen.add(key)) continue
                val label = try { ri.loadLabel(packageManager)?.toString() ?: pkg }
                    catch (t: Throwable) { pkg }
                val cat = if (Build.VERSION.SDK_INT >= 26)
                    try { info.applicationInfo?.category ?: -1 } catch (t: Throwable) { -1 }
                else -1
                list.add(AppEntry(key, label.ifBlank { pkg }, pkg, cls, cat))
            } catch (t: Throwable) { logCrash("queryApps-item", t) }
        }
        return list.sortedBy { it.label.lowercase() }
    }

    private fun prefetchHomeIcons() {
        val keys = (state.home.filter { it.kind == "app" }.map { it.ref } +
            state.dock + state.dockExtra).distinct()
        for (key in keys) requestIcon(key, null)
        for (f in state.folders) for (key in f.apps.take(4)) requestIcon(key, null)
    }

    private fun seedHome() {
        // First run: a clean starter — essentials in dock, a few on home.
        val wanted = listOf("phone", "messages", "chrome", "browser", "camera", "photos", "gallery",
            "settings", "clock", "calendar", "gmail", "mail", "maps", "files", "play store")
        val picked = mutableListOf<AppEntry>()
        for (w in wanted) {
            val hit = apps.firstOrNull { it.label.lowercase().contains(w) && it !in picked && it.pkg != packageName }
            if (hit != null) picked.add(hit)
        }
        state.dock = picked.take(state.dockCount).map { it.key }.toMutableList()
        state.home = picked.drop(state.dockCount).take(8).map { HomeItem.app(it.key) }.toMutableList()
        // Aura GX6 itself stays reachable for settings.
        apps.firstOrNull { it.pkg == packageName }?.let {
            if (state.home.none { h -> h.ref == it.key }) state.home.add(HomeItem.app(it.key))
        }
        state.seeded = true; save()
    }

    private fun pruneMissing() {
        if (apps.isEmpty()) return
        state.home.removeAll { it.kind == "app" && it.ref !in byKey }
        state.dock.removeAll { it !in byKey }
        state.dockExtra.removeAll { it !in byKey }
        for (f in state.folders) f.apps.removeAll { it !in byKey }
        state.hidden.removeAll { it !in byKey }
    }

    private fun iconCacheKey(key: String): String =
        (state.customIcons[key] ?: key) + "|" + state.iconPackPkg

    /** Async icon request. Cache hit sets the bitmap immediately; a miss
     *  shows a placeholder and decodes on the icon thread pool. In-flight
     *  requests for the same icon are de-duplicated; recycled views are
     *  protected by a tag check before the bitmap is applied. */
    private fun requestIcon(key: String, target: ImageView?) {
        val cacheKey = iconCacheKey(key)
        iconCache.get(cacheKey)?.let { bmp ->
            target?.let { it.tag = cacheKey; it.setImageDrawable(BitmapDrawable(resources, bmp)) }
            return
        }
        target?.let {
            it.tag = cacheKey
            it.setImageDrawable(BitmapDrawable(resources, placeholderBitmap()))
        }
        synchronized(iconInFlight) {
            val waiting = iconInFlight[cacheKey]
            if (waiting != null) {
                if (target != null) waiting.add(WeakReference(target))
                return
            }
            iconInFlight[cacheKey] =
                if (target != null) mutableListOf(WeakReference(target)) else mutableListOf()
        }
        val effective = state.customIcons[key] ?: key
        val entry = byKey[effective]
        val packPkg = state.iconPackPkg
        iconExecutor.execute {
            var bmp: Bitmap? = null
            try {
                var raw: Drawable? = null
                if (entry != null && packPkg.isNotBlank()) raw = iconPackIcon(entry, packPkg)
                if (raw == null && entry != null) raw = try {
                    packageManager.getActivityIcon(ComponentName(entry.pkg, entry.cls))
                } catch (t: Throwable) { null }
                bmp = raw?.let { drawableToBitmap(it, 192) }
            } catch (t: Throwable) { logCrash("icon-load", t) }
            val result = bmp
            if (result != null) iconCache.put(cacheKey, result)
            val targets = synchronized(iconInFlight) { iconInFlight.remove(cacheKey) } ?: emptyList()
            if (result != null && targets.isNotEmpty()) handler.post {
                for (ref in targets) {
                    val iv = ref.get() ?: continue
                    if (iv.tag == cacheKey)
                        iv.setImageDrawable(BitmapDrawable(resources, result))
                }
            }
        }
    }

    /** Original GX placeholder tile shown for the few ms an icon decodes. */
    private fun placeholderBitmap(): Bitmap {
        placeholderIcon?.let { return it }
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.argb(70, 140, 150, 165)
        canvas.drawRoundRect(RectF(4f, 4f, 92f, 92f), 26f, 26f, paint)
        placeholderIcon = bmp
        return bmp
    }

    private fun drawableToBitmap(d: Drawable, maxPx: Int): Bitmap? {
        return try {
            val w = if (d.intrinsicWidth > 0) d.intrinsicWidth else maxPx
            val h = if (d.intrinsicHeight > 0) d.intrinsicHeight else maxPx
            val scale = maxPx.toFloat() / maxOf(w, h)
            val bw = (w * scale).toInt().coerceIn(1, maxPx)
            val bh = (h * scale).toInt().coerceIn(1, maxPx)
            val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, bw, bh); d.draw(canvas)
            bmp
        } catch (t: Throwable) { logCrash("iconBitmap", t); null }
    }

    /** Installed icon packs commonly expose an appfilter.xml mapping
     *  ComponentInfo{pkg/cls} -> drawable. Parsed lazily on the icon
     *  thread (never UI), cached, original code. */
    @Synchronized
    private fun iconPackIcon(entry: AppEntry, packPkg: String): Drawable? {
        return try {
            if (iconPackFor != packPkg) {
                iconPackFor = packPkg
                iconPackMap = loadIconPackMap(packPkg)
            }
            val name = iconPackMap?.get("${entry.pkg}/${entry.cls}")
                ?: iconPackMap?.get(entry.pkg) ?: return null
            val packCtx = createPackageContext(packPkg, 0)
            val resId = packCtx.resources.getIdentifier(name, "drawable", packPkg)
            if (resId == 0) null else packCtx.resources.getDrawable(resId, null)
        } catch (e: Exception) { null }
    }

    private fun loadIconPackMap(packPkg: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        try {
            val packCtx = createPackageContext(packPkg, 0)
            val xmlId = packCtx.resources.getIdentifier("appfilter", "xml", packPkg)
            if (xmlId == 0) return map
            val parser = packCtx.resources.getXml(xmlId)
            var event = parser.eventType
            var guard = 0
            while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT && guard++ < 20000) {
                if (event == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "item") {
                    val comp = parser.getAttributeValue(null, "component") ?: ""
                    val drawable = parser.getAttributeValue(null, "drawable") ?: ""
                    val clean = comp.removePrefix("ComponentInfo{").removeSuffix("}")
                    if (clean.isNotBlank() && drawable.isNotBlank()) {
                        map[clean] = drawable
                        map[clean.substringBefore('/')] = drawable
                    }
                }
                event = parser.next()
            }
        } catch (t: Throwable) { logCrash("iconPackMap", t) }
        return map
    }

    private fun installedIconPacks(): List<Pair<String, String>> {
        val actions = listOf("org.adw.launcher.THEMES", "com.gau.go.launcherex.theme",
            "org.adw.launcher.icons.ACTION_PICK_ICON", "com.dlto.atom.launcher.THEME")
        val seen = mutableMapOf<String, String>()
        for (action in actions) {
            try {
                for (ri in packageManager.queryIntentActivities(Intent(action), 0)) {
                    val pkg = ri.activityInfo.packageName
                    if (pkg !in seen) seen[pkg] = try {
                        packageManager.getApplicationLabel(
                            packageManager.getApplicationInfo(pkg, 0)).toString()
                    } catch (e: Exception) { pkg }
                }
            } catch (e: Exception) {}
        }
        return seen.entries.map { it.key to it.value }.sortedBy { it.second.lowercase() }
    }

    private fun launch(key: String, source: View? = null) {
        val entry = byKey[key] ?: return
        try {
            val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(entry.pkg, entry.cls))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            if (source != null && state.animations != "off" && source.width > 0) {
                val opts = ActivityOptions.makeScaleUpAnimation(
                    source, 0, 0, source.width, source.height)
                startActivity(i, opts.toBundle())
            } else startActivity(i)
            Core.recordLaunch(state, key, System.currentTimeMillis()); save()
        } catch (e: Exception) { toast("Could not open ${entry.label}") }
    }

    // internal (not private): flavour Updater.kt extensions use it.
    internal fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    // ---------- small view helpers (48dp targets, a11y labels) ----------
    private fun roundedBg(fill: Int, radiusDp: Int = 16, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE; cornerRadius = dp(radiusDp).toFloat()
            setColor(fill); if (stroke != null) setStroke(dp(1), stroke)
        }

    private fun text(s: String, sizeSp: Float = 15f, color: Int = cText, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = s; textSize = sizeSp; setTextColor(color)
            typeface = fontFor(bold)
        }

    private fun button(label: String, primary: Boolean = false, onClick: () -> Unit): TextView =
        TextView(this).apply {
            text = label; textSize = 15f; gravity = Gravity.CENTER
            minHeight = dp(48); setPadding(dp(16), dp(10), dp(16), dp(10))
            contentDescription = label
            if (primary) { background = roundedBg(cRed, 12); setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD }
            else { background = roundedBg(cCard2, 12, cStroke); setTextColor(cText) }
            isClickable = true; isFocusable = true
            setOnClickListener { onClick() }
        }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = roundedBg(cCard, 16, cStroke)
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }

    private fun row(vararg views: View, gapDp: Int = 8): LinearLayout {
        val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        views.forEachIndexed { i, v ->
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            if (i > 0) lp.leftMargin = dp(gapDp)
            r.addView(v, lp)
        }
        return r
    }

    private fun spacer(hDp: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(hDp))
    }

    /** (Re)bind an icon view to an app — used by recycled drawer cells. */
    private fun bindIcon(iv: ImageView, key: String) {
        try { requestIcon(key, iv) } catch (t: Throwable) { logCrash("bindIcon", t) }
    }

    /** Icon ImageView clipped to the chosen original shape. */
    private fun shapedIcon(key: String, sizeDp: Int): ImageView {
        val iv = ImageView(this)
        bindIcon(iv, key)
        iv.scaleType = ImageView.ScaleType.CENTER_CROP
        iv.layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
        val shape = state.iconShape
        iv.clipToOutline = true
        iv.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                val w = view.width; val h = view.height
                if (w <= 0 || h <= 0) { outline.setRect(0, 0, maxOf(w,1), maxOf(h,1)); return }
                when (shape) {
                    "circle" -> outline.setOval(0, 0, w, h)
                    "square" -> outline.setRect(0, 0, w, h)
                    "rounded" -> outline.setRoundRect(0, 0, w, h, w * 0.16f)
                    "teardrop" -> {
                        val path = Path()
                        val r = w * 0.42f
                        path.addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()),
                            floatArrayOf(r, r, r, r, w * 0.08f, w * 0.08f, r, r), Path.Direction.CW)
                        if (Build.VERSION.SDK_INT >= 30) outline.setPath(path)
                        else outline.setRoundRect(0, 0, w, h, r)
                    }
                    "hexagon", "diamond" -> {
                        val path = Path()
                        if (shape == "diamond") {
                            path.moveTo(w / 2f, 0f); path.lineTo(w.toFloat(), h / 2f)
                            path.lineTo(w / 2f, h.toFloat()); path.lineTo(0f, h / 2f)
                        } else {
                            val cx = w / 2f; val cy = h / 2f; val r = w / 2f
                            for (i in 0..5) {
                                val a = Math.toRadians((60 * i - 30).toDouble())
                                val x = cx + (r * kotlin.math.cos(a)).toFloat()
                                val y = cy + (r * kotlin.math.sin(a)).toFloat()
                                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                        }
                        path.close()
                        if (Build.VERSION.SDK_INT >= 30) outline.setPath(path)
                        else outline.setRoundRect(0, 0, w, h, w * 0.30f)
                    }
                    else -> outline.setRoundRect(0, 0, w, h, w * 0.30f) // squircle-ish original curve
                }
            }
        }
        return iv
    }

    // ---------- render dispatch ----------
    private fun render() {
        if (!::root.isInitialized || !::state.isInitialized) return
        try { clockTick?.let { handler.removeCallbacks(it) } } catch (t: Throwable) {}
        clockTick = null
        // Preserve scroll position across re-renders (settings toggles used
        // to jump back to the top — a big "unstable" feel).
        val keepScrollY = if (screen == "settings" || screen == "library")
            currentScroll?.scrollY ?: 0 else 0
        val keepScreen = screen
        try {
            root.removeAllViews()
            try { window.statusBarColor = Color.TRANSPARENT; window.navigationBarColor = Color.TRANSPARENT } catch (t: Throwable) {}
            if (safeMode && screen == "home") renderSafeHome()
            else when (screen) {
                "drawer" -> renderDrawer()
                "library" -> renderLibrary()
                "settings" -> renderSettings()
                else -> renderHome()
            }
            renderedOnce = true
            if (keepScrollY > 0 && keepScreen == screen) {
                val target = currentScroll
                target?.post { try { target.scrollTo(0, keepScrollY) } catch (t: Throwable) {} }
            }
            // Gentle screen transition (drawer slides up, others fade).
            try {
                val child = root.getChildAt(root.childCount - 1)
                if (child != null && keepScreen == screen) {
                    if (screen == "drawer" || screen == "library") {
                        child.translationY = dp(140).toFloat(); child.alpha = 0.35f
                        child.animate().translationY(0f).alpha(1f)
                            .setDuration(animMs(240))
                            .setInterpolator(DecelerateInterpolator(1.6f)).start()
                    } else if (state.animations != "off") {
                        child.alpha = 0.55f
                        child.animate().alpha(1f).setDuration(animMs(140)).start()
                    }
                }
            } catch (t: Throwable) {}
        } catch (t: Throwable) {
            logCrash("render:$screen", t)
            if (!safeMode) {
                safeMode = true
                safeReason = "Something on the home screen failed to draw, so Aura GX6 opened in safe mode."
                screen = "home"
                try { root.removeAllViews(); renderSafeHome() }
                catch (t2: Throwable) { logCrash("renderSafeHome", t2); renderMinimalHome() }
            } else {
                try { root.removeAllViews(); renderMinimalHome() }
                catch (t2: Throwable) { logCrash("renderMinimalHome", t2) }
            }
        }
    }

    /** Safe-mode home: no widgets/cards/icon packs/gestures — just apps that open. */
    private fun renderSafeHome() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cBg)
            setPadding(dp(20), dp(36), dp(20), dp(16))
        }
        page.addView(text("Aura GX6 safe mode", 24f, cText, true))
        page.addView(text(safeReason.ifBlank {
            "Optional features are off so your home screen always opens." }, 14f, cSub))
        page.addView(spacer(10))
        page.addView(row(
            button("Try normal home", primary = true) {
                safeMode = false; safeReason = ""; screen = "home"; render()
            },
            button("Settings") { screen = "settings"; render() }
        ))
        page.addView(spacer(8))
        page.addView(row(
            button("Reset layout") { resetLayoutKeepSettings() },
            button("Share crash log") { shareCrashLog() }
        ))
        page.addView(spacer(12))
        val scroll = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val visible = apps.filter { it.key !in state.hidden }.take(120)
        if (visible.isEmpty()) col.addView(text("No apps found yet. Open Settings or try normal home.", 15f, cText))
        for (app in visible) {
            val b = button(app.label) { launch(app.key) }
            b.gravity = Gravity.START or Gravity.CENTER_VERTICAL
            col.addView(b); col.addView(spacer(6))
        }
        scroll.addView(col)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
    }
    private fun renderMinimalHome() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE)
            setPadding(dp(24), dp(48), dp(24), dp(24))
        }
        page.addView(TextView(this).apply {
            text = "Aura GX6 safe mode\n\nTap Settings, or share the crash log so this can be fixed."
            textSize = 18f; setTextColor(Color.BLACK)
        })
        page.addView(spacer(16))
        page.addView(button("Settings", primary = true) { screen = "settings"; render() })
        page.addView(spacer(8))
        page.addView(button("Share crash log") { shareCrashLog() })
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
    }
    /** Run an optional home section; a failure skips that section, never the launcher. */
    private fun optionalSection(name: String, page: LinearLayout, build: () -> View?) {
        try { build()?.let { page.addView(it); page.addView(spacer(10)) } }
        catch (t: Throwable) { logCrash("home-section:$name", t) }
    }

    private fun solidPage(title: String, subtitle: String? = null): LinearLayout {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            // Drawer/library can sit frosted or clear over the wallpaper;
            // settings always solid for readability.
            val translucent = (screen == "drawer" || screen == "library") &&
                state.drawerBackground != "solid"
            if (translucent) {
                val alpha = if (state.drawerBackground == "frosted") 205 else 110
                setBackgroundColor(Color.argb(alpha, Color.red(cBg), Color.green(cBg), Color.blue(cBg)))
            } else setBackgroundColor(cBg)
            setPadding(dp(20), dp(36), dp(20), dp(16))
        }
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val back = button("‹ Home") { screen = "home"; render() }
        back.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48))
        head.addView(back)
        val titles = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        titles.addView(text(title, 24f, cText, true))
        if (subtitle != null) titles.addView(text(subtitle, 13f, cSub))
        head.addView(titles)
        page.addView(head); page.addView(spacer(12))
        root.addView(page, FrameLayout.LayoutParams(-1, -1))
        return page
    }

    private fun scrollColumn(parent: LinearLayout): LinearLayout {
        val scroll = ScrollView(this)
        scroll.isVerticalScrollBarEnabled = false
        currentScroll = scroll
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(col)
        parent.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        return col
    }

    // ---------- HOME ----------
    // v1.1 professional layout: clear wallpaper, normal icons, slim search,
    // small clock, tiny page dots, frosted dock. No bottom button bar, no
    // page arrows, no Dock label. Swipe up = apps, swipe past last page =
    // library, long-press empty space = edit/settings menu.
    private fun renderHome() {
        try {
            if (Build.VERSION.SDK_INT >= 31) {
                if (state.wallpaperBlur) {
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val attrs = window.attributes; attrs.blurBehindRadius = dp(24); window.attributes = attrs
                } else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            }
        } catch (e: Exception) {}
        // Scrim only when the user explicitly sets wallpaper dim (default 0:
        // wallpaper stays clear, no white wash).
        if (state.wallpaperDim > 0) {
            val alpha = (state.wallpaperDim * 255 / 100).coerceIn(0, 220)
            val scrim = View(this).apply { setBackgroundColor(Color.argb(alpha, 0, 0, 0)) }
            root.addView(scrim, FrameLayout.LayoutParams(-1, -1))
        }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(state.gridPaddingDp), dp(40), dp(state.gridPaddingDp), dp(14))
        }
        root.addView(page, FrameLayout.LayoutParams(-1, -1))

        if (editMode) {
            val bar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                background = roundedBg(Color.argb(150, 10, 14, 22), 20, null)
                setPadding(dp(14), dp(8), dp(8), dp(8))
            }
            bar.addView(text("Edit · page ${state.currentPage + 1}/${state.pageCount}", 14f, Color.WHITE, true).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            fun small(label: String, primary: Boolean = false, action: () -> Unit) =
                text(label, 14f, if (primary) Color.WHITE else Color.parseColor("#D7DEE8"), primary).apply {
                    gravity = Gravity.CENTER; minHeight = dp(40)
                    setPadding(dp(12), dp(8), dp(12), dp(8))
                    if (primary) background = roundedBg(cRed, 14)
                    isClickable = true; isFocusable = true; contentDescription = label
                    setOnClickListener { action() }
                }
            bar.addView(small("Widgets") { showWidgetPicker() })
            bar.addView(small("Wallpaper") { pickWallpaper() })
            bar.addView(small("Done", primary = true) { editMode = false; render() })
            page.addView(bar); page.addView(spacer(10))
            if (state.lockLayout) {
                page.addView(text("Layout is locked in Settings — unlock to rearrange.", 13f, cHomeText).apply {
                    setShadowLayer(4f, 0f, 1f, Color.BLACK)
                })
                page.addView(spacer(6))
            }
        } else {
            if (state.showServiceCards) optionalSection("serviceCards", page) { serviceCards() }
            if (state.searchBarStyle != "hidden") optionalSection("search", page) { searchBar() }
            if (state.showQuickToggles) optionalSection("quickToggles", page) { quickToggles() }
        }

        // Widgets (optionally stacked: one visible, tap to flip in widget menu)
        val wm = widgetManager; val wh = widgetHost
        val widgetIds = if (wm == null || wh == null) emptyList() else state.widgetIds.filter { id ->
            try { wm.getAppWidgetInfo(id) != null } catch (t: Throwable) { logCrash("widgetInfo", t); false }
        }
        if (widgetIds.isNotEmpty()) {
            val shown = if (state.widgetStack)
                listOf(widgetIds[state.widgetStackIndex.coerceIn(0, widgetIds.size - 1)]) else widgetIds
            val wcol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            for (id in shown) {
                val info = try { wm!!.getAppWidgetInfo(id) } catch (t: Throwable) { null } ?: continue
                // Reuse the host view across renders: recreating widgets on
                // every redraw was expensive and made them flicker/reset.
                val hostView: AppWidgetHostView = try {
                    val cached = widgetViews[id]
                    if (cached != null) {
                        (cached.parent as? ViewGroup)?.removeView(cached); cached
                    } else {
                        val hv = wh!!.createView(this, id, info)
                        hv.setAppWidget(id, info); widgetViews[id] = hv; hv
                    }
                } catch (t: Throwable) { logCrash("widgetCreateView", t); continue }
                val heightDp = state.widgetHeights[id] ?: maxOf(info.minHeight, 110).coerceAtMost(260)
                hostView.layoutParams = LinearLayout.LayoutParams(-1, dp(heightDp))
                hostView.contentDescription =
                    "Widget: ${try { info.loadLabel(packageManager) } catch (t: Throwable) { "widget" }}. Long-press for resize, stack and remove options."
                hostView.setOnLongClickListener { widgetMenu(id); true }
                val wrap = FrameLayout(this).apply {
                    background = roundedBg(Color.argb(if (dark) 150 else 200, Color.red(cCard), Color.green(cCard), Color.blue(cCard)), 20, cStroke)
                    setPadding(dp(6), dp(6), dp(6), dp(6))
                }
                wrap.addView(hostView)
                wcol.addView(wrap); wcol.addView(spacer(8))
            }
            if (state.widgetStack && widgetIds.size > 1) {
                val flip = text("Widget ${state.widgetStackIndex + 1} of ${widgetIds.size} — tap for next", 12f, cHomeText).apply {
                    gravity = Gravity.CENTER; minHeight = dp(36)
                    setShadowLayer(4f, 0f, 1f, Color.BLACK)
                    isClickable = true; isFocusable = true
                    setOnClickListener {
                        state.widgetStackIndex = (state.widgetStackIndex + 1) % widgetIds.size
                        save(); render()
                    }
                    setOnLongClickListener { widgetMenu(widgetIds[state.widgetStackIndex]); true }
                }
                wcol.addView(flip); wcol.addView(spacer(6))
            }
            page.addView(wcol)
        }

        // Grid for the current page, in a host frame so page swipes swap
        // only the grid (animated) instead of rebuilding the whole home.
        val gridHost = FrameLayout(this)
        homeGridHost = gridHost
        gridHost.addView(buildHomeGrid())
        gridHost.setOnDragListener { v, event ->
            when (event.action) {
                DragEvent.ACTION_DRAG_LOCATION -> {
                    // Hold a dragged icon at the screen edge to flip page.
                    val edgePx = dp(44)
                    val dir = when {
                        event.x < edgePx && state.currentPage > 0 -> -1
                        event.x > v.width - edgePx && state.currentPage < state.pageCount - 1 -> 1
                        else -> 0
                    }
                    if (dir != 0 && dragPageFlipAt == 0L) {
                        dragPageFlipAt = System.currentTimeMillis()
                        handler.postDelayed({
                            if (dragPageFlipAt != 0L && screen == "home") {
                                dragPageFlipAt = 0L
                                haptic(v, HapticFeedbackConstants.CLOCK_TICK)
                                changePage(dir)
                            }
                        }, 550)
                    } else if (dir == 0) dragPageFlipAt = 0L
                    true
                }
                DragEvent.ACTION_DROP -> {
                    dragPageFlipAt = 0L
                    val key = event.localState as? String
                    if (key != null && !state.lockLayout) {
                        dragDropped = true
                        // Dropped on empty space: move to this page's end.
                        val item = state.home.firstOrNull { it.kind == "app" && it.ref == key }
                        if (item != null) {
                            item.page = state.currentPage
                            state.home.remove(item); state.home.add(item)
                            save(); render(); haptic(v)
                        } else if (Core.addToHome(state, key, state.currentPage)) {
                            save(); render(); haptic(v)
                        }
                    }
                    true
                }
                DragEvent.ACTION_DRAG_ENDED -> {
                    dragPageFlipAt = 0L
                    // Drag ended without a drop: reveal edit mode properly.
                    if (!dragDropped && editMode && screen == "home") render()
                    dragDropped = false
                    true
                }
                else -> true
            }
        }
        page.addView(gridHost, LinearLayout.LayoutParams(-1, 0, 1f))

        // Tiny page dots only (swipe to change page, tap dots for page menu)
        if (state.pageCount > 1) {
            val dots = (0 until state.pageCount).joinToString("  ") { if (it == state.currentPage) "●" else "○" }
            val indicator = text(dots, 10f, cHomeText).apply {
                gravity = Gravity.CENTER; minHeight = dp(28)
                setPadding(dp(12), dp(6), dp(12), dp(2))
                setShadowLayer(4f, 0f, 1f, Color.BLACK)
                contentDescription = "Page ${state.currentPage + 1} of ${state.pageCount}. Swipe sideways for pages, tap for page options."
                isClickable = true; isFocusable = true
                setOnClickListener { pageMenu() }
            }
            homeDots = indicator
            page.addView(indicator)
        } else homeDots = null

        // Frosted dock pill, normal icons, no label
        if (state.dockStyle != "hidden") {
            val dockKeys = if (state.dockPage == 1) state.dockExtra else state.dock
            val dockFill = when (state.dockStyle) {
                "minimal" -> Color.argb(45, 0, 0, 0)
                "bar" -> Color.argb(200, 10, 14, 22)
                else -> if (dark) Color.argb(105, 16, 22, 34) else Color.argb(115, 255, 255, 255)
            }
            val dockBar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
                background = roundedBg(dockFill, if (state.dockStyle == "bar") 18 else 30, null)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                contentDescription = "Dock. Long-press to flip dock page."
                setOnLongClickListener { flipDock(); true }
            }
            // Frosted = translucent fill. A render-effect blur on the dock
            // itself blurred the icons and cost GPU every frame (v2.0 fix).
            dockBar.setOnDragListener { v, event ->
                when (event.action) {
                    DragEvent.ACTION_DRAG_ENTERED -> { v.alpha = 0.75f; true }
                    DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> { v.alpha = 1f; true }
                    DragEvent.ACTION_DROP -> {
                        v.alpha = 1f
                        val key = event.localState as? String
                        if (key != null && !state.lockLayout) {
                            dragDropped = true
                            val wasFull = state.dock.size >= state.dockCount && key !in state.dock
                            Core.addToDock(state, key)
                            state.home.removeAll { it.kind == "app" && it.ref == key }
                            save(); render(); haptic(v)
                            toast(if (wasFull) "Dock was full — oldest dock app made room" else "Moved to dock")
                        }
                        true
                    }
                    else -> true
                }
            }
            for (key in dockKeys) {
                val cell = try { appCell(key, inDock = true) } catch (t: Throwable) {
                    logCrash("dockCell", t); button(appLabel(key)) { launch(key) }
                }
                dockBar.addView(cell,
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            if (dockKeys.isEmpty())
                dockBar.addView(text("Long-press an app → Add to dock", 13f, cHomeText).apply {
                    setShadowLayer(4f, 0f, 1f, Color.BLACK)
                })
            page.addView(dockBar)
            if (state.dockExtra.isNotEmpty()) {
                val flip = text(if (state.dockPage == 0) "●  ○" else "○  ●", 8f, cHomeText).apply {
                    gravity = Gravity.CENTER; minHeight = dp(24)
                    setPadding(dp(12), dp(4), dp(12), 0)
                    setShadowLayer(4f, 0f, 1f, Color.BLACK)
                    contentDescription = "Dock page ${state.dockPage + 1} of 2. Tap to flip."
                    isClickable = true; isFocusable = true
                    setOnClickListener { flipDock() }
                }
                page.addView(flip)
            }
        }

        // Gestures are handled in dispatchTouchEvent (edge-safe, see below).
    }

    /** Home grid for the current page. No ScrollView when the page fits —
     *  a vertical scroller fought swipe-up/down gestures. Overflow pages
     *  (imported layouts) still scroll. */
    /** Wider screens (landscape, tablet, unfolded foldable) get more
     *  columns than the portrait setting instead of giant stretched cells. */
    private fun effectiveColumns(base: Int): Int {
        val widthDp = resources.displayMetrics.widthPixels / resources.displayMetrics.density
        return when {
            widthDp >= 840 -> maxOf(base, 6)
            widthDp >= 600 -> maxOf(base, 5)
            else -> base
        }.coerceIn(3, 6)
    }

    private fun buildHomeGrid(): View {
        val grid = GridLayout(this).apply { columnCount = effectiveColumns(state.columns) }
        val items = state.home.withIndex().filter { it.value.page == state.currentPage }
        for ((index, item) in items) {
            val cell = try { homeCell(item, index) } catch (t: Throwable) {
                logCrash("homeCell", t)
                button(appLabel(item.ref)) { if (item.kind == "app") launch(item.ref) }
            }
            val large = item.kind == "folder" && (state.folder(item.ref)?.large == true)
            val lp = GridLayout.LayoutParams().apply {
                width = 0; height = ViewGroup.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, if (large) 2 else 1, 1f)
                if (large) rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 2, 1f)
                setMargins(dp(2), dp(6), dp(2), dp(6))
            }
            grid.addView(cell, lp)
        }
        if (items.isEmpty()) {
            val empty = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(24), dp(48), dp(24), dp(24))
            }
            empty.addView(text("Swipe up for all apps", 16f, cHomeText, true).apply {
                gravity = Gravity.CENTER; setShadowLayer(4f, 0f, 1f, Color.BLACK)
            })
            empty.addView(text("Long-press empty space for Aura GX6 settings.", 13f, cHomeText).apply {
                gravity = Gravity.CENTER; setShadowLayer(4f, 0f, 1f, Color.BLACK)
            })
            return empty
        }
        return if (items.size > state.capacity()) {
            ScrollView(this).apply {
                isVerticalScrollBarEnabled = false; addView(grid)
            }
        } else grid
    }

    private fun updateDots() {
        homeDots?.text = (0 until state.pageCount)
            .joinToString("  ") { if (it == state.currentPage) "●" else "○" }
    }

    /** Long-press empty home space: settings first, clearly labelled.
     *  This is THE customise entry point (Adhip 31 Dec: "hold screen to
     *  get to setting to customise it"). */
    private fun homeMenu() {
        val options = arrayOf(
            "⚙  Aura GX6 settings — customise everything",
            "Edit home screen",
            "Add a widget",
            "Wallpaper",
            "App library",
            "All apps",
            "Home pages")
        AlertDialog.Builder(this).setTitle("Aura GX6").setItems(options) { _, i ->
            when (i) {
                0 -> { screen = "settings"; render() }
                1 -> if (state.lockLayout) toast("Layout is locked — unlock in Settings") else enterEdit()
                2 -> showWidgetPicker()
                3 -> pickWallpaper()
                4 -> { screen = "library"; render() }
                5 -> { screen = "drawer"; render() }
                6 -> pageMenu()
            }
        }.setNegativeButton("Cancel", null).show()
    }

    private fun searchBar(): View {
        val radius = when (state.searchBarStyle) { "bar" -> 14; "minimal" -> 10; else -> 24 }
        val bar = text("Search apps", 14f, if (dark) Color.parseColor("#C7D0DD") else Color.parseColor("#334155")).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = roundedBg(
                if (dark) Color.argb(105, 16, 22, 34) else Color.argb(150, 255, 255, 255), radius, null)
            setPadding(dp(18), dp(10), dp(18), dp(10)); minHeight = dp(44)
            contentDescription = "Search apps"
            isClickable = true; isFocusable = true
            setOnClickListener { drawerFocusSearch = true; screen = "drawer"; render() }
        }
        return bar
    }

    private fun changePage(delta: Int) {
        val next = Core.nextPage(state.currentPage, delta, state.pageCount, state.infiniteScroll)
        if (next < 0) { // swipe past last page = app library
            screen = "library"; render(); return
        }
        if (next == state.currentPage) return
        state.currentPage = next; save(); updateDots()
        val host = homeGridHost
        if (host == null || screen != "home") { render(); return }
        // Swap only the grid, with the chosen scroll effect.
        while (host.childCount > 1) host.removeViewAt(0)
        val old = if (host.childCount > 0) host.getChildAt(0) else null
        old?.animate()?.cancel(); old?.alpha = 1f; old?.translationX = 0f
        old?.scaleX = 1f; old?.scaleY = 1f
        val fresh = buildHomeGrid()
        host.addView(fresh)
        val w = if (host.width > 0) host.width.toFloat() else dp(360).toFloat()
        when (state.scrollEffect) {
            "none" -> host.removeView(old)
            "fade" -> {
                fresh.alpha = 0f
                fresh.animate().alpha(1f).setDuration(animMs(160))
                    .withEndAction { host.removeView(old) }.start()
                old?.animate()?.alpha(0f)?.setDuration(animMs(160))?.start()
            }
            "scale" -> {
                fresh.alpha = 0f; fresh.scaleX = 0.92f; fresh.scaleY = 0.92f
                fresh.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(animMs(180))
                    .withEndAction { host.removeView(old) }.start()
                old?.animate()?.alpha(0f)?.scaleX(1.04f)?.scaleY(1.04f)?.setDuration(animMs(180))?.start()
            }
            else -> { // slide
                fresh.translationX = if (delta > 0) w else -w
                fresh.animate().translationX(0f).setDuration(animMs(220))
                    .setInterpolator(DecelerateInterpolator(1.8f))
                    .withEndAction { host.removeView(old) }.start()
                old?.animate()?.translationX(if (delta > 0) -w else w)?.setDuration(animMs(220))
                    ?.setInterpolator(DecelerateInterpolator(1.8f))?.start()
            }
        }
    }

    private fun pageMenu() {
        val options = mutableListOf<String>()
        for (i in 0 until state.pageCount)
            options.add("Go to page ${i + 1}" + if (i == state.homePage) "  (home page)" else "")
        options.add("Make page ${state.currentPage + 1} the home page")
        if (state.currentPage > 0) options.add("Move this page left")
        if (state.currentPage < state.pageCount - 1) options.add("Move this page right")
        options.add("Add a page")
        if (state.pageCount > 1) options.add("Remove this page (icons move to home page)")
        AlertDialog.Builder(this).setTitle("Home pages").setItems(options.toTypedArray()) { _, i ->
            val label = options[i]
            when {
                label.startsWith("Go to page") -> {
                    state.currentPage = i; save(); render()
                }
                label.startsWith("Make page") -> {
                    state.homePage = state.currentPage; save(); render()
                    toast("Home button now returns to page ${state.homePage + 1}")
                }
                label == "Move this page left" ->
                    if (Core.movePage(state, state.currentPage, -1)) { save(); render() }
                label == "Move this page right" ->
                    if (Core.movePage(state, state.currentPage, 1)) { save(); render() }
                label == "Add a page" -> {
                    if (state.pageCount < 5) {
                        state.pageCount++; state.currentPage = state.pageCount - 1; save(); render()
                    } else toast("Maximum 5 pages")
                }
                label.startsWith("Remove this page") -> {
                    if (Core.removePage(state, state.currentPage)) { save(); render(); toast("Page removed") }
                }
            }
        }.show()
    }

    private fun flipDock() {
        state.dockPage = if (state.dockPage == 0) 1 else 0; save(); render()
    }

    private fun widgetMenu(id: Int) {
        val options = arrayOf("Widget size: small", "Widget size: medium",
            "Widget size: large", "Widget size: extra large",
            "Make widget taller", "Make widget shorter",
            if (state.widgetStack) "Unstack widgets (show all)" else "Stack widgets (one at a time)",
            "Add another widget", "Remove widget")
        AlertDialog.Builder(this).setTitle("Widget options").setItems(options) { _, i ->
            val current = state.widgetHeights[id] ?: 160
            fun setHeight(dpValue: Int) {
                state.widgetHeights[id] = dpValue; save()
                try {
                    widgetViews[id]?.updateAppWidgetSize(null,
                        0, 0, resources.displayMetrics.widthPixels, dp(dpValue))
                } catch (t: Throwable) {}
                render()
            }
            when (i) {
                0 -> setHeight(90)
                1 -> setHeight(160)
                2 -> setHeight(240)
                3 -> setHeight(340)
                4 -> setHeight((current + 40).coerceAtMost(420))
                5 -> setHeight((current - 40).coerceAtLeast(60))
                6 -> { state.widgetStack = !state.widgetStack; save(); render() }
                7 -> showWidgetPicker()
                8 -> removeWidget(id)
            }
        }.show()
    }

    private fun quickToggles(): View {
        fun toggleBtn(label: String, action: () -> Unit): TextView = button(label) { action() }
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(row(
            toggleBtn("Wi-Fi") { openSettingsIntent(Settings.ACTION_WIFI_SETTINGS) },
            toggleBtn("Bluetooth") { openSettingsIntent(Settings.ACTION_BLUETOOTH_SETTINGS) },
            toggleBtn(if (torchOn) "Torch off" else "Torch") { toggleTorch() },
            toggleBtn("Airplane") { openSettingsIntent(Settings.ACTION_AIRPLANE_MODE_SETTINGS) }
        ))
        wrap.addView(spacer(6))
        wrap.addView(row(
            toggleBtn("Display") { openSettingsIntent(Settings.ACTION_DISPLAY_SETTINGS) },
            toggleBtn("Sound") { openSettingsIntent(Settings.ACTION_SOUND_SETTINGS) },
            toggleBtn("Battery") { openSettingsIntent(Settings.ACTION_BATTERY_SAVER_SETTINGS) },
            toggleBtn("Apps") { openSettingsIntent(Settings.ACTION_APPLICATION_SETTINGS) }
        ))
        return wrap
    }

    private fun openSettingsIntent(action: String) {
        try { startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (e: Exception) {
            try { startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (e2: Exception) { toast("Could not open Settings") }
        }
    }

    private fun toggleTorch() {
        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val camId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: run { toast("No flashlight on this phone"); return }
            torchOn = !torchOn
            cm.setTorchMode(camId, torchOn)
            render()
        } catch (e: Exception) { toast("Flashlight not available") }
    }

    private fun enterEdit() { editMode = true; render(); toast("Edit mode: drag to rearrange, drop on an app for a folder, tap Done when finished") }
    private fun enterEditQuiet() { editMode = true }

    private fun updateClockViews() {
        val now = Date()
        clockTimeView?.text = SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
        clockDateView?.text = SimpleDateFormat("EEE d MMMM", Locale.getDefault()).format(now)
    }
    private fun startClockTick() {
        if (clockTick != null || clockTimeView == null) return
        val tick = object : Runnable {
            override fun run() {
                updateClockViews()
                if (resumed && screen == "home")
                    handler.postDelayed(this, 60_000 - (System.currentTimeMillis() % 60_000) + 250)
                else clockTick = null
            }
        }
        clockTick = tick
        handler.postDelayed(tick, 60_000 - (System.currentTimeMillis() % 60_000) + 250)
    }

    private fun serviceCards(): View {
        // v1.1: one elegant slim clock/date line on the wallpaper, no giant
        // white cards. Battery/weather/calendar are small text under it,
        // only when the user turns them on in Settings.
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(2), dp(6), dp(2))
        }
        fun shadow(t: TextView) = t.apply { setShadowLayer(5f, 0f, 1f, Color.BLACK) }
        if (state.showClockCard) {
            val time = shadow(text("", 34f, cHomeText, true))
            val date = shadow(text("", 13f, cHomeText))
            clockTimeView = time; clockDateView = date
            updateClockViews()
            startClockTick()
            val clockWrap = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                contentDescription = "Clock. Tap to open clock app if installed."
                isClickable = true; isFocusable = true; minimumHeight = dp(48)
                setOnClickListener {
                    val clock = apps.firstOrNull { it.label.lowercase().contains("clock") }
                    if (clock != null) launch(clock.key) else toast("No clock app found")
                }
            }
            clockWrap.addView(time); clockWrap.addView(date)
            wrap.addView(clockWrap)
        }
        val extras = mutableListOf<String>()
        if (state.showBatteryCard) {
            val batt = batteryPercent()
            if (batt >= 0) extras.add("Battery $batt%")
        }
        if (state.showWeatherCard)
            extras.add(if (state.weatherCity.isBlank()) "Weather" else "Weather · ${state.weatherCity}")
        if (state.showCalendarCard)
            extras.add("Calendar")
        if (extras.isNotEmpty()) {
            val line = shadow(text(extras.joinToString("   ·   "), 12f, cHomeText)).apply {
                setPadding(0, dp(4), 0, 0)
                contentDescription = extras.joinToString(". ")
                isClickable = true; isFocusable = true; minimumHeight = dp(36)
                setOnClickListener {
                    when {
                        state.showWeatherCard -> {
                            val weatherApp = apps.firstOrNull { it.label.lowercase().contains("weather") }
                            if (weatherApp != null) launch(weatherApp.key)
                            else {
                                val q = Uri.encode("weather " + state.weatherCity)
                                try {
                                    startActivity(Intent(Intent.ACTION_VIEW,
                                        Uri.parse("https://www.google.com/search?q=$q"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                } catch (e: Exception) { toast("No weather app or browser found") }
                            }
                        }
                        state.showCalendarCard -> {
                            val cal = apps.firstOrNull { it.label.lowercase().contains("calendar") }
                            if (cal != null) launch(cal.key) else toast("No calendar app found")
                        }
                        else -> openSettingsIntent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                    }
                }
                if (state.showWeatherCard) setOnLongClickListener {
                    val input = EditText(this@MainActivity).apply {
                        setText(state.weatherCity); hint = "City (e.g. Harrington NSW)"
                    }
                    AlertDialog.Builder(this@MainActivity).setTitle("Weather city").setView(input)
                        .setPositiveButton("Save") { _, _ ->
                            state.weatherCity = input.text.toString().trim(); save(); render()
                        }.setNegativeButton("Cancel", null).show()
                    true
                }
            }
            wrap.addView(line)
        }
        return wrap
    }

    /** Next event in the next 7 days, only if calendar permission was granted. */
    private fun batteryPercent(): Int {
        return try {
            val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) level * 100 / scale else -1
        } catch (e: Exception) { -1 }
    }

    private fun performAction(action: String) {
        when (action) {
            "none" -> {}
            "drawer" -> { drawerFocusSearch = false; screen = "drawer"; render() }
            "search" -> { drawerFocusSearch = true; screen = "drawer"; render() }
            "library" -> { screen = "library"; render() }
            "settings" -> { screen = "settings"; render() }
            "edit" -> if (state.lockLayout) toast("Layout is locked — unlock in Settings") else enterEdit()
            "wallpaper" -> pickWallpaper()
            "widgets" -> showWidgetPicker()
            "home" -> { screen = "home"; state.currentPage = state.homePage; save(); render() }
            "lock", "shade", "quicksettings", "recents", "screenshot" -> showAccessibilitySetup(action)
        }
    }

    private fun showAccessibilitySetup(action: String) {
        val what = when (action) {
            "lock" -> "lock the screen"; "shade" -> "open the notification shade"
            "quicksettings" -> "open quick settings"; "recents" -> "open recent apps"
            "screenshot" -> "take a screenshot"; else -> "do that"
        }
        AlertDialog.Builder(this)
            .setTitle("Gesture not available in this build")
            .setMessage("Android only lets an accessibility service $what from a launcher gesture. " +
                "Aura GX6 v1.0.1 removed that service because Google Play Protect blocked installing " +
                "the app entirely. Pick a different gesture action in Settings — everything else works. " +
                "Use your phone's own gestures/buttons for lock, shade, recents and screenshot.")
            .setPositiveButton("Gesture settings") { _, _ -> screen = "settings"; render() }
            .setNegativeButton("Not now", null).show()
    }

    // ---------- home gestures (v2.0, edge-safe) ----------
    // Observed in dispatchTouchEvent, never stealing touches from cells.
    // Swipes starting in the screen-edge / gesture-bar zones are ignored
    // so Samsung One UI back/home gestures always win. Long-press on
    // empty home space reliably opens the menu with Aura GX6 settings —
    // a plain timer, not a gesture-detector race with child views.
    private var gestureDownX = 0f; private var gestureDownY = 0f
    private var gestureDownTime = 0L; private var gestureOnCell = false
    private var gestureCellKey: String? = null
    private var velocityTracker: VelocityTracker? = null
    private var longPressRunnable: Runnable? = null
    private var lastTapTime = 0L; private var lastTapX = 0f; private var lastTapY = 0f
    private var twoFingerStartY = -1f; private var twoFingerFired = false
    private val scaleDetector by lazy {
        ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleEnd(d: ScaleGestureDetector) {
                if (screen != "home" || safeMode) return
                if (d.scaleFactor < 0.85f) performAction(state.pinchInAction)
                else if (d.scaleFactor > 1.18f) performAction(state.pinchOutAction)
            }
        })
    }

    /** Deepest clickable view under the point, or null for empty space. */
    private fun hitClickable(view: View, x: Float, y: Float): View? {
        if (view.visibility != View.VISIBLE) return null
        val loc = IntArray(2); view.getLocationOnScreen(loc)
        if (x < loc[0] || x > loc[0] + view.width || y < loc[1] || y > loc[1] + view.height)
            return null
        if (view is ViewGroup) {
            for (i in view.childCount - 1 downTo 0) {
                hitClickable(view.getChildAt(i), x, y)?.let { return it }
            }
        }
        return if (view.hasOnClickListeners() || view.isLongClickable) view else null
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        try { handleHomeGesture(ev) } catch (t: Throwable) { logCrash("homeGesture", t) }
        return super.dispatchTouchEvent(ev)
    }

    private fun handleHomeGesture(ev: MotionEvent) {
        if (!::state.isInitialized || screen != "home" || safeMode) return
        val edge = dp(26).toFloat()
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                gestureDownX = ev.rawX; gestureDownY = ev.rawY
                gestureDownTime = ev.eventTime
                val hit = if (::root.isInitialized) hitClickable(root, ev.rawX, ev.rawY) else null
                gestureOnCell = hit != null
                gestureCellKey = hit?.tag as? String
                velocityTracker?.recycle()
                velocityTracker = VelocityTracker.obtain()
                velocityTracker?.addMovement(ev)
                // Long-press empty space -> menu (settings/customise).
                longPressRunnable?.let { handler.removeCallbacks(it) }
                if (!gestureOnCell && !editMode &&
                    ev.rawX > edge && ev.rawX < resources.displayMetrics.widthPixels - edge) {
                    val r = Runnable {
                        if (screen == "home" && !editMode && !safeMode) homeMenu()
                    }
                    longPressRunnable = r
                    handler.postDelayed(r, 450)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                longPressRunnable?.let { handler.removeCallbacks(it) }
                if (ev.pointerCount == 2) {
                    twoFingerStartY = (ev.getY(0) + ev.getY(1)) / 2f
                    twoFingerFired = false
                }
            }
            MotionEvent.ACTION_MOVE -> {
                velocityTracker?.addMovement(ev)
                if (kotlin.math.abs(ev.rawX - gestureDownX) > dp(14) ||
                    kotlin.math.abs(ev.rawY - gestureDownY) > dp(14))
                    longPressRunnable?.let { handler.removeCallbacks(it) }
                // Page follows the finger (horizontal, dominant axis).
                val mdx = ev.rawX - gestureDownX; val mdy = ev.rawY - gestureDownY
                if (!editMode && ev.pointerCount == 1 &&
                    kotlin.math.abs(mdx) > dp(18) && kotlin.math.abs(mdx) > kotlin.math.abs(mdy) * 1.7f &&
                    gestureDownX > edge && gestureDownX < resources.displayMetrics.widthPixels - edge) {
                    pageDragActive = true
                    val host = homeGridHost
                    val grid = host?.getChildAt(host.childCount - 1)
                    if (host != null && grid != null) {
                        grid.animate().cancel()
                        grid.translationX = Core.pageDragTranslation(mdx, state.currentPage,
                            state.pageCount, state.infiniteScroll, host.width.toFloat())
                    }
                }
                if (ev.pointerCount == 2 && twoFingerStartY >= 0 && !twoFingerFired &&
                    !scaleDetector.isInProgress) {
                    val avgY = (ev.getY(0) + ev.getY(1)) / 2f
                    if (kotlin.math.abs(avgY - twoFingerStartY) > dp(90)) {
                        twoFingerFired = true
                        performAction(if (avgY < twoFingerStartY)
                            state.twoFingerUpAction else state.twoFingerDownAction)
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                longPressRunnable?.let { handler.removeCallbacks(it) }
                val dx = ev.rawX - gestureDownX; val dy = ev.rawY - gestureDownY
                val duration = ev.eventTime - gestureDownTime
                velocityTracker?.addMovement(ev)
                velocityTracker?.computeCurrentVelocity(1000)
                val vx = velocityTracker?.xVelocity ?: 0f
                val vy = velocityTracker?.yVelocity ?: 0f
                velocityTracker?.recycle(); velocityTracker = null
                if (pageDragActive) {
                    pageDragActive = false
                    val host = homeGridHost
                    val grid = host?.getChildAt(host.childCount - 1)
                    val dragged = grid?.translationX ?: 0f
                    val width = host?.width?.toFloat() ?: 1f
                    grid?.translationX = 0f
                    // A deliberate drag past 22% of the width turns the page
                    // even without fling velocity; otherwise spring back.
                    if (kotlin.math.abs(dragged) > width * 0.22f &&
                        kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.4f) {
                        changePage(if (dx < 0) 1 else -1)
                        twoFingerStartY = -1f
                        return
                    }
                    if (grid != null && dragged != 0f) {
                        grid.translationX = dragged
                        grid.animate().translationX(0f).setDuration(animMs(220))
                            .setInterpolator(OvershootInterpolator(0.9f)).start()
                    }
                }
                if (ev.pointerCount == 1 && !editMode) {
                    val fling = Core.classifyFling(dx, dy, vx, vy, duration,
                        gestureDownX, gestureDownY,
                        resources.displayMetrics.widthPixels,
                        resources.displayMetrics.heightPixels,
                        edge, dp(56).toFloat(), 420f)
                    when (fling) {
                        Core.Fling.LEFT -> changePage(1)
                        Core.Fling.RIGHT -> changePage(-1)
                        Core.Fling.UP -> {
                            // Per-icon swipe-up assignment wins over drawer.
                            val assigned = gestureCellKey?.let { state.swipeActions[it] }
                            if (assigned == null) performAction(state.swipeUpAction)
                        }
                        Core.Fling.DOWN -> if (!gestureOnCell) performAction(state.swipeDownAction)
                        Core.Fling.NONE -> {
                            // Double-tap empty space.
                            if (!gestureOnCell && duration < 300 &&
                                kotlin.math.abs(dx) < dp(24) && kotlin.math.abs(dy) < dp(24)) {
                                val now = ev.eventTime
                                if (now - lastTapTime < 350 &&
                                    kotlin.math.abs(ev.rawX - lastTapX) < dp(48) &&
                                    kotlin.math.abs(ev.rawY - lastTapY) < dp(48)) {
                                    lastTapTime = 0
                                    if (state.doubleTapAction != "none")
                                        performAction(state.doubleTapAction)
                                } else {
                                    lastTapTime = now; lastTapX = ev.rawX; lastTapY = ev.rawY
                                }
                            }
                        }
                    }
                }
                twoFingerStartY = -1f
            }
            MotionEvent.ACTION_CANCEL -> {
                pageDragActive = false
                homeGridHost?.let { host ->
                    host.getChildAt(host.childCount - 1)?.animate()
                        ?.translationX(0f)?.setDuration(animMs(160))?.start()
                }
                longPressRunnable?.let { handler.removeCallbacks(it) }
                velocityTracker?.recycle(); velocityTracker = null
                twoFingerStartY = -1f
            }
        }
        if (ev.pointerCount >= 2) scaleDetector.onTouchEvent(ev)
    }

    // ---------- cells ----------
    private fun homeCell(item: HomeItem, index: Int): View {
        val cell: View = when (item.kind) {
            "folder" -> folderCell(item.ref)
            "shortcut" -> shortcutCell(item.ref)
            else -> appCell(item.ref)
        }
        // Drop target: centre drop on an app makes a folder, drop on a
        // folder adds to it, edge drop reorders. Payload is the app key.
        cell.setOnDragListener { v, event ->
            when (event.action) {
                DragEvent.ACTION_DRAG_STARTED -> !state.lockLayout
                DragEvent.ACTION_DRAG_ENTERED -> {
                    v.animate().scaleX(1.12f).scaleY(1.12f).setDuration(animMs(120)).start()
                    haptic(v, HapticFeedbackConstants.CLOCK_TICK); true
                }
                DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(animMs(120)).start(); true
                }
                DragEvent.ACTION_DROP -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(animMs(120)).start()
                    val key = event.localState as? String
                    if (key != null && !state.lockLayout) {
                        val centre = event.x > v.width * 0.28f && event.x < v.width * 0.72f &&
                            event.y > v.height * 0.22f && event.y < v.height * 0.72f
                        dragDropped = true
                        when (Core.dropOnHomeItem(state, key, index, centre)) {
                            "folder-new" -> { save(); render(); haptic(v); toast("Folder created — long-press to rename") }
                            "folder-add" -> { save(); render(); haptic(v); toast("Added to folder") }
                            "reorder" -> { save(); render(); haptic(v) }
                        }
                    }
                    true
                }
                else -> true
            }
        }
        return cell
    }


    /** Pinned app shortcut on home. ref = "pkg|shortcutId|label". */
    private fun shortcutCell(ref: String): View {
        val parts = ref.split("|", limit = 3)
        val pkg = parts.getOrNull(0) ?: ""; val id = parts.getOrNull(1) ?: ""
        val label = parts.getOrNull(2) ?: "Shortcut"
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(6), dp(4), dp(6)); minimumWidth = dp(48); minimumHeight = dp(48)
            isClickable = true; isFocusable = true; contentDescription = "Shortcut $label"
        }
        val key = apps.firstOrNull { it.pkg == pkg }?.key ?: pkg
        col.addView(shapedIcon(key, state.iconSizeDp))
        if (state.showLabels) col.addView(text(label, 12f, cHomeText, state.labelBold).apply { setShadowLayer(4f, 0f, 1f, Color.BLACK);
            gravity = Gravity.CENTER; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
        })
        col.setOnClickListener {
            if (editMode && !state.lockLayout) {
                state.home.removeAll { it.kind == "shortcut" && it.ref == ref }; save(); render()
            } else launchShortcut(pkg, id)
        }
        col.setOnLongClickListener {
            AlertDialog.Builder(this).setTitle(label)
                .setItems(arrayOf("Open shortcut", "Remove from home")) { _, i ->
                    if (i == 0) launchShortcut(pkg, id)
                    else { state.home.removeAll { it.kind == "shortcut" && it.ref == ref }; save(); render() }
                }.show()
            true
        }
        return col
    }

    private fun launchShortcut(pkg: String, id: String) {
        if (Build.VERSION.SDK_INT < 25) { toast("App shortcuts need Android 7.1+"); return }
        try {
            val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            launcherApps.startShortcut(pkg, id, null, null, Process.myUserHandle())
        } catch (e: Exception) { toast("Shortcut no longer available") }
    }

    private fun shortcutsFor(pkg: String): List<ShortcutInfo> {
        if (Build.VERSION.SDK_INT < 25) return emptyList()
        return try {
            val launcherApps = getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val query = LauncherApps.ShortcutQuery()
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST)
                .setPackage(pkg)
            launcherApps.getShortcuts(query, Process.myUserHandle()) ?: emptyList()
        } catch (e: Exception) { emptyList() }
    }

    /** Start dragging an icon with lift + haptic. Long-press drags;
     *  the long-press menu stays one tap away via Edit / drawer. */
    private fun startIconDrag(view: View, key: String): Boolean {
        if (state.lockLayout) { toast("Layout is locked — unlock in Settings"); return true }
        haptic(view)
        view.animate().scaleX(1.12f).scaleY(1.12f).setDuration(animMs(120)).start()
        val shadow = object : View.DragShadowBuilder(view) {
            override fun onDrawShadow(canvas: Canvas) {
                canvas.save()
                canvas.scale(1.12f, 1.12f, view.width / 2f, view.height / 2f)
                super.onDrawShadow(canvas)
                canvas.restore()
            }
        }
        val started = try { view.startDragAndDrop(null, shadow, key, 0) }
            catch (t: Throwable) { logCrash("startDrag", t); false }
        view.postDelayed({
            view.animate().scaleX(1f).scaleY(1f).setDuration(animMs(120)).start()
        }, 250)
        return started
    }

    /** Edit-mode jiggle: gentle alternating tilt, stops when edit ends
     *  or the cell leaves the screen. */
    private fun jiggle(view: View, seed: Int) {
        if (!editMode || state.animations == "off") return
        val dir = if (seed % 2 == 0) 1f else -1f
        view.rotation = -1.1f * dir
        view.animate().rotation(1.1f * dir).setDuration(animMs(160))
            .withEndAction {
                if (editMode && view.isAttachedToWindow) jiggle(view, seed + 1)
                else view.rotation = 0f
            }.start()
    }

    private fun appCell(key: String, inDock: Boolean = false, inDrawer: Boolean = false): View {
        val entry = byKey[key]
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(6), dp(4), dp(6))
            minimumWidth = dp(48); minimumHeight = dp(48)
            isClickable = true; isFocusable = true
            contentDescription = appLabel(key)
            tag = key
        }
        val iconDp = when {
            inDock -> if (state.dockIconSizeDp > 0) state.dockIconSizeDp else state.iconSizeDp
            inDrawer -> if (state.drawerIconSizeDp > 0) state.drawerIconSizeDp else state.iconSizeDp
            else -> state.iconSizeDp
        }
        val iconWrap = FrameLayout(this)
        iconWrap.addView(shapedIcon(key, iconDp))
        // Notification badges are OFF by design: notification access
        // hard-blocks sideload installs (Play Protect). See Settings.
        if (editMode && !inDrawer && !state.lockLayout) {
            val badge = text("−", 16f, Color.WHITE, true).apply {
                gravity = Gravity.CENTER
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(cRed) }
                layoutParams = FrameLayout.LayoutParams(dp(24), dp(24), Gravity.TOP or Gravity.END)
                contentDescription = "Remove ${entry?.label} from ${if (inDock) "dock" else "home"}"
            }
            iconWrap.addView(badge)
        }
        col.addView(iconWrap)
        if (state.showLabels && (!inDock || state.dockLabels)) {
            val onWallpaper = !inDrawer
            col.addView(text(appLabel(key),
                if (onWallpaper) maxOf(12f, state.labelSizeSp.toFloat()) else state.labelSizeSp.toFloat(),
                if (onWallpaper) cHomeText else cText, state.labelBold).apply {
                gravity = Gravity.CENTER; maxLines = state.labelLines
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dp(2), dp(3), dp(2), 0)
                if (onWallpaper || state.labelShadow)
                    setShadowLayer(4f, 0f, 1f, if (onWallpaper || dark) Color.BLACK else Color.WHITE)
            })
        }
        col.setOnClickListener {
            if (editMode && !inDrawer && !state.lockLayout) {
                // Tap in edit mode removes via badge affordance; confirm not needed (app stays installed).
                if (inDock) state.dock.remove(key) else state.home.removeAll { it.kind == "app" && it.ref == key }
                save(); render(); toast("Removed from ${if (inDock) "dock" else "home"} — app is still in the drawer")
            } else { pressFeedback(col); launch(key, col) }
        }
        col.setOnLongClickListener {
            // Home/dock: long-press lifts the icon to drag (folder/reorder/
            // dock/page-edge). Drawer: long-press opens the app menu.
            if (!inDrawer && !state.lockLayout) {
                if (!editMode && !inDock) enterEditQuiet()
                if (startIconDrag(col, key)) return@setOnLongClickListener true
            }
            appMenu(key, inDock); true
        }
        if (editMode && !inDrawer) jiggle(col, key.hashCode())
        // Per-icon swipe up opens its assigned app (set in the long-press menu).
        var downY = -1f
        col.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> downY = ev.y
                MotionEvent.ACTION_MOVE -> {
                    val target = state.swipeActions[key]
                    if (target != null && downY >= 0 && downY - ev.y > dp(48)) {
                        downY = -1f; launch(target); return@setOnTouchListener true
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> downY = -1f
            }
            false
        }
        return col
    }

    private fun folderCell(folderId: String): View {
        val folder = state.folder(folderId)
        val large = folder?.large == true
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(6), dp(4), dp(6))
            minimumWidth = dp(48); minimumHeight = dp(48)
            isClickable = true; isFocusable = true
            contentDescription = "Folder ${folder?.name ?: ""}, ${folder?.apps?.size ?: 0} apps"
        }
        if (large) {
            // Large folder: a roomy tile showing the apps inside, tap any to open.
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = roundedBg(Color.argb(if (dark) 180 else 225, Color.red(cCard), Color.green(cCard), Color.blue(cCard)), 22, cStroke)
                setPadding(dp(10), dp(10), dp(10), dp(8))
            }
            val inner = GridLayout(this).apply { columnCount = 3 }
            for (key in (folder?.apps ?: emptyList()).take(6)) {
                val mini = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(3), dp(3), dp(3), dp(3)); minimumWidth = dp(48); minimumHeight = dp(48)
                    isClickable = true; isFocusable = true
                    contentDescription = byKey[key]?.label ?: key
                    setOnClickListener { if (!editMode) launch(key) }
                    setOnLongClickListener { appMenu(key); true }
                }
                mini.addView(shapedIcon(key, if (state.folderIconSizeDp > 0) state.folderIconSizeDp else 44))
                if (state.showLabels) mini.addView(text(appLabel(key), 11f, cText).apply {
                    gravity = Gravity.CENTER; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                })
                inner.addView(mini, GridLayout.LayoutParams().apply {
                    width = 0; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                })
            }
            if ((folder?.apps?.size ?: 0) > 6) tile.addView(text("+${(folder!!.apps.size - 6)} more — tap folder name to see all", 11f, cSub))
            tile.addView(inner)
            col.addView(tile, LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT))
        } else {
            val preview = FrameLayout(this).apply {
                background = when (state.folderStyle) {
                    "solid" -> roundedBg(cCard2, 18, cStroke)
                    "outline" -> roundedBg(Color.TRANSPARENT, 18, cRed)
                    else -> roundedBg(Color.argb(if (dark) 170 else 220, Color.red(cCard2), Color.green(cCard2), Color.blue(cCard2)), 18, cStroke)
                }
                layoutParams = LinearLayout.LayoutParams(dp(state.iconSizeDp + 10), dp(state.iconSizeDp + 10))
            }
            val miniGrid = GridLayout(this).apply { columnCount = 2; setPadding(dp(7), dp(7), dp(7), dp(7)) }
            for (key in (folder?.apps ?: emptyList()).take(4)) {
                val iv = shapedIcon(key, (state.iconSizeDp - 8) / 2)
                iv.setPadding(dp(2), dp(2), dp(2), dp(2))
                miniGrid.addView(iv)
            }
            preview.addView(miniGrid)
            col.addView(preview)
        }
        if (state.showLabels) col.addView(text(folder?.name ?: "Folder", 12f, cHomeText, large).apply {
            gravity = Gravity.CENTER; maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
            setShadowLayer(4f, 0f, 1f, Color.BLACK)
        })
        col.setOnClickListener { if (!editMode) { pressFeedback(col); openFolder(folderId) } }
        col.setOnLongClickListener {
            if (!state.lockLayout) {
                if (!editMode) enterEditQuiet()
                // Dragging a folder reorders via drop targets using its
                // first app as payload is wrong — folders drag by menu
                // position instead: keep menu, drag apps into it.
                folderMenu(folderId); return@setOnLongClickListener true
            }
            folderMenu(folderId); true
        }
        if (editMode) jiggle(col, folderId.hashCode())
        return col
    }

    private fun openFolder(folderId: String) {
        val folder = state.folder(folderId) ?: return
        val adapter = DrawerAdapter(state.folderColumns)
        lateinit var dialog: AlertDialog
        adapter.onAppClick = { key -> dialog.dismiss(); launch(key) }
        adapter.rows = if (folder.apps.isEmpty())
            listOf(DrawerRow.Empty("Empty folder. Long-press any app \u2192 Add to folder."))
        else Core.chunkRows(folder.apps, state.folderColumns).map { DrawerRow.Apps(it) }
        val list = drawerListView(adapter).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(420))
        }
        dialog = AlertDialog.Builder(this)
            .setTitle(folder.name)
            .setView(list)
            .setPositiveButton("Done", null)
            .setNeutralButton("Folder options") { _, _ -> folderMenu(folderId) }
            .create()
        dialog.show()
        // Zoom in from the folder tile feel: scale + fade the window content.
        try {
            val content = dialog.window?.decorView
            if (content != null && state.animations != "off") {
                content.scaleX = 0.82f; content.scaleY = 0.82f; content.alpha = 0.4f
                content.animate().scaleX(1f).scaleY(1f).alpha(1f)
                    .setDuration(animMs(200)).setInterpolator(DecelerateInterpolator(1.6f)).start()
            }
        } catch (t: Throwable) {}
        haptic(list, HapticFeedbackConstants.CLOCK_TICK)
    }

    private fun folderMenu(folderId: String) {
        val folder = state.folder(folderId) ?: return
        val options = arrayOf(
            "Open folder", "Rename folder",
            if (folder.large) "Make folder normal size" else "Make folder large (shows apps inside)",
            "Add an app to this folder", "Edit home screen",
            "Remove folder (keep apps on home)", "Remove folder and its home icons"
        )
        AlertDialog.Builder(this).setTitle(folder.name).setItems(options) { _, which ->
            when (which) {
                0 -> openFolder(folderId)
                1 -> {
                    val input = EditText(this).apply { setText(folder.name); setSelection(folder.name.length); hint = "Folder name" }
                    AlertDialog.Builder(this).setTitle("Rename folder").setView(input)
                        .setPositiveButton("Save") { _, _ ->
                            folder.name = input.text.toString().trim().ifBlank { "Folder" }; save(); render()
                        }.setNegativeButton("Cancel", null).show()
                }
                2 -> { folder.large = !folder.large; save(); render() }
                3 -> pickApp("Add to ${folder.name}") { key ->
                    if (Core.addToFolder(state, folderId, key)) { save(); render(); toast("Added to ${folder.name}") }
                    else toast("Already in folder or folder is full")
                }
                4 -> enterEdit()
                5 -> { Core.removeFolder(state, folderId, keepAppsOnHome = true); save(); render() }
                6 -> { Core.removeFolder(state, folderId, keepAppsOnHome = false); save(); render() }
            }
        }.show()
    }

    private fun pickApp(title: String, onPick: (String) -> Unit) {
        val visible = apps.filter { it.key !in state.hidden }
        AlertDialog.Builder(this).setTitle(title)
            .setItems(visible.map { it.label }.toTypedArray()) { _, i -> onPick(visible[i].key) }
            .setNegativeButton("Cancel", null).show()
    }

    private fun appMenu(key: String, inDock: Boolean = false) {
        val entry = byKey[key] ?: return
        val onHome = state.home.any { it.kind == "app" && it.ref == key }
        val options = mutableListOf<String>()
        if (!onHome) options.add("Add to home")
        options.add("Add to dock")
        options.add("Add to dock page 2")
        options.add("Rename app")
        options.add("Custom icon (use another app's icon)")
        options.add("Swipe-up on icon opens…")
        if (shortcutsFor(entry.pkg).isNotEmpty()) options.add("App shortcuts…")
        options.add("New folder with this app")
        options.add("New large folder with this app")
        if (state.folders.isNotEmpty()) options.add("Add to folder…")
        if (onHome) options.add("Remove from home")
        if (inDock) options.add("Remove from dock")
        options.add(if (key in state.hidden) "Unhide app" else "Hide app")
        options.add("Edit home screen")
        options.add("App info")
        if (entry.pkg != packageName) options.add("Uninstall")
        AlertDialog.Builder(this).setTitle(appLabel(key))
            .setItems(options.toTypedArray()) { _, i ->
                when (options[i]) {
                    "Add to home" -> {
                        if (Core.addToHome(state, key)) { save(); screen = "home"; render(); toast("Added to home") }
                        else toast("Home is full (${state.columns}×${state.rows}) — remove something or add rows in Settings")
                    }
                    "Add to dock" -> {
                        val wasFull = state.dock.size >= state.dockCount && key !in state.dock
                        Core.addToDock(state, key); save(); screen = "home"; render()
                        toast(if (wasFull) "Dock was full — oldest dock app made room" else "Added to dock")
                    }
                    "Add to dock page 2" -> {
                        if (key !in state.dockExtra) {
                            if (state.dockExtra.size >= state.dockCount) state.dockExtra.removeAt(0)
                            state.dockExtra.add(key)
                        }
                        state.dockPage = 1; save(); screen = "home"; render(); toast("Added to dock page 2")
                    }
                    "Rename app" -> {
                        val input = EditText(this).apply {
                            setText(state.renames[key] ?: entry.label); hint = "Name shown in Aura GX6"
                        }
                        AlertDialog.Builder(this).setTitle("Rename ${entry.label}").setView(input)
                            .setPositiveButton("Save") { _, _ ->
                                val name = input.text.toString().trim()
                                if (name.isBlank() || name == entry.label) state.renames.remove(key)
                                else state.renames[key] = name
                                save(); render()
                            }.setNegativeButton("Cancel", null).show()
                    }
                    "Custom icon (use another app's icon)" -> {
                        pickApp("Use icon from…") { other ->
                            if (other == key) state.customIcons.remove(key) else state.customIcons[key] = other
                            iconCache.clear(); save(); render(); toast("Icon updated")
                        }
                    }
                    "Swipe-up on icon opens…" -> {
                        val opts = listOf("Nothing (clear)") + apps.filter { it.key != key }.map { it.label }
                        AlertDialog.Builder(this).setTitle("Swipe up on ${appLabel(key)} opens")
                            .setItems(opts.toTypedArray()) { _, i ->
                                if (i == 0) state.swipeActions.remove(key)
                                else state.swipeActions[key] =
                                    apps.filter { it.key != key }[i - 1].key
                                save(); render()
                            }.setNegativeButton("Cancel", null).show()
                    }
                    "App shortcuts…" -> {
                        val shortcuts = shortcutsFor(entry.pkg)
                        val labels = shortcuts.map {
                            (it.shortLabel?.toString() ?: it.id) + "  (tap: open, long list: pin)"
                        }.toTypedArray()
                        AlertDialog.Builder(this).setTitle("${entry.label} shortcuts")
                            .setItems(labels) { _, i ->
                                val sc = shortcuts[i]
                                AlertDialog.Builder(this)
                                    .setTitle(sc.shortLabel?.toString() ?: sc.id)
                                    .setItems(arrayOf("Open now", "Pin to home")) { _, j ->
                                        if (j == 0) launchShortcut(entry.pkg, sc.id)
                                        else {
                                            val ref = "${entry.pkg}|${sc.id}|${sc.shortLabel ?: sc.id}"
                                            if (state.home.none { it.kind == "shortcut" && it.ref == ref } &&
                                                Core.pageItems(state, state.currentPage).size < state.capacity()) {
                                                state.home.add(HomeItem.shortcut(ref, state.currentPage))
                                                save(); screen = "home"; render(); toast("Shortcut pinned")
                                            } else toast("Already pinned or page is full")
                                        }
                                    }.show()
                            }.setNegativeButton("Cancel", null).show()
                    }
                    "New folder with this app" -> { Core.createFolder(state, "Folder", key, large = false); save(); screen = "home"; render() }
                    "New large folder with this app" -> { Core.createFolder(state, "Folder", key, large = true); save(); screen = "home"; render() }
                    "Add to folder…" -> {
                        AlertDialog.Builder(this).setTitle("Add to folder")
                            .setItems(state.folders.map { it.name }.toTypedArray()) { _, fi ->
                                if (Core.addToFolder(state, state.folders[fi].id, key)) { save(); render() }
                                else toast("Already in that folder")
                            }.show()
                    }
                    "Remove from home" -> { state.home.removeAll { it.kind == "app" && it.ref == key }; save(); render() }
                    "Remove from dock" -> { state.dock.remove(key); save(); render() }
                    "Hide app" -> { state.hidden.add(key); save(); render(); toast("${entry.label} hidden — unhide in Settings") }
                    "Unhide app" -> { state.hidden.remove(key); save(); render() }
                    "Edit home screen" -> { screen = "home"; enterEdit() }
                    "App info" -> {
                        try {
                            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${entry.pkg}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (e: Exception) { toast("Could not open app info") }
                    }
                    "Uninstall" -> {
                        try {
                            startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${entry.pkg}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (e: Exception) { toast("Could not start uninstall") }
                    }
                }
            }.show()
    }

    // ---------- DRAWER + LIBRARY (recycled cells, v2.0) ----------
    // One ListView whose rows are chunks of `columns` app cells (or single
    // list rows / section headers / action rows). Cells are reused while
    // scrolling — the drawer no longer builds a view + icon for every
    // installed app up front, which was the main scroll jank.
    private sealed class DrawerRow {
        data class Header(val title: String) : DrawerRow()
        data class Apps(val keys: List<String>) : DrawerRow()
        data class ListApp(val key: String) : DrawerRow()
        data class Action(val label: String, val run: () -> Unit) : DrawerRow()
        data class Empty(val message: String) : DrawerRow()
    }

    private inner class DrawerAdapter(
        var columns: Int,
        var onAppClick: (String) -> Unit = { launch(it) }
    ) : BaseAdapter() {
        var rows: List<DrawerRow> = emptyList()
            set(value) { field = value; notifyDataSetChanged() }
        override fun getCount(): Int = rows.size
        override fun getItem(position: Int): Any = rows[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getViewTypeCount(): Int = 5
        override fun getItemViewType(position: Int): Int = when (rows[position]) {
            is DrawerRow.Header -> 0; is DrawerRow.Apps -> 1
            is DrawerRow.ListApp -> 2; is DrawerRow.Action -> 3; is DrawerRow.Empty -> 4
        }
        override fun isEnabled(position: Int): Boolean = false // cells handle clicks

        private inner class CellHolder(val col: LinearLayout, val icon: ImageView, val label: TextView)
        private fun newCell(iconDp: Int): CellHolder {
            val col = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(4), dp(8), dp(4), dp(8))
                minimumWidth = dp(48); minimumHeight = dp(48)
                isClickable = true; isFocusable = true
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val icon = shapedIcon("", iconDp)
            col.addView(icon)
            val label = text("", state.labelSizeSp.toFloat(), cText, state.labelBold).apply {
                gravity = Gravity.CENTER; maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dp(2), dp(4), dp(2), 0)
            }
            col.addView(label)
            val holder = CellHolder(col, icon, label)
            col.tag = holder
            return holder
        }
        private fun bindCell(holder: CellHolder, key: String?) {
            if (key == null) { holder.col.visibility = View.INVISIBLE; return }
            holder.col.visibility = View.VISIBLE
            holder.col.contentDescription = appLabel(key)
            bindIcon(holder.icon, key)
            holder.label.text = if (state.showLabels) appLabel(key) else ""
            holder.label.visibility = if (state.showLabels) View.VISIBLE else View.GONE
            holder.col.setOnClickListener { pressFeedback(holder.col); onAppClick(key) }
            holder.col.setOnLongClickListener { appMenu(key); true }
        }

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            return when (val row = rows[position]) {
                is DrawerRow.Header -> {
                    val tv = (convertView as? TextView) ?: text("", 13f, cSub, true).apply {
                        setPadding(dp(6), dp(16), dp(6), dp(6))
                    }
                    tv.text = row.title.uppercase(); tv
                }
                is DrawerRow.Empty -> {
                    val tv = (convertView as? TextView) ?: text("", 15f, cSub).apply {
                        setPadding(dp(6), dp(20), dp(6), dp(20))
                    }
                    tv.text = row.message; tv
                }
                is DrawerRow.Action -> {
                    val tv = (convertView as? TextView) ?: button("") {}
                    tv.text = row.label; tv.contentDescription = row.label
                    tv.setOnClickListener { row.run() }
                    tv
                }
                is DrawerRow.ListApp -> {
                    val key = row.key
                    val r = (convertView as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                        setPadding(dp(8), dp(8), dp(8), dp(8)); minimumHeight = dp(60)
                        isClickable = true; isFocusable = true
                        val icon = shapedIcon("", if (state.drawerIconSizeDp > 0) state.drawerIconSizeDp else 46)
                        addView(icon)
                        val texts = LinearLayout(this@MainActivity).apply {
                            orientation = LinearLayout.VERTICAL; setPadding(dp(14), 0, 0, 0)
                        }
                        texts.addView(text("", 16f, cText))
                        texts.addView(text("", 12f, cSub))
                        addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                        tag = Triple(icon, texts.getChildAt(0) as TextView, texts.getChildAt(1) as TextView)
                    }
                    @Suppress("UNCHECKED_CAST")
                    val parts = r.tag as Triple<ImageView, TextView, TextView>
                    bindIcon(parts.first, key)
                    parts.second.text = appLabel(key)
                    parts.third.text = byKey[key]?.pkg ?: ""
                    r.contentDescription = appLabel(key)
                    r.setOnClickListener { pressFeedback(r); onAppClick(key) }
                    r.setOnLongClickListener { appMenu(key); true }
                    r
                }
                is DrawerRow.Apps -> {
                    val iconDp = if (state.drawerIconSizeDp > 0) state.drawerIconSizeDp
                        else state.iconSizeDp
                    val rowView = (convertView as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                        orientation = LinearLayout.HORIZONTAL
                        setPadding(dp(2), 0, dp(2), 0)
                    }
                    while (rowView.childCount < columns) rowView.addView(newCell(iconDp).col)
                    while (rowView.childCount > columns) rowView.removeViewAt(rowView.childCount - 1)
                    for (i in 0 until columns) {
                        val holder = rowView.getChildAt(i).tag as CellHolder
                        // Keep icon size in step with settings on reuse.
                        val lp = holder.icon.layoutParams
                        if (lp.width != dp(iconDp)) {
                            lp.width = dp(iconDp); lp.height = dp(iconDp)
                            holder.icon.layoutParams = lp
                        }
                        bindCell(holder, row.keys.getOrNull(i))
                    }
                    rowView
                }
            }
        }
    }

    private fun drawerListView(adapter: DrawerAdapter): ListView =
        ListView(this).apply {
            this.adapter = adapter
            divider = null; dividerHeight = 0
            isVerticalScrollBarEnabled = false
            setPadding(dp(8), 0, dp(8), dp(16))
            clipToPadding = false
            // Smooth fling without over-scroll glow fighting the wallpaper.
            overScrollMode = View.OVER_SCROLL_NEVER
        }

    private fun appRows(keys: List<String>, columns: Int): List<DrawerRow> =
        if (state.drawerStyle == "list") keys.map { DrawerRow.ListApp(it) }
        else Core.chunkRows(keys, columns).map { DrawerRow.Apps(it) }

    private fun renderDrawer() {
        val page = solidPage("All apps", "Search apps")
        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        val search = EditText(this).apply {
            hint = "Search…"; setText(drawerQuery); setSelection(drawerQuery.length)
            textSize = 16f; setTextColor(cText); setHintTextColor(cSub)
            background = roundedBg(cCard, 14, cStroke)
            setPadding(dp(16), dp(12), dp(16), dp(12)); minHeight = dp(52)
            contentDescription = "Search apps"
            isSingleLine = true
        }
        searchRow.addView(search, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        // Backup path to settings from the drawer (long-press home is main).
        val gear = button("⚙") { screen = "settings"; render() }.apply {
            contentDescription = "Aura GX6 settings"
            layoutParams = LinearLayout.LayoutParams(dp(56), dp(52)).apply { leftMargin = dp(8) }
        }
        searchRow.addView(gear)
        page.addView(searchRow); page.addView(spacer(8))

        val columns = effectiveColumns(if (state.drawerColumns > 0) state.drawerColumns else state.columns)
        val adapter = DrawerAdapter(columns)
        val list = drawerListView(adapter)
        var letterPositions: Map<Char, Int> = emptyMap()

        val tabButtons = mutableMapOf<String, TextView>()
        fun refreshTabs() {
            for ((id, b) in tabButtons) {
                val label = id.replaceFirstChar { it.uppercase() }
                    .replace("Categories", "Groups")
                b.text = if (drawerTab == id) "● $label" else label
            }
        }
        fun fill(query: String) {
            val visible = apps.filter { it.key !in state.hidden }
            val labels = visible.associate { it.key to appLabel(it.key) }
            var results: List<String> = when {
                query.isNotBlank() -> Core.searchApps(labels, query)
                drawerTab == "recent" -> Core.recentApps(state, visible.map { it.key })
                    .ifEmpty { visible.map { it.key } }
                drawerTab == "frequent" -> Core.frequentApps(state, visible.map { it.key })
                    .ifEmpty { visible.map { it.key } }
                drawerTab == "hidden" -> state.hidden.sortedBy { appLabel(it).lowercase() }
                else -> visible.map { it.key }
            }
            if (query.isBlank() && drawerTab == "all") {
                results = when (state.drawerSort) {
                    "recent" -> Core.recentApps(state, results, results.size) +
                        results.filter { (state.lastLaunch[it] ?: 0) == 0L }
                    "frequent" -> Core.frequentApps(state, results, results.size) +
                        results.filter { (state.launchCounts[it] ?: 0) == 0 }
                    else -> results
                }
            }
            val rows = mutableListOf<DrawerRow>()
            // Suggested: recent + frequent up top on the All tab.
            if (query.isBlank() && drawerTab == "all") {
                val suggested = (Core.recentApps(state, visible.map { it.key }, 8) +
                    Core.frequentApps(state, visible.map { it.key }, 8)).distinct().take(8)
                if (suggested.isNotEmpty()) {
                    rows.add(DrawerRow.Header("Suggested"))
                    rows.addAll(appRows(suggested, columns))
                    rows.add(DrawerRow.Header("All apps"))
                }
            }
            when {
                query.isBlank() && drawerTab == "categories" -> {
                    val groups = Core.groupByCategory(
                        visible.map { Triple(it.key, appLabel(it.key), it.category) })
                    if (groups.isEmpty()) rows.add(DrawerRow.Empty("No apps found"))
                    for ((cat, keys) in groups) {
                        rows.add(DrawerRow.Header(cat))
                        rows.addAll(appRows(keys, columns))
                    }
                }
                results.isEmpty() -> rows.add(DrawerRow.Empty(
                    if (drawerTab == "hidden" && query.isBlank()) "No hidden apps"
                    else "No apps match \u201C$query\u201D — check spelling, or clear the search."))
                else -> rows.addAll(appRows(results, columns))
            }
            if (query.isNotBlank()) {
                if (state.searchSettings) {
                    val hits = settingsSearchHits(query)
                    if (hits.isNotEmpty()) {
                        rows.add(DrawerRow.Header("Settings & actions"))
                        for ((label, action) in hits) rows.add(DrawerRow.Action(label, action))
                    }
                }
                if (state.searchProvider == "web") rows.add(DrawerRow.Header("Web"))
                if (state.searchProvider == "web") rows.add(DrawerRow.Action("Search the web for \u201C$query\u201D") {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://www.google.com/search?q=" + Uri.encode(query)))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: Exception) { toast("No browser found") }
                })
            }
            rows.add(DrawerRow.Header("Aura GX6"))
            rows.add(DrawerRow.Action("App library") { screen = "library"; render() })
            rows.add(DrawerRow.Action("⚙  Aura GX6 settings — customise everything") {
                screen = "settings"; render()
            })
            adapter.rows = rows
            // Alphabet rail targets: first row per initial letter.
            letterPositions = Core.alphabetPositions(rows.map { row ->
                when (row) {
                    is DrawerRow.Apps -> row.keys.firstOrNull()?.let { appLabel(it) }
                    is DrawerRow.ListApp -> appLabel(row.key)
                    else -> null
                }
            })
        }

        if (state.drawerTabs) {
            val tabs = listOf("all", "recent", "frequent", "categories", "hidden")
            page.addView(row(*tabs.map { id ->
                val b = button(id) { drawerTab = id; refreshTabs(); fill(drawerQuery) }
                tabButtons[id] = b; b
            }.toTypedArray()))
            refreshTabs()
            page.addView(spacer(8))
        }
        // List + A-Z scrubber rail overlay (drag a finger down the letters).
        val listWrap = FrameLayout(this)
        listWrap.addView(list, FrameLayout.LayoutParams(-1, -1))
        if (state.drawerAlphabet) {
            val rail = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                contentDescription = "Alphabet scrubber. Slide to jump to a letter."
            }
            val letters = ('A'..'Z').toList() + '#'
            for (letter in letters) {
                rail.addView(text(letter.toString(), 10f, cSub, true).apply {
                    gravity = Gravity.CENTER; minWidth = dp(28)
                    setPadding(dp(4), dp(1), dp(4), dp(1))
                    contentDescription = "Jump to $letter"
                })
            }
            rail.setOnTouchListener { v, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        val idx = ((ev.y / v.height) * letters.size).toInt()
                            .coerceIn(0, letters.size - 1)
                        val letter = letters[idx]
                        // Nearest available letter at or after the touched one.
                        val target = (idx until letters.size)
                            .firstNotNullOfOrNull { letterPositions[letters[it]] }
                            ?: letterPositions.values.maxOrNull()
                        if (target != null) {
                            list.setSelection(target)
                            haptic(v, HapticFeedbackConstants.CLOCK_TICK)
                        }
                        true
                    }
                    else -> true
                }
            }
            listWrap.addView(rail, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, -1, Gravity.END or Gravity.CENTER_VERTICAL))
        }
        page.addView(listWrap, LinearLayout.LayoutParams(-1, 0, 1f))
        fill(drawerQuery)
        // Debounced search: typing never rebuilds the whole drawer per key.
        var pendingSearch: Runnable? = null
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                drawerQuery = s?.toString() ?: ""
                pendingSearch?.let { handler.removeCallbacks(it) }
                val r = Runnable { fill(drawerQuery) }
                pendingSearch = r
                handler.postDelayed(r, 60)
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        if (drawerFocusSearch) {
            drawerFocusSearch = false
            search.requestFocus()
            handler.postDelayed({
                try {
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
                    imm.showSoftInput(search, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
                } catch (e: Exception) {}
            }, 250)
        }
    }

    private fun settingsSearchHits(query: String): List<Pair<String, () -> Unit>> {
        val all: List<Pair<String, () -> Unit>> = listOf(
            "Wi-Fi settings" to { openSettingsIntent(Settings.ACTION_WIFI_SETTINGS) },
            "Bluetooth settings" to { openSettingsIntent(Settings.ACTION_BLUETOOTH_SETTINGS) },
            "Display settings" to { openSettingsIntent(Settings.ACTION_DISPLAY_SETTINGS) },
            "Sound settings" to { openSettingsIntent(Settings.ACTION_SOUND_SETTINGS) },
            "Battery settings" to { openSettingsIntent(Settings.ACTION_BATTERY_SAVER_SETTINGS) },
            "Apps settings" to { openSettingsIntent(Settings.ACTION_APPLICATION_SETTINGS) },
            "Accessibility settings" to { openSettingsIntent(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
            "Default home app" to { requestDefaultHome() },
            "Change wallpaper" to { pickWallpaper() },
            "Add a widget" to { showWidgetPicker() },
            "Aura GX6 settings" to { screen = "settings"; render() },
            "Copy old launcher layout" to { showCopyLayout() },
            "Flashlight on/off" to { toggleTorch() }
        )
        val q = query.trim().lowercase()
        return all.filter { it.first.lowercase().contains(q) }.take(6)
    }

    private fun renderLibrary() {
        val page = solidPage("App library", "Your apps, grouped automatically")
        val columns = effectiveColumns(if (state.drawerColumns > 0) state.drawerColumns else state.columns)
        val adapter = DrawerAdapter(columns)
        val visible = apps.filter { it.key !in state.hidden }
        val groups = Core.groupByCategory(visible.map { Triple(it.key, it.label, it.category) })
        val rows = mutableListOf<DrawerRow>()
        if (groups.isEmpty()) rows.add(DrawerRow.Empty("No apps found"))
        for ((cat, keys) in groups) {
            rows.add(DrawerRow.Header(cat))
            rows.addAll(appRows(keys, columns))
        }
        rows.add(DrawerRow.Header("Aura GX6"))
        rows.add(DrawerRow.Action("All apps (drawer)") { screen = "drawer"; render() })
        rows.add(DrawerRow.Action("⚙  Aura GX6 settings — customise everything") {
            screen = "settings"; render()
        })
        adapter.rows = rows
        page.addView(drawerListView(adapter), LinearLayout.LayoutParams(-1, 0, 1f))
    }

    // ---------- SETTINGS ----------
    private fun settingRow(title: String, subtitle: String, control: View): View {
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(56); setPadding(0, dp(6), 0, dp(6))
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(text(title, 16f, cText))
        if (subtitle.isNotBlank()) texts.addView(text(subtitle, 13f, cSub))
        r.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        r.addView(control)
        return r
    }

    private fun cycleButton(current: String, options: List<String>, onPick: (String) -> Unit): TextView =
        button(current.replaceFirstChar { it.uppercase() }) {
            AlertDialog.Builder(this).setItems(options.map { it.replaceFirstChar { c -> c.uppercase() } }.toTypedArray()) { _, i ->
                onPick(options[i]); save(); render()
            }.show()
        }.apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)) }

    private fun stepButton(value: Int, min: Int, max: Int, onChange: (Int) -> Unit): View {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val minus = button("−") { if (value > min) { onChange(value - 1); save(); render() } }
        val label = text(value.toString(), 17f, cText, true).apply {
            gravity = Gravity.CENTER; minWidth = dp(40); contentDescription = "Value $value"
        }
        val plus = button("+") { if (value < max) { onChange(value + 1); save(); render() } }
        minus.contentDescription = "Decrease"; plus.contentDescription = "Increase"
        wrap.addView(minus); wrap.addView(label); wrap.addView(plus)
        return wrap
    }

    private fun toggle(checked: Boolean, desc: String, onChange: (Boolean) -> Unit): Switch =
        Switch(this).apply {
            isChecked = checked; contentDescription = desc; minHeight = dp(48); minWidth = dp(56)
            setOnCheckedChangeListener { _, v -> onChange(v); save() }
        }


    private fun sliderRow(title: String, subtitle: String, value: Int, min: Int, max: Int,
                          unit: String, onChange: (Int) -> Unit): View {
        val wrap = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val label = text("$value $unit", 15f, cText, true)
        wrap.addView(settingRow(title, subtitle, label))
        val seek = SeekBar(this).apply {
            this.max = max - min; progress = value - min; minHeight = dp(48)
            contentDescription = "$title slider"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, pr: Int, fromUser: Boolean) {
                    onChange(min + pr); label.text = "${min + pr} $unit"
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) { save(); render() }
            })
        }
        wrap.addView(seek)
        return wrap
    }

    private fun colourButton(current: String, onPick: (String) -> Unit): TextView =
        button(current.ifBlank { "Default" }) {
            val presets = listOf("" to "Theme default", "#D81F26" to "GX red", "#0284C7" to "Sky",
                "#15803D" to "Green", "#7C3AED" to "Violet", "#D97706" to "Amber",
                "#DB2777" to "Pink", "#000000" to "Black", "#FFFFFF" to "White",
                "#111827" to "Ink", "#F7F8FA" to "Paper")
            val labels = presets.map { it.second + if (it.first.isNotBlank()) " ${it.first}" else "" } +
                "Custom hex…"
            AlertDialog.Builder(this).setTitle("Choose colour")
                .setItems(labels.toTypedArray()) { _, i ->
                    if (i < presets.size) { onPick(presets[i].first); save(); render() }
                    else {
                        val input = EditText(this).apply {
                            setText(current.ifBlank { "#D81F26" }); hint = "#RRGGBB"
                        }
                        AlertDialog.Builder(this).setTitle("Custom colour").setView(input)
                            .setPositiveButton("Save") { _, _ ->
                                val hex = input.text.toString().trim()
                                try { Color.parseColor(hex); onPick(hex); save(); render() }
                                catch (e: Exception) { toast("Use #RRGGBB, e.g. #0284C7") }
                            }.setNegativeButton("Cancel", null).show()
                    }
                }.show()
        }.apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)) }

    private fun actionButton(current: String, onPick: (String) -> Unit): TextView =
        button(current.replaceFirstChar { it.uppercase() }) {
            AlertDialog.Builder(this).setTitle("Gesture action")
                .setItems(Core.ACTIONS.map { it.replaceFirstChar { c -> c.uppercase() } }
                    .toTypedArray()) { _, i -> onPick(Core.ACTIONS[i]); save(); render() }
                .show()
        }.apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)) }

    // Settings hub (v2.0): Desktop / Dock / App drawer / Folders /
    // Look & feel / Gestures / Backup / Updates. Original GX6 wording and
    // design; every control applies immediately and persists.
    private fun renderSettings() {
        val page = solidPage("Aura GX6 settings", "Customise everything · free · v$VERSION")
        val col = scrollColumn(page)
        val sectionViews = mutableMapOf<String, View>()
        fun section(title: String): LinearLayout {
            val c = card()
            c.addView(text(title, 13f, cSub, true))
            col.addView(c); col.addView(spacer(10))
            sectionViews[title] = c
            return c
        }

        // ---- Settings search + presets (v3.0) ----
        val searchCard = card()
        searchCard.addView(text("FIND A SETTING", 13f, cSub, true))
        val settingsQuery = EditText(this).apply {
            hint = "Search settings… (try: icon, gesture, backup, dock)"
            textSize = 16f; setTextColor(cText); setHintTextColor(cSub)
            background = roundedBg(cCard2, 14, cStroke)
            setPadding(dp(16), dp(12), dp(16), dp(12)); minHeight = dp(52)
            contentDescription = "Search Aura GX6 settings"
            isSingleLine = true
        }
        searchCard.addView(settingsQuery)
        val hitsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        searchCard.addView(hitsBox)
        col.addView(searchCard); col.addView(spacer(10))
        // name -> section title it lives in
        val settingsIndex = listOf(
            "Columns rows pages grid" to "DESKTOP", "Infinite scroll" to "DESKTOP",
            "Scroll effect animation" to "DESKTOP", "Lock layout" to "DESKTOP",
            "Search bar" to "DESKTOP", "Labels label size bold shadow" to "DESKTOP",
            "Clock" to "DESKTOP", "Home page" to "DESKTOP", "Presets look" to "DESKTOP",
            "Dock apps style labels size" to "DOCK",
            "Drawer style columns tabs sort" to "APP DRAWER",
            "Alphabet scrubber letters" to "APP DRAWER", "Hidden apps hide" to "APP DRAWER",
            "Folder style columns size" to "FOLDERS",
            "Theme dark amoled light" to "LOOK & FEEL", "Accent colour dynamic wallpaper" to "LOOK & FEEL",
            "Icon shape size pack" to "LOOK & FEEL", "Font" to "LOOK & FEEL",
            "Wallpaper dim blur" to "LOOK & FEEL", "Haptics vibration" to "LOOK & FEEL",
            "Animations motion" to "LOOK & FEEL",
            "Gestures swipe double tap pinch" to "GESTURES",
            "Default home" to "HOME & WIDGETS", "Widgets stack resize" to "HOME & WIDGETS",
            "Cards battery weather calendar toggles" to "CARDS",
            "Backup restore export import" to "BACKUP & RESTORE",
            "Copy old launcher layout" to "COPY OLD LAUNCHER LAYOUT",
            "Updates version what's new" to "UPDATES",
            "Crash log safe mode reset" to "CRASH LOG & SAFE MODE",
            "About licences tips" to "ABOUT"
        )
        fun showSettingHits(query: String) {
            hitsBox.removeAllViews()
            if (query.isBlank()) return
            val names = settingsIndex.map { it.first }
            val matched = Core.settingsMatches(query, names).take(8)
            if (matched.isEmpty()) {
                hitsBox.addView(text("No setting matches — try icon, dock, gesture, backup.", 14f, cSub)
                    .apply { setPadding(0, dp(10), 0, 0) })
                return
            }
            for (name in matched) {
                val targetTitle = settingsIndex.first { it.first == name }.second
                val b = button("$name  →  ${targetTitle.lowercase()}") {
                    val target = sectionViews[targetTitle]
                    val scroll = currentScroll
                    if (target != null && scroll != null)
                        scroll.post { scroll.smoothScrollTo(0, (target.top - dp(70)).coerceAtLeast(0)) }
                }
                b.gravity = Gravity.START or Gravity.CENTER_VERTICAL
                hitsBox.addView(spacer(6)); hitsBox.addView(b)
            }
        }
        settingsQuery.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(e: Editable?) { showSettingHits(e?.toString() ?: "") }
            override fun beforeTextChanged(c: CharSequence?, a: Int, b: Int, n: Int) {}
            override fun onTextChanged(c: CharSequence?, a: Int, b: Int, n: Int) {}
        })

        // ---- Desktop ----
        val desktop = section("DESKTOP")
        desktop.addView(text("Tip: hold empty home space any time to come back here.", 13f, cSub))
        desktop.addView(settingRow("Columns", "Icons across (3–6)", stepButton(state.columns, 3, 6) { state.columns = it }))
        desktop.addView(settingRow("Rows", "Icons down (4–8)", stepButton(state.rows, 4, 8) { state.rows = it }))
        desktop.addView(settingRow("Home pages", "Swipe sideways between pages (1–5)",
            stepButton(state.pageCount, 1, 5) { state.pageCount = it }))
        desktop.addView(settingRow("Infinite scroll", "Pages wrap around at the ends",
            toggle(state.infiniteScroll, "Infinite scroll") { state.infiniteScroll = it }))
        desktop.addView(settingRow("Scroll effect", "Page change animation",
            cycleButton(state.scrollEffect, Core.SCROLL_EFFECTS) { state.scrollEffect = it }))
        desktop.addView(settingRow("Lock layout", "Stop drag/remove/edit changes",
            toggle(state.lockLayout, "Lock layout") { state.lockLayout = it; render() }))
        desktop.addView(settingRow("Search bar", "On the home screen",
            cycleButton(state.searchBarStyle, listOf("pill", "bar", "minimal", "hidden")) {
                state.searchBarStyle = it }))
        desktop.addView(sliderRow("Grid padding", "Space around the home grid",
            state.gridPaddingDp, 4, 40, "dp") { state.gridPaddingDp = it })
        desktop.addView(settingRow("App labels", "Names under icons",
            toggle(state.showLabels, "Show app labels") { state.showLabels = it; render() }))
        desktop.addView(sliderRow("Label size", "App name text size",
            state.labelSizeSp, 9, 18, "sp") { state.labelSizeSp = it })
        desktop.addView(settingRow("Bold labels", "",
            toggle(state.labelBold, "Bold labels") { state.labelBold = it; render() }))
        desktop.addView(settingRow("Label shadow", "Helps on busy wallpapers",
            toggle(state.labelShadow, "Label shadow") { state.labelShadow = it; render() }))
        desktop.addView(text("One-tap presets (layout/apps never change):", 14f, cSub))
        desktop.addView(row(
            button("Clean", primary = state.preset == "clean") {
                Core.applyPreset(state, "clean"); save(); render(); toast("Clean preset applied") },
            button("Pro", primary = state.preset == "pro") {
                Core.applyPreset(state, "pro"); save(); render(); toast("Pro preset applied") },
            button("Compact", primary = state.preset == "compact") {
                Core.applyPreset(state, "compact"); save(); render(); toast("Compact preset applied") },
            button("Large", primary = state.preset == "large") {
                Core.applyPreset(state, "large"); save(); render(); toast("Large preset applied") }
        ))
        desktop.addView(settingRow("Home page", "Page the Home button returns to",
            stepButton(state.homePage + 1, 1, state.pageCount) { state.homePage = it - 1 }))
        desktop.addView(settingRow("Label lines", "1 or 2 lines under icons",
            stepButton(state.labelLines, 1, 2) { state.labelLines = it }))
        desktop.addView(settingRow("Clock", "Slim clock and date on home",
            toggle(state.showServiceCards, "Show clock") { state.showServiceCards = it; render() }))

        // ---- Dock ----
        val dock = section("DOCK")
        dock.addView(settingRow("Dock apps", "Bottom bar (3–5)", stepButton(state.dockCount, 3, 5) { state.dockCount = it }))
        dock.addView(settingRow("Dock style", "Floating frosted, bar, minimal or hidden",
            cycleButton(state.dockStyle, listOf("floating", "bar", "minimal", "hidden")) {
                state.dockStyle = it }))
        dock.addView(settingRow("Dock labels", "Names in the dock",
            toggle(state.dockLabels, "Dock labels") { state.dockLabels = it; render() }))
        dock.addView(sliderRow("Dock icon size", "0 = follow home icon size",
            state.dockIconSizeDp, 0, 76, "dp") { state.dockIconSizeDp = it })
        dock.addView(text("Two dock pages: long-press the dock (or tap its dots) to flip. " +
            "Long-press any app → Add to dock.", 13f, cSub))

        // ---- App drawer ----
        val drawer = section("APP DRAWER")
        drawer.addView(settingRow("Drawer style", "Grid or list",
            cycleButton(state.drawerStyle, listOf("grid", "list")) { state.drawerStyle = it }))
        drawer.addView(settingRow("Drawer columns", "0 = follow home columns",
            stepButton(state.drawerColumns, 0, 6) { state.drawerColumns = it }))
        drawer.addView(sliderRow("Drawer icon size", "0 = follow home icon size",
            state.drawerIconSizeDp, 0, 76, "dp") { state.drawerIconSizeDp = it })
        drawer.addView(settingRow("Drawer tabs", "All / Recent / Frequent / Groups / Hidden",
            toggle(state.drawerTabs, "Drawer tabs") { state.drawerTabs = it; render() }))
        drawer.addView(settingRow("Drawer sort", "Alphabetical, recent or frequent first",
            cycleButton(state.drawerSort, listOf("alpha", "recent", "frequent")) {
                state.drawerSort = it }))
        drawer.addView(settingRow("Search settings & actions", "Wi-Fi, wallpaper, widgets… in search",
            toggle(state.searchSettings, "Search settings") { state.searchSettings = it }))
        drawer.addView(settingRow("Alphabet scrubber", "A–Z rail: slide to jump to a letter",
            toggle(state.drawerAlphabet, "Alphabet scrubber") { state.drawerAlphabet = it; render() }))
        drawer.addView(settingRow("Drawer background", "Solid, frosted or clear over wallpaper",
            cycleButton(state.drawerBackground, listOf("solid", "frosted", "clear")) {
                state.drawerBackground = it }))
        drawer.addView(settingRow("Web search row", "Offer web search in drawer search",
            cycleButton(state.searchProvider, listOf("web", "none")) { state.searchProvider = it }))
        drawer.addView(button("Hidden apps (${state.hidden.size})") { showHiddenApps() })
        drawer.addView(spacer(6))
        drawer.addView(text("Hide/rename any app: long-press it. Search covers apps, " +
            "settings and actions. Contacts search is off — that permission " +
            "hard-blocks installs (Play Protect).", 13f, cSub))

        // ---- Folders ----
        val folders = section("FOLDERS")
        folders.addView(settingRow("Folder style", "Preview, solid or outline",
            cycleButton(state.folderStyle, listOf("preview", "solid", "outline")) {
                state.folderStyle = it }))
        folders.addView(settingRow("Folder columns", "Apps across inside a folder",
            stepButton(state.folderColumns, 3, 5) { state.folderColumns = it }))
        folders.addView(sliderRow("Folder icon size", "Inside folders; 0 = auto",
            state.folderIconSizeDp, 0, 72, "dp") { state.folderIconSizeDp = it })
        folders.addView(button("New folder") {
            Core.createFolder(state, "Folder", null, large = false); save()
            toast("Folder created on home — long-press apps to add them")
            screen = "home"; render()
        })

        // ---- Look & feel ----
        val look = section("LOOK & FEEL")
        look.addView(settingRow("Theme", "Light, dark, AMOLED or follow system (auto)",
            cycleButton(state.theme, Core.THEMES) { state.theme = it }))
        look.addView(settingRow("Accent colour", "Buttons and highlights",
            cycleButton(state.accent, Core.ACCENTS) { state.accent = it }))
        if (state.accent == "custom") look.addView(settingRow("Custom accent", "Any colour",
            colourButton(state.customAccent) { state.customAccent = it.ifBlank { "#D81F26" } }))
        look.addView(settingRow("Background colour", "Settings/drawer background",
            colourButton(state.customBg) { state.customBg = it }))
        look.addView(settingRow("Text colour", "Main text colour",
            colourButton(state.customText) { state.customText = it }))
        look.addView(settingRow("Font", "System fonts only — nothing bundled",
            cycleButton(state.fontFamily, Core.FONTS) { state.fontFamily = it }))
        look.addView(settingRow("Icon shape", "Original GX shapes",
            cycleButton(state.iconShape, Core.SHAPES) { state.iconShape = it }))
        val sizeLabel = text("${state.iconSizeDp} dp", 15f, cText, true)
        look.addView(settingRow("Icon size", "40–76 dp", sizeLabel))
        val seek = SeekBar(this).apply {
            max = 36; progress = state.iconSizeDp - 40; minHeight = dp(48)
            contentDescription = "Icon size slider"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    state.iconSizeDp = 40 + p; sizeLabel.text = "${state.iconSizeDp} dp"
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) { save(); render() }
            })
        }
        look.addView(seek)
        look.addView(button(
            if (state.iconPackPkg.isBlank()) "Icon pack: system icons"
            else "Icon pack: ${state.iconPackPkg}") { showIconPackPicker() })
        look.addView(spacer(8))
        look.addView(sliderRow("Wallpaper dim", "Darken behind icons for readability",
            state.wallpaperDim, 0, 80, "%") { state.wallpaperDim = it })
        look.addView(settingRow("Wallpaper blur", "Android 12+ only; heavier, off by default",
            toggle(state.wallpaperBlur, "Wallpaper blur") { state.wallpaperBlur = it; render() }))
        look.addView(button("Change wallpaper") { pickWallpaper() })
        look.addView(spacer(8))
        look.addView(settingRow("Haptics", "Small vibrations on drag, drop and folder open",
            toggle(state.haptics, "Haptics") { state.haptics = it }))
        look.addView(settingRow("Animations", "Full, reduced or off (battery/accessibility)",
            cycleButton(state.animations, listOf("full", "reduced", "off")) { state.animations = it }))
        look.addView(text("Accent → Dynamic takes its colour from your wallpaper. " +
            "Icon shapes include hexagon and diamond. Long-press any icon to drag it: " +
            "drop on an app to make a folder, on the dock to move it there, " +
            "or hold it at the screen edge to change page.", 13f, cSub))

        // ---- Gestures ----
        val gestures = section("GESTURES")
        gestures.addView(text("Swipe sideways: home pages · Long-press empty space: this menu · " +
            "Swipe up on an icon: its assigned app. Edge swipes belong to the phone " +
            "(Samsung back/home) — GX6 gestures start inside the home area.", 14f, cSub))
        gestures.addView(settingRow("Swipe up", "", actionButton(state.swipeUpAction) { state.swipeUpAction = it }))
        gestures.addView(settingRow("Swipe down", "", actionButton(state.swipeDownAction) { state.swipeDownAction = it }))
        gestures.addView(settingRow("Double-tap", "", actionButton(state.doubleTapAction) {
            state.doubleTapAction = it; state.doubleTapLock = it == "lock" }))
        gestures.addView(settingRow("Pinch in", "Fingers together", actionButton(state.pinchInAction) { state.pinchInAction = it }))
        gestures.addView(settingRow("Pinch out", "Fingers apart", actionButton(state.pinchOutAction) { state.pinchOutAction = it }))
        gestures.addView(settingRow("Two-finger swipe up", "", actionButton(state.twoFingerUpAction) { state.twoFingerUpAction = it }))
        gestures.addView(settingRow("Two-finger swipe down", "", actionButton(state.twoFingerDownAction) { state.twoFingerDownAction = it }))
        gestures.addView(button("About lock/shade gestures") { showAccessibilitySetup("lock") })
        gestures.addView(spacer(6))
        gestures.addView(text("Lock/shade/recents/screenshot gestures are off: the " +
            "accessibility access they need hard-blocks installs (Play Protect). " +
            "Use the phone's own gestures for those.", 13f, cSub))

        // ---- Home, widgets ----
        val homeCard = section("HOME & WIDGETS")
        homeCard.addView(button(
            if (isDefaultHome()) "✓ Aura GX6 is your default home"
            else "Set Aura GX6 as default home",
            primary = !isDefaultHome()) { requestDefaultHome() })
        homeCard.addView(spacer(8))
        homeCard.addView(row(button("Add a widget") { showWidgetPicker() },
            button("Change wallpaper") { pickWallpaper() }))
        homeCard.addView(settingRow("Stack widgets", "One widget visible, flip through the stack",
            toggle(state.widgetStack, "Stack widgets") { state.widgetStack = it; render() }))
        homeCard.addView(text("Resize/remove a widget: long-press it on home.", 13f, cSub))

        // ---- Cards ----
        val cards = section("CARDS")
        cards.addView(settingRow("Clock card", "",
            toggle(state.showClockCard, "Clock card") { state.showClockCard = it; render() }))
        cards.addView(settingRow("Battery card", "",
            toggle(state.showBatteryCard, "Battery card") { state.showBatteryCard = it; render() }))
        cards.addView(settingRow("Weather card", "No API key/account — opens weather app/search",
            toggle(state.showWeatherCard, "Weather card") { state.showWeatherCard = it; render() }))
        cards.addView(settingRow("Calendar card", "Opens your calendar app",
            toggle(state.showCalendarCard, "Calendar card") { state.showCalendarCard = it; render() }))
        cards.addView(settingRow("Quick toggles", "Wi-Fi, Bluetooth, torch and more",
            toggle(state.showQuickToggles, "Quick toggles") { state.showQuickToggles = it; render() }))
        cards.addView(text("Notification badges are off by design: notification access " +
            "hard-blocks sideload installs (Play Protect), so Aura GX6 does not ask for it.", 13f, cSub))

        // ---- Backup & restore ----
        val backup = section("BACKUP & RESTORE")
        backup.addView(text("Full backup: pages, grid, dock pages, folders, hidden/renamed apps, " +
            "custom icons, gestures, theme, cards and settings in one JSON file. Widgets are listed " +
            "by ID/size and may need re-adding after a restore on a new phone — Android does not let " +
            "a backup move live widgets between phones.", 14f, cSub))
        backup.addView(spacer(8))
        backup.addView(row(button("Export backup") { exportLayout() },
            button("Restore backup") { importLayout() }))
        backup.addView(spacer(8))
        backup.addView(row(button("Share backup") { shareBackup() },
            button("Restore points") { showRestorePoints() }))
        backup.addView(settingRow("Auto backup", "Rotating restore points on this phone (keep 5)",
            toggle(state.autoBackup, "Auto backup") { state.autoBackup = it }))
        backup.addView(settingRow("Backup schedule", "Checked when Aura GX6 opens — no background drain",
            cycleButton(state.backupSchedule, listOf("on-change", "daily", "weekly", "off")) {
                state.backupSchedule = it }))
        backup.addView(button("Back up now") { writeAutoBackup(); toast("Restore point saved") })

        // ---- Copy old layout ----
        val copy = section("COPY OLD LAUNCHER LAYOUT")
        copy.addView(text("Copy your current home screen as close as Android allows: permitted " +
            "favorites, your old launcher's exported backup file, or a smart starter layout. " +
            "Android's sandbox blocks reading another launcher's private layout directly.", 14f, cSub))
        copy.addView(spacer(8))
        copy.addView(row(button("Copy layout…", primary = true) { showCopyLayout() },
            button("Setup wizard") { showSetupWizard() }))

        // ---- Updates ----
        val updates = section("UPDATES")
        updates.addView(text(
            if (BuildConfig.SELF_UPDATE_ENABLED)
                "Updates come from GitHub Releases ($REPO). Free forever — no ads, no account, no tracking."
            else
                "Updates come from F-Droid. This build has no self-updater and no internet permission. Free forever — no ads, no account, no tracking.",
            14f, cSub))
        updates.addView(spacer(8))
        updates.addView(row(
            button("Check for updates", primary = true) { checkForUpdates(manual = true) },
            button("What's new") { showWhatsNew() }
        ))

        // ---- Crash log & safe mode ----
        val crash = section("CRASH LOG & SAFE MODE")
        crash.addView(text(
            if (safeMode) "Safe mode is on: widgets, cards and gestures are off so home always opens."
            else "If Aura GX6 ever closes unexpectedly, it reopens in safe mode and saves a crash log here.",
            14f, cSub))
        crash.addView(spacer(8))
        crash.addView(row(
            button("View crash log") {
                AlertDialog.Builder(this).setTitle("Aura GX6 crash log")
                    .setMessage(crashLogText().takeLast(8000))
                    .setPositiveButton("Share") { _, _ -> shareCrashLog() }
                    .setNegativeButton("Close", null).show()
            },
            button("Share crash log", primary = true) { shareCrashLog() }
        ))
        crash.addView(spacer(8))
        crash.addView(row(
            button(if (safeMode) "Try normal home" else "Open safe mode") {
                safeMode = !safeMode
                safeReason = if (safeMode) "Safe mode turned on in Settings." else ""
                screen = "home"; render()
            },
            button("Reset layout") { resetLayoutKeepSettings() }
        ))
        crash.addView(spacer(8))
        crash.addView(button("Clear crash log") {
            try { crashLogFile().delete() } catch (t: Throwable) {}
            toast("Crash log cleared")
        })

        // ---- About ----
        val about = section("ABOUT")
        about.addView(text("Aura GX6 v$VERSION\nCreated by GeniusX6 (Adhip Pandey).\n" +
            "Free and unlimited. MIT licence.", 15f, cText))
        about.addView(spacer(6))
        about.addView(text(
            "Independent and unofficial. Not affiliated with, endorsed by, or sponsored by Apple, Samsung, " +
            "Google, Huawei or any other launcher maker. All product names are trademarks of their owners, " +
            "used only to describe compatibility. Every icon, name and layout in Aura GX6 is original.", 13f, cSub))
        about.addView(spacer(8))
        about.addView(row(button("Licences") { showLicences() },
            button("Show tips again") { showTips() }))
        col.addView(spacer(20))
    }

    private fun showHiddenApps() {
        if (state.hidden.isEmpty()) {
            AlertDialog.Builder(this).setTitle("Hidden apps")
                .setMessage("Nothing hidden. Long-press any app and choose Hide app.")
                .setPositiveButton("OK", null).show(); return
        }
        val keys = state.hidden.sortedBy { byKey[it]?.label?.lowercase() ?: it }
        AlertDialog.Builder(this).setTitle("Hidden apps — tap to unhide")
            .setItems(keys.map { byKey[it]?.label ?: it }.toTypedArray()) { _, i ->
                state.hidden.remove(keys[i]); save(); render(); toast("Unhidden")
            }.setNegativeButton("Close", null).show()
    }

    private fun showLicences() {
        AlertDialog.Builder(this).setTitle("Licences")
            .setMessage(
                "Aura GX6 — MIT Licence\nCopyright (c) 2026 GeniusX6 (Adhip Pandey)\n\n" +
                "Permission is hereby granted, free of charge, to any person obtaining a copy of this software " +
                "to use, copy, modify and distribute it, subject to including this notice. The software is " +
                "provided \"as is\", without warranty of any kind.\n\n" +
                "Kotlin standard library — Apache License 2.0 (bundled by the Kotlin compiler).\n\n" +
                "No third-party app libraries, icon packs, fonts or artwork are bundled. " +
                "App icons shown on your home screen belong to their respective apps and are loaded from your phone."
            ).setPositiveButton("Close", null).show()
    }

    private fun showWhatsNew() {
        AlertDialog.Builder(this).setTitle("What's new").setMessage(WHATS_NEW)
            .setPositiveButton("Got it", null).show()
    }

    private fun showTips() {
        if (isFinishing || isDestroyed || !resumed) return
        AlertDialog.Builder(this)
            .setTitle("Welcome to Aura GX6")
            .setMessage(
                "• Swipe up for all apps, swipe down to search, sideways for pages\n" +
                "• Hold empty home space → ⚙ Aura GX6 settings (customise everything)\n" +
                "• Swipe past the last page for app library\n" +
                "• Long-press an icon to drag it: drop on an app = folder, on the\n" +
                "  dock = move to dock, hold at screen edge = change page\n" +
                "• Long-press in the drawer: home/dock, folders, hide, rename,\n" +
                "  custom icon, swipe-up app, shortcuts, app info\n" +
                "• Drawer A–Z rail: slide down the letters to jump\n" +
                "• Large folders show apps inside; pinch and two-finger gestures too\n" +
                "• Copy old launcher layout, themes, icon packs and full backup in Settings\n\n" +
                "Set Aura GX6 as your default home in Settings so the Home button brings you here."
            )
            .setPositiveButton("Got it") { _, _ -> state.tipsSeen = true; save() }
            .setNegativeButton("Show next time") { _, _ -> state.tipsSeen = false; save() }
            .setCancelable(false)
            .show()
    }

    // ---------- default home / wallpaper ----------
    private fun isDefaultHome(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolve = packageManager.resolveActivity(intent, 0)
            resolve?.activityInfo?.packageName == packageName
        } catch (e: Exception) { false }
    }

    private fun requestDefaultHome() {
        if (isDefaultHome()) { toast("Aura GX6 is already your default home"); return }
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                val rm = getSystemService(RoleManager::class.java)
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), REQ_HOME_ROLE)
                    return
                }
            } catch (e: Exception) { /* fall through */ }
        }
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            toast("Choose Aura GX6 as the default home app")
        } catch (e: Exception) {
            try { startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (e2: Exception) { toast("Open Settings → Apps → Default apps → Home app") }
        }
    }

    private fun pickWallpaper() {
        try {
            startActivity(Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            try {
                startActivity(Intent.createChooser(
                    Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER), "Choose wallpaper")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e2: Exception) { toast("Open Settings → Wallpaper to change it") }
        }
    }

    // ---------- widgets ----------
    private fun showWidgetPicker() {
        val providers: List<AppWidgetProviderInfo> = try { widgetManager?.installedProviders ?: emptyList() } catch (t: Throwable) { logCrash("widgetProviders", t); emptyList() }
        if (providers.isEmpty()) {
            AlertDialog.Builder(this).setTitle("Widgets")
                .setMessage("No widgets found on this phone. Install an app that offers widgets, then try again.")
                .setPositiveButton("OK", null).show(); return
        }
        val sorted = providers.sortedBy { it.loadLabel(packageManager).lowercase() }
        val labels = sorted.map {
            val app = try {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(it.provider.packageName, 0)).toString()
            } catch (e: Exception) { it.provider.packageName }
            "${it.loadLabel(packageManager)}  ·  $app"
        }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Add a widget")
            .setItems(labels) { _, i -> bindWidget(sorted[i]) }
            .setNegativeButton("Cancel", null).show()
    }

    private fun bindWidget(info: AppWidgetProviderInfo) {
        val host = widgetHost ?: run { toast("Widgets are not available right now"); return }
        val id = try { host.allocateAppWidgetId() } catch (t: Throwable) { logCrash("widgetAllocate", t);
            toast("Could not allocate a widget slot"); return
        }
        pendingWidgetId = id
        val allowed = if (Build.VERSION.SDK_INT >= 26) try {
            (widgetManager?.bindAppWidgetIdIfAllowed(id, info.provider) ?: false)
        } catch (e: Exception) { false } else false // older Android: consent intent below
        if (allowed) finishWidgetBind(id, info)
        else {
            // System consent flow — Android asks the user to allow binding.
            try {
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                }
                startActivityForResult(intent, REQ_BIND_WIDGET)
            } catch (e: Exception) {
                try { widgetHost?.deleteAppWidgetId(id) } catch (t: Throwable) {}
                toast("Widget binding was not allowed. Some phones (incl. Samsung) need Aura GX6 set as default home first.")
            }
        }
    }

    private fun finishWidgetBind(id: Int, info: AppWidgetProviderInfo?) {
        val providerInfo = info ?: try { widgetManager?.getAppWidgetInfo(id) } catch (t: Throwable) { null }
        if (providerInfo?.configure != null) {
            try {
                (widgetHost ?: throw IllegalStateException("No widget host")).startAppWidgetConfigureActivityForResult(this, id, 0, REQ_CONFIG_WIDGET, null)
                return
            } catch (e: Exception) { /* no configure screen needed */ }
        }
        if (id !in state.widgetIds) state.widgetIds.add(id)
        save(); screen = "home"; render(); toast("Widget added — long-press it in Edit mode to remove")
    }

    private fun removeWidget(id: Int) {
        state.widgetIds.remove(id)
        widgetViews.remove(id)?.let { (it.parent as? ViewGroup)?.removeView(it) }
        try { widgetHost?.deleteAppWidgetId(id) } catch (t: Throwable) {}
        save(); render(); toast("Widget removed")
    }

    // ---------- copy old launcher layout / setup wizard ----------
    private fun showSetupWizard() {
        if (isFinishing || isDestroyed || !resumed) return
        AlertDialog.Builder(this)
            .setTitle("Welcome to Aura GX6")
            .setMessage("Premium look for any cheap Android phone — free.\n\n" +
                "Step 1: copy your current home screen as close as Android allows.\n" +
                "Android blocks launchers from reading each other's private layout, so Aura GX6 " +
                "tries permitted favorites first, then your old launcher's exported backup file, " +
                "or builds a smart starter layout you can rearrange.")
            .setPositiveButton("Copy my layout") { _, _ -> showCopyLayout() }
            .setNeutralButton("Smart starter") {
                _, _ -> smartStarterLayout(); finishWizard()
            }
            .setNegativeButton("Keep current") { _, _ -> finishWizard() }
            .setCancelable(false)
            .show()
    }

    private fun finishWizard() {
        state.wizardDone = true; state.tipsSeen = true; save()
        AlertDialog.Builder(this)
            .setTitle("Make Aura GX6 your home")
            .setMessage("Set Aura GX6 as the default home app so the Home button brings you here. " +
                "Theme, icon size/shape, gestures and more are in Settings — everything is free.")
            .setPositiveButton("Set as default home") { _, _ -> requestDefaultHome() }
            .setNegativeButton("Later", null)
            .show()
        screen = "home"; render()
    }

    private fun showCopyLayout() {
        val options = arrayOf(
            "Try copying current home (permitted favorites)",
            "Import old launcher's backup file…",
            "Smart starter layout (essentials + category folders)",
            "How copying works / honest limits"
        )
        AlertDialog.Builder(this).setTitle("Copy old launcher layout")
            .setItems(options) { _, i ->
                when (i) {
                    0 -> copyFromFavoritesProviders()
                    1 -> importForeignLayout()
                    2 -> { smartStarterLayout(); finishWizard() }
                    3 -> AlertDialog.Builder(this)
                        .setTitle("How copying works")
                        .setMessage("• Android's sandbox: no launcher can read another launcher's " +
                            "private home-screen database. Anyone promising an exact silent copy is " +
                            "overpromising.\n" +
                            "• Some launchers expose a favorites content provider. Aura GX6 queries " +
                            "the known ones and uses whatever Android permits — often nothing on " +
                            "Samsung/Pixel stock launchers.\n" +
                            "• Best copy: in your old launcher, export/backup its layout, then " +
                            "import that file here. Aura GX6 reads JSON/XML/text and zip backups " +
                            "(and scans binary backups for app components), keeping home/dock/" +
                            "folder/screen order for apps still installed.\n" +
                            "• Widgets, wallpaper and exact pixel positions cannot move between " +
                            "launchers — Android binds widgets per launcher. Re-add widgets after copying.")
                        .setPositiveButton("OK", null).show()
                }
            }.setNegativeButton("Cancel", null).show()
    }

    /** Query known launcher favorites providers; Android permission decides. */
    private fun copyFromFavoritesProviders() {
        val authorities = listOf(
            "com.android.launcher3.settings",
            "com.google.android.apps.nexuslauncher.settings",
            "com.sec.android.app.launcher.settings",
            "com.miui.home.launcher.settings",
            "com.huawei.android.launcher.settings",
            "com.oppo.launcher.settings",
            "com.oneplus.launcher.settings"
        )
        val installed = apps.map { it.key }.toSet()
        var best: ImportedLayout? = null
        for (authority in authorities) {
            for (path in listOf("favorites", "favorites?notify=true")) {
                var cursor: Cursor? = null
                try {
                    cursor = contentResolver.query(
                        Uri.parse("content://$authority/$path"), null, null, null, null)
                    if (cursor == null || cursor.count == 0) continue
                    val sb = StringBuilder()
                    val cols = cursor.columnNames
                    while (cursor.moveToNext()) {
                        for (c in cols) {
                            val idx = cursor.getColumnIndex(c)
                            if (idx >= 0) {
                                val v = try { cursor.getString(idx) } catch (e: Exception) { null }
                                if (!v.isNullOrBlank()) sb.append(c).append('=').append(v).append('\n')
                            }
                        }
                        sb.append('\n')
                    }
                    val imp = Core.parseForeignLayout(sb.toString(), installed, state.columns, state.rows)
                    if (imp.found > (best?.found ?: 0)) best = imp
                } catch (e: Exception) {
                    // SecurityException / unknown authority: sandbox said no. Expected.
                } finally { cursor?.close() }
            }
        }
        val imp = best
        if (imp == null || imp.found == 0) {
            AlertDialog.Builder(this)
                .setTitle("Android blocked a direct copy")
                .setMessage("Your current launcher does not expose its layout to other apps " +
                    "(normal on Samsung/Pixel). Export a backup from your old launcher and " +
                    "import the file here for the closest copy, or use the smart starter layout.")
                .setPositiveButton("Import backup file") { _, _ -> importForeignLayout() }
                .setNeutralButton("Smart starter") { _, _ -> smartStarterLayout(); finishWizard() }
                .setNegativeButton("Cancel", null)
                .show()
        } else confirmImport(imp, "current home screen")
    }

    private fun smartStarterLayout() {
        seedHome()
        // Category folders on page 2, like a tidy app library on the home screen.
        val visible = apps.filter { it.key !in state.hidden && it.pkg != packageName }
        val groups = Core.groupByCategory(visible.map { Triple(it.key, it.label, it.category) })
        state.pageCount = maxOf(state.pageCount, 2)
        for ((cat, keys) in groups.take(6)) {
            if (state.folders.any { it.name == cat }) continue
            val f = Core.createFolder(state, cat, null, large = true)
            // Move its home slot to page 2.
            state.home.firstOrNull { it.kind == "folder" && it.ref == f.id }?.page = 1
            for (key in keys.take(12)) if (key !in f.apps) f.apps.add(key)
        }
        state.currentPage = 0; save(); screen = "home"; render()
        toast("Smart starter ready — drag, rename and resize anything")
    }

    private fun importForeignLayout() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            }
            startActivityForResult(intent, REQ_IMPORT_FOREIGN)
        } catch (e: Exception) { toast("No file picker available on this phone") }
    }

    /** Read a picked backup: plain text/JSON/XML, zip entries, or binary scan. */
    private fun readBackupText(uri: Uri): String {
        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return ""
        val capped = if (bytes.size > 8 * 1024 * 1024) bytes.copyOf(8 * 1024 * 1024) else bytes
        // Zip-based backups (several launchers export .zip / custom extensions).
        if (capped.size > 4 && capped[0] == 'P'.code.toByte() && capped[1] == 'K'.code.toByte()) {
            val sb = StringBuilder()
            try {
                ZipInputStream(capped.inputStream()).use { zip ->
                    var entry = zip.nextEntry
                    var guard = 0
                    while (entry != null && guard++ < 40 && sb.length < 4_000_000) {
                        if (!entry.isDirectory) {
                            val data = zip.readBytes()
                            sb.append(String(
                                if (data.size > 2_000_000) data.copyOf(2_000_000) else data,
                                Charsets.ISO_8859_1)).append('\n')
                        }
                        entry = zip.nextEntry
                    }
                }
            } catch (e: Exception) { /* fall through to raw scan */ }
            if (sb.isNotBlank()) return sb.toString()
        }
        // Text formats decode as UTF-8; binary (e.g. SQLite) backups still
        // contain readable component strings, scanned via ISO-8859-1.
        val utf8 = String(capped, Charsets.UTF_8)
        return if (utf8.contains('/') && !utf8.contains('\uFFFD')) utf8
        else String(capped, Charsets.ISO_8859_1)
    }

    private fun confirmImport(imp: ImportedLayout, from: String) {
        if (imp.found == 0) {
            toast("No installed apps found in that layout — nothing changed")
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Copy layout from $from?")
            .setMessage("Found ${imp.found} installed apps (${imp.source})" +
                (if (imp.skipped > 0) ", skipped ${imp.skipped} not installed" else "") +
                ".\nHome icons: ${imp.home.size} · Dock: ${imp.dock.size} · " +
                "Folders: ${imp.folders.size}" +
                (if (imp.columns > 0) "\nGrid hint: ${imp.columns}×${imp.rows}" else "") +
                "\n\nThis replaces your current home/dock/folders. A restore point is saved first. " +
                "Widgets and wallpaper stay as they are — re-add widgets if needed.")
            .setPositiveButton("Copy layout") { _, _ ->
                writeAutoBackup()
                Core.applyImport(state, imp)
                pruneMissing(); save(); screen = "home"; render()
                toast("Layout copied — rearrange anything you like")
                if (!state.wizardDone) finishWizard()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun shareBackup() {
        try {
            val dir = File(cacheDir, "backups").apply { mkdirs() }
            val file = File(dir, "aura-gx6-backup.json")
            file.writeText(Core.toJson(state))
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, ApkProvider.uriFor(file))
                putExtra(Intent.EXTRA_SUBJECT, "Aura GX6 backup")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Share Aura GX6 backup"))
        } catch (e: Exception) { toast("Could not share backup") }
    }

    private fun showRestorePoints() {
        val dir = File(filesDir, "backups")
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
        if (files.isEmpty()) {
            AlertDialog.Builder(this).setTitle("Restore points")
                .setMessage("No auto backups yet. Turn on Auto backup in Settings, or tap Back up now.")
                .setPositiveButton("OK", null).show(); return
        }
        val labels = files.map {
            SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(it.lastModified())) +
                "  ·  ${it.name}"
        }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Restore a backup point")
            .setItems(labels) { _, i ->
                val restored = try { Core.fromJson(files[i].readText()) } catch (e: Exception) { null }
                if (restored == null) toast("That restore point could not be read")
                else {
                    writeAutoBackup()
                    val keepWizard = state.wizardDone
                    state = restored; state.wizardDone = keepWizard; state.seeded = true
                    pruneMissing(); save(); screen = "home"; render()
                    toast("Restored ${labels[i]}")
                }
            }.setNegativeButton("Cancel", null).show()
    }

    private fun showIconPackPicker() {
        val packs = installedIconPacks()
        val labels = listOf("System icons (no pack)") + packs.map { "${it.second} (${it.first})" }
        AlertDialog.Builder(this).setTitle("Icon pack")
            .setMessage(if (packs.isEmpty())
                "No icon packs found. Install any standard icon pack app, then pick it here. " +
                "Aura GX6 reads its appfilter mapping; unmapped apps keep their system icon."
            else null)
            .setItems(labels.toTypedArray()) { _, i ->
                state.iconPackPkg = if (i == 0) "" else packs[i - 1].first
                iconPackFor = ""; iconPackMap = null; iconCache.clear()
                save(); render()
                toast(if (i == 0) "System icons" else "Icon pack applied")
            }.setNegativeButton("Cancel", null).show()
    }

    // ---------- backup / restore ----------
    private fun exportLayout() {
        try {
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"
                putExtra(Intent.EXTRA_TITLE, "aura-gx6-backup.json")
            }
            startActivityForResult(intent, REQ_EXPORT)
        } catch (e: Exception) { toast("No file picker available on this phone") }
    }

    private fun importLayout() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            }
            startActivityForResult(intent, REQ_IMPORT)
        } catch (e: Exception) { toast("No file picker available on this phone") }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQ_BIND_WIDGET -> {
                if (resultCode == RESULT_OK && pendingWidgetId >= 0) finishWidgetBind(pendingWidgetId, null)
                else {
                    if (pendingWidgetId >= 0) try { widgetHost?.deleteAppWidgetId(pendingWidgetId) } catch (t: Throwable) {}
                    toast("Widget not added — binding was declined")
                }
                pendingWidgetId = -1
            }
            REQ_CONFIG_WIDGET -> {
                if (resultCode == RESULT_OK && pendingWidgetId >= 0) {
                    if (pendingWidgetId !in state.widgetIds) state.widgetIds.add(pendingWidgetId)
                    save(); screen = "home"; render()
                } else if (pendingWidgetId >= 0) {
                    try { widgetHost?.deleteAppWidgetId(pendingWidgetId) } catch (t: Throwable) {}
                    toast("Widget setup cancelled")
                }
                pendingWidgetId = -1
            }
            REQ_EXPORT -> {
                val uri = data?.data
                if (resultCode == RESULT_OK && uri != null) {
                    try {
                        contentResolver.openOutputStream(uri)?.use { it.write(Core.toJson(state).toByteArray()) }
                        toast("Layout exported")
                    } catch (e: Exception) { toast("Export failed: ${e.message}") }
                }
            }
            REQ_IMPORT -> {
                val uri = data?.data
                if (resultCode == RESULT_OK && uri != null) {
                    try {
                        val text = readBackupText(uri)
                        val imported = Core.fromJson(text)
                        if (imported != null) {
                            writeAutoBackup()
                            val keepTips = state.tipsSeen; val keepWizard = state.wizardDone
                            state = imported; state.tipsSeen = keepTips
                            state.wizardDone = keepWizard; state.seeded = true
                            pruneMissing(); save(); screen = "home"; render()
                            toast("Backup restored. Widgets may need re-adding on a new phone.")
                        } else {
                            // Not an Aura GX6 backup: try copying another launcher's layout.
                            val imp = Core.parseForeignLayout(
                                text, apps.map { it.key }.toSet(), state.columns, state.rows)
                            if (imp.found == 0) toast("That file is not an Aura GX6 backup or a readable launcher layout")
                            else confirmImport(imp, "that file")
                        }
                    } catch (e: Exception) { toast("Import failed: ${e.message}") }
                }
            }
            REQ_IMPORT_FOREIGN -> {
                val uri = data?.data
                if (resultCode == RESULT_OK && uri != null) {
                    try {
                        val text = readBackupText(uri)
                        val aura = Core.fromJson(text)
                        if (aura != null) {
                            writeAutoBackup()
                            val keepWizard = state.wizardDone
                            state = aura; state.wizardDone = keepWizard; state.seeded = true
                            pruneMissing(); save(); screen = "home"; render()
                            toast("Aura GX6 backup restored")
                        } else {
                            val imp = Core.parseForeignLayout(
                                text, apps.map { it.key }.toSet(), state.columns, state.rows)
                            confirmImport(imp, "that backup file")
                        }
                    } catch (e: Exception) { toast("Import failed: ${e.message}") }
                }
            }
            REQ_HOME_ROLE -> {
                render()
                toast(if (isDefaultHome()) "Aura GX6 is now your default home" else "Default home not changed")
            }
        }
    }

    // Updater lives in the flavour source sets: src/github/.../Updater.kt
    // (real GitHub-Releases updater) and src/fdroid/.../Updater.kt
    // (no-network stub). Shared code only calls checkForUpdates().
}
