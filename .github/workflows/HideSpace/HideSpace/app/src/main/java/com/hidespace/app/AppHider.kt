package com.hidespace.app

import android.content.Context

object AppHider {
    /** hide = true: tắt icon launcher của app; false: bật lại. Trả về true nếu mọi lệnh thành công. */
    fun setHidden(ctx: Context, pkg: String, hide: Boolean): Boolean {
        val comps = AppListHelper.launcherComponents(ctx, pkg)
        if (comps.isEmpty()) return false
        val action = if (hide) "disable" else "enable"
        var ok = true
        for (c in comps) {
            val (code, out) = ShizukuHelper.exec("pm $action --user 0 '$c'")
            android.util.Log.d("HideSpace", "pm $action $c -> $code: $out")
            if (code != 0) ok = false
        }
        return ok
    }
}
