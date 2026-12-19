package com.hidespace.app

import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/** Chỉ tải icon của dòng đang hiện; cache ~100 icon gần nhất. */
class IconLoader(context: Context) {
    private val pm = context.applicationContext.packageManager
    private val main = Handler(Looper.getMainLooper())
    private val executor = Executors.newFixedThreadPool(2)
    private val cache = LruCache<String, Drawable>(100)

    fun bind(view: ImageView, pkg: String) {
        view.tag = pkg
        val cached = cache.get(pkg)
        if (cached != null) {
            view.setImageDrawable(cached)
            return
        }
        view.setImageDrawable(null)
        try {
            executor.execute {
                // Dòng đã cuộn đi / dùng lại cho app khác thì khỏi tải.
                if (view.tag != pkg) return@execute
                val icon = try {
                    pm.getApplicationIcon(pkg)
                } catch (e: Exception) {
                    null
                } ?: return@execute
                cache.put(pkg, icon)
                main.post { if (view.tag == pkg) view.setImageDrawable(icon) }
            }
        } catch (_: RejectedExecutionException) {
        }
    }

    fun shutdown() {
        executor.shutdownNow()
    }
}
