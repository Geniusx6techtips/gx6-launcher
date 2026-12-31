// Aura GX6 — pure layout/settings logic (v1.0).
// Original code by GeniusX6 (Adhip Pandey). Free and unlimited, MIT.
// No Android imports: JVM-testable. Generic launcher concepts only
// (grids, docks, folders, drawers) — no copied assets, names, layouts
// or trade dress from any other launcher or phone maker.
package com.geniusx6.gx6launcher

data class Folder(val id: String, var name: String, val apps: MutableList<String> = mutableListOf(), var large: Boolean = false)

/** One home-screen slot: either an app component key "pkg/class" or a folder id. */
data class HomeItem(val kind: String, val ref: String, var page: Int = 0) { // kind: "app" | "folder" | "shortcut"
    companion object {
        fun app(key: String, page: Int = 0) = HomeItem("app", key, page)
        fun folder(id: String, page: Int = 0) = HomeItem("folder", id, page)
        fun shortcut(ref: String, page: Int = 0) = HomeItem("shortcut", ref, page) // ref = "pkg|shortcutId|label"
    }
}

data class ImportedLayout(
    val home: MutableList<HomeItem> = mutableListOf(),
    val dock: MutableList<String> = mutableListOf(),
    val folders: MutableList<Folder> = mutableListOf(),
    var columns: Int = 0, var rows: Int = 0,
    var source: String = "generic backup", var found: Int = 0, var skipped: Int = 0
)

data class LauncherState(
    var columns: Int = 4,
    var rows: Int = 5,
    var dockCount: Int = 4,
    var iconSizeDp: Int = 58,
    var iconShape: String = "squircle", // squircle|circle|rounded|square|teardrop
    var showLabels: Boolean = true,
    var theme: String = "system",       // system|light|dark
    var showServiceCards: Boolean = true,
    var doubleTapLock: Boolean = true,
    var home: MutableList<HomeItem> = mutableListOf(),
    var dock: MutableList<String> = mutableListOf(),
    var folders: MutableList<Folder> = mutableListOf(),
    var hidden: MutableSet<String> = mutableSetOf(),
    var widgetIds: MutableList<Int> = mutableListOf(),
    var tipsSeen: Boolean = false,
    var seeded: Boolean = false,
    // --- pages / dock pages ---
    var pageCount: Int = 3,
    var currentPage: Int = 0,
    var dockPage: Int = 0,                       // 0 = dock, 1 = dockExtra
    var dockExtra: MutableList<String> = mutableListOf(),
    var infiniteScroll: Boolean = false,
    var lockLayout: Boolean = false,
    // --- theme / appearance ---
    var accent: String = "red",                  // red|sky|green|violet|amber|pink|custom
    var customAccent: String = "#D81F26",
    var customBg: String = "",                   // "" = theme default, else #RRGGBB
    var customText: String = "",
    var fontFamily: String = "sans",             // sans|serif|mono|condensed
    var labelSizeSp: Int = 12,
    var labelBold: Boolean = false,
    var labelShadow: Boolean = true,
    var gridPaddingDp: Int = 16,
    var dockStyle: String = "floating",          // floating|bar|minimal|hidden
    var dockLabels: Boolean = false,
    var dockBlur: Boolean = false,              // frosted fill only; render-effect blur removed v2.0
    var drawerStyle: String = "grid",            // grid|list
    var drawerColumns: Int = 0,                  // 0 = follow home columns
    var drawerTabs: Boolean = true,
    var drawerSort: String = "alpha",            // alpha|recent|frequent
    var folderStyle: String = "preview",         // preview|solid|outline
    var folderColumns: Int = 4,
    var searchBarStyle: String = "pill",         // pill|bar|minimal|hidden
    var wallpaperDim: Int = 0,                  // 0..80 scrim strength
    var wallpaperBlur: Boolean = false,          // Android 12+ window blur behind (off default)
    var iconPackPkg: String = "",                // "" = system icons
    // --- per-area icon sizes (0 = follow iconSizeDp) ---
    var dockIconSizeDp: Int = 0,
    var drawerIconSizeDp: Int = 0,
    var folderIconSizeDp: Int = 0,
    // --- gestures (action ids in Core.ACTIONS) ---
    var swipeUpAction: String = "drawer",
    var swipeDownAction: String = "search",
    var doubleTapAction: String = "lock",
    var pinchInAction: String = "library",
    var pinchOutAction: String = "edit",
    var twoFingerUpAction: String = "settings",
    var twoFingerDownAction: String = "shade",
    // --- cards / badges / search ---
    var showClockCard: Boolean = true,
    var showBatteryCard: Boolean = false,
    var showWeatherCard: Boolean = false,
    var weatherCity: String = "",
    var showCalendarCard: Boolean = false,
    var showQuickToggles: Boolean = false,
    var badgeStyle: String = "dot",              // dot|count|off (needs notification access)
    var searchContacts: Boolean = false,         // optional READ_CONTACTS
    var searchSettings: Boolean = true,
    // --- widgets ---
    var widgetHeights: MutableMap<Int, Int> = mutableMapOf(), // widgetId -> dp
    var widgetStack: Boolean = false,
    var widgetStackIndex: Int = 0,
    // --- per-app customisation / usage ---
    var renames: MutableMap<String, String> = mutableMapOf(),       // key -> label
    var customIcons: MutableMap<String, String> = mutableMapOf(),   // key -> other app key whose icon to use
    var swipeActions: MutableMap<String, String> = mutableMapOf(),  // key -> app key to open on icon swipe-up
    var launchCounts: MutableMap<String, Int> = mutableMapOf(),
    var lastLaunch: MutableMap<String, Long> = mutableMapOf(),
    // --- backup / wizard ---
    var autoBackup: Boolean = true,
    var backupSchedule: String = "on-change",    // on-change|daily|weekly|off (checked on open; no background service)
    var lastAutoBackup: Long = 0,
    var wizardDone: Boolean = false,
    var scrollEffect: String = "slide", // slide|fade|scale|none (page change)
    // --- v3.0 best-in-class pass ---
    var homePage: Int = 0,               // page the Home button returns to
    var preset: String = "clean",        // clean|pro|compact|large|custom
    var haptics: Boolean = true,
    var animations: String = "full",     // full|reduced|off
    var drawerAlphabet: Boolean = true,  // A-Z scrubber rail in drawer
    var drawerBackground: String = "solid", // solid|frosted|clear
    var labelLines: Int = 1,             // 1|2
    var searchProvider: String = "web",  // web|none (web search row in drawer)
    var designVersion: Int = 4 // 4 = v3.0 best-in-class pass
) {
    fun folder(id: String): Folder? = folders.firstOrNull { it.id == id }
    fun capacity(): Int = columns * rows
}

