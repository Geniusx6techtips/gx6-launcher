# Aura GX6 1.0.2

Crash fix by GeniusX6 (Adhip Pandey). Free and unlimited.

Aura GX6 closed on open on a Samsung phone ("closed because this app
has a bug"). This release hardens the whole startup path:

- **Safe-mode fallback home** — if anything on the home screen fails
  to draw, Aura GX6 opens a simple working home (apps, Settings,
  reset layout, share crash log) instead of closing.
- **Crash log** — uncaught crashes are saved on the phone; next launch
  opens in safe mode. View/share/clear it in Settings → Crash log &
  safe mode. Sharing it helps fix the exact cause.
- Every optional startup feature is individually guarded: service
  cards, widgets, app icons/icon packs, dock, grid cells, gestures,
  welcome and update dialogs. One bad icon or widget can no longer
  close the launcher.
- Corrupt or oversized layout data is sanitised or reset safely
  (a restore point is kept) instead of crashing startup.

Installs over 1.0.1, same signing key, layout/settings stay.
