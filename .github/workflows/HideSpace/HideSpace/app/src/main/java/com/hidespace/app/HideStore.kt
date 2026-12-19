package com.hidespace.app

import android.content.Context
import java.io.File

// Lưu tại Android/data/com.hidespace.app/files/hidden.txt (mỗi dòng 1 package)
object HideStore {
    private fun file(ctx: Context) = File(ctx.getExternalFilesDir(null), "hidden.txt")

    fun getHidden(ctx: Context): MutableSet<String> {
        return try {
            val f = file(ctx)
            if (!f.exists()) mutableSetOf()
            else f.readLines()
                .map { it.trim().substringBefore('/') } // tương thích bản cũ "pkg/class"
                .filter { it.isNotBlank() }
                .toMutableSet()
        } catch (e: Exception) {
            mutableSetOf()
        }
    }

    fun save(ctx: Context, set: Set<String>) {
        try {
            file(ctx).writeText(set.joinToString("\n"))
        } catch (_: Exception) {
        }
    }
}