object Core {
    val SHAPES = listOf("squircle", "circle", "rounded", "square", "teardrop", "hexagon", "diamond")
    val THEMES = listOf("system", "light", "dark", "amoled")
    val ACCENTS = listOf("red", "sky", "green", "violet", "amber", "pink", "dynamic", "custom")
    val PRESETS = listOf("clean", "pro", "compact", "large", "custom")
    val FONTS = listOf("sans", "serif", "mono", "condensed")
    val SCROLL_EFFECTS = listOf("slide", "fade", "scale", "none")
    val ACTIONS = listOf("none", "drawer", "search", "library", "settings", "edit", "lock",
        "shade", "quicksettings", "recents", "wallpaper", "widgets", "screenshot", "home")
    const val MAX_FOLDER_APPS = 48

    fun clampState(s: LauncherState): LauncherState {
        s.columns = s.columns.coerceIn(3, 6)
        s.rows = s.rows.coerceIn(4, 8)
        s.dockCount = s.dockCount.coerceIn(3, 5)
        s.iconSizeDp = s.iconSizeDp.coerceIn(40, 76)
        if (s.iconShape !in SHAPES) s.iconShape = "squircle"
        if (s.theme !in THEMES) s.theme = "system"
        s.pageCount = s.pageCount.coerceIn(1, 5)
        s.currentPage = s.currentPage.coerceIn(0, s.pageCount - 1)
        s.homePage = s.homePage.coerceIn(0, s.pageCount - 1)
        if (s.preset !in PRESETS) s.preset = "custom"
        if (s.animations !in listOf("full", "reduced", "off")) s.animations = "full"
        if (s.drawerBackground !in listOf("solid", "frosted", "clear")) s.drawerBackground = "solid"
        s.labelLines = s.labelLines.coerceIn(1, 2)
        if (s.searchProvider !in listOf("web", "none")) s.searchProvider = "web"
        s.dockPage = s.dockPage.coerceIn(0, 1)
        s.dockExtra = s.dockExtra.distinct().take(s.dockCount).toMutableList()
        if (s.accent !in ACCENTS) s.accent = "red"
        if (s.fontFamily !in FONTS) s.fontFamily = "sans"
        s.labelSizeSp = s.labelSizeSp.coerceIn(9, 18)
        s.gridPaddingDp = s.gridPaddingDp.coerceIn(4, 40)
        if (s.dockStyle !in listOf("floating", "bar", "minimal", "hidden")) s.dockStyle = "floating"
        if (s.drawerStyle !in listOf("grid", "list")) s.drawerStyle = "grid"
        s.drawerColumns = s.drawerColumns.coerceIn(0, 6)
        if (s.drawerSort !in listOf("alpha", "recent", "frequent")) s.drawerSort = "alpha"
        if (s.folderStyle !in listOf("preview", "solid", "outline")) s.folderStyle = "preview"
        s.folderColumns = s.folderColumns.coerceIn(3, 5)
        if (s.searchBarStyle !in listOf("pill", "bar", "minimal", "hidden")) s.searchBarStyle = "pill"
        s.wallpaperDim = s.wallpaperDim.coerceIn(0, 80)
        s.dockIconSizeDp = if (s.dockIconSizeDp == 0) 0 else s.dockIconSizeDp.coerceIn(36, 76)
        s.drawerIconSizeDp = if (s.drawerIconSizeDp == 0) 0 else s.drawerIconSizeDp.coerceIn(36, 76)
        s.folderIconSizeDp = if (s.folderIconSizeDp == 0) 0 else s.folderIconSizeDp.coerceIn(32, 72)
        for (a in listOf(s.swipeUpAction, s.swipeDownAction, s.doubleTapAction, s.pinchInAction,
            s.pinchOutAction, s.twoFingerUpAction, s.twoFingerDownAction)) { /* validated below */ }
        if (s.swipeUpAction !in ACTIONS) s.swipeUpAction = "drawer"
        if (s.swipeDownAction !in ACTIONS) s.swipeDownAction = "search"
        if (s.doubleTapAction !in ACTIONS) s.doubleTapAction = "lock"
        if (s.pinchInAction !in ACTIONS) s.pinchInAction = "library"
        if (s.pinchOutAction !in ACTIONS) s.pinchOutAction = "edit"
        if (s.twoFingerUpAction !in ACTIONS) s.twoFingerUpAction = "settings"
        if (s.twoFingerDownAction !in ACTIONS) s.twoFingerDownAction = "shade"
        if (s.badgeStyle !in listOf("dot", "count", "off")) s.badgeStyle = "off"
        // Badges/contacts/calendar reading stay OFF: notification access and
        // READ_CONTACTS/READ_CALENDAR hard-block sideload installs (Play Protect).
        s.badgeStyle = "off"; s.searchContacts = false
        if (s.scrollEffect !in SCROLL_EFFECTS) s.scrollEffect = "slide"
        if (s.backupSchedule !in listOf("on-change", "daily", "weekly", "off")) s.backupSchedule = "on-change"
        s.widgetStackIndex = if (s.widgetIds.isEmpty()) 0 else s.widgetStackIndex.coerceIn(0, s.widgetIds.size - 1)
        for (item in s.home) item.page = item.page.coerceIn(0, s.pageCount - 1)
        // De-dupe home/dock, drop folder refs that no longer exist.
        val seen = mutableSetOf<String>()
        s.home = s.home.filter { item ->
            val ok = item.kind != "folder" || s.folder(item.ref) != null
            ok && seen.add(item.kind + ":" + item.ref)
        }.toMutableList()
        s.dock = s.dock.distinct().take(s.dockCount).toMutableList()
        for (f in s.folders) {
            val dedup = f.apps.distinct().take(MAX_FOLDER_APPS)
            f.apps.clear(); f.apps.addAll(dedup)
            if (f.name.isBlank()) f.name = "Folder"
        }
        s.widgetIds = s.widgetIds.filter { it >= 0 }.distinct().take(12).toMutableList()
        s.widgetHeights.entries.removeAll { it.key < 0 }
        // Corrupt/foreign state must never crash startup: drop nonsense refs.
        s.home = s.home.filter { it.ref.isNotBlank() && it.kind in listOf("app", "folder", "shortcut") }
            .take(200).toMutableList()
        s.dock = s.dock.filter { it.isNotBlank() }.toMutableList()
        s.dockExtra = s.dockExtra.filter { it.isNotBlank() }.toMutableList()
        val folderIds = mutableSetOf<String>()
        s.folders = s.folders.filter { it.id.isNotBlank() && folderIds.add(it.id) }
            .take(60).toMutableList()
        for (f in s.folders) {
            val clean = f.apps.filter { it.isNotBlank() }.distinct().take(MAX_FOLDER_APPS)
            f.apps.clear(); f.apps.addAll(clean)
        }
        if (s.iconPackPkg.isNotBlank() && !s.iconPackPkg.contains('.')) s.iconPackPkg = ""
        return s
    }

