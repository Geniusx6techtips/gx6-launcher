# Aura GX6

**Premium look for any cheap Android phone — free.** Aura GX6 is a home screen that makes a cheap Android phone feel premium, free and unlimited. Clean, simple
and elegant out of the box with zero setup, smooth on 2–3 GB RAM
phones, and deep pro customisation hidden in Settings for anyone who
wants it. No paywall, no ads, no account, no tracking — everything is
free and unlimited.

Created by **GeniusX6 (Adhip Pandey)**.

![Aura GX6 icon](icon-512.png)

_Display name: **Aura GX6**. The staged repo (`gx6-launcher`), package
(`com.geniusx6.gx6launcher`), signer and release asset
(`GX6-Launcher-v3.0.0.apk`) keep their original naming for simplicity and
update continuity — there is no `aura-gx6` repo._

## Features (v3.0)

- **Copy your old launcher layout** — first-run setup wizard copies your
  current home as close as Android allows: permitted favorites providers
  where Android grants access, import of your old launcher's exported
  backup file (JSON/XML/text/zip, binary backups scanned for app
  components; home/dock/folder/screen order kept for installed apps), or
  a smart starter layout. Honest limit: Android's sandbox blocks reading
  another launcher's private layout directly, and live widgets/wallpaper
  cannot move between launchers.
- **Multi-page home** (1–5 pages, optional infinite scroll, chosen home
  page, page reorder/remove) + **two dock pages**, configurable grid
  (3–6 × 4–8, wider on landscape/tablet/foldable), grid padding, wallpaper
  dim and optional Android 12+ wallpaper blur (off by default). Pages
  follow your finger with edge resistance; drag icons onto each other
  to make folders, onto the dock, or hold at the screen edge to change
  page. Edit mode jiggles; press/launch/folder animations with haptics
  (all adjustable: full/reduced/off).
- **One-tap presets** — Clean / Pro / Compact / Large change only the
  look, never your apps or layout. **Settings search** jumps straight
  to any setting.
- **Themes** — light / dark / AMOLED / system-auto, accent colours +
  custom accent/background/text colours, system fonts, label size/bold/
  shadow, search-bar styles (pill/bar/minimal/hidden), dock styles
  (floating frosted/bar/minimal/hidden, labels), drawer grid/list,
  folder styles (preview/solid/outline).
- **Icons** — original shapes (squircle, circle, rounded, square,
  teardrop, hexagon, diamond), wallpaper-dynamic accent colour, **separate resize for home/dock/drawer/folder**, standard
  icon-pack support (appfilter mapping, unmapped apps keep system icons),
  per-app custom icon and rename.
- **Folders**, including **large folders** that show apps inside on the
  home screen; folder columns 3–5.
- **Drawer** with tabs (All / Recent / Frequent / Groups / Hidden),
  Suggested row, A–Z scrubber rail, sort options, solid/frosted/clear
  background, app library by category, and instant ranked search
  (prefix/initials/subsequence) across apps, settings and actions,
  plus optional web search.
- **Gestures** — swipe up/down/sideways, double-tap, pinch in/out,
  two-finger swipes, per-icon swipe-up app; each assignable (drawer,
  search, library, settings, edit, lock, shade, quick settings, recents,
  screenshot, wallpaper, widgets). Lock/shade/recents/screenshot are
  off since v1.0.1 (accessibility service removed — Play Protect
  hard-blocked install); the app explains this in Settings.
- **Widgets** with system bind consent, resize (taller/shorter) and
  stack mode; **lock layout**; hide apps; **app shortcuts**
  (open or pin to home); **quick toggles** (Wi-Fi, Bluetooth, torch…);
  clock/battery/weather/calendar cards (weather has no API key/account —
  it opens your weather app or a search for your city; calendar card
  opens your calendar — next-event reading off since v1.0.1).
- **Full backup/restore** — pages, dock pages, folders, hidden/renamed
  apps, custom icons, gestures, theme, cards and settings in one JSON
  file; export, share, auto backup with rotating restore points and
  schedule (on-change/daily/weekly, checked on open — no background
  service). Format-1 backups still restore.
- **Settings hub** — hold empty home space → ⚙ Aura GX6 settings: Desktop, Dock,
  App drawer, Folders, Look & feel, Gestures, Widgets, Backup, Updates.
- **Clean edit mode** — long-press menus, drag rearrange, remove badges.
- **Default home** via Android's role request (Settings fallback),
  in-app updater from GitHub Releases with changelog/what's-new.

## Built for cheap phones

- **Android 7.0+ (minSdk 24)** — covers cheap and older phones,
  including Android Go-class hardware.
