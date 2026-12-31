// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.telemetry

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BatteryBadge(
    val level: Int = -1,
    val isCharging: Boolean = false,
)

/**
 * Mantém o status de bateria da Taskbar de forma passiva (BroadcastReceiver),
 * consumindo 0% de CPU sem polling.
 */
object BatteryBadgeState {

    private val _badge = MutableStateFlow(BatteryBadge())
    val badge: StateFlow<BatteryBadge> = _badge.asStateFlow()

    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null) updateFromIntent(intent)
        }
    }

    @Synchronized
    fun register(context: Context) {
        if (registered) return
        registered = true
        val sticky = context.applicationContext.registerReceiver(
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        )
        if (sticky != null) updateFromIntent(sticky)
    }

    @Synchronized
    fun unregister(context: Context) {
        if (!registered) return
        registered = false
        runCatching { context.applicationContext.unregisterReceiver(receiver) }
    }

    private fun updateFromIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        if (_badge.value.level != level || _badge.value.isCharging != charging) {
            _badge.value = BatteryBadge(level = level, isCharging = charging)
        }
    }
}