    /** Move home item from index to index (drag rearrange). Returns true if changed. */
    fun moveHome(s: LauncherState, from: Int, to: Int): Boolean {
        if (from !in s.home.indices || to !in s.home.indices || from == to) return false
        val item = s.home.removeAt(from); s.home.add(to, item); return true
    }

    fun pageItems(s: LauncherState, page: Int): List<HomeItem> = s.home.filter { it.page == page }

    fun addToHome(s: LauncherState, key: String, page: Int = s.currentPage): Boolean {
        if (s.home.any { it.kind == "app" && it.ref == key }) return false
        if (pageItems(s, page).size >= s.capacity()) return false
        s.home.add(HomeItem.app(key, page)); s.hidden.remove(key); return true
    }

    fun recordLaunch(s: LauncherState, key: String, now: Long) {
        s.launchCounts[key] = (s.launchCounts[key] ?: 0) + 1
        s.lastLaunch[key] = now
    }

    fun recentApps(s: LauncherState, keys: List<String>, limit: Int = 24): List<String> =
        keys.filter { (s.lastLaunch[it] ?: 0) > 0 }.sortedByDescending { s.lastLaunch[it] ?: 0 }.take(limit)

    fun frequentApps(s: LauncherState, keys: List<String>, limit: Int = 24): List<String> =
        keys.filter { (s.launchCounts[it] ?: 0) > 0 }
            .sortedWith(compareByDescending<String> { s.launchCounts[it] ?: 0 }.thenBy { it }).take(limit)

    fun addToDock(s: LauncherState, key: String): Boolean {
        if (key in s.dock) return false
        if (s.dock.size >= s.dockCount) s.dock.removeAt(0) // oldest makes room, caller warns
        s.dock.add(key); s.hidden.remove(key); return true
    }

    fun createFolder(s: LauncherState, name: String, firstApp: String?, large: Boolean = false): Folder {
        var n = s.folders.size + 1
        while (s.folder("f$n") != null) n++
        val f = Folder("f$n", name.ifBlank { "Folder" }, mutableListOf(), large)
        if (firstApp != null) f.apps.add(firstApp)
        s.folders.add(f)
        // Replace the app's home slot with the folder, else append.
        val idx = if (firstApp == null) -1 else s.home.indexOfFirst { it.kind == "app" && it.ref == firstApp }
        if (idx >= 0) s.home[idx] = HomeItem.folder(f.id)
        else if (pageItems(s, s.currentPage).size < s.capacity()) s.home.add(HomeItem.folder(f.id, s.currentPage))
        return f
    }

    fun addToFolder(s: LauncherState, folderId: String, key: String): Boolean {
        val f = s.folder(folderId) ?: return false
        if (key in f.apps || f.apps.size >= MAX_FOLDER_APPS) return false
        f.apps.add(key)
        s.home.removeAll { it.kind == "app" && it.ref == key }
        s.hidden.remove(key); return true
    }

    fun removeFolder(s: LauncherState, folderId: String, keepAppsOnHome: Boolean) {
        val f = s.folder(folderId) ?: return
        val idx = s.home.indexOfFirst { it.kind == "folder" && it.ref == folderId }
        s.home.removeAll { it.kind == "folder" && it.ref == folderId }
        if (keepAppsOnHome) {
            var at = if (idx < 0) s.home.size else idx
            for (key in f.apps) {
                if (pageItems(s, s.currentPage).size >= s.capacity()) break
                if (s.home.none { it.kind == "app" && it.ref == key }) s.home.add(at++, HomeItem.app(key))
            }
        }
        s.folders.remove(f)
    }

