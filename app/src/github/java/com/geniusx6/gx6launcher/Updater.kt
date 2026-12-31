// Aura GX6 — GitHub flavour in-app updater (network + download).
//
// Checks GitHub Releases for a newer Aura GX6 and downloads the APK.
// Framework only (HttpURLConnection), no third-party libraries. The pure
// parsing/comparison logic is in UpdateLogic.kt (src/main). Installing
// is done by Android's own installer prompt — the user taps Install once.
//
// This file exists ONLY in the "github" product flavour. The "fdroid"
// flavour compiles src/fdroid/.../Updater.kt instead: a stub with the
// same API and no network code, and its manifest overlay removes
// INTERNET, ACCESS_NETWORK_STATE and REQUEST_INSTALL_PACKAGES, so the
// F-Droid build cannot self-update at all. Updates come from F-Droid.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited, MIT.
package com.geniusx6.gx6launcher

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

fun MainActivity.checkForUpdates(manual: Boolean) {
    Thread {
        var message: String? = null
        var release: ReleaseInfo? = null
        try {
            val conn = URL("https://api.github.com/repos/${MainActivity.REPO}/releases/latest").openConnection() as HttpURLConnection
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "GX6-Launcher/${MainActivity.VERSION}")
            conn.connectTimeout = 8000; conn.readTimeout = 8000
            if (conn.responseCode == 404) message = "No releases published yet for Aura GX6. You are on v${MainActivity.VERSION}."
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
                rel != null && UpdateLogic.isNewer(rel.version, MainActivity.VERSION) -> showUpdateDialog(rel)
                rel != null -> if (manual) AlertDialog.Builder(this)
                    .setTitle("You are up to date")
                    .setMessage("Aura GX6 v${MainActivity.VERSION} is the latest release.")
                    .setPositiveButton("OK", null).show()
                manual && message != null -> AlertDialog.Builder(this)
                    .setTitle("Check for updates").setMessage(message)
                    .setPositiveButton("OK", null).show()
            }
        }
    }.start()
}

private fun MainActivity.showUpdateDialog(rel: ReleaseInfo) {
    val notes = UpdateLogic.notesSummary(rel.notes)
    AlertDialog.Builder(this)
        .setTitle("Update available: v${rel.version}")
        .setMessage("You have v${MainActivity.VERSION}." + if (notes.isNotBlank()) "\n\n$notes" else "")
        .setPositiveButton(if (rel.apk != null) "Download & install" else "Open releases") { _, _ ->
            if (rel.apk != null) downloadAndInstall(rel) else openReleasesPage()
        }
        .setNegativeButton("Later", null)
        .show()
}

private fun MainActivity.openReleasesPage() {
    try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${MainActivity.REPO}/releases")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    catch (e: Exception) { toast("Open github.com/${MainActivity.REPO}/releases") }
}

private fun MainActivity.downloadAndInstall(rel: ReleaseInfo) {
    val apk = rel.apk ?: return
    toast("Downloading v${rel.version}…")
    Thread {
        try {
            val dir = File(cacheDir, "updates").apply { mkdirs() }
            val file = File(dir, apk.name)
            val conn = URL(apk.downloadUrl).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "GX6-Launcher/${MainActivity.VERSION}")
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
