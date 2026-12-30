// Aura GX6 v1.0 — premium-look home screen for any Android phone,
// even cheap 2-3GB RAM ones, free. By GeniusX6 (Adhip Pandey).
// Clean/elegant zero-setup default; deep pro customisation in Settings.
// No heavy libraries or animations, no background services draining battery.
// Free and unlimited, MIT. Original code, icons and layout. Generic
// launcher features (grid, dock, drawer, folders, widgets, gestures)
// implemented from scratch; not affiliated with, endorsed by, or
// copied from Apple, Samsung, Google, Huawei or any other launcher.
package com.geniusx6.gx6launcher

import android.app.Activity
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
import android.content.IntentFilter
import android.Manifest
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.ShortcutInfo
import android.database.Cursor
import android.hardware.camera2.CameraManager
import android.os.Process
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.view.ScaleGestureDetector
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
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppEntry(val key: String, val label: String, val pkg: String, val cls: String, val category: Int)

class MainActivity : Activity() {
    companion object {
        const val VERSION = "1.1.0"
        const val REPO = "Geniusx6techtips/gx6-launcher"
        private const val REQ_BIND_WIDGET = 41
        private const val REQ_CONFIG_WIDGET = 42
        private const val REQ_EXPORT = 43
        private const val REQ_IMPORT = 44
        private const val REQ_HOME_ROLE = 45
        private const val REQ_IMPORT_FOREIGN = 46
        private const val REQ_PERM = 47
        const val WHATS_NEW = "Aura GX6 1.1.0 — professional home redesign: clear wallpaper (no white wash), normal-size icons, slim search, elegant clock, frosted dock, tiny page dots. Bottom button bar, page arrows and Dock label removed — swipe up for apps, swipe past last page for library, long-press empty space for edit/settings.\nAura GX6 1.0.2 — crash fix: safe-mode fallback home, crash log in Settings (view/share), every optional startup feature guarded so one bad icon/widget/card cannot close the launcher.\nAura GX6 1.0.1 — Play Protect install fix: accessibility lock, notification badges, contacts/calendar permissions removed so the app installs clean. Core launcher unchanged.\nAura GX6 1.0 — premium look for any cheap Android phone, free. First release.\n" +
            "• Copy your old launcher layout where Android allows (setup wizard,\n" +
            "  permitted favorites, or import its exported backup file)\n" +
            "• Multi-page home + dock pages, large/small folders, app library\n" +
            "• Themes: light/dark/AMOLED/auto, accents, custom colours, icon\n" +
            "  shapes + icon packs, fonts, dock/drawer/folder styles\n" +
            "• Icon resize per area (home/dock/drawer/folder), grid, padding, labels\n" +
            "• Gestures: swipe, double-tap, pinch, two-finger, per-icon swipe\n" +
            "• Drawer tabs, recent/frequent, search apps/settings/actions\n" +
            "• Widgets with resize + stack, badges/dots, lock layout, hide/rename,\n" +
            "  custom icons, app shortcuts, quick toggles, clock/weather/calendar cards\n" +
            "• Full backup/restore + auto backup, share and restore points\n" +
            "Free and unlimited. Created by GeniusX6 (Adhip Pandey)."
    }

