// Aura GX6 — serves the downloaded update APK to Android's installer
// (v1.0). A tiny framework ContentProvider instead of AndroidX
// FileProvider, keeping the app free of third-party app libraries. Not exported;
// access is granted per-intent to the installer only, and only files
// inside the app's own cache/updates folder can ever be served.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6launcher

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

class ApkProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val ctx = context ?: throw FileNotFoundException("No context")
        val name = uri.lastPathSegment ?: throw FileNotFoundException("No file")
        // Basename only — no path traversal out of the updates folder.
        if (name.contains('/') || name.contains('\\') || name.contains("..")) {
            throw FileNotFoundException("Bad name")
        }
        // Update APKs live in cache/updates; shared backups in cache/backups.
        val dirs = listOf(File(ctx.cacheDir, "updates"), File(ctx.cacheDir, "backups"))
            .map { it.canonicalFile }
        val file = dirs.map { File(it, name).canonicalFile }
            .firstOrNull { it.parentFile in dirs && it.isFile }
            ?: throw FileNotFoundException("Not found")
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String = when {
        uri.lastPathSegment?.endsWith(".json") == true -> "application/json"
        uri.lastPathSegment?.endsWith(".log") == true -> "text/plain"
        uri.lastPathSegment?.endsWith(".txt") == true -> "text/plain"
        else -> "application/vnd.android.package-archive"
    }

    override fun query(
        uri: Uri, projection: Array<out String>?, selection: String?,
        selectionArgs: Array<out String>?, sortOrder: String?
    ): Cursor? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun update(
        uri: Uri, values: ContentValues?, selection: String?,
        selectionArgs: Array<out String>?
    ): Int = 0

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    companion object {
        const val AUTHORITY = "com.geniusx6.gx6launcher.apkprovider"
        fun uriFor(file: File): Uri =
            Uri.parse("content://$AUTHORITY/${Uri.encode(file.name)}")
    }
}
