package com.hidespace.app

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo

object AppListHelper {
    // MATCH_DISABLED_COMPONENTS: vẫn thấy app đã bị ẩn (icon bị tắt) để hiện lại được.
    private fun query(ctx: Context, pkg: String? = null): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        if (pkg != null) intent.setPackage(pkg)
        return ctx.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DISABLED_COMPONENTS)
    }

    /** userOnly = true: bỏ app hệ thống (tránh vô tình ẩn Cài đặt, Điện thoại...). Luôn bỏ HideSpace. */
    fun loadAll(ctx: Context, userOnly: Boolean): List<AppInfo> {
        val pm = ctx.packageManager
        return query(ctx)
            .filter { ri ->
                val ai = ri.activityInfo.applicationInfo
                ai.packageName != ctx.packageName &&
                    !(userOnly && ai.flags and ApplicationInfo.FLAG_SYSTEM != 0)
            }
            .map { AppInfo(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.packageName }
            .sortedBy { it.name.lowercase() }
    }

    /** Các activity launcher của 1 app, dạng "pkg/class". */
    fun launcherComponents(ctx: Context, pkg: String): List<String> =
        query(ctx, pkg).map { it.activityInfo.packageName + "/" + it.activityInfo.name }.distinct()
}
