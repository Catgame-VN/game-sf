package com.hidespace.app

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File

object WallpaperHelper {
    // Ảnh nền màn hình thường (áp dụng vào wallpaper hệ thống)
    private fun wallFile(ctx: Context) = File(ctx.getExternalFilesDir(null), "wall.jpg")

    // Ảnh nền không gian ẩn: lưu trong bộ nhớ riêng của app (file manager không thấy)
    private fun vaultFile(ctx: Context) = File(ctx.filesDir, "vault_wall.jpg")

    private fun copy(ctx: Context, uri: Uri, dest: File): Boolean = try {
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        }
        true
    } catch (e: Exception) { false }

    fun savePicked(ctx: Context, uri: Uri): Boolean = copy(ctx, uri, wallFile(ctx))

    fun saveVaultPicked(ctx: Context, uri: Uri): Boolean = copy(ctx, uri, vaultFile(ctx))

    fun apply(ctx: Context): Boolean {
        val f = wallFile(ctx)
        if (!f.exists()) return false
        return try {
            f.inputStream().use { WallpaperManager.getInstance(ctx).setStream(it) }
            true
        } catch (e: Exception) { false }
    }

    /** Đọc ảnh nền không gian ẩn, thu nhỏ vừa màn hình để khỏi tốn RAM. Null nếu chưa chọn. */
    fun loadVaultBitmap(ctx: Context): Bitmap? {
        val f = vaultFile(ctx)
        if (!f.exists()) return null
        return try {
            val dm = ctx.resources.displayMetrics
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= dm.widthPixels &&
                bounds.outHeight / (sample * 2) >= dm.heightPixels
            ) sample *= 2
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (e: Throwable) { null }
    }
}
