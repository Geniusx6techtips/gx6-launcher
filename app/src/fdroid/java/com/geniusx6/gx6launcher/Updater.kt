// Aura GX6 — F-Droid flavour updater stub.
//
// The F-Droid build contains NO self-updater and NO network code:
// updates come from F-Droid itself. This stub keeps the same API as
// the GitHub flavour's Updater (src/github/.../Updater.kt) so shared
// code compiles unchanged, but it can never touch the network,
// download an APK, or prompt an install. The fdroid manifest overlay
// also removes INTERNET, ACCESS_NETWORK_STATE and
// REQUEST_INSTALL_PACKAGES, so the capability is absent at the
// permission level too. (Web search in the drawer still opens the
// user's browser app; Aura GX6 itself makes no network requests.)
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited, MIT.
package com.geniusx6.gx6launcher

import android.app.AlertDialog

fun MainActivity.checkForUpdates(manual: Boolean) {
    if (!manual) return
    AlertDialog.Builder(this)
        .setTitle("Check for updates")
        .setMessage(
            "Aura GX6 v${MainActivity.VERSION} — updates for this build " +
                "come from F-Droid. Open F-Droid to check for a newer version."
        )
        .setPositiveButton("OK", null)
        .show()
}
