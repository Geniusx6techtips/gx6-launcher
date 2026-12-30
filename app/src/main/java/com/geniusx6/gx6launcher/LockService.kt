// Aura GX6 — optional accessibility service for lock/shade gestures.
// Original code by GeniusX6 (Adhip Pandey), MIT. It performs ONLY the
// global lock action when the user double-taps the home screen. It does
// not read screen content, windows, text or events (canRetrieveWindowContent
// is false and no event types are requested in the service config).
package com.geniusx6.gx6launcher

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent

class LockService : AccessibilityService() {
    companion object { @Volatile var instance: LockService? = null }

    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }
    override fun onDestroy() { if (instance === this) instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* deliberately ignored */ }
    override fun onInterrupt() {}

    fun lockNow(): Boolean =
        Build.VERSION.SDK_INT >= 28 && performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)

    /** Optional gesture actions. Still no screen-content access: these are
     *  Android global actions only (shade, quick settings, recents, screenshot). */
    fun globalAction(action: String): Boolean = try {
        when (action) {
            "shade" -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            "quicksettings" -> performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
            "recents" -> performGlobalAction(GLOBAL_ACTION_RECENTS)
            "home" -> performGlobalAction(GLOBAL_ACTION_HOME)
            "screenshot" -> Build.VERSION.SDK_INT >= 28 &&
                performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            "lock" -> lockNow()
            else -> false
        }
    } catch (e: Exception) { false }
}
