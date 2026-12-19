package com.hidespace.app

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * Xoá ngay thông báo của các app trong không gian riêng.
 * Cần người dùng bật "Truy cập thông báo" cho HideSpace trong Cài đặt hệ thống.
 */
class HideNotificationService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        handle(sbn)
    }

    override fun onListenerConnected() {
        // Dọn các thông báo đang có sẵn của app ẩn.
        try {
            activeNotifications?.forEach { handle(it) }
        } catch (e: Exception) {
            Log.w("HideSpace", "sweep failed: ${e.message}")
        }
    }

    private fun handle(sbn: StatusBarNotification) {
        try {
            if (sbn.packageName == packageName) return
            if (HideStore.getHidden(this).contains(sbn.packageName)) {
                cancelNotification(sbn.key)
            }
        } catch (e: Exception) {
            Log.w("HideSpace", "cancel failed: ${e.message}")
        }
    }
}
