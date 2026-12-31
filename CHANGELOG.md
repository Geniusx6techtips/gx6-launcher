# Changelog — Aura GX6

Created by **GeniusX6 (Adhip Pandey)**. Free and unlimited.

## 3.0.0 — 31 Dec 2026

Best-in-class pass on top of the 2.0 stability rebuild. Same package,
signer, layout, settings, backup/restore, layout copy/import and safe
mode — installs over 2.0.0. Original design throughout; generic
launcher features only, no other launcher's code/assets/branding.

- **Feel**: pages follow your finger 1:1 with edge resistance and
  spring-back (drag past 22% or fling to turn); drawer/library slide
  up with deceleration; icon press scale, scale-up app launch
  transition, folder zoom-in, edit-mode jiggle, haptics on drag/drop/
  folder (toggleable). Animations full/reduced/off.
- **Editing**: long-press any home/dock icon to drag it — centre-drop
  on an app creates a folder, drop on a folder adds to it, edge-drop
  reorders, drop on the dock moves it there, hold at the screen edge
  to flip page, drop on empty space to move to page end. Page menu:
  go to page, set home page, move page left/right, add/remove page
  (icons kept). Widget size presets (small/medium/large/XL) plus
  taller/shorter.
- **Drawer**: A–Z scrubber rail (slide to jump), Suggested
  (recent+frequent) row, instant ranked search (exact/prefix/word/
  initials/subsequence/package, one-pass — no quadratic scan),
  solid/frosted/clear drawer background, web-search row optional.
- **Look**: one-tap presets Clean/Pro/Compact/Large (presentation
  only, layout untouched), wallpaper-dynamic accent colour,
  hexagon/diamond icon shapes, 1–2 label lines, landscape/tablet/
  foldable wider grids.
- **Settings search**: type to find any setting, tap to jump to its
  section. New controls for presets, home page, label lines, alphabet
  rail, drawer background, web search, haptics, animations.
- **Stability**: colour/density cached (no parseColor or wallpaper IPC
  in draw/touch paths), stress tests (5,000-app search, mega-state
  clamp, package-churn signatures), safe mode and Play Protect
  permission set unchanged, F-Droid flavour intact.

## 2.0.0 — 31 Dec 2026

Stability rebuild after real-device feedback ("unstable", settings hard
to reach). Same package, signer, layout, settings, backup/restore,
layout copy/import and safe mode — installs over 1.1.0.

- **Hold empty home space → ⚙ Aura GX6 settings** (settings first in the
  menu), plus a settings hub: Desktop, Dock, App drawer, Folders,
  Look & feel, Gestures, Home & widgets, Cards, Backup & restore,
  Copy old layout, Updates, Crash log, About. Backup paths: ⚙ in the
  drawer and a settings row at the bottom of drawer/library.
- Icons load/decode on background threads into a byte-bounded LRU bitmap
  cache with placeholders; icon-pack parsing off the UI thread; cache
  trims under memory pressure.
- App list loads in the background with a disk cache; returning home no
  longer reloads apps or rebuilds the screen. Installs/uninstalls are
  picked up by a debounced package receiver; unchanged lists don't redraw.
- Drawer, app library and folders recycle cells (chunked ListView rows)
  instead of building a view + icon for every installed app; search is
  debounced.
- Layout saves are coalesced, atomic (tmp + rename) and off the UI
  thread; auto backups run in the background.
- Page swipes swap only the grid with a scroll effect (slide/fade/scale/
  none); widgets are reused across redraws instead of recreated;
  settings scroll position is preserved; screen transitions animate.
- Gestures ignore screen-edge/gesture-bar starts so Samsung One UI
  back/home gestures win; flings need a dominant direction; double-tap
  and long-press only on empty space; per-icon swipe-up still wins.
- Dock render-effect blur removed (it blurred the dock icons and cost
  GPU); frosted translucent fill stays. Badges/contacts/calendar reading
  remain off (Play Protect) with honest notes; dead provider code removed.
- F-Droid flavour unchanged in spirit: updater/internet compiled out,
  verified by a manual fdroid-flavour compile.

## 1.1.0 — 31 Dec 2026

Professional home redesign after real-device feedback ("so bad layout").
Clear wallpaper by default (white wash removed; dim is now opt-in only),
normal-size icons (58dp, 4-column grid), 12sp white labels with shadow,
slim "Search apps" pill, elegant slim clock/date, frosted translucent
dock pill with no label, tiny page dots only. Removed: giant bottom
Apps/Library/Edit/Settings button bar, giant page arrow buttons and the
Dock label button. Swipe up for all apps, swipe past the last page for
app library, long-press empty space for edit/widgets/wallpaper/settings.
Existing installs get a one-time design migration to the sane defaults
while keeping their apps, folders, pages and themes. All customisation,
backup/restore, layout copy and safe mode kept.

## 1.0.2 — 31 Dec 2026

Crash fix. Aura GX6 closed on open on a Samsung S26 Ultra
("closed because this app has a bug"). Root cause not proven without
a device log, so the whole startup path is hardened: uncaught-crash
handler writes a crash log and reopens in safe mode next launch;
render failures fall back to a safe-mode home (apps list, Settings,
reset layout, share crash log) instead of closing; every optional
section (service cards, widgets, icons/icon packs, dock, grid cells,
gestures, welcome/update dialogs) is individually guarded; corrupt or
oversized layout data is sanitised/reset instead of crashing; widget
host/manager are nullable. Settings gains Crash log & safe mode
(view/share/clear, open safe mode, reset layout).

## 1.0.1 — 30 Dec 2026

Play Protect install fix. Google Play Protect hard-blocked sideload
install of v1.0 ("can request access to sensitive data", no Install
anyway) because of the accessibility lock service, notification
listener (badges) and READ_CONTACTS/READ_CALENDAR permissions.
All four removed from the manifest; services deleted. Impact:
lock/shade/recents/screenshot gestures, notification badges,
contacts search and calendar next-event are off in this build and
explain themselves in Settings. Everything else unchanged.

## 1.0 — 30 Dec 2026

First release of Aura GX6. Premium look for any cheap Android phone,
free: clean zero-setup default, deep pro customisation in Settings,
Android 7.0+ (minSdk 24), tiny APK, LRU downsampled icon cache, heavy
effects off by default, no background drain.

- **Copy old launcher layout**: setup wizard; permitted favorites
  providers; import exported backup files (JSON/XML/text/zip/binary
  scan) keeping home/dock/folder/screen order; smart starter layout.
  Android sandbox limits stated honestly in-app.
- Multi-page home (1–5, infinite scroll option), two dock pages,
  grid 3–6 × 4–8, padding, wallpaper dim/optional blur, search-bar styles.
- Themes light/dark/AMOLED/auto, accents + custom colours, fonts,
  label size/bold/shadow, dock/drawer/folder styles, icon shapes +
  icon packs, per-area icon resize (home/dock/drawer/folder).
- Folders incl. large folders; drawer tabs (All/Recent/Frequent/
  Groups/Hidden), sort, list/grid; search apps/contacts/settings/actions.
- Gestures: swipe, double-tap, pinch, two-finger, per-icon swipe —
  all assignable; optional accessibility lock/shade/recents/screenshot.
- Widgets resize + stack; badges/dots (optional Notification Access,
  counts only); lock layout; hide/rename/custom icon; app shortcuts
  open/pin; quick toggles; clock/battery/weather/calendar cards
  (weather: no API key, opens app/search).
- Full backup/restore (format 2, format 1 still restores), share,
  auto backup restore points + schedule.
- Default home via role request; in-app updater with changelog.
