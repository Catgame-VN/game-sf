package com.hidespace.app

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.util.Log

/** Sau khi máy khởi động lại: gọi dịch vụ chặn thông báo chạy lại (nếu đã được cấp quyền). */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        try {
            NotificationListenerService.requestRebind(
                ComponentName(context, HideNotificationService::class.java)
            )
            Log.d("HideSpace", "boot: requested notification listener rebind")
        } catch (e: Exception) {
            Log.w("HideSpace", "boot rebind failed: ${e.message}")
        }
    }
}