    private lateinit var state: LauncherState
    private var apps: List<AppEntry> = emptyList()
    private var byKey: Map<String, AppEntry> = emptyMap()
    // Low-end friendly: bounded LRU icon cache (96 icons), each downsampled
    // to at most 144px once, so 2-3GB RAM phones never hold full-size icons.
    private val iconCache = object : LinkedHashMap<String, Drawable?>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Drawable?>) = size > 96
    }
    private var screen = "home" // home|drawer|library|settings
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
    private val handler = Handler(Looper.getMainLooper())
    private var clockTick: Runnable? = null

    // GX design tokens (gx-design-system/DESIGN.md), light + dark.
    private val dark: Boolean get() = when (state.theme) {
        "dark", "amoled" -> true; "light" -> false
        else -> (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
    }
    private fun parseColour(hex: String, fallback: Int): Int =
        try { if (hex.isBlank()) fallback else Color.parseColor(hex) } catch (e: Exception) { fallback }
    private val cBg get() = parseColour(state.customBg,
        if (state.theme == "amoled") Color.BLACK else if (dark) Color.parseColor("#070A12") else Color.parseColor("#F7F8FA"))
    private val cCard get() = if (dark) Color.parseColor("#11161F") else Color.WHITE
    private val cCard2 get() = if (dark) Color.parseColor("#1A2230") else Color.parseColor("#EEF1F5")
    private val cText get() = parseColour(state.customText,
        if (dark) Color.parseColor("#F2F5F9") else Color.parseColor("#111827"))
    private val cSub get() = if (dark) Color.parseColor("#A8B3C2") else Color.parseColor("#475569")
    private val cStroke get() = if (dark) Color.parseColor("#232D3D") else Color.parseColor("#D9DEE7")
    private val cRed get() = when (state.accent) {
        "sky" -> Color.parseColor("#0284C7"); "green" -> Color.parseColor("#15803D")
        "violet" -> Color.parseColor("#7C3AED"); "amber" -> Color.parseColor("#D97706")
        "pink" -> Color.parseColor("#DB2777")
        "custom" -> parseColour(state.customAccent, Color.parseColor("#D81F26"))
        else -> Color.parseColor("#D81F26")
    }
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

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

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
        try { loadApps() } catch (t: Throwable) { logCrash("loadApps", t); apps = emptyList(); byKey = emptyMap() }
        try { if (!state.seeded) seedHome() } catch (t: Throwable) { logCrash("seedHome", t); state.seeded = true }
        try { pruneMissing() } catch (t: Throwable) { logCrash("pruneMissing", t) }
        render()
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
        try { loadApps() } catch (t: Throwable) { logCrash("resume-loadApps", t) }
        try { pruneMissing() } catch (t: Throwable) { logCrash("resume-prune", t) }
        render()
        try { maybeAutoBackup() } catch (t: Throwable) { logCrash("autoBackup", t) }
        // Quiet update check at most once a day, never in safe mode.
        if (!safeMode) try {
            val prefs = getSharedPreferences("gx6launcher", MODE_PRIVATE)
            if (System.currentTimeMillis() - prefs.getLong("lastUpdateCheck", 0) > 24 * 3600_000L) {
                prefs.edit().putLong("lastUpdateCheck", System.currentTimeMillis()).apply()
                checkForUpdates(manual = false)
            }
        } catch (t: Throwable) { logCrash("update-check-schedule", t) }
    }
    override fun onPause() { resumed = false; super.onPause() }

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
        screen = "home"; editMode = false; render()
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
    private fun save() {
        Core.clampState(state)
        try { stateFile().writeText(Core.toJson(state)) } catch (e: Exception) {}
        if (state.autoBackup && state.backupSchedule == "on-change") writeAutoBackup(throttleMs = 60_000)
    }

    /** Rotating on-device restore points (files/backups, keep newest 5). No background service:
     *  daily/weekly schedules are checked when Aura GX6 opens. */
    private fun writeAutoBackup(throttleMs: Long = 0) {
        val now = System.currentTimeMillis()
        if (throttleMs > 0 && now - state.lastAutoBackup < throttleMs) return
        try {
            val dir = File(filesDir, "backups").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now))
            File(dir, "aura-gx6-auto-$stamp.json").writeText(Core.toJson(state))
            state.lastAutoBackup = now
            try { stateFile().writeText(Core.toJson(state)) } catch (e: Exception) {}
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

    // ---------- apps ----------
    private fun loadApps() {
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
                val cat = if (Build.VERSION.SDK_INT >= 26) {
                    try { packageManager.getApplicationInfo(pkg, 0).category }
                    catch (t: Throwable) { -1 }
                } else -1
                list.add(AppEntry(key, label.ifBlank { pkg }, pkg, cls, cat))
            } catch (t: Throwable) { logCrash("loadApps-item", t) }
        }
        apps = list.sortedBy { it.label.lowercase() }
        byKey = apps.associateBy { it.key }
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

    private fun iconFor(key: String): Drawable? {
        val effective = state.customIcons[key] ?: key
        val cacheKey = effective + "|" + state.iconPackPkg
        if (iconCache.containsKey(cacheKey)) return iconCache[cacheKey]
        val entry = byKey[effective]
        var raw: Drawable? = null
        if (entry != null && state.iconPackPkg.isNotBlank()) raw = iconPackIcon(entry)
        if (raw == null) raw = try {
            if (entry == null) null
            else packageManager.getActivityIcon(ComponentName(entry.pkg, entry.cls))
        } catch (t: Throwable) { logCrash("activityIcon", t); null }
        val d = raw?.let { downsample(it, 144) }
        iconCache[cacheKey] = d; return d
    }

    /** Installed icon packs commonly expose an appfilter.xml mapping
     *  ComponentInfo{pkg/cls} -> drawable. Parsed lazily, cached, original code. */
    private fun iconPackIcon(entry: AppEntry): Drawable? {
        return try {
            if (iconPackFor != state.iconPackPkg) {
                iconPackFor = state.iconPackPkg
                iconPackMap = loadIconPackMap(state.iconPackPkg)
            }
            val name = iconPackMap?.get("${entry.pkg}/${entry.cls}")
                ?: iconPackMap?.get(entry.pkg) ?: return null
            val packCtx = createPackageContext(state.iconPackPkg, 0)
            val resId = packCtx.resources.getIdentifier(name, "drawable", state.iconPackPkg)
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

    /** Render a drawable once into a small bitmap; cheap on low-end GPUs. */
    private fun downsample(d: Drawable, maxPx: Int): Drawable? {
        return try {
            val w = d.intrinsicWidth; val h = d.intrinsicHeight
            if (w <= 0 || h <= 0 || (w <= maxPx && h <= maxPx)) return d
            val scale = maxPx.toFloat() / maxOf(w, h)
            val bmp = Bitmap.createBitmap((w * scale).toInt().coerceAtLeast(1),
                (h * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, bmp.width, bmp.height); d.draw(canvas)
            BitmapDrawable(resources, bmp)
        } catch (t: Throwable) { logCrash("iconDownsample", t); null }
    }

    private fun launch(key: String) {
        val entry = byKey[key] ?: return
        try {
            val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(entry.pkg, entry.cls))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            startActivity(i)
            Core.recordLaunch(state, key, System.currentTimeMillis()); save()
        } catch (e: Exception) { toast("Could not open ${entry.label}") }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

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

    /** Icon ImageView clipped to the chosen original shape. */
    private fun shapedIcon(key: String, sizeDp: Int): ImageView {
        val iv = ImageView(this)
        try { iv.setImageDrawable(iconFor(key)) } catch (t: Throwable) { logCrash("setIcon", t) }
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
            setBackgroundColor(cBg)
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
                val hostView: AppWidgetHostView = try {
                    val hv = wh!!.createView(this, id, info)
                    hv.setAppWidget(id, info); hv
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

        // Grid for the current page
        val scroll = ScrollView(this)
        val grid = GridLayout(this).apply { columnCount = state.columns }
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
            empty.addView(text("Long-press an app and choose Add to home.", 13f, cHomeText).apply {
                gravity = Gravity.CENTER; setShadowLayer(4f, 0f, 1f, Color.BLACK)
            })
            scroll.addView(empty)
        } else scroll.addView(grid)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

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
            page.addView(indicator)
        }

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
            if (state.dockBlur && Build.VERSION.SDK_INT >= 31) {
                try {
                    dockBar.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(
                        18f, 18f, android.graphics.Shader.TileMode.CLAMP))
                } catch (e: Exception) {}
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

        try { attachHomeGestures(page) } catch (t: Throwable) { logCrash("homeGestures", t) }
    }

    /** Long-press empty home space: the one professional menu. */
    private fun homeMenu() {
        val options = arrayOf("Edit home screen", "Add a widget", "Wallpaper",
            "App library", "All apps", "Home pages", "Aura GX6 settings")
        AlertDialog.Builder(this).setTitle("Aura GX6").setItems(options) { _, i ->
            when (i) {
                0 -> if (state.lockLayout) toast("Layout is locked — unlock in Settings") else enterEdit()
                1 -> showWidgetPicker()
                2 -> pickWallpaper()
                3 -> { screen = "library"; render() }
                4 -> { screen = "drawer"; render() }
                5 -> pageMenu()
                6 -> { screen = "settings"; render() }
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
        var next = state.currentPage + delta
        if (next < 0) next = if (state.infiniteScroll) state.pageCount - 1 else 0
        if (next >= state.pageCount) next = if (state.infiniteScroll) 0 else state.pageCount - 1
        if (next != state.currentPage) { state.currentPage = next; save(); render() }
    }

    private fun pageMenu() {
        val options = (0 until state.pageCount).map { "Go to page ${it + 1}" } +
            listOf("Add a page", "Remove last page (its icons move to page 1)")
        AlertDialog.Builder(this).setTitle("Home pages").setItems(options.toTypedArray()) { _, i ->
            when {
                i < state.pageCount -> { state.currentPage = i; save(); render() }
                i == state.pageCount -> {
                    if (state.pageCount < 5) { state.pageCount++; state.currentPage = state.pageCount - 1; save(); render() }
                    else toast("Maximum 5 pages")
                }
                else -> {
                    if (state.pageCount > 1) {
                        val last = state.pageCount - 1
                        for (item in state.home) if (item.page == last) item.page = 0
                        state.pageCount--; state.currentPage = 0; save(); render()
                    } else toast("Only one page")
                }
            }
        }.show()
    }

    private fun flipDock() {
        state.dockPage = if (state.dockPage == 0) 1 else 0; save(); render()
    }

    private fun widgetMenu(id: Int) {
        val options = arrayOf("Make widget taller", "Make widget shorter",
            if (state.widgetStack) "Unstack widgets (show all)" else "Stack widgets (one at a time)",
            "Add another widget", "Remove widget")
        AlertDialog.Builder(this).setTitle("Widget options").setItems(options) { _, i ->
            val current = state.widgetHeights[id] ?: 160
            when (i) {
                0 -> { state.widgetHeights[id] = (current + 40).coerceAtMost(420); save(); render() }
                1 -> { state.widgetHeights[id] = (current - 40).coerceAtLeast(60); save(); render() }
                2 -> { state.widgetStack = !state.widgetStack; save(); render() }
                3 -> showWidgetPicker()
                4 -> removeWidget(id)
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

    private fun enterEdit() { editMode = true; render(); toast("Edit mode: drag to rearrange, long-press for options") }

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
            fun update() {
                val now = Date()
                time.text = SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
                date.text = SimpleDateFormat("EEE d MMMM", Locale.getDefault()).format(now)
            }
            update()
            val tick = object : Runnable {
                override fun run() { update(); handler.postDelayed(this, 20_000) }
            }
            clockTick = tick; handler.postDelayed(tick, 20_000)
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
            extras.add(nextCalendarEvent() ?: "Calendar")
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
    private fun nextCalendarEvent(): String? {
        if (checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED)
            return null
        var cursor: Cursor? = null
        return try {
            val now = System.currentTimeMillis()
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
                .appendPath(now.toString()).appendPath((now + 7 * 24 * 3600_000L).toString()).build()
            cursor = contentResolver.query(uri,
                arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN),
                null, null, CalendarContract.Instances.BEGIN + " ASC")
            if (cursor != null && cursor.moveToFirst()) {
                val title = cursor.getString(0) ?: "Event"
                val begin = cursor.getLong(1)
                title + " · " + SimpleDateFormat("EEE h:mm a", Locale.getDefault()).format(Date(begin))
            } else "Nothing in next 7 days"
        } catch (e: Exception) { null } finally { cursor?.close() }
    }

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
            "home" -> { screen = "home"; state.currentPage = 0; save(); render() }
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

    private fun attachHomeGestures(page: View) {
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (e1 == null || e2.pointerCount > 1) return false
                val dx = e2.x - e1.x; val dy = e2.y - e1.y
                if (kotlin.math.abs(dx) > kotlin.math.abs(dy) &&
                    kotlin.math.abs(dx) > dp(70) && kotlin.math.abs(vx) > 500) {
                    // Swipe left past the last page opens the app library.
                    if (dx < 0 && state.currentPage >= state.pageCount - 1 && !state.infiniteScroll) {
                        screen = "library"; render(); return true
                    }
                    changePage(if (dx < 0) 1 else -1); return true // swipe sideways = pages
                }
                if (kotlin.math.abs(dy) < dp(70) || kotlin.math.abs(vy) < 500) return false
                performAction(if (dy < 0) state.swipeUpAction else state.swipeDownAction)
                return true
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                if (state.doubleTapAction == "none") return false
                performAction(state.doubleTapAction); return true
            }
            override fun onLongPress(e: MotionEvent) {
                if (!editMode) homeMenu()
            }
        })
        val scaleDetector = ScaleGestureDetector(this,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScaleEnd(d: ScaleGestureDetector) {
                    // Pinch in = fingers together (factor < 1), pinch out = spread.
                    if (d.scaleFactor < 0.85f) performAction(state.pinchInAction)
                    else if (d.scaleFactor > 1.18f) performAction(state.pinchOutAction)
                }
            })
        var twoFingerStartY = -1f
        page.setOnTouchListener { _, ev ->
            detector.onTouchEvent(ev)
            scaleDetector.onTouchEvent(ev)
            // Two-finger swipe (separate from pinch: both fingers move together).
            if (ev.pointerCount == 2) {
                val avgY = (ev.getY(0) + ev.getY(1)) / 2f
                when (ev.actionMasked) {
                    MotionEvent.ACTION_POINTER_DOWN -> twoFingerStartY = avgY
                    MotionEvent.ACTION_MOVE -> {
                        if (twoFingerStartY >= 0 && kotlin.math.abs(avgY - twoFingerStartY) > dp(90) &&
                            !scaleDetector.isInProgress) {
                            performAction(if (avgY < twoFingerStartY)
                                state.twoFingerUpAction else state.twoFingerDownAction)
                            twoFingerStartY = -1f
                        }
                    }
                    MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        twoFingerStartY = -1f
                }
            }
            false
        }
    }

    private fun doubleTapLock() = performAction("lock")

    // ---------- cells ----------
    private fun homeCell(item: HomeItem, index: Int): View {
        val cell: View = when (item.kind) {
            "folder" -> folderCell(item.ref)
            "shortcut" -> shortcutCell(item.ref)
            else -> appCell(item.ref)
        }
        cell.tag = index
        // Drag source in edit mode; drop target always in edit mode.
        cell.setOnDragListener { v, event ->
            when (event.action) {
                DragEvent.ACTION_DRAG_STARTED -> editMode && !state.lockLayout
                DragEvent.ACTION_DRAG_ENTERED -> { v.alpha = 0.55f; true }
                DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> { v.alpha = 1f; true }
                DragEvent.ACTION_DROP -> {
                    v.alpha = 1f
                    val from = (event.localState as? Int) ?: -1
                    val to = (v.tag as? Int) ?: -1
                    if (Core.moveHome(state, from, to)) { save(); render() }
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

    private fun appCell(key: String, inDock: Boolean = false, inDrawer: Boolean = false): View {
        val entry = byKey[key]
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(4), dp(6), dp(4), dp(6))
            minimumWidth = dp(48); minimumHeight = dp(48)
            isClickable = true; isFocusable = true
            contentDescription = appLabel(key)
        }
        val iconDp = when {
            inDock -> if (state.dockIconSizeDp > 0) state.dockIconSizeDp else state.iconSizeDp
            inDrawer -> if (state.drawerIconSizeDp > 0) state.drawerIconSizeDp else state.iconSizeDp
            else -> state.iconSizeDp
        }
        val iconWrap = FrameLayout(this)
        iconWrap.addView(shapedIcon(key, iconDp))
        // Notification badge (dot or count), only with Notification Access granted.
        val badgeCount = if (state.badgeStyle != "off" && entry != null)
            0 else 0
        if (badgeCount > 0 && !(editMode && !inDrawer)) {
            val badge = text(if (state.badgeStyle == "count") badgeCount.toString() else "",
                11f, Color.WHITE, true).apply {
                gravity = Gravity.CENTER
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(cRed) }
                val size = if (state.badgeStyle == "count") 22 else 14
                layoutParams = FrameLayout.LayoutParams(dp(size), dp(size), Gravity.TOP or Gravity.END)
                contentDescription = "$badgeCount notifications"
            }
            iconWrap.addView(badge)
        }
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
                if (onWallpaper) 12f else state.labelSizeSp.toFloat(),
                if (onWallpaper) cHomeText else cText, state.labelBold).apply {
                gravity = Gravity.CENTER; maxLines = 1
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
            } else launch(key)
        }
        col.setOnLongClickListener {
            if (editMode && !inDrawer && !inDock && !state.lockLayout) {
                val idx = state.home.indexOfFirst { it.kind == "app" && it.ref == key }
                if (idx >= 0) {
                    col.startDragAndDrop(null, View.DragShadowBuilder(col), idx, 0)
                    return@setOnLongClickListener true
                }
            }
            appMenu(key, inDock); true
        }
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
        col.setOnClickListener { if (!editMode) openFolder(folderId) }
        col.setOnLongClickListener {
            if (editMode && !state.lockLayout) {
                val idx = state.home.indexOfFirst { it.kind == "folder" && it.ref == folderId }
                if (idx >= 0) { col.startDragAndDrop(null, View.DragShadowBuilder(col), idx, 0); return@setOnLongClickListener true }
            }
            folderMenu(folderId); true
        }
        return col
    }

    private fun openFolder(folderId: String) {
        val folder = state.folder(folderId) ?: return
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(8)) }
        val grid = GridLayout(this).apply { columnCount = state.folderColumns }
        for (key in folder.apps) {
            grid.addView(appCell(key, inDrawer = true), GridLayout.LayoutParams().apply {
                width = 0; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }
        if (folder.apps.isEmpty()) content.addView(text("Empty folder. Long-press any app → Add to folder.", 14f, cSub))
        val scroll = ScrollView(this); scroll.addView(grid); content.addView(scroll)
        AlertDialog.Builder(this)
            .setTitle(folder.name)
            .setView(content)
            .setPositiveButton("Done", null)
            .setNeutralButton("Folder options") { _, _ -> folderMenu(folderId) }
            .show()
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

    // ---------- DRAWER + LIBRARY ----------
    private fun appGrid(keys: List<String>, columns: Int = state.columns): GridLayout {
        val grid = GridLayout(this).apply { columnCount = columns }
        for (key in keys) {
            grid.addView(appCell(key, inDrawer = true), GridLayout.LayoutParams().apply {
                width = 0; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(2), dp(4), dp(2), dp(4))
            })
        }
        return grid
    }

    private fun appListRow(key: String): View {
        val entry = byKey[key]
        val r = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(6)); minimumHeight = dp(56)
            isClickable = true; isFocusable = true; contentDescription = appLabel(key)
            setOnClickListener { launch(key) }
            setOnLongClickListener { appMenu(key); true }
        }
        r.addView(shapedIcon(key, if (state.drawerIconSizeDp > 0) state.drawerIconSizeDp else 44))
        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0)
        }
        texts.addView(text(appLabel(key), 16f, cText))
        texts.addView(text(entry?.pkg ?: "", 12f, cSub))
        r.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        return r
    }

    private fun renderDrawer() {
        val page = solidPage("All apps", "Search apps")
        val search = EditText(this).apply {
            hint = "Search…"; setText(drawerQuery); setSelection(drawerQuery.length)
            textSize = 16f; setTextColor(cText); setHintTextColor(cSub)
            background = roundedBg(cCard, 14, cStroke)
            setPadding(dp(16), dp(12), dp(16), dp(12)); minHeight = dp(52)
            contentDescription = "Search apps"
            isSingleLine = true
        }
        page.addView(search); page.addView(spacer(8))
        if (state.drawerTabs) {
            val tabs = listOf("all" to "All", "recent" to "Recent", "frequent" to "Frequent",
                "categories" to "Groups", "hidden" to "Hidden")
            page.addView(row(*tabs.map { (id, label) ->
                button(if (drawerTab == id) "● $label" else label) { drawerTab = id; render() }
            }.toTypedArray()))
            page.addView(spacer(8))
        }
        val col = scrollColumn(page)
        fun fill(query: String) {
            col.removeAllViews()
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
            if (query.isBlank() && drawerTab == "categories") {
                val groups = Core.groupByCategory(visible.map { Triple(it.key, appLabel(it.key), it.category) })
                for ((cat, keys) in groups) {
                    val section = card()
                    section.addView(text(cat.uppercase(), 13f, cSub, true)); section.addView(spacer(4))
                    section.addView(appGrid(keys))
                    col.addView(section); col.addView(spacer(10))
                }
            } else if (results.isEmpty()) {
                val empty = card()
                empty.addView(text(
                    if (drawerTab == "hidden" && query.isBlank()) "No hidden apps"
                    else "No apps match “$query”", 16f, cText, true))
                empty.addView(text("Check spelling, or clear the search.", 14f, cSub))
                col.addView(empty)
            } else if (state.drawerStyle == "list") {
                val listCard = card()
                for (key in results) listCard.addView(appListRow(key))
                col.addView(listCard)
            } else {
                col.addView(appGrid(results,
                    if (state.drawerColumns > 0) state.drawerColumns else state.columns))
            }
            // Search extras: settings, actions, contacts (only while searching).
            if (query.isNotBlank()) {
                if (state.searchSettings) {
                    val hits = settingsSearchHits(query)
                    if (hits.isNotEmpty()) {
                        col.addView(spacer(10))
                        val section = card()
                        section.addView(text("SETTINGS & ACTIONS", 13f, cSub, true))
                        for ((label, action) in hits) {
                            section.addView(button(label) { action() }); section.addView(spacer(6))
                        }
                        col.addView(section)
                    }
                }
                val contacts = contactSearchHits(query)
                if (contacts.isNotEmpty()) {
                    col.addView(spacer(10))
                    val section = card()
                    section.addView(text("CONTACTS", 13f, cSub, true))
                    for ((name, number) in contacts) {
                        section.addView(button("$name · $number") {
                            try {
                                startActivity(Intent(Intent.ACTION_DIAL,
                                    Uri.parse("tel:" + Uri.encode(number)))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            } catch (e: Exception) { toast("No dialler found") }
                        }); section.addView(spacer(6))
                    }
                    col.addView(section)
                }
                col.addView(spacer(10))
                col.addView(button("Search the web for “$query”") {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://www.google.com/search?q=" + Uri.encode(query)))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: Exception) { toast("No browser found") }
                })
            }
            col.addView(spacer(12))
            col.addView(row(
                button("App library") { screen = "library"; render() },
                button("Settings") { screen = "settings"; render() }
            ))
            col.addView(spacer(16))
        }
        fill(drawerQuery)
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { drawerQuery = s?.toString() ?: ""; fill(drawerQuery) }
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

    private fun contactSearchHits(query: String): List<Pair<String, String>> {
        if (!state.searchContacts || query.trim().length < 2) return emptyList()
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED)
            return emptyList()
        val out = mutableListOf<Pair<String, String>>()
        var cursor: Cursor? = null
        try {
            cursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER),
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                arrayOf("%" + query.trim() + "%"), null)
            while (cursor != null && cursor.moveToNext() && out.size < 8) {
                val name = cursor.getString(0) ?: continue
                val number = cursor.getString(1) ?: continue
                if (out.none { it.first == name && it.second == number }) out.add(name to number)
            }
        } catch (e: Exception) { /* permission revoked etc. */ } finally { cursor?.close() }
        return out
    }

    private fun renderLibrary() {
        val page = solidPage("App library", "Your apps, grouped automatically")
        val col = scrollColumn(page)
        val visible = apps.filter { it.key !in state.hidden }
        val groups = Core.groupByCategory(visible.map { Triple(it.key, it.label, it.category) })
        if (groups.isEmpty()) {
            val empty = card(); empty.addView(text("No apps found", 16f, cText, true)); col.addView(empty)
        }
        for ((cat, keys) in groups) {
            val section = card()
            section.addView(text(cat.uppercase(), 13f, cSub, true))
            section.addView(spacer(4))
            section.addView(appGrid(keys))
            col.addView(section); col.addView(spacer(10))
        }
        col.addView(button("All apps (drawer)") { screen = "drawer"; render() })
        col.addView(spacer(16))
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

    private fun renderSettings() {
        val page = solidPage("Aura GX6 settings", "Free and unlimited · v$VERSION")
        val col = scrollColumn(page)

        val homeCard = card()
        homeCard.addView(text("HOME SCREEN", 13f, cSub, true))
        homeCard.addView(settingRow("Columns", "Icons across (3–6)", stepButton(state.columns, 3, 6) { state.columns = it }))
        homeCard.addView(settingRow("Rows", "Icons down (4–8)", stepButton(state.rows, 4, 8) { state.rows = it }))
        homeCard.addView(settingRow("Dock apps", "Bottom bar (3–5)", stepButton(state.dockCount, 3, 5) { state.dockCount = it }))
        homeCard.addView(settingRow("Clock", "Slim clock and date on home",
            toggle(state.showServiceCards, "Show clock") { state.showServiceCards = it; render() }))
        homeCard.addView(settingRow("App labels", "Names under icons",
            toggle(state.showLabels, "Show app labels") { state.showLabels = it; render() }))
        homeCard.addView(settingRow("Home pages", "Swipe sideways between pages (1–5)",
            stepButton(state.pageCount, 1, 5) { state.pageCount = it }))
        homeCard.addView(settingRow("Infinite scroll", "Pages wrap around at the ends",
            toggle(state.infiniteScroll, "Infinite scroll") { state.infiniteScroll = it }))
        homeCard.addView(settingRow("Lock layout", "Stop drag/remove/edit changes",
            toggle(state.lockLayout, "Lock layout") { state.lockLayout = it; render() }))
        homeCard.addView(settingRow("Search bar", "On the home screen",
            cycleButton(state.searchBarStyle, listOf("pill", "bar", "minimal", "hidden")) {
                state.searchBarStyle = it }))
        homeCard.addView(sliderRow("Grid padding", "Space around the home grid",
            state.gridPaddingDp, 4, 40, "dp") { state.gridPaddingDp = it })
        homeCard.addView(sliderRow("Wallpaper dim", "Darken/lighten behind icons for readability",
            state.wallpaperDim, 0, 80, "%") { state.wallpaperDim = it })
        homeCard.addView(settingRow("Wallpaper blur", "Android 12+ only; heavier, off by default",
            toggle(state.wallpaperBlur, "Wallpaper blur") { state.wallpaperBlur = it; render() }))
        col.addView(homeCard); col.addView(spacer(10))

        val iconCard = card()
        iconCard.addView(text("ICONS & THEME", 13f, cSub, true))
        iconCard.addView(settingRow("Icon shape", "Original GX shapes",
            cycleButton(state.iconShape, Core.SHAPES) { state.iconShape = it }))
        val sizeLabel = text("${state.iconSizeDp} dp", 15f, cText, true)
        iconCard.addView(settingRow("Icon size", "40–76 dp", sizeLabel))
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
        iconCard.addView(seek)
        iconCard.addView(settingRow("Theme", "Light, dark, AMOLED or follow system (auto)",
            cycleButton(state.theme, Core.THEMES) { state.theme = it }))
        iconCard.addView(settingRow("Accent colour", "Buttons, badges and highlights",
            cycleButton(state.accent, Core.ACCENTS) { state.accent = it }))
        if (state.accent == "custom") iconCard.addView(settingRow("Custom accent", "Any colour",
            colourButton(state.customAccent) { state.customAccent = it.ifBlank { "#D81F26" } }))
        iconCard.addView(settingRow("Background colour", "Settings/drawer background",
            colourButton(state.customBg) { state.customBg = it }))
        iconCard.addView(settingRow("Text colour", "Main text colour",
            colourButton(state.customText) { state.customText = it }))
        iconCard.addView(settingRow("Font", "System fonts only — nothing bundled",
            cycleButton(state.fontFamily, Core.FONTS) { state.fontFamily = it }))
        iconCard.addView(sliderRow("Label size", "App name text size",
            state.labelSizeSp, 9, 18, "sp") { state.labelSizeSp = it })
        iconCard.addView(settingRow("Bold labels", "",
            toggle(state.labelBold, "Bold labels") { state.labelBold = it; render() }))
        iconCard.addView(settingRow("Label shadow", "Helps on busy wallpapers",
            toggle(state.labelShadow, "Label shadow") { state.labelShadow = it; render() }))
        iconCard.addView(sliderRow("Dock icon size", "0 = follow home icon size",
            state.dockIconSizeDp, 0, 76, "dp") { state.dockIconSizeDp = it })
        iconCard.addView(sliderRow("Drawer icon size", "0 = follow home icon size",
            state.drawerIconSizeDp, 0, 76, "dp") { state.drawerIconSizeDp = it })
        iconCard.addView(sliderRow("Folder icon size", "Inside folders; 0 = auto",
            state.folderIconSizeDp, 0, 72, "dp") { state.folderIconSizeDp = it })
        iconCard.addView(settingRow("Dock style", "Floating, bar, minimal or hidden",
            cycleButton(state.dockStyle, listOf("floating", "bar", "minimal", "hidden")) {
                state.dockStyle = it }))
        iconCard.addView(settingRow("Dock labels", "Names in the dock",
            toggle(state.dockLabels, "Dock labels") { state.dockLabels = it; render() }))
        iconCard.addView(settingRow("Dock blur", "Android 12+; heavier, off by default",
            toggle(state.dockBlur, "Dock blur") { state.dockBlur = it; render() }))
        iconCard.addView(settingRow("Drawer style", "Grid or list",
            cycleButton(state.drawerStyle, listOf("grid", "list")) { state.drawerStyle = it }))
        iconCard.addView(settingRow("Drawer columns", "0 = follow home columns",
            stepButton(state.drawerColumns, 0, 6) { state.drawerColumns = it }))
        iconCard.addView(settingRow("Drawer tabs", "All / Recent / Frequent / Groups / Hidden",
            toggle(state.drawerTabs, "Drawer tabs") { state.drawerTabs = it; render() }))
        iconCard.addView(settingRow("Drawer sort", "Alphabetical, recent or frequent first",
            cycleButton(state.drawerSort, listOf("alpha", "recent", "frequent")) {
                state.drawerSort = it }))
        iconCard.addView(settingRow("Folder style", "Preview, solid or outline",
            cycleButton(state.folderStyle, listOf("preview", "solid", "outline")) {
                state.folderStyle = it }))
        iconCard.addView(settingRow("Folder columns", "Apps across inside a folder",
            stepButton(state.folderColumns, 3, 5) { state.folderColumns = it }))
        iconCard.addView(button(
            if (state.iconPackPkg.isBlank()) "Icon pack: system icons"
            else "Icon pack: ${state.iconPackPkg}") { showIconPackPicker() })
        col.addView(iconCard); col.addView(spacer(10))

        val gestureCard = card()
        gestureCard.addView(text("GESTURES", 13f, cSub, true))
        gestureCard.addView(text("Swipe sideways: home pages · Long-press empty space: edit · " +
            "Swipe up on an icon: its assigned app. Lock/shade/recents/screenshot need the " +
            "phone gestures for lock/shade (removed for Play Protect).", 14f, cSub))
        gestureCard.addView(settingRow("Swipe up", "", actionButton(state.swipeUpAction) { state.swipeUpAction = it }))
        gestureCard.addView(settingRow("Swipe down", "", actionButton(state.swipeDownAction) { state.swipeDownAction = it }))
        gestureCard.addView(settingRow("Double-tap", "", actionButton(state.doubleTapAction) {
            state.doubleTapAction = it; state.doubleTapLock = it == "lock" }))
        gestureCard.addView(settingRow("Pinch in", "Fingers together", actionButton(state.pinchInAction) { state.pinchInAction = it }))
        gestureCard.addView(settingRow("Pinch out", "Fingers apart", actionButton(state.pinchOutAction) { state.pinchOutAction = it }))
        gestureCard.addView(settingRow("Two-finger swipe up", "", actionButton(state.twoFingerUpAction) { state.twoFingerUpAction = it }))
        gestureCard.addView(settingRow("Two-finger swipe down", "", actionButton(state.twoFingerDownAction) { state.twoFingerDownAction = it }))
        gestureCard.addView(button("About lock/shade gestures") { showAccessibilitySetup("lock") })
        gestureCard.addView(spacer(6))
        gestureCard.addView(text(
            "Honest limit: Samsung (and other) system gesture bars own swipes from the very screen edge. " +
            "GX6 gestures work from the home-screen area itself; edge swipes still belong to the phone.", 13f, cSub))
        col.addView(gestureCard); col.addView(spacer(10))

        val actionCard = card()
        actionCard.addView(text("HOME, WIDGETS & WALLPAPER", 13f, cSub, true))
        actionCard.addView(button(if (isDefaultHome()) "✓ Aura GX6 is your default home" else "Set Aura GX6 as default home", primary = !isDefaultHome()) {
            requestDefaultHome()
        })
        actionCard.addView(spacer(8))
        actionCard.addView(row(button("Add a widget") { showWidgetPicker() }, button("Change wallpaper") { pickWallpaper() }))
        actionCard.addView(spacer(8))
        actionCard.addView(button("Hidden apps (${state.hidden.size})") { showHiddenApps() })
        actionCard.addView(spacer(8))
        actionCard.addView(button("New folder") {
            val f = Core.createFolder(state, "Folder", null, large = false); save()
            toast("Folder created on home — long-press apps to add them"); screen = "home"; render()
            @Suppress("UNUSED_EXPRESSION") f
        })
        col.addView(actionCard); col.addView(spacer(10))

        val backupCard = card()
        backupCard.addView(text("BACKUP & RESTORE", 13f, cSub, true))
        backupCard.addView(text("Full backup: pages, grid, dock pages, folders, hidden/renamed apps, " +
            "custom icons, gestures, theme, cards and settings in one JSON file. Widgets are listed " +
            "by ID/size and may need re-adding after a restore on a new phone — Android does not let " +
            "a backup move live widgets between phones.", 14f, cSub))
        backupCard.addView(spacer(8))
        backupCard.addView(row(button("Export backup") { exportLayout() }, button("Restore backup") { importLayout() }))
        backupCard.addView(spacer(8))
        backupCard.addView(row(button("Share backup") { shareBackup() },
            button("Restore points") { showRestorePoints() }))
        backupCard.addView(settingRow("Auto backup", "Rotating restore points on this phone (keep 5)",
            toggle(state.autoBackup, "Auto backup") { state.autoBackup = it }))
        backupCard.addView(settingRow("Backup schedule", "Checked when Aura GX6 opens — no background drain",
            cycleButton(state.backupSchedule, listOf("on-change", "daily", "weekly", "off")) {
                state.backupSchedule = it }))
        backupCard.addView(button("Back up now") { writeAutoBackup(); toast("Restore point saved") })
        col.addView(backupCard); col.addView(spacer(10))


        val copyCard = card()
        copyCard.addView(text("COPY OLD LAUNCHER LAYOUT", 13f, cSub, true))
        copyCard.addView(text("Copy your current home screen as close as Android allows: permitted " +
            "favorites, your old launcher's exported backup file, or a smart starter layout. " +
            "Android's sandbox blocks reading another launcher's private layout directly.", 14f, cSub))
        copyCard.addView(spacer(8))
        copyCard.addView(row(button("Copy layout…", primary = true) { showCopyLayout() },
            button("Setup wizard") { showSetupWizard() }))
        col.addView(copyCard); col.addView(spacer(10))

        val cardsCard = card()
        cardsCard.addView(text("CARDS, BADGES & SEARCH", 13f, cSub, true))
        cardsCard.addView(settingRow("Clock card", "",
            toggle(state.showClockCard, "Clock card") { state.showClockCard = it; render() }))
        cardsCard.addView(settingRow("Battery card", "",
            toggle(state.showBatteryCard, "Battery card") { state.showBatteryCard = it; render() }))
        cardsCard.addView(settingRow("Weather card", "No API key/account — opens weather app/search",
            toggle(state.showWeatherCard, "Weather card") { state.showWeatherCard = it; render() }))
        cardsCard.addView(settingRow("Calendar card", "Opens calendar; event reading off in v1.0.1",
            toggle(state.showCalendarCard, "Calendar card") {
                state.showCalendarCard = it; render()
            }))
        cardsCard.addView(settingRow("Quick toggles", "Wi-Fi, Bluetooth, torch and more",
            toggle(state.showQuickToggles, "Quick toggles") { state.showQuickToggles = it; render() }))
        cardsCard.addView(settingRow("Notification badges", "Off in v1.0.1 (Play Protect install fix)",
            cycleButton(state.badgeStyle, listOf("dot", "count", "off")) { state.badgeStyle = it }))
        cardsCard.addView(text("Badges are off in v1.0.1 — notification access was removed so Play Protect lets Aura GX6 install.", 13f, cSub))
        cardsCard.addView(settingRow("Search contacts", "Off in v1.0.1 (Play Protect install fix)",
            toggle(state.searchContacts, "Search contacts") {
                state.searchContacts = false
            }))
        cardsCard.addView(settingRow("Search settings & actions", "Wi-Fi, wallpaper, widgets… in search",
            toggle(state.searchSettings, "Search settings") { state.searchSettings = it }))
        cardsCard.addView(settingRow("Stack widgets", "One widget visible, flip through the stack",
            toggle(state.widgetStack, "Stack widgets") { state.widgetStack = it; render() }))
        col.addView(cardsCard); col.addView(spacer(10))

        val updateCard = card()
        updateCard.addView(text("UPDATES", 13f, cSub, true))
        updateCard.addView(text("Updates come from GitHub Releases ($REPO). Free forever — no ads, no account, no tracking.", 14f, cSub))
        updateCard.addView(spacer(8))
        updateCard.addView(row(
            button("Check for updates", primary = true) { checkForUpdates(manual = true) },
            button("What's new") { showWhatsNew() }
        ))
        col.addView(updateCard); col.addView(spacer(10))

        val crashCard = card()
        crashCard.addView(text("CRASH LOG & SAFE MODE", 13f, cSub, true))
        crashCard.addView(text(
            if (safeMode) "Safe mode is on: widgets, cards and gestures are off so home always opens."
            else "If Aura GX6 ever closes unexpectedly, it reopens in safe mode and saves a crash log here.",
            14f, cSub))
        crashCard.addView(spacer(8))
        crashCard.addView(row(
            button("View crash log") {
                AlertDialog.Builder(this).setTitle("Aura GX6 crash log")
                    .setMessage(crashLogText().takeLast(8000))
                    .setPositiveButton("Share") { _, _ -> shareCrashLog() }
                    .setNegativeButton("Close", null).show()
            },
            button("Share crash log", primary = true) { shareCrashLog() }
        ))
        crashCard.addView(spacer(8))
        crashCard.addView(row(
            button(if (safeMode) "Try normal home" else "Open safe mode") {
                safeMode = !safeMode
                safeReason = if (safeMode) "Safe mode turned on in Settings." else ""
                screen = "home"; render()
            },
            button("Reset layout") { resetLayoutKeepSettings() }
        ))
        crashCard.addView(spacer(8))
        crashCard.addView(button("Clear crash log") {
            try { crashLogFile().delete() } catch (t: Throwable) {}
            toast("Crash log cleared")
        })
        col.addView(crashCard); col.addView(spacer(10))

        val aboutCard = card()
        aboutCard.addView(text("ABOUT", 13f, cSub, true))
        aboutCard.addView(text("Aura GX6 v$VERSION\nCreated by GeniusX6 (Adhip Pandey).\nFree and unlimited. MIT licence.", 15f, cText))
        aboutCard.addView(spacer(6))
        aboutCard.addView(text(
            "Independent and unofficial. Not affiliated with, endorsed by, or sponsored by Apple, Samsung, " +
            "Google, Huawei or any other launcher maker. All product names are trademarks of their owners, " +
            "used only to describe compatibility. Every icon, name and layout in Aura GX6 is original.", 13f, cSub))
        aboutCard.addView(spacer(8))
        aboutCard.addView(row(button("Licences") { showLicences() }, button("Show tips again") { showTips() }))
        col.addView(aboutCard); col.addView(spacer(20))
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
                "• Long-press empty space for edit, widgets, wallpaper and settings\n" +
                "• Swipe past the last page for app library\n" +
                "• Long-press any app: home/dock, folders, hide, rename, custom icon,\n" +
                "  swipe-up app, shortcuts, app info\n" +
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

    private fun requestPermissionIfNeeded(permission: String) {
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            try { requestPermissions(arrayOf(permission), REQ_PERM) } catch (e: Exception) {}
        }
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

    // ---------- updater (GitHub Releases) ----------
    private fun checkForUpdates(manual: Boolean) {
        Thread {
            var message: String? = null
            var release: ReleaseInfo? = null
            try {
                val conn = URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection
                conn.setRequestProperty("Accept", "application/vnd.github+json")
                conn.setRequestProperty("User-Agent", "GX6-Launcher/$VERSION")
                conn.connectTimeout = 8000; conn.readTimeout = 8000
                if (conn.responseCode == 404) message = "No releases published yet for Aura GX6. You are on v$VERSION."
                else if (conn.responseCode != 200) message = "Update check failed (HTTP ${conn.responseCode}). Try again later."
                else {
                    val body = conn.inputStream.bufferedReader().readText()
                    release = UpdateLogic.parseRelease(body)
                    if (release == null) message = "Update check failed — could not read the release info."
                }
                conn.disconnect()
            } catch (e: Exception) {
                message = "Update check failed — no connection? (${e.message})"
            }
            handler.post {
                if (isFinishing || isDestroyed) return@post
                val rel = release
                when {
                    rel != null && UpdateLogic.isNewer(rel.version, VERSION) -> showUpdateDialog(rel)
                    rel != null -> if (manual) AlertDialog.Builder(this)
                        .setTitle("You are up to date")
                        .setMessage("Aura GX6 v$VERSION is the latest release.")
                        .setPositiveButton("OK", null).show()
                    manual && message != null -> AlertDialog.Builder(this)
                        .setTitle("Check for updates").setMessage(message)
                        .setPositiveButton("OK", null).show()
                }
            }
        }.start()
    }

    private fun showUpdateDialog(rel: ReleaseInfo) {
        val notes = UpdateLogic.notesSummary(rel.notes)
        AlertDialog.Builder(this)
            .setTitle("Update available: v${rel.version}")
            .setMessage("You have v$VERSION." + if (notes.isNotBlank()) "\n\n$notes" else "")
            .setPositiveButton(if (rel.apk != null) "Download & install" else "Open releases") { _, _ ->
                if (rel.apk != null) downloadAndInstall(rel) else openReleasesPage()
            }
            .setNegativeButton("Later", null)
            .show()
    }

    private fun openReleasesPage() {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/$REPO/releases")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (e: Exception) { toast("Open github.com/$REPO/releases") }
    }

    private fun downloadAndInstall(rel: ReleaseInfo) {
        val apk = rel.apk ?: return
        toast("Downloading v${rel.version}…")
        Thread {
            try {
                val dir = File(cacheDir, "updates").apply { mkdirs() }
                val file = File(dir, apk.name)
                val conn = URL(apk.downloadUrl).openConnection() as HttpURLConnection
                conn.setRequestProperty("User-Agent", "GX6-Launcher/$VERSION")
                conn.connectTimeout = 10000; conn.readTimeout = 30000
                conn.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
                conn.disconnect()
                handler.post {
                    if (isFinishing || isDestroyed) return@post
                    try {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(ApkProvider.uriFor(file), "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(intent)
                    } catch (e: Exception) {
                        toast("Downloaded, but install could not start. Allow “Install unknown apps” for Aura GX6, or get it from GitHub Releases.")
                    }
                }
            } catch (e: Exception) {
                handler.post { toast("Download failed: ${e.message}") }
            }
        }.start()
    }
}
