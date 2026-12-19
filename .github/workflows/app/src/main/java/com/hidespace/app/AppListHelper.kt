package com.hidespace.app

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

object AppListHelper {
    fun loadUserApps(ctx: Context): List<AppInfo> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        // MATCH_DISABLED_COMPONENTS: vẫn thấy app đã ẩn để bỏ tick được
        val list = pm.queryIntentActivities(intent, PackageManager.MATCH_DISABLED_COMPONENTS)
        return list.mapNotNull { ri ->
            val ai = ri.activityInfo.applicationInfo
            if (ai.flags and ApplicationInfo.FLAG_SYSTEM != 0) return@mapNotNull null
            if (ai.packageName == ctx.packageName) return@mapNotNull null
            AppInfo(
                name = ri.loadLabel(pm).toString(),
                packageName = ai.packageName,
                component = ri.activityInfo.packageName + "/" + ri.activityInfo.name,
                icon = ri.loadIcon(pm)
            )
        }.distinctBy { it.component }.sortedBy { it.name.lowercase() }
    }
}
