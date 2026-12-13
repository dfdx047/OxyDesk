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
