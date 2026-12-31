// Aura GX6 JVM tests — pure logic only. GeniusX6 (Adhip Pandey), MIT.
package com.geniusx6.gx6launcher

var passed = 0; var failed = 0
fun check(name: String, cond: Boolean) {
    if (cond) { passed++; println("PASS $name") } else { failed++; println("FAIL $name") }
}

fun main() {
    // Clamping
    val s = LauncherState(columns = 99, rows = 1, dockCount = 9, iconSizeDp = 200, iconShape = "blob", theme = "neon")
    Core.clampState(s)
    check("clamp columns", s.columns == 6); check("clamp rows", s.rows == 4)
    check("clamp dock", s.dockCount == 5); check("clamp icon size", s.iconSizeDp == 76)
    check("clamp shape", s.iconShape == "squircle"); check("clamp theme", s.theme == "system")

    // Home add / capacity / dedupe
    val h = LauncherState(columns = 3, rows = 4)
    check("add home", Core.addToHome(h, "a/.A"))
    check("dedupe home", !Core.addToHome(h, "a/.A"))
    repeat(11) { Core.addToHome(h, "p$it/.A") }
    check("home capacity 12", h.home.size == 12 && !Core.addToHome(h, "x/.X"))

    // Move (drag rearrange)
    val m = LauncherState()
    listOf("a/.A", "b/.B", "c/.C").forEach { Core.addToHome(m, it) }
    check("move home", Core.moveHome(m, 0, 2) && m.home.map { it.ref } == listOf("b/.B", "c/.C", "a/.A"))
    check("move invalid", !Core.moveHome(m, 0, 9) && !Core.moveHome(m, 1, 1))

    // Dock overflow drops oldest
    val d = LauncherState(dockCount = 3)
    listOf("a/.A", "b/.B", "c/.C", "d/.D").forEach { Core.addToDock(d, it) }
    check("dock overflow", d.dock == mutableListOf("b/.B", "c/.C", "d/.D"))
    check("dock dedupe", !Core.addToDock(d, "b/.B"))

    // Folders incl large
    val f = LauncherState()
    Core.addToHome(f, "a/.A"); Core.addToHome(f, "b/.B")
    val folder = Core.createFolder(f, "Work", "a/.A", large = true)
    check("folder replaces slot", f.home[0].kind == "folder" && f.home.size == 2)
    check("large folder flag", folder.large)
    check("add to folder removes home icon", Core.addToFolder(f, folder.id, "b/.B") && f.home.size == 1)
    check("folder dedupe", !Core.addToFolder(f, folder.id, "b/.B"))
    Core.removeFolder(f, folder.id, keepAppsOnHome = true)
    check("remove folder keeps apps", f.folders.isEmpty() && f.home.map { it.ref } == listOf("a/.A", "b/.B"))

    // Search ranking
    val labels = mapOf("x/.1" to "Camera", "y/.2" to "Cam Scanner", "z/.3" to "Photos cam", "w/.4" to "Clock")
    val res = Core.searchApps(labels, "cam")
    check("search prefix first", res.take(2).toSet() == setOf("x/.1", "y/.2") && res[2] == "z/.3" && "w/.4" !in res)
    check("search empty = all alpha", Core.searchApps(labels, "").first() == "y/.2")

    // Categories
    check("cat android game", Core.categoryFor(0, "Whatever", "com.x") == "Games")
    check("cat heuristic social", Core.categoryFor(-1, "WhatsApp", "com.whatsapp") == "Social")
    check("cat heuristic money", Core.categoryFor(-1, "My Bank", "com.bank") == "Money & shopping")
    check("cat fallback", Core.categoryFor(-1, "Zebra", "com.zebra") == "Other")
    val groups = Core.groupByCategory(listOf(
        Triple("a/.A", "Settings", -1), Triple("b/.B", "WhatsApp", -1), Triple("c/.C", "Camera", -1)))
    check("group order essentials first", groups.first().first == "Essentials" && groups.size == 3)

    // JSON round-trip (backup/restore) incl escapes
    val orig = LauncherState(columns = 5, rows = 6, iconShape = "teardrop", theme = "dark", tipsSeen = true, seeded = true)
    Core.addToHome(orig, "a/.A"); Core.addToDock(orig, "b/.B")
    val fol = Core.createFolder(orig, "Kids \"fun\" \\ stuff", null, large = true)
    Core.addToFolder(orig, fol.id, "c/.C")
    orig.hidden.add("secret/.S"); orig.widgetIds.add(42)
    val json = Core.toJson(orig)
    val back = Core.fromJson(json)
    check("json round-trip", back != null && back.columns == 5 && back.rows == 6 &&
        back.iconShape == "teardrop" && back.theme == "dark" && back.tipsSeen &&
        back.dock == orig.dock && back.hidden == orig.hidden && back.widgetIds == mutableListOf(42) &&
        back.folders.size == 1 && back.folders[0].name == "Kids \"fun\" \\ stuff" &&
        back.folders[0].large && back.folders[0].apps == mutableListOf("c/.C"))
    check("json rejects foreign", Core.fromJson("{\"app\":\"other\"}") == null)
    check("json rejects garbage", Core.fromJson("not json") == null)

    // Updater logic
    check("version newer", UpdateLogic.isNewer("v1.1", "1.0"))
    check("version 1.10 > 1.9", UpdateLogic.isNewer("1.10", "1.9"))
    check("version equal", !UpdateLogic.isNewer("v1.0.0", "1.0"))
    val rel = UpdateLogic.parseRelease(
        """{"tag_name":"v1.1","name":"Aura GX6 1.1","body":"## News\n- Faster **drawer**","assets":[
           {"name":"notes.txt","browser_download_url":"https://example.com/n.txt","size":10},
           {"name":"GX6-Launcher-v1.1.apk","browser_download_url":"https://example.com/GX6-Launcher-v1.1.apk","size":123}]}""")
    check("release parse", rel != null && rel.version == "1.1" && rel.apk?.name == "GX6-Launcher-v1.1.apk")
    check("notes summary strips md", rel != null && UpdateLogic.notesSummary(rel.notes).contains("• Faster drawer"))
    check("release rejects bad", UpdateLogic.parseRelease("{}") == null)


    // Format-2 backup: pages, dock page, theme, gestures, renames, usage
    val rich = LauncherState(columns = 4, rows = 5, theme = "amoled", accent = "sky",
        pageCount = 3, currentPage = 1, dockIconSizeDp = 48, drawerIconSizeDp = 64,
        folderIconSizeDp = 44, labelSizeSp = 14, wallpaperDim = 55, infiniteScroll = true)
    Core.addToHome(rich, "a/.A", page = 0); Core.addToHome(rich, "b/.B", page = 1)
    rich.dock.add("c/.C"); rich.dockExtra.add("d/.D")
    rich.renames["a/.A"] = "Alpha"; rich.customIcons["a/.A"] = "b/.B"
    rich.swipeActions["a/.A"] = "c/.C"; rich.widgetIds.add(7); rich.widgetHeights[7] = 180
    Core.recordLaunch(rich, "a/.A", 1000); Core.recordLaunch(rich, "a/.A", 2000)
    Core.recordLaunch(rich, "b/.B", 3000)
    val richBack = Core.fromJson(Core.toJson(rich))
    check("format2 round-trip", richBack != null && richBack.theme == "amoled" &&
        richBack.accent == "sky" && richBack.currentPage == 1 &&
        richBack.home.count { it.page == 1 } == 1 && richBack.dockExtra == mutableListOf("d/.D") &&
        richBack.dockIconSizeDp == 48 && richBack.drawerIconSizeDp == 64 &&
        richBack.renames["a/.A"] == "Alpha" && richBack.swipeActions["a/.A"] == "c/.C" &&
        richBack.widgetHeights[7] == 180 && richBack.launchCounts["a/.A"] == 2 &&
        richBack.infiniteScroll)
    check("recent order", Core.recentApps(rich, listOf("a/.A", "b/.B", "c/.C")) == listOf("b/.B", "a/.A"))
    check("frequent order", Core.frequentApps(rich, listOf("a/.A", "b/.B")).first() == "a/.A")
    // Format-1 file still restores
    val v1 = Core.fromJson("""{"app":"gx6-launcher","format":1,"columns":5,"home":[{"k":"app","r":"a/.A"}],"dock":[],"hidden":[],"widgetIds":[],"folders":[]}""")
    check("format1 restores", v1 != null && v1.columns == 5 && v1.home.size == 1 && v1.home[0].page == 0)

    // Foreign layout import: JSON with dock/folders/screens, unknown apps skipped
    val installed = setOf("com.a/com.a.Main", "com.b/com.b.Main", "com.c/com.c.Main",
        "com.d/com.d.Main", "com.e/com.e.Main")
    val foreign = """{"columns":5,"rows":6,"dock":[{"component":"com.a/.Main"}],
      "screens":[{"page":0,"items":[{"packageName":"com.b"},{"component":"com.zzz/.Nope"}]},
                 {"page":1,"items":[{"component":"com.c/com.c.Main"}]}],
      "folders":[{"name":"Work","apps":[{"component":"com.d/.Main"},{"component":"com.e/.Main"}]}]}"""
    val imp = Core.parseForeignLayout(foreign, installed)
    check("import dock", imp.dock == mutableListOf("com.a/com.a.Main"))
    check("import pages", imp.home.any { it.ref == "com.b/com.b.Main" && it.page == 0 } &&
        imp.home.any { it.ref == "com.c/com.c.Main" && it.page == 1 })
    check("import folder", imp.folders.size == 1 && imp.folders[0].name == "Work" && imp.folders[0].apps.size == 2)
    check("import grid hints", imp.columns == 5 && imp.rows == 6)
    check("import skips unknown", imp.found == 5 && imp.skipped >= 1)
    val applied = LauncherState(); Core.applyImport(applied, imp)
    check("apply import", applied.columns == 5 && applied.dock.size == 1 && applied.folders.size == 1)
    // XML/text export fallback with dock hint
    val xml = """<favorites><favorite container="-101" intent="com.a/.Main"/><favorite screen="1" intent="com.b/.Main"/></favorites>"""
    val impXml = Core.parseForeignLayout(xml, installed)
    check("import xml dock+page", impXml.dock == mutableListOf("com.a/com.a.Main") &&
        impXml.home.any { it.ref == "com.b/com.b.Main" && it.page == 1 })

    // v1.0.2 crash hardening: corrupt state, safe mode, deep JSON
    val corrupt = LauncherState()
    corrupt.home.add(HomeItem("bogus", "x/.X")); corrupt.home.add(HomeItem.app(""))
    corrupt.home.add(HomeItem.app("a/.A")); corrupt.dock.add(""); corrupt.dock.add("b/.B")
    corrupt.widgetIds.add(-5); corrupt.widgetIds.add(9); corrupt.iconPackPkg = "notapackage"
    corrupt.folders.add(Folder("f1", "One", mutableListOf("a/.A", "", "a/.A")))
    corrupt.folders.add(Folder("f1", "Dupe", mutableListOf("b/.B")))
    Core.clampState(corrupt)
    check("corrupt home sanitised", corrupt.home.size == 1 && corrupt.home[0].ref == "a/.A")
    check("corrupt dock/widgets sanitised", corrupt.dock == mutableListOf("b/.B") && corrupt.widgetIds == mutableListOf(9))
    check("corrupt folders deduped", corrupt.folders.size == 1 && corrupt.folders[0].apps == mutableListOf("a/.A"))
    check("bad icon pack cleared", corrupt.iconPackPkg == "")
    val deep = "{\"app\":\"gx6-launcher\",\"x\":" + "[".repeat(5000) + "]".repeat(5000) + "}"
    check("deep json rejected not crash", Core.fromJson(deep) == null)
    check("wrong-type json rejected/safe", Core.fromJson(
        "{\"app\":\"gx6-launcher\",\"columns\":\"wide\",\"home\":\"nope\",\"folders\":[42]}") != null)
    val safe = LauncherState(showServiceCards = true, showQuickToggles = true,
        iconPackPkg = "com.pack", wallpaperBlur = true, badgeStyle = "count")
    safe.widgetIds.add(3)
    Core.safeModeState(safe)
    check("safe mode features off", !safe.showServiceCards && !safe.showQuickToggles &&
        safe.iconPackPkg == "" && !safe.wallpaperBlur && safe.badgeStyle == "off" && safe.widgetIds.isEmpty())
    check("crash summary", Core.crashSummary("1.0.2", "render", "boom").contains("1.0.2"))


    // v1.1 professional layout defaults + one-time migration
    val fresh = LauncherState()
    check("v1.1 defaults clear wallpaper", fresh.wallpaperDim == 0 && !fresh.wallpaperBlur)
    check("v1.1 defaults normal icons", fresh.iconSizeDp in 56..60 && fresh.columns == 4 && fresh.labelSizeSp == 12)
    check("v1.1 defaults dock/search", fresh.dockStyle == "floating" && !fresh.dockLabels && fresh.searchBarStyle == "pill")
    val old = LauncherState(wallpaperDim = 35, iconSizeDp = 76, columns = 6, labelSizeSp = 18,
        dockStyle = "bar", dockLabels = true, designVersion = 0)
    Core.addToHome(old, "a/.A"); old.dock.add("b/.B")
    check("v1.1 migration runs once", Core.migrateDesign(old) && !Core.migrateDesign(old))
    check("v1.1 migration sane defaults", old.wallpaperDim == 0 && old.iconSizeDp == 58 &&
        old.columns == 4 && old.labelSizeSp == 12 && old.dockStyle == "floating" && !old.dockLabels)
    check("v1.1 migration keeps layout", old.home.size == 1 && old.dock == mutableListOf("b/.B"))
    val migBack = Core.fromJson(Core.toJson(old))
    check("v1.1 designVersion round-trip", migBack != null && migBack.designVersion == 4 && migBack.wallpaperDim == 0)

    // v2.0 stability: byte LRU icon cache
    val cache = Core.ByteLruCache<Int>(100) { it.toLong() }
    cache.put("a", 40); cache.put("b", 40); cache.put("c", 40)
    check("lru evicts oldest by bytes", cache.get("a") == null && cache.get("c") == 40 && cache.bytesUsed() <= 100)
    cache.get("b"); cache.put("d", 40)
    check("lru access refreshes order", cache.get("b") == 40 && cache.get("c") == null)
    cache.put("huge", 500)
    check("lru rejects oversized", cache.get("huge") == null)
    cache.trimToFraction(0.5)
    check("lru trim halves", cache.bytesUsed() <= 50)
    cache.put("com.x/.A|pack", 10); cache.removeMatching { it.startsWith("com.x/") }
    check("lru removeMatching package", cache.get("com.x/.A|pack") == null)

    // v2.0 gestures: edge-safe fling classification
    fun fling(dx: Float, dy: Float, sx: Float = 540f, sy: Float = 1000f, dur: Long = 200) =
        Core.classifyFling(dx, dy, dx * 4, dy * 4, dur, sx, sy, 1080, 2400, 70f, 150f, 1100f)
    check("fling left page", fling(-300f, 20f) == Core.Fling.LEFT)
    check("fling right page", fling(300f, -20f) == Core.Fling.RIGHT)
    check("fling up drawer", fling(10f, -320f) == Core.Fling.UP)
    check("fling down search", fling(-10f, 320f) == Core.Fling.DOWN)
    check("fling edge start ignored (One UI back)", fling(300f, 0f, sx = 20f) == Core.Fling.NONE)
    check("fling gesture-bar start ignored", fling(0f, -320f, sy = 2350f) == Core.Fling.NONE)
    check("fling diagonal rejected", fling(-220f, -220f) == Core.Fling.NONE)
    check("fling slow drag rejected", fling(-300f, 0f, dur = 900) == Core.Fling.NONE)
    check("fling short rejected", fling(-80f, 0f) == Core.Fling.NONE)

    // v2.0 paging / infinite / past-end library
    check("nextPage normal", Core.nextPage(0, 1, 3, false) == 1)
    check("nextPage past end = library", Core.nextPage(2, 1, 3, false) == -1)
    check("nextPage infinite wraps", Core.nextPage(2, 1, 3, true) == 0 && Core.nextPage(0, -1, 3, true) == 2)
    check("nextPage before first stays", Core.nextPage(0, -1, 3, false) == 0)

    // v2.0 app signature diff (resume skip-render)
    check("app signature stable", Core.appSignature(listOf("a/.A"), listOf("A")) ==
        Core.appSignature(listOf("a/.A"), listOf("A")))
    check("app signature detects install", Core.appSignature(listOf("a/.A"), listOf("A")) !=
        Core.appSignature(listOf("a/.A", "b/.B"), listOf("A", "B")))
    check("app signature detects rename", Core.appSignature(listOf("a/.A"), listOf("A")) !=
        Core.appSignature(listOf("a/.A"), listOf("A2")))

    // v2.0 recycled drawer rows + save coalescing
    check("chunkRows", Core.chunkRows((1..10).toList(), 4).map { it.size } == listOf(4, 4, 2))
    check("chunkRows single", Core.chunkRows(listOf(1, 2), 1) == listOf(listOf(1), listOf(2)))
    val coal = Core.SaveCoalescer()
    val s1 = coal.next(); val s2 = coal.next()
    check("save coalescer only newest writes", !coal.shouldWrite(s1) && coal.shouldWrite(s2) && coal.pending())
    coal.markWritten(s2)
    check("save coalescer done", !coal.pending() && !coal.shouldWrite(s2))

    // v2.0 migration: stability defaults, layout kept, scroll effect persists
    val v11 = LauncherState(designVersion = 2, dockBlur = true, badgeStyle = "count",
        searchContacts = true, scrollEffect = "fade")
    Core.addToHome(v11, "a/.A")
    check("v2 migration runs", Core.migrateDesign(v11) && v11.designVersion == 4)
    check("v2 migration stability defaults", !v11.dockBlur && v11.badgeStyle == "off" && !v11.searchContacts)
    check("v2 migration keeps layout+effect", v11.home.size == 1 && v11.scrollEffect == "fade")
    check("v2 migration once", !Core.migrateDesign(v11))
    val v2back = Core.fromJson(Core.toJson(v11))
    check("v2 scrollEffect round-trip", v2back != null && v2back.scrollEffect == "fade" && v2back.designVersion == 4)
    val badEffect = LauncherState(scrollEffect = "spin")
    Core.clampState(badEffect)
    check("scrollEffect clamped", badEffect.scrollEffect == "slide" && badEffect.badgeStyle == "off")

    // v3.0 presets: presentation only, layout untouched
    val pre = LauncherState(); Core.addToHome(pre, "a/.A"); pre.dock.add("b/.B")
    check("preset pro", Core.applyPreset(pre, "pro") && pre.columns == 5 && pre.preset == "pro")
    check("preset keeps layout", pre.home.size == 1 && pre.dock == mutableListOf("b/.B"))
    check("preset large readable", Core.applyPreset(pre, "large") && pre.columns == 3 && pre.iconSizeDp == 70)
    check("preset compact no labels", Core.applyPreset(pre, "compact") && !pre.showLabels)
    check("preset clean restores", Core.applyPreset(pre, "clean") && pre.columns == 4 && pre.showLabels)
    check("preset invalid rejected", !Core.applyPreset(pre, "neon"))

    // v3.0 drop-on-icon folder / reorder / folder-add
    val dr = LauncherState(); listOf("a/.A", "b/.B", "c/.C").forEach { Core.addToHome(dr, it) }
    check("drop centre makes folder", Core.dropOnHomeItem(dr, "b/.B", 0, centreDrop = true) == "folder-new" &&
        dr.folders.size == 1 && dr.folders[0].apps.toSet() == setOf("a/.A", "b/.B") && dr.home.size == 2)
    check("drop on folder adds", Core.dropOnHomeItem(dr, "c/.C", 0, centreDrop = false) == "folder-add" &&
        dr.folders[0].apps.size == 3 && dr.home.size == 1)
    val dr2 = LauncherState(); listOf("a/.A", "b/.B", "c/.C").forEach { Core.addToHome(dr2, it) }
    check("drop edge reorders", Core.dropOnHomeItem(dr2, "a/.A", 2, centreDrop = false) == "reorder" &&
        dr2.home.map { it.ref } == listOf("b/.B", "c/.C", "a/.A"))
    check("drop self no-op", Core.dropOnHomeItem(dr2, "a/.A", 2, centreDrop = true) == "none")

    // v3.0 page management
    val pg = LauncherState(pageCount = 3, homePage = 1)
    Core.addToHome(pg, "a/.A", page = 0); Core.addToHome(pg, "b/.B", page = 1); Core.addToHome(pg, "c/.C", page = 2)
    check("move app to page", Core.moveAppToPage(pg, "a/.A", 2) &&
        pg.home.first { it.ref == "a/.A" }.page == 2)
    check("move page swaps + home follows", Core.movePage(pg, 1, 1) && pg.homePage == 2 &&
        pg.home.first { it.ref == "b/.B" }.page == 2)
    check("remove page keeps icons", Core.removePage(pg, 0) && pg.pageCount == 2 && pg.home.size == 3)
    check("remove last page refused", !Core.removePage(LauncherState(pageCount = 1), 0))

    // v3.0 alphabet rail + page drag resistance + settings search
    val alpha = Core.alphabetPositions(listOf("Apple", "Avocado", "Banana", null, "9Gag", "Zoo"))
    check("alphabet positions", alpha['A'] == 0 && alpha['B'] == 2 && alpha['#'] == 4 && alpha['Z'] == 5)
    check("page drag 1:1 mid", Core.pageDragTranslation(200f, 1, 3, false, 1000f) == 200f)
    check("page drag resisted at start", Core.pageDragTranslation(200f, 0, 3, false, 1000f) == 64f)
    check("page drag infinite no resistance", Core.pageDragTranslation(200f, 0, 3, true, 1000f) == 200f)
    check("settings search multi-word", Core.settingsMatches("icon size",
        listOf("Icon shape size pack", "Dock apps", "Icon pack")).size == 1)
    check("settings search empty = all", Core.settingsMatches("", listOf("A", "B")).size == 2)

    // v3.0 search ranking: initials + subsequence, huge list stays correct
    val sl = mapOf("a/.A" to "Google Maps", "b/.B" to "Gmail", "c/.C" to "Gallery")
    check("search initials", Core.searchApps(mapOf("a/.A" to "Google Maps", "c/.C" to "Gallery"), "gm") == listOf("a/.A"))
    check("search subsequence", "b/.B" in Core.searchApps(sl, "gml"))
    val huge = (1..5000).associate { "p$it/.A" to "App $it" } + ("z/.Z" to "Zebra")
    check("search huge list", Core.searchApps(huge, "zebra") == listOf("z/.Z") &&
        Core.searchApps(huge, "app 4999").first() == "p4999/.A")

    // v3.0 state round-trip + migration keeps everything
    val v3 = LauncherState(homePage = 1, preset = "pro", haptics = false,
        animations = "reduced", drawerAlphabet = false, drawerBackground = "frosted",
        labelLines = 2, searchProvider = "none", pageCount = 3, designVersion = 3)
    Core.addToHome(v3, "a/.A")
    check("v3 migration runs once", Core.migrateDesign(v3) && v3.designVersion == 4 && !Core.migrateDesign(v3))
    val v3back = Core.fromJson(Core.toJson(v3))
    check("v3 round-trip", v3back != null && v3back.homePage == 1 && v3back.preset == "pro" &&
        !v3back.haptics && v3back.animations == "reduced" && !v3back.drawerAlphabet &&
        v3back.drawerBackground == "frosted" && v3back.labelLines == 2 &&
        v3back.searchProvider == "none" && v3back.home.size == 1)
    val v3bad = LauncherState(preset = "neon", animations = "spin", drawerBackground = "glass",
        labelLines = 9, searchProvider = "bing", homePage = 99, pageCount = 2)
    Core.clampState(v3bad)
    check("v3 fields clamped", v3bad.preset == "custom" && v3bad.animations == "full" &&
        v3bad.drawerBackground == "solid" && v3bad.labelLines == 2 &&
        v3bad.searchProvider == "web" && v3bad.homePage == 1)
    // Stress: rapid package churn signature + corrupt mega-state clamp
    var sig = 0; repeat(200) { sig = Core.appSignature(listOf("a/.A", "p$it/.A"), listOf("A", "P$it")) }
    check("stress signature churn", sig != 0)
    val mega = LauncherState()
    repeat(500) { mega.home.add(HomeItem.app("p$it/.A", it % 9)) }
    repeat(100) { mega.folders.add(Folder("f$it", "", (1..80).map { i -> "x$i/.A" }.toMutableList())) }
    Core.clampState(mega)
    check("stress mega-state clamped", mega.home.size <= 200 && mega.folders.size <= 60 &&
        mega.folders.all { it.apps.size <= Core.MAX_FOLDER_APPS })


    println("RESULT passed=$passed failed=$failed")
    if (failed > 0) kotlin.system.exitProcess(1)
    println("ALL TESTS PASSED")
}
