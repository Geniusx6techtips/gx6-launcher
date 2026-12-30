// Aura GX6 — optional notification badges/dots.
// Original code by GeniusX6 (Adhip Pandey), MIT. Only runs if the user
// grants Notification Access in Android Settings. It counts active
// notifications per package for dots/counts; it never reads notification
// text, titles or content, and nothing leaves the phone.
package com.geniusx6.gx6launcher

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class BadgeService : NotificationListenerService() {
    companion object {
        @Volatile var counts: Map<String, Int> = emptyMap()
        @Volatile var connected: Boolean = false
    }

    override fun onListenerConnected() { connected = true; refresh() }
    override fun onListenerDisconnected() { connected = false; counts = emptyMap() }
    override fun onNotificationPosted(sbn: StatusBarNotification?) { refresh() }
    override fun onNotificationRemoved(sbn: StatusBarNotification?) { refresh() }

    private fun refresh() {
        counts = try {
            (activeNotifications ?: emptyArray())
                .filter { it.isClearable }
                .groupingBy { it.packageName }.eachCount()
        } catch (e: Exception) { emptyMap() }
    }
}
