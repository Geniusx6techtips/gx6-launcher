# Changelog — Aura GX6

Created by **GeniusX6 (Adhip Pandey)**. Free and unlimited.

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
