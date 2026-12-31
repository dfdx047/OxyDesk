// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.state

enum class TaskbarStyle(val labelPtBr: String) {
    FIXED_BAR("Barra Fixa (DeX)"),
    FLOATING_DOCK("Dock Flutuante"),
}

enum class TaskbarAlignment(val labelPtBr: String) {
    CENTER("Centralizado"),
    LEFT("À Esquerda"),
}

enum class TaskbarDensity(val labelPtBr: String, val heightDp: Int) {
    COMPACT("Compacta", 44),
    STANDARD("Padrão", 52),
    LARGE("Grande", 60),
}

data class TaskbarConfig(
    val style: TaskbarStyle = TaskbarStyle.FIXED_BAR,
    val alignment: TaskbarAlignment = TaskbarAlignment.CENTER,
    val density: TaskbarDensity = TaskbarDensity.STANDARD,
    val showLayoutButton: Boolean = true,
    val showDesktopButton: Boolean = true,
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val showBattery: Boolean = true,
    val showWifi: Boolean = true,
    val showMiniTelemetry: Boolean = false,
    val autoHideInFullscreen: Boolean = false,
    val launchAppsInFullscreen: Boolean = false,
)
