package dev.dfd.oxydesk.desktop

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import dev.dfd.oxydesk.core.state.OxyDeskState
import java.lang.ref.WeakReference

class OxyAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        private var instanceRef: WeakReference<OxyAccessibilityService>? = null

        fun isConnected(): Boolean = instanceRef?.get() != null

        fun performBackAction(): Boolean =
            instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_BACK) ?: false

        fun performHomeAction(): Boolean =
            instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false

        fun performRecentsAction(): Boolean =
            instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_RECENTS) ?: false

        fun performNotificationsAction(): Boolean =
            instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) ?: false
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString().orEmpty()
            if (pkg.isNotBlank() &&
                pkg != packageName &&
                pkg != "com.android.systemui" &&
                pkg != "com.coloros.smartsidebar"
            ) {
                OxyDeskState.setForegroundPackage(pkg)
            }
        }
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event != null &&
            event.action == KeyEvent.ACTION_DOWN &&
            event.repeatCount == 0 &&
            OxyDeskState.isDesktopModeActive.value
        ) {
            val isAltSpace = event.isAltPressed && event.keyCode == KeyEvent.KEYCODE_SPACE
            val isMetaD = event.isMetaPressed && event.keyCode == KeyEvent.KEYCODE_D
            if (isAltSpace || isMetaD) {
                DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_TOGGLE_START_MENU)
                return true
            }
        }
        return super.onKeyEvent(event)
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        instanceRef = null
        return super.onUnbind(intent)
    }
}
