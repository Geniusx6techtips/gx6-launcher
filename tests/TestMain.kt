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
    check("v1.1 designVersion round-trip", migBack != null && migBack.designVersion == 2 && migBack.wallpaperDim == 0)

    println("RESULT passed=$passed failed=$failed")
    if (failed > 0) kotlin.system.exitProcess(1)
    println("ALL TESTS PASSED")
}
