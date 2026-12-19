package com.hidespace.app

import android.content.Context
import android.content.Intent

object AppListHelper {
    /** Tất cả app có icon trên launcher (kể cả app hệ thống như Điện thoại, Camera). */
    fun loadAll(ctx: Context): List<AppInfo> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.packageName }
            .sortedBy { it.name.lowercase() }
    }
}
