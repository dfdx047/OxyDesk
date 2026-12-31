// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.desktop

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import dev.dfd.oxydesk.core.state.OxyDeskState
import dev.dfd.oxydesk.core.windowing.WindowPreset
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
    private var metaPressedAlone = false
    private var altHeld = false
    private var metaHeld = false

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
            pkg == "com.android.systemui" ||
            pkg == "com.coloros.smartsidebar"
        ) {
            return
        }
        if (pkg == packageName) {
            val cls = event.className?.toString().orEmpty()
            if (cls == DesktopLauncherActivity::class.java.name || cls == "dev.dfd.oxydesk.MainActivity") {
                mainHandler.removeCallbacks(applyForegroundRunnable)
                pendingPackage = pkg
                OxyDeskState.setForegroundPackage(pkg)
                OxyDeskState.setFullscreenAppActive(false)
            }
            return
        }
        if (pkg == pendingPackage && OxyDeskState.foregroundPackage.value == pkg) return
        pendingPackage = pkg
        mainHandler.removeCallbacks(applyForegroundRunnable)
        mainHandler.postDelayed(applyForegroundRunnable, DEBOUNCE_MS)
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null || !OxyDeskState.isDesktopModeActive.value) {
            return super.onKeyEvent(event)
        }

        val keyCode = event.keyCode
        val isMetaKey = keyCode == KeyEvent.KEYCODE_META_LEFT || keyCode == KeyEvent.KEYCODE_META_RIGHT
        val isAltKey = keyCode == KeyEvent.KEYCODE_ALT_LEFT || keyCode == KeyEvent.KEYCODE_ALT_RIGHT

        if (event.action == KeyEvent.ACTION_DOWN) {
            if (isAltKey) {
                altHeld = true
            }
            if (isMetaKey) {
                metaHeld = true
                if (event.repeatCount == 0) metaPressedAlone = true
                return super.onKeyEvent(event)
            }
            val metaActive = event.isMetaPressed || metaHeld
            val altActive = event.isAltPressed || altHeld

            if (metaActive) {
                metaPressedAlone = false
                if (event.repeatCount == 0) {
                    when (keyCode) {
                        KeyEvent.KEYCODE_D -> {
                            DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_SHOW_DESKTOP)
                            return true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            DesktopOverlayService.sendSnapFocused(this, WindowPreset.METADE_ESQUERDA)
                            return true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            DesktopOverlayService.sendSnapFocused(this, WindowPreset.METADE_DIREITA)
                            return true
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            DesktopOverlayService.sendSnapFocused(this, WindowPreset.MAXIMIZADO)
                            return true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            DesktopOverlayService.sendSnapFocused(this, WindowPreset.FLUTUANTE_CENTRAL)
                            return true
                        }
                    }
                }
            }

            if (event.repeatCount == 0) {
                if (altActive && keyCode == KeyEvent.KEYCODE_TAB) {
                    DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_ALT_TAB_NEXT)
                    return true
                }
                if (altActive && keyCode == KeyEvent.KEYCODE_F4) {
                    DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_CLOSE_FOCUSED)
                    return true
                }
                if (altActive && keyCode == KeyEvent.KEYCODE_SPACE) {
                    DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_TOGGLE_START_MENU)
                    return true
                }
                if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
                    if (OxyDeskState.isAltTabOpen.value ||
                        OxyDeskState.isStartMenuOpen.value ||
                        OxyDeskState.isControlCenterOpen.value
                    ) {
                        OxyDeskState.closeAltTab()
                        OxyDeskState.setStartMenuOpen(false)
                        OxyDeskState.setControlCenterOpen(false)
                        return true
                    }
                }
            }
        } else if (event.action == KeyEvent.ACTION_UP) {
            if (isMetaKey) {
                metaHeld = false
                if (metaPressedAlone) {
                    metaPressedAlone = false
                    DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_TOGGLE_START_MENU)
                    return true
                }
            }
            if (isAltKey) {
                altHeld = false
                if (OxyDeskState.isAltTabOpen.value) {
                    DesktopOverlayService.sendAction(this, DesktopOverlayService.ACTION_ALT_TAB_COMMIT)
                    return true
                }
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
