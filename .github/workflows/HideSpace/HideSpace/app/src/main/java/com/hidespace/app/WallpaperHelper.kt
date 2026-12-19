package com.hidespace.app

import android.app.WallpaperManager
import android.content.Context
import android.net.Uri
import java.io.File

object WallpaperHelper {
    private fun wallFile(ctx: Context) = File(ctx.getExternalFilesDir(null), "wall.jpg")

    fun savePicked(ctx: Context, uri: Uri): Boolean = try {
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            wallFile(ctx).outputStream().use { output -> input.copyTo(output) }
        }
        true
    } catch (e: Exception) { false }

    fun apply(ctx: Context): Boolean {
        val f = wallFile(ctx)
        if (!f.exists()) return false
        return try {
            f.inputStream().use { WallpaperManager.getInstance(ctx).setStream(it) }
            true
        } catch (e: Exception) { false }
    }
}
