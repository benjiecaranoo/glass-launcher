package com.glasslauncher

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Some phones, realme ones in particular, drop the recents button when a third party
 * launcher takes over. This opt-in service can open the recent apps screen for those
 * phones. It stays switched off until the user turns it on in the accessibility
 * settings, and it never reads anything on the screen.
 */
class RecentsAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        service = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (service === this) service = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var service: RecentsAccessibilityService? = null

        /** True while the user has the service switched on. */
        val isRunning: Boolean get() = service != null

        /** Opens the recent apps screen. Returns false when the service is off. */
        fun openRecents(): Boolean =
            service?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS) ?: false
    }
}
