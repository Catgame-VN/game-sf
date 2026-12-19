package com.hidespace.app

import android.content.Context
import java.io.File

// Lưu tại Android/data/com.hidespace.app/files/
//   hidden.txt        : các package đang bị ẩn
//   temp_enabled.txt  : app ẩn đang được bật tạm để mở (sẽ ẩn lại lần sau)
object HideStore {
    private fun file(ctx: Context, name: String) = File(ctx.getExternalFilesDir(null), name)

    private fun read(ctx: Context, name: String): MutableSet<String> = try {
        val f = file(ctx, name)
        if (!f.exists()) mutableSetOf()
        else f.readLines().map { it.trim().substringBefore('/') }.filter { it.isNotBlank() }.toMutableSet()
    } catch (e: Exception) { mutableSetOf() }

    private fun write(ctx: Context, name: String, set: Set<String>) {
        try { file(ctx, name).writeText(set.joinToString("\n")) } catch (_: Exception) { }
    }

    fun getHidden(ctx: Context) = read(ctx, "hidden.txt")
    fun save(ctx: Context, set: Set<String>) = write(ctx, "hidden.txt", set)

    fun getTemp(ctx: Context) = read(ctx, "temp_enabled.txt")
    fun saveTemp(ctx: Context, set: Set<String>) = write(ctx, "temp_enabled.txt", set)
}