- **Tiny APK, zero heavy libraries** — native Kotlin, no AndroidX, no
  ad/analytics SDKs, no bundled fonts or icon packs.
- **Low RAM** — icons are downsampled once to at most 192px and kept
  in a byte-bounded (~12 MB) LRU bitmap cache loaded on background
  threads with placeholders; the drawer/library recycle cells, returning
  home never reloads or redraws everything, and layout saves are atomic
  and off the UI thread (v2.0 stability rebuild).
- **No background drain** — no always-on services, no polling. The
  clock card ticks only while the home screen is visible; the update
  check runs at most once a day when you open the launcher. The
  No accessibility/notification services since v1.0.1.
- **Smooth without heavy animation** — instant screen changes, no
  blur/shader effects, plain views the cheapest GPU can draw.
- **Simple by default, pro when wanted** — a clean seeded home screen
  on first run; grid/icon/dock/gesture/folder/theme/backup options
  live in Settings, not in your face.

## Honest limits

- **System edge gestures win.** Samsung (and other makers') gesture
  bars own swipes that start at the very edge of the screen. GX6
  gestures work from the home-screen area itself.
- **Lock/shade/recents/screenshot gestures are off (v1.0.1+).** They needed an accessibility service, which made Google Play Protect hard-block installing Aura GX6. Use your phone's own gestures/buttons for those.
- **Widgets need your consent, and a default home helps.** Android
  asks you to allow each widget bind; some phones (including Samsung)
  behave best once Aura GX6 is the default home app. Widget IDs
  in a backup may not restore on a different phone — re-add widgets
  there.
- **Copying another launcher is best-effort, by Android's design.**
  No launcher can read another's private layout database. Aura GX6 uses
  permitted favorites providers and user-exported backup files only —
  no circumvention — so exact positions, widgets and wallpaper do not
  transfer. Features are reimplemented in original code; no other
  launcher's code, assets or trade dress is copied.
- **Weather has no live temperature feed** (that would need an API
  key/account). The card opens your weather app or searches your city.
- **Badges, contacts search and calendar next-event are off
  (v1.0.1+)** for the same Play Protect install reason.
- App icons are your installed apps' own icons, shaped by GX6. Aura GX6 does not bundle or replace other apps' artwork.

## Install

Download `GX6-Launcher-v1.0.1.apk` from
[Releases](https://github.com/Geniusx6techtips/gx6-launcher/releases),
verify it against `SHA256SUMS.txt`, and install (Android 7.0+). Then
open Aura GX6 → Settings → **Set as default home**. Future updates
arrive in-app with their changelog, and through the GX6 F-Droid repo.

## Permissions

- Internet / network state: the optional update check only.
- Install unknown apps (optional, revocable): so the updater can offer
  Android's install prompt; you tap Install once.
- Set wallpaper: opens the system wallpaper picker.
- No accessibility, notification-access, contacts or calendar permissions (removed v1.0.1 — Play Protect blocked install).
- Flashlight: quick-toggle torch.

No account, no analytics, no ads. Aura GX6 never scans your photos or
messages, contacts or calendar.

## Build

Two distribution flavours, same app: `github` (in-app updater from
GitHub Releases) and `fdroid` (updater compiled out — no network code,
no INTERNET/ACCESS_NETWORK_STATE/REQUEST_INSTALL_PACKAGES permissions;
updates come from F-Droid). `./gradlew assembleFdroidRelease` builds
the F-Droid flavour; Fastlane metadata is in
`fastlane/metadata/android/en-US/`.

`./build-apk.sh` builds the `github` flavour (debug + release-signed
APKs) with no Gradle or Android Studio needed (JDK 17, Kotlin
compiler, Android SDK 34).
`./run-tests.sh` runs the JVM logic tests. No third-party app
libraries; the Kotlin standard library (Apache-2.0) is bundled — see
`THIRD-PARTY-LICENSES.md`. The icon is original code-drawn artwork:
`tools/generate_icon.py` regenerates every density.

## Licence & independence

MIT — see `LICENSE`. Copyright (c) 2026 GeniusX6 (Adhip Pandey).

Aura GX6 by GeniusX6 (Adhip Pandey) is an independent, unofficial
app. It is not affiliated with, endorsed by, or sponsored by Apple,
Samsung, Google, Huawei or any other launcher maker. All product and
company names are trademarks of their respective owners and are used
only to describe compatibility. Every icon, name and layout in Aura GX6 is original; generic launcher features (grids, docks,
drawers, folders, widgets, gestures) are implemented from scratch.

More free GX6 apps: Find GX6, Reach GX6, Lens GX6, Tune GX6, Guard GX6, Boost GX6, Share GX6 — https://github.com/Geniusx6techtips
