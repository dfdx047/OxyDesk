// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.gamemode

enum class HudLayoutStyle(val labelPtBr: String) {
    BAR_COMPACT("Barra Fina"),
    CARD_COMPACT("Card Compacto"),
    CARD_FULL("Card Completo"),
}

data class GameProfile(
    val packageName: String,
    val refreshRateHz: Int = 0,
    val gameMode: String = "standard",
    val autoShowHud: Boolean = true,
    val hudLayout: HudLayoutStyle = HudLayoutStyle.BAR_COMPACT,
)