    /** Case-insensitive search, best first: exact, prefix, word-prefix,
     *  substring, initials, subsequence, package. One pass + sort — no
     *  quadratic contains checks, safe on huge app lists per keystroke. */
    fun searchApps(labels: Map<String, String>, query: String): List<String> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return labels.keys.sortedBy { (labels[it] ?: it).lowercase() }
        fun isSubsequence(needle: String, hay: String): Boolean {
            var i = 0
            for (c in hay) if (i < needle.length && c == needle[i]) i++
            return i == needle.length
        }
        val scored = ArrayList<Pair<Int, String>>(labels.size)
        for ((key, raw) in labels) {
            val label = raw.lowercase()
            val initials = label.split(' ', '-', '_').mapNotNull { it.firstOrNull() }
                .joinToString("")
            val score = when {
                label == q -> 0
                label.startsWith(q) -> 1
                label.split(' ', '-', '_').any { it.startsWith(q) } -> 2
                label.contains(q) -> 3
                initials.startsWith(q) -> 4
                isSubsequence(q, label) -> 5
                key.lowercase().contains(q) -> 6
                else -> -1
            }
            if (score >= 0) scored.add(score to key)
        }
        return scored.sortedWith(compareBy({ it.first },
            { (labels[it.second] ?: it.second).lowercase() })).map { it.second }
    }

    // Android ApplicationInfo.category values (kept as ints so this stays pure).
    // -1 undefined, 0 game, 1 audio, 2 video, 3 image, 4 social, 5 news,
    // 6 maps, 7 productivity, 8 accessibility.
    fun categoryFor(androidCategory: Int, label: String, pkg: String): String {
        when (androidCategory) {
            0 -> return "Games"; 1, 2, 3 -> return "Media"; 4 -> return "Social"
            5 -> return "News & reading"; 6 -> return "Travel & maps"
            7 -> return "Productivity"; 8 -> return "Accessibility"
        }
        val hay = (label + " " + pkg).lowercase()
        fun has(vararg words: String) = words.any { hay.contains(it) }
        return when {
            has("camera", "photo", "gallery", "music", "video", "player", "spotify", "youtube", "netflix", "podcast") -> "Media"
            has("whatsapp", "messenger", "telegram", "signal", "facebook", "instagram", "twitter", "threads", "discord", "chat") -> "Social"
            has("bank", "pay", "wallet", "finance", "shop", "store", "amazon", "ebay") -> "Money & shopping"
            has("map", "travel", "flight", "hotel", "uber", "weather") -> "Travel & maps"
            has("mail", "gmail", "calendar", "note", "doc", "drive", "office", "clock", "calculator") -> "Productivity"
            has("game", "play games", "puzzle", "racing") -> "Games"
            has("health", "fitness", "medical", "doctor") -> "Health"
            has("settings", "files", "file manager", "browser", "chrome", "phone", "contacts", "messages") -> "Essentials"
            else -> "Other"
        }
    }

    val CATEGORY_ORDER = listOf(
        "Essentials", "Social", "Media", "Productivity", "Money & shopping",
        "Travel & maps", "Health", "News & reading", "Games", "Accessibility", "Other"
    )

    fun groupByCategory(apps: List<Triple<String, String, Int>>): List<Pair<String, List<String>>> {
        // Triple = (componentKey, label, androidCategory)
        val byCat = apps.groupBy { categoryFor(it.third, it.second, it.first.substringBefore('/')) }
        return CATEGORY_ORDER.mapNotNull { cat ->
            val items = byCat[cat]?.sortedBy { it.second.lowercase() }?.map { it.first }
            if (items.isNullOrEmpty()) null else cat to items
        }
    }

    // ---- Backup / restore JSON (format 2; format 1 files still restore) ----
    fun toJson(s: LauncherState): String {
        val sb = StringBuilder()
        sb.append("{\"app\":\"gx6-launcher\",\"displayName\":\"Aura GX6\",\"format\":2")
        fun n(k: String, v: Any) { sb.append(",\"").append(k).append("\":").append(v) }
        fun str(k: String, v: String) { sb.append(",\"").append(k).append("\":").append(q(v)) }
        n("columns", s.columns); n("rows", s.rows); n("dockCount", s.dockCount)
        n("iconSizeDp", s.iconSizeDp); str("iconShape", s.iconShape)
        n("showLabels", s.showLabels); str("theme", s.theme)
        n("showServiceCards", s.showServiceCards); n("doubleTapLock", s.doubleTapLock)
        n("tipsSeen", s.tipsSeen); n("seeded", s.seeded); n("wizardDone", s.wizardDone); n("designVersion", s.designVersion)
        n("pageCount", s.pageCount); n("currentPage", s.currentPage); n("dockPage", s.dockPage)
        n("infiniteScroll", s.infiniteScroll); n("lockLayout", s.lockLayout)
        str("accent", s.accent); str("customAccent", s.customAccent)
        str("customBg", s.customBg); str("customText", s.customText)
        str("fontFamily", s.fontFamily); n("labelSizeSp", s.labelSizeSp)
        n("labelBold", s.labelBold); n("labelShadow", s.labelShadow)
        n("gridPaddingDp", s.gridPaddingDp); str("dockStyle", s.dockStyle)
        n("dockLabels", s.dockLabels); n("dockBlur", s.dockBlur)
        str("drawerStyle", s.drawerStyle); n("drawerColumns", s.drawerColumns)
        n("drawerTabs", s.drawerTabs); str("drawerSort", s.drawerSort)
        str("folderStyle", s.folderStyle); n("folderColumns", s.folderColumns)
        str("searchBarStyle", s.searchBarStyle); n("wallpaperDim", s.wallpaperDim)
        n("wallpaperBlur", s.wallpaperBlur); str("iconPackPkg", s.iconPackPkg)
        n("dockIconSizeDp", s.dockIconSizeDp); n("drawerIconSizeDp", s.drawerIconSizeDp)
        n("folderIconSizeDp", s.folderIconSizeDp)
        str("swipeUpAction", s.swipeUpAction); str("swipeDownAction", s.swipeDownAction)
        str("doubleTapAction", s.doubleTapAction); str("pinchInAction", s.pinchInAction)
        str("pinchOutAction", s.pinchOutAction); str("twoFingerUpAction", s.twoFingerUpAction)
        str("twoFingerDownAction", s.twoFingerDownAction)
        n("showClockCard", s.showClockCard); n("showBatteryCard", s.showBatteryCard)
        n("showWeatherCard", s.showWeatherCard); str("weatherCity", s.weatherCity)
        n("showCalendarCard", s.showCalendarCard); n("showQuickToggles", s.showQuickToggles)
        str("badgeStyle", s.badgeStyle); n("searchContacts", s.searchContacts)
        n("searchSettings", s.searchSettings); n("widgetStack", s.widgetStack)
        n("widgetStackIndex", s.widgetStackIndex); n("autoBackup", s.autoBackup)
        str("backupSchedule", s.backupSchedule); n("lastAutoBackup", s.lastAutoBackup)
        str("scrollEffect", s.scrollEffect)
        n("homePage", s.homePage); str("preset", s.preset); n("haptics", s.haptics)
        str("animations", s.animations); n("drawerAlphabet", s.drawerAlphabet)
        str("drawerBackground", s.drawerBackground); n("labelLines", s.labelLines)
        str("searchProvider", s.searchProvider)
        sb.append(",\"home\":[").append(s.home.joinToString(",") {
            "{\"k\":${q(it.kind)},\"r\":${q(it.ref)},\"p\":${it.page}}" }).append("]")
        sb.append(",\"dock\":[").append(s.dock.joinToString(",") { q(it) }).append("]")
        sb.append(",\"dockExtra\":[").append(s.dockExtra.joinToString(",") { q(it) }).append("]")
        sb.append(",\"hidden\":[").append(s.hidden.sorted().joinToString(",") { q(it) }).append("]")
        sb.append(",\"widgetIds\":[").append(s.widgetIds.joinToString(",")).append("]")
        sb.append(",\"widgetHeights\":{").append(
            s.widgetHeights.entries.joinToString(",") { "${q(it.key.toString())}:${it.value}" }).append("}")
        fun strMap(k: String, m: Map<String, String>) {
            sb.append(",\"").append(k).append("\":{")
                .append(m.entries.joinToString(",") { "${q(it.key)}:${q(it.value)}" }).append("}")
        }
        strMap("renames", s.renames); strMap("customIcons", s.customIcons); strMap("swipeActions", s.swipeActions)
        sb.append(",\"launchCounts\":{").append(
            s.launchCounts.entries.joinToString(",") { "${q(it.key)}:${it.value}" }).append("}")
        sb.append(",\"lastLaunch\":{").append(
            s.lastLaunch.entries.joinToString(",") { "${q(it.key)}:${it.value}" }).append("}")
        sb.append(",\"folders\":[")
        sb.append(s.folders.joinToString(",") { f ->
            "{\"id\":${q(f.id)},\"name\":${q(f.name)},\"large\":${f.large},\"apps\":[${f.apps.joinToString(",") { q(it) }}]}"
        })
        sb.append("]}")
        return sb.toString()
    }

    fun fromJson(text: String): LauncherState? {
        val root = try { MiniJson.parse(text) as? Map<*, *> ?: return null } catch (t: Throwable) { return null }
        if ((root["app"] as? String) != "gx6-launcher") return null
        val s = LauncherState()
        fun int(k: String, d: Int) = (root[k] as? Number)?.toInt() ?: d
        fun long(k: String, d: Long) = (root[k] as? Number)?.toLong() ?: d
        fun bool(k: String, d: Boolean) = (root[k] as? Boolean) ?: d
        fun str(k: String, d: String) = (root[k] as? String) ?: d
        s.columns = int("columns", 4); s.rows = int("rows", 5); s.dockCount = int("dockCount", 4)
        s.iconSizeDp = int("iconSizeDp", 58); s.iconShape = str("iconShape", "squircle")
        s.showLabels = bool("showLabels", true); s.theme = str("theme", "system")
        s.showServiceCards = bool("showServiceCards", true); s.doubleTapLock = bool("doubleTapLock", true)
        s.tipsSeen = bool("tipsSeen", false); s.seeded = bool("seeded", false)
        s.wizardDone = bool("wizardDone", s.seeded)
        s.designVersion = int("designVersion", 0)
        s.pageCount = int("pageCount", 3); s.currentPage = int("currentPage", 0); s.dockPage = int("dockPage", 0)
        s.infiniteScroll = bool("infiniteScroll", false); s.lockLayout = bool("lockLayout", false)
        s.accent = str("accent", "red"); s.customAccent = str("customAccent", "#D81F26")
        s.customBg = str("customBg", ""); s.customText = str("customText", "")
        s.fontFamily = str("fontFamily", "sans"); s.labelSizeSp = int("labelSizeSp", 12)
        s.labelBold = bool("labelBold", false); s.labelShadow = bool("labelShadow", true)
        s.gridPaddingDp = int("gridPaddingDp", 16); s.dockStyle = str("dockStyle", "floating")
        s.dockLabels = bool("dockLabels", false); s.dockBlur = bool("dockBlur", true)
        s.drawerStyle = str("drawerStyle", "grid"); s.drawerColumns = int("drawerColumns", 0)
        s.drawerTabs = bool("drawerTabs", true); s.drawerSort = str("drawerSort", "alpha")
        s.folderStyle = str("folderStyle", "preview"); s.folderColumns = int("folderColumns", 4)
        s.searchBarStyle = str("searchBarStyle", "pill"); s.wallpaperDim = int("wallpaperDim", 0)
        s.wallpaperBlur = bool("wallpaperBlur", false); s.iconPackPkg = str("iconPackPkg", "")
        s.dockIconSizeDp = int("dockIconSizeDp", 0); s.drawerIconSizeDp = int("drawerIconSizeDp", 0)
        s.folderIconSizeDp = int("folderIconSizeDp", 0)
        s.swipeUpAction = str("swipeUpAction", "drawer"); s.swipeDownAction = str("swipeDownAction", "search")
        s.doubleTapAction = str("doubleTapAction", if (s.doubleTapLock) "lock" else "none")
        s.pinchInAction = str("pinchInAction", "library"); s.pinchOutAction = str("pinchOutAction", "edit")
        s.twoFingerUpAction = str("twoFingerUpAction", "settings")
        s.twoFingerDownAction = str("twoFingerDownAction", "shade")
        s.showClockCard = bool("showClockCard", true); s.showBatteryCard = bool("showBatteryCard", false)
        s.showWeatherCard = bool("showWeatherCard", false); s.weatherCity = str("weatherCity", "")
        s.showCalendarCard = bool("showCalendarCard", false); s.showQuickToggles = bool("showQuickToggles", false)
        s.badgeStyle = str("badgeStyle", "dot"); s.searchContacts = bool("searchContacts", false)
        s.searchSettings = bool("searchSettings", true); s.widgetStack = bool("widgetStack", false)
        s.widgetStackIndex = int("widgetStackIndex", 0); s.autoBackup = bool("autoBackup", true)
        s.backupSchedule = str("backupSchedule", "on-change"); s.lastAutoBackup = long("lastAutoBackup", 0)
        s.scrollEffect = str("scrollEffect", "slide")
        s.homePage = int("homePage", 0); s.preset = str("preset", "custom")
        s.haptics = bool("haptics", true); s.animations = str("animations", "full")
        s.drawerAlphabet = bool("drawerAlphabet", true)
        s.drawerBackground = str("drawerBackground", "solid")
        s.labelLines = int("labelLines", 1); s.searchProvider = str("searchProvider", "web")
        (root["home"] as? List<*>)?.forEach { item ->
            val m = item as? Map<*, *> ?: return@forEach
            val k = m["k"] as? String ?: return@forEach
            val r = m["r"] as? String ?: return@forEach
            val pg = (m["p"] as? Number)?.toInt() ?: 0
            if (k == "app" || k == "folder" || k == "shortcut") s.home.add(HomeItem(k, r, pg))
        }
        (root["dock"] as? List<*>)?.forEach { (it as? String)?.let { v -> s.dock.add(v) } }
        (root["dockExtra"] as? List<*>)?.forEach { (it as? String)?.let { v -> s.dockExtra.add(v) } }
        (root["hidden"] as? List<*>)?.forEach { (it as? String)?.let { v -> s.hidden.add(v) } }
        (root["widgetIds"] as? List<*>)?.forEach { (it as? Number)?.let { v -> s.widgetIds.add(v.toInt()) } }
        (root["widgetHeights"] as? Map<*, *>)?.forEach { (k, v) ->
            val id = (k as? String)?.toIntOrNull(); val h = (v as? Number)?.toInt()
            if (id != null && h != null) s.widgetHeights[id] = h.coerceIn(60, 420)
        }
        fun strMap(k: String, into: MutableMap<String, String>) {
            (root[k] as? Map<*, *>)?.forEach { (kk, v) ->
                if (kk is String && v is String) into[kk] = v
            }
        }
        strMap("renames", s.renames); strMap("customIcons", s.customIcons); strMap("swipeActions", s.swipeActions)
        (root["launchCounts"] as? Map<*, *>)?.forEach { (k, v) ->
            if (k is String && v is Number) s.launchCounts[k] = v.toInt()
        }
        (root["lastLaunch"] as? Map<*, *>)?.forEach { (k, v) ->
            if (k is String && v is Number) s.lastLaunch[k] = v.toLong()
        }
        (root["folders"] as? List<*>)?.forEach { item ->
            val m = item as? Map<*, *> ?: return@forEach
            val id = m["id"] as? String ?: return@forEach
            val f = Folder(id, (m["name"] as? String) ?: "Folder",
                mutableListOf(), (m["large"] as? Boolean) ?: false)
            (m["apps"] as? List<*>)?.forEach { (it as? String)?.let { v -> f.apps.add(v) } }
            s.folders.add(f)
        }
        return clampState(s)
    }

    // ---- Copy/import another launcher's layout from a user-exported file ----
    // Original parser for documented/generic export shapes only: JSON/XML/text
    // backups the user picked themselves. It extracts component/package names
    // in file order, honouring dock/folder/screen hints where present, and
    // keeps only apps actually installed. No other launcher's code, assets
    // or private data is accessed; Android's sandbox decides what a picked
    // file or a permitted favorites provider may reveal.
    private val componentRegex = Regex("""([a-zA-Z][\w]*(?:\.[a-zA-Z][\w]*)+)/(\.?[a-zA-Z][\w.$]*)""")

    fun normaliseComponent(pkg: String, cls: String): String =
        pkg + "/" + if (cls.startsWith(".")) pkg + cls else cls

    fun parseForeignLayout(text: String, installed: Set<String>, columns: Int = 4, rows: Int = 5): ImportedLayout {
        val out = ImportedLayout()
        val lower = text.lowercase()
        out.source = when {
            "lawnchair" in lower -> "Lawnchair-style backup"
            "nova" in lower -> "Nova-style backup"
            "smartlauncher" in lower || "smart launcher" in lower -> "Smart-Launcher-style backup"
            "microsoft" in lower -> "Microsoft-Launcher-style backup"
            "oneui" in lower || "samsung" in lower -> "Samsung-style backup"
            "launcher3" in lower || "pixel" in lower -> "Pixel/Launcher3-style backup"
            else -> "generic launcher backup"
        }
        val byPkg = installed.groupBy { it.substringBefore('/') }
        val seen = mutableSetOf<String>()
        var folderSeq = 0
        fun resolve(raw: String): String? {
            val m = componentRegex.find(raw)
            if (m != null) {
                val key = normaliseComponent(m.groupValues[1], m.groupValues[2])
                if (key in installed) return key
                // Same package, different activity name in the backup: use installed entry.
                return byPkg[m.groupValues[1]]?.firstOrNull()
            }
            val pkg = raw.trim().trim('"', '\'', ',', ';')
            if (pkg in byPkg) return byPkg[pkg]?.firstOrNull()
            return null
        }
        fun add(raw: String, context: String, page: Int) {
            val key = resolve(raw)
            if (key == null) { if (raw.contains('.')) out.skipped++; return }
            if (!seen.add(key)) return
            out.found++
            when {
                context == "dock" && out.dock.size < 5 -> out.dock.add(key)
                context.startsWith("folder:") -> {
                    val name = context.removePrefix("folder:").ifBlank { "Folder" }
                    var f = out.folders.firstOrNull { it.name == name }
                    if (f == null) {
                        f = Folder("imp${++folderSeq}", name, mutableListOf(), false)
                        out.folders.add(f)
                        val pg = page.coerceIn(0, 4)
                        if (out.home.count { it.page == pg } < columns * rows)
                            out.home.add(HomeItem.folder(f.id, pg))
                    }
                    if (f.apps.size < MAX_FOLDER_APPS) f.apps.add(key)
                }
                else -> {
                    var pg = page.coerceIn(0, 4)
                    while (pg < 4 && out.home.count { it.page == pg } >= columns * rows) pg++
                    if (out.home.count { it.page == pg } < columns * rows)
                        out.home.add(HomeItem.app(key, pg))
                }
            }
        }
        fun walk(node: Any?, context: String, page: Int, depth: Int) {
            if (depth > 14 || node == null) return
            when (node) {
                is Map<*, *> -> {
                    var ctx = context; var pg = page
                    val type = (node["itemType"] ?: node["type"] ?: node["container"])?.toString()?.lowercase() ?: ""
                    if ("dock" in type || "hotseat" in type || type == "-101") ctx = "dock"
                    ((node["screen"] ?: node["page"] ?: node["screenId"]) as? Number)?.let { pg = it.toInt() }
                    ((node["columns"] ?: node["gridColumns"] ?: node["columnCount"]) as? Number)
                        ?.let { if (out.columns == 0) out.columns = it.toInt().coerceIn(3, 6) }
                    ((node["rows"] ?: node["gridRows"] ?: node["rowCount"]) as? Number)
                        ?.let { if (out.rows == 0) out.rows = it.toInt().coerceIn(4, 8) }
                    val comp = (node["component"] ?: node["componentName"] ?: node["intent"] ?:
                        node["packageName"] ?: node["package"] ?: node["pkg"])?.toString()
                    // A named map holding an apps/items list is a folder definition.
                    val ownName = (node["name"] ?: node["title"])?.toString()
                    if (ownName != null && comp == null &&
                        node.keys.any { it?.toString()?.lowercase() in listOf("apps", "items", "children") })
                        ctx = "folder:$ownName"
                    val folderName = (node["folderName"] ?: node["folder"])?.toString()
                    if (folderName != null && comp != null) add(comp, "folder:$folderName", pg)
                    else if (comp != null && (comp.contains('/') || comp in byPkg)) add(comp, ctx, pg)
                    for ((k, v) in node) {
                        val key = k?.toString()?.lowercase() ?: continue
                        if (key in listOf("component", "componentname", "intent", "packagename", "package", "pkg")) continue
                        val childCtx = when {
                            key in listOf("dock", "hotseat", "dockitems", "hotseatitems") -> "dock"
                            key in listOf("folders", "folder") -> {
                                val nm = (node["name"] ?: node["title"])?.toString() ?: "Folder"
                                "folder:$nm"
                            }
                            else -> ctx
                        }
                        walk(v, childCtx, pg, depth + 1)
                    }
                }
                is List<*> -> node.forEach { walk(it, context, page, depth + 1) }
                is String -> if (node.contains('/')) add(node, context, page)
            }
        }
        val parsed = try { MiniJson.parse(text) } catch (t: Throwable) { null }
        if (parsed != null) walk(parsed, "home", 0, 0)
        if (out.found == 0) {
            // XML / plain-text exports: component attributes in file order.
            // A nearby container="-101"/dock hint before the match means dock.
            for (m in componentRegex.findAll(text)) {
                // Only this tag/record's attributes count as hints (not earlier items).
                val windowStart = maxOf(text.lastIndexOf('<', m.range.first - 1),
                    text.lastIndexOf('\n', m.range.first - 1), m.range.first - 160, 0)
                val before = text.substring(windowStart, m.range.first).lowercase()
                val ctx = if ("dock" in before || "hotseat" in before || "container=\"-101\"" in before) "dock" else "home"
                val pageHint = Regex("""(?:screen|page)="?(\d+)""").find(before)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                add(m.value, ctx, pageHint)
            }
        }
        return out
    }

    /** Apply an imported layout onto a state (keeps theme/settings unless grid hints exist). */
    fun applyImport(s: LauncherState, imp: ImportedLayout) {
        if (imp.columns in 3..6) s.columns = imp.columns
        if (imp.rows in 4..8) s.rows = imp.rows
        s.home = imp.home.toMutableList()
        if (imp.dock.isNotEmpty()) { s.dock = imp.dock.take(s.dockCount).toMutableList(); s.dockExtra.clear() }
        s.folders = imp.folders.toMutableList()
        val maxPage = (imp.home.maxOfOrNull { it.page } ?: 0)
        s.pageCount = maxOf(s.pageCount, (maxPage + 1).coerceIn(1, 5))
        s.currentPage = 0; s.seeded = true
        clampState(s)
    }

    /** One-time v1.1 design migration: existing installs get the clean
     *  professional defaults (clear wallpaper, normal icons/labels, slim
     *  dock/search) while keeping their apps, folders, pages and themes. */
    fun migrateDesign(s: LauncherState): Boolean {
        if (s.designVersion >= 4) {
            var changed = false
            if (s.dockBlur) { s.dockBlur = false; changed = true }
            if (s.badgeStyle != "off") { s.badgeStyle = "off"; changed = true }
            if (s.searchContacts) { s.searchContacts = false; changed = true }
            if (changed) clampState(s)
            return changed
        }
        if (s.designVersion >= 2) {
            // v3.0: keep the user's layout/settings exactly; only the new
            // feel defaults arrive (alphabet rail, haptics, full animation).
            s.designVersion = 4; s.dockBlur = false; s.badgeStyle = "off"
            s.searchContacts = false; clampState(s); return true
        }
        s.wallpaperDim = 0
        s.wallpaperBlur = false
        if (s.iconSizeDp !in 48..64) s.iconSizeDp = 58
        if (s.dockIconSizeDp != 0 && s.dockIconSizeDp !in 44..62) s.dockIconSizeDp = 54
        s.labelSizeSp = 12; s.labelShadow = true
        s.gridPaddingDp = 16
        if (s.columns !in 4..5) s.columns = 4
        s.dockStyle = "floating"; s.dockLabels = false; s.dockBlur = false
        if (s.searchBarStyle == "bar") s.searchBarStyle = "pill"
        s.showBatteryCard = false
        s.designVersion = 4
        clampState(s)
        return true
    }

    /** State with every optional/crash-prone feature off; used by safe mode. */
    fun safeModeState(s: LauncherState): LauncherState {
        s.widgetIds.clear(); s.widgetHeights.clear(); s.widgetStack = false
        s.iconPackPkg = ""; s.wallpaperBlur = false; s.dockBlur = false
        s.showServiceCards = false; s.showQuickToggles = false
        s.showWeatherCard = false; s.showCalendarCard = false
        s.badgeStyle = "off"; s.searchContacts = false
        return clampState(s)
    }
    fun crashSummary(version: String, where: String, error: String): String =
        "Aura GX6 v" + version + " at " + where + ": " + error.take(300)


    // ---- v2.0 stability: pure, JVM-testable performance logic ----

    /** Bounded LRU cache by estimated bytes (icon bitmaps). Thread-safe. */
    class ByteLruCache<V>(private val maxBytes: Long, private val sizeOf: (V) -> Long) {
        private val map = LinkedHashMap<String, V>(64, 0.75f, true)
        private var bytes = 0L
        @Synchronized fun get(key: String): V? = map[key]
        @Synchronized fun contains(key: String): Boolean = map.containsKey(key)
        @Synchronized fun put(key: String, value: V) {
            map.remove(key)?.let { bytes -= sizeOf(it) }
            val cost = sizeOf(value).coerceAtLeast(1)
            if (cost > maxBytes) return
            map[key] = value; bytes += cost
            val it = map.entries.iterator()
            while (bytes > maxBytes && it.hasNext()) {
                val e = it.next(); if (e.key == key) break
                bytes -= sizeOf(e.value); it.remove()
            }
        }
        @Synchronized fun removeMatching(predicate: (String) -> Boolean) {
            val it = map.entries.iterator()
            while (it.hasNext()) { val e = it.next()
                if (predicate(e.key)) { bytes -= sizeOf(e.value); it.remove() } }
        }
        /** Keep roughly [fraction] of current bytes (low-memory trim). */
        @Synchronized fun trimToFraction(fraction: Double) {
            val target = (bytes * fraction.coerceIn(0.0, 1.0)).toLong()
            val it = map.entries.iterator()
            while (bytes > target && it.hasNext()) {
                val e = it.next(); bytes -= sizeOf(e.value); it.remove()
            }
        }
        @Synchronized fun clear() { map.clear(); bytes = 0 }
        @Synchronized fun size(): Int = map.size
        @Synchronized fun bytesUsed(): Long = bytes
    }

    enum class Fling { NONE, LEFT, RIGHT, UP, DOWN }

    /** Classify a home-screen fling. Edge starts are rejected so the phone's
     *  own back/home edge gestures (e.g. One UI) always win. Distances and
     *  velocities are in px / px-per-second, thresholds supplied by caller. */
    fun classifyFling(dx: Float, dy: Float, vx: Float, vy: Float, durationMs: Long,
                      startX: Float, startY: Float, screenW: Int, screenH: Int,
                      edgePx: Float, minDistPx: Float, minVelPx: Float): Fling {
        if (durationMs > 650) return Fling.NONE
        if (startX < edgePx || startX > screenW - edgePx) return Fling.NONE
        if (startY > screenH - edgePx * 1.4f) return Fling.NONE // gesture bar zone
        val adx = kotlin.math.abs(dx); val ady = kotlin.math.abs(dy)
        return when {
            adx > minDistPx && adx > ady * 1.6f && kotlin.math.abs(vx) > minVelPx ->
                if (dx < 0) Fling.LEFT else Fling.RIGHT
            ady > minDistPx && ady > adx * 1.6f && kotlin.math.abs(vy) > minVelPx ->
                if (dy < 0) Fling.UP else Fling.DOWN
            else -> Fling.NONE
        }
    }

    /** Next page index honouring infinite scroll; -1 means "past the end"
     *  (caller may open the app library when swiping past the last page). */
    fun nextPage(current: Int, delta: Int, pageCount: Int, infinite: Boolean): Int {
        val next = current + delta
        return when {
            next in 0 until pageCount -> next
            infinite -> ((next % pageCount) + pageCount) % pageCount
            delta > 0 -> -1
            else -> 0
        }
    }

    /** Stable signature of the installed-app list: resume/package events
     *  compare this and skip re-rendering when nothing actually changed. */
    fun appSignature(keys: List<String>, labels: List<String>): Int {
        var h = keys.size * 31 + labels.size
        for (i in keys.indices) { h = h * 31 + keys[i].hashCode(); h = h * 31 + (labels.getOrNull(i)?.hashCode() ?: 0) }
        return h
    }

    /** Chunk a flat list into recycled-grid rows of [columns] cells. */
    fun <T> chunkRows(items: List<T>, columns: Int): List<List<T>> =
        if (columns <= 1) items.map { listOf(it) } else items.chunked(columns)

    /** Coalesces rapid saves: only the newest sequence may write. */
    class SaveCoalescer {
        private var seq = 0L; private var written = 0L
        @Synchronized fun next(): Long = ++seq
        @Synchronized fun shouldWrite(candidate: Long): Boolean =
            candidate == seq && candidate > written
        @Synchronized fun markWritten(candidate: Long) { if (candidate > written) written = candidate }
        @Synchronized fun pending(): Boolean = seq > written
    }

    // ---- v3.0 best-in-class: pure, JVM-testable logic ----

    /** One-tap look presets. Layout (apps/folders/pages/dock) untouched —
     *  only presentation numbers change, so a preset can never lose icons. */
    fun applyPreset(s: LauncherState, preset: String): Boolean {
        when (preset) {
            "clean" -> { s.columns = 4; s.rows = 5; s.iconSizeDp = 58; s.labelSizeSp = 12
                s.showLabels = true; s.gridPaddingDp = 16; s.dockStyle = "floating"
                s.searchBarStyle = "pill"; s.drawerStyle = "grid"; s.drawerColumns = 0
                s.iconShape = "squircle"; s.scrollEffect = "slide" }
            "pro" -> { s.columns = 5; s.rows = 6; s.iconSizeDp = 52; s.labelSizeSp = 11
                s.showLabels = true; s.gridPaddingDp = 10; s.dockStyle = "floating"
                s.searchBarStyle = "minimal"; s.drawerStyle = "grid"; s.drawerColumns = 5
                s.iconShape = "rounded"; s.scrollEffect = "fade"; s.drawerTabs = true }
            "compact" -> { s.columns = 5; s.rows = 7; s.iconSizeDp = 46; s.labelSizeSp = 10
                s.showLabels = false; s.gridPaddingDp = 8; s.dockStyle = "minimal"
                s.searchBarStyle = "hidden"; s.drawerStyle = "list"; s.drawerColumns = 0
                s.iconShape = "circle"; s.scrollEffect = "scale" }
            "large" -> { s.columns = 3; s.rows = 4; s.iconSizeDp = 70; s.labelSizeSp = 15
                s.showLabels = true; s.gridPaddingDp = 20; s.dockStyle = "bar"
                s.searchBarStyle = "bar"; s.drawerStyle = "grid"; s.drawerColumns = 3
                s.iconShape = "squircle"; s.scrollEffect = "slide"; s.labelBold = true }
            else -> return false
        }
        s.preset = preset
        clampState(s)
        return true
    }

    /** Drop [draggedKey] onto the home item at [targetIndex].
     *  Centre drop on an app creates/merges a folder; edge drop reorders;
     *  drop on a folder adds to it. Returns a short result id. */
    fun dropOnHomeItem(s: LauncherState, draggedKey: String, targetIndex: Int,
                       centreDrop: Boolean): String {
        if (targetIndex !in s.home.indices) return "none"
        val target = s.home[targetIndex]
        if (target.kind == "app" && target.ref == draggedKey) return "none"
        if (target.kind == "folder") {
            return if (addToFolder(s, target.ref, draggedKey)) "folder-add" else "none"
        }
        if (centreDrop && target.kind == "app") {
            val folder = createFolder(s, "Folder", target.ref, large = false)
            // createFolder put the folder on the target's page slot; keep page.
            s.home.firstOrNull { it.kind == "folder" && it.ref == folder.id }?.page = target.page
            return if (addToFolder(s, folder.id, draggedKey)) "folder-new" else "none"
        }
        val from = s.home.indexOfFirst { it.kind == "app" && it.ref == draggedKey }
        if (from < 0) return "none"
        val item = s.home.removeAt(from)
        item.page = target.page
        val insertAt = s.home.indexOf(target).coerceAtLeast(0)
        s.home.add(if (from < targetIndex) insertAt + 1 else insertAt, item)
        return "reorder"
    }

    /** Move an app icon to another page (drag to screen edge / page menu). */
    fun moveAppToPage(s: LauncherState, key: String, page: Int): Boolean {
        val item = s.home.firstOrNull { it.kind == "app" && it.ref == key } ?: return false
        val dest = page.coerceIn(0, s.pageCount - 1)
        if (item.page == dest) return false
        if (pageItems(s, dest).size >= s.capacity()) return false
        item.page = dest
        return true
    }

    /** Remove a page: its icons move to the home page, later pages shift. */
    fun removePage(s: LauncherState, page: Int): Boolean {
        if (s.pageCount <= 1 || page !in 0 until s.pageCount) return false
        val dest = if (s.homePage == page) 0 else s.homePage
        for (item in s.home) {
            if (item.page == page) item.page = dest
            else if (item.page > page) item.page--
        }
        if (s.homePage > page) s.homePage--
        if (s.homePage == page) s.homePage = 0
        s.pageCount--
        s.currentPage = s.currentPage.coerceIn(0, s.pageCount - 1)
        clampState(s)
        return true
    }

    /** Swap a page with its neighbour (page reorder). */
    fun movePage(s: LauncherState, page: Int, delta: Int): Boolean {
        val other = page + delta
        if (page !in 0 until s.pageCount || other !in 0 until s.pageCount) return false
        for (item in s.home) item.page = when (item.page) {
            page -> other; other -> page; else -> item.page
        }
        if (s.homePage == page) s.homePage = other
        else if (s.homePage == other) s.homePage = page
        if (s.currentPage == page) s.currentPage = other
        else if (s.currentPage == other) s.currentPage = page
        return true
    }

    /** Alphabet rail: first row index for each initial letter.
     *  [rowFirstLabels] = label of the first app in each drawer row
     *  (null for header/action rows). Non-letters bucket under '#'. */
    fun alphabetPositions(rowFirstLabels: List<String?>): Map<Char, Int> {
        val out = mutableMapOf<Char, Int>()
        rowFirstLabels.forEachIndexed { i, label ->
            val c = label?.trim()?.firstOrNull()?.uppercaseChar() ?: return@forEachIndexed
            val bucket = if (c in 'A'..'Z') c else '#'
            if (bucket !in out) out[bucket] = i
        }
        return out
    }

    /** Finger-tracked page drag: resistance at the ends, 1:1 in between.
     *  Returns the translation to apply to the current page grid. */
    fun pageDragTranslation(dxPx: Float, page: Int, pageCount: Int,
                            infinite: Boolean, widthPx: Float): Float {
        if (widthPx <= 0) return 0f
        val atStart = page == 0 && dxPx > 0
        val atEnd = page == pageCount - 1 && dxPx < 0
        val resisted = if (!infinite && (atStart || atEnd)) dxPx * 0.32f else dxPx
        return resisted.coerceIn(-widthPx, widthPx)
    }

    /** Settings search: keyword match over section/setting names. */
    fun settingsMatches(query: String, names: List<String>): List<String> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return names
        val words = q.split(' ').filter { it.isNotBlank() }
        return names.filter { name ->
            val n = name.lowercase()
            words.all { w -> n.contains(w) }
        }
    }

    private fun q(v: String): String {
        val sb = StringBuilder("\"")
        for (c in v) when (c) {
            '"' -> sb.append("\\\""); '\\' -> sb.append("\\\\")
            '\n' -> sb.append("\\n"); '\r' -> sb.append("\\r"); '\t' -> sb.append("\\t")
            else -> if (c.code < 0x20) sb.append(String.format("\\u%04x", c.code)) else sb.append(c)
        }
        return sb.append('"').toString()
    }
}
