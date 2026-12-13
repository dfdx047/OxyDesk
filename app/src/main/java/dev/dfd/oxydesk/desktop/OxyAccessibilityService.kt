package dev.dfd.oxydesk.desktop

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import dev.dfd.oxydesk.core.state.OxyDeskState
import java.lang.ref.WeakReference

class OxyAccessibilityService : AccessibilityService() {

    companion object {
        private const val DEBOUNCE_MS = 250L

        @Volatile
        private var instanceRef: WeakReference<OxyAccessibilityService>? = null

        fun isConnected(): Boolean = instanceRef?.get() != null

        fun performBackAction(): Boolean =
            instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_BACK) ?: false

        fun performHomeAction(): Boolean =
            instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false

        fun performRecentsAction(): Boolean =
            instanceRef?.get()?.performGlobalAction(GLOBAL_ACTION_RECENTS) ?: false
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingPackage: String = ""
    private val applyForegroundRunnable = Runnable {
        if (pendingPackage.isNotBlank()) {
            OxyDeskState.setForegroundPackage(pendingPackage)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg.isBlank() ||
            pkg == packageName ||
            pkg == "com.android.systemui" ||
            pkg == "com.coloros.smartsidebar"
        ) {
            return
        }
        if (pkg == pendingPackage && OxyDeskState.foregroundPackage.value == pkg) return
        pendingPackage = pkg
        mainHandler.removeCallbacks(applyForegroundRunnable)
        mainHandler.postDelayed(applyForegroundRunnable, DEBOUNCE_MS)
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

    override fun onDestroy() {
        mainHandler.removeCallbacks(applyForegroundRunnable)
        super.onDestroy()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        mainHandler.removeCallbacks(applyForegroundRunnable)
        instanceRef = null
        return super.onUnbind(intent)
    }
}
