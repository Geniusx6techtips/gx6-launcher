# Aura GX6 2.0.0

Stability rebuild. Free and unlimited, by GeniusX6 (Adhip Pandey).

**Hold empty home space → ⚙ Aura GX6 settings** — customise everything
from one hub: Desktop, Dock, App drawer, Folders, Look & feel,
Gestures, Widgets, Backup & restore, Updates.

What was unstable and is now fixed:

- Icons and the app list load in the background — scrolling and
  returning home no longer freeze or flicker.
- App drawer/library recycle cells instead of building every app at once.
- Returning home does not reload or redraw everything; app installs are
  picked up automatically in the background.
- Layout saves are atomic and off the UI thread.
- Page swipes animate in place (slide/fade/scale/none in Settings).
- Gestures ignore the screen edges, so Samsung back/home gestures win.
- Widgets are reused instead of recreated; settings keep your scroll place.

Installs over 1.1.0 — layout, folders, dock, themes and settings stay.
Notification badges stay off (notification access hard-blocks installs
via Play Protect); Aura GX6 explains this in Settings.

Independent and unofficial; not affiliated with any other launcher maker.
Original code, icons and layout. MIT licence.
