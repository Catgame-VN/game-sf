package com.hidespace.app

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo

object AppListHelper {
    /** userOnly = true: bỏ app hệ thống. Luôn bỏ HideSpace. */
    fun loadAll(ctx: Context, userOnly: Boolean): List<AppInfo> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .filter { ri ->
                val ai = ri.activityInfo.applicationInfo
                ai.packageName != ctx.packageName &&
                    !(userOnly && ai.flags and ApplicationInfo.FLAG_SYSTEM != 0)
            }
            .map { AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.packageName }
            .sortedBy { it.name.lowercase() }
    }
}
