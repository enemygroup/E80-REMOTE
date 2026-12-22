package com.e80.receiver.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.e80.receiver.ReceiverState

/**
 * Optional. Enabled manually by the user in Accessibility settings.
 * Used only to perform global Back and Home actions. It does not read screen content
 * (canRetrieveWindowContent is false) and does not record input.
 */
class E80AccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
        ReceiverState.update { it.copy(accessibilityEnabled = true) }
        ReceiverState.log("accessibility control enabled")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        ReceiverState.update { it.copy(accessibilityEnabled = false) }
        return super.onUnbind(intent)
    }

    companion object {
        @Volatile
        var instance: E80AccessibilityService? = null
            private set
    }
}
