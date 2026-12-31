// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.state

import android.content.Context
import android.content.SharedPreferences
import dev.dfd.oxydesk.core.gamemode.GameProfile
import dev.dfd.oxydesk.core.gamemode.HudLayoutStyle
import dev.dfd.oxydesk.core.windowing.AppRepository
import dev.dfd.oxydesk.core.windowing.InstalledApp
import dev.dfd.oxydesk.core.windowing.RunningWindow
import dev.dfd.oxydesk.core.windowing.WindowPreset
import dev.dfd.oxydesk.ui.theme.OxyVisualTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

object OxyDeskState {

    private const val PREFS_NAME = "oxydesk_prefs"
    private const val KEY_PINNED = "pinned_packages"
    private const val KEY_DESKTOP_SHORTCUTS = "desktop_shortcuts"
    private const val KEY_FAVORITE_GAME_APPS = "favorite_game_floating_apps"
    private const val KEY_PRESET = "preferred_preset"
    private const val KEY_VISUAL_THEME = "visual_theme"
    private const val KEY_GAME_HUB = "game_hub_enabled"
    private const val KEY_HUD = "hud_visible"
    private const val KEY_HUD_LOCKED = "hud_locked"
    private const val KEY_HUD_LAYOUT = "hud_layout_style"
    private const val KEY_TASKBAR_AUTOHIDE = "taskbar_auto_hide"
    private const val KEY_TASKBAR_CONFIG = "taskbar_config_json"
    private const val KEY_GAME_PROFILES = "game_profiles_json"

    private var prefs: SharedPreferences? = null

    private val _isDesktopModeActive = MutableStateFlow(false)
    val isDesktopModeActive: StateFlow<Boolean> = _isDesktopModeActive.asStateFlow()

    private val _isTaskbarAutoHideEnabled = MutableStateFlow(false)
    val isTaskbarAutoHideEnabled: StateFlow<Boolean> = _isTaskbarAutoHideEnabled.asStateFlow()

    private val _isTaskbarRevealedFromAutoHide = MutableStateFlow(false)
    val isTaskbarRevealedFromAutoHide: StateFlow<Boolean> = _isTaskbarRevealedFromAutoHide.asStateFlow()

    private val _isFullscreenAppActive = MutableStateFlow(false)
    val isFullscreenAppActive: StateFlow<Boolean> = _isFullscreenAppActive.asStateFlow()

    private val _isAutoHiddenByFullscreen = MutableStateFlow(false)
    val isAutoHiddenByFullscreen: StateFlow<Boolean> = _isAutoHiddenByFullscreen.asStateFlow()

    private val _taskbarConfig = MutableStateFlow(TaskbarConfig())
    val taskbarConfig: StateFlow<TaskbarConfig> = _taskbarConfig.asStateFlow()

    private val _isStartMenuOpen = MutableStateFlow(false)
    val isStartMenuOpen: StateFlow<Boolean> = _isStartMenuOpen.asStateFlow()

    private val _isControlCenterOpen = MutableStateFlow(false)
    val isControlCenterOpen: StateFlow<Boolean> = _isControlCenterOpen.asStateFlow()

    private val _isAltTabOpen = MutableStateFlow(false)
    val isAltTabOpen: StateFlow<Boolean> = _isAltTabOpen.asStateFlow()

    private val _altTabSelectedIndex = MutableStateFlow(0)
    val altTabSelectedIndex: StateFlow<Int> = _altTabSelectedIndex.asStateFlow()

    private val _isGameHubEnabled = MutableStateFlow(false)
    val isGameHubEnabled: StateFlow<Boolean> = _isGameHubEnabled.asStateFlow()

    private val _isGamePanelOpen = MutableStateFlow(false)
    val isGamePanelOpen: StateFlow<Boolean> = _isGamePanelOpen.asStateFlow()

    private val _isTelemetryHudVisible = MutableStateFlow(false)
    val isTelemetryHudVisible: StateFlow<Boolean> = _isTelemetryHudVisible.asStateFlow()

    private val _isTelemetryHudLocked = MutableStateFlow(false)
    val isTelemetryHudLocked: StateFlow<Boolean> = _isTelemetryHudLocked.asStateFlow()

    private val _hudLayoutStyle = MutableStateFlow(HudLayoutStyle.BAR_COMPACT)
    val hudLayoutStyle: StateFlow<HudLayoutStyle> = _hudLayoutStyle.asStateFlow()

    private val _isTaskbarForcedInGame = MutableStateFlow(false)
    val isTaskbarForcedInGame: StateFlow<Boolean> = _isTaskbarForcedInGame.asStateFlow()

    private val _foregroundPackage = MutableStateFlow("")
    val foregroundPackage: StateFlow<String> = _foregroundPackage.asStateFlow()

    private val _targetDisplayId = MutableStateFlow(0)
    val targetDisplayId: StateFlow<Int> = _targetDisplayId.asStateFlow()

    private val _pinnedPackages = MutableStateFlow<List<String>>(emptyList())
    val pinnedPackages: StateFlow<List<String>> = _pinnedPackages.asStateFlow()

    private val _desktopShortcuts = MutableStateFlow<List<String>>(emptyList())
    val desktopShortcuts: StateFlow<List<String>> = _desktopShortcuts.asStateFlow()

    private val _favoriteGameFloatingApps = MutableStateFlow<List<String>>(emptyList())
    val favoriteGameFloatingApps: StateFlow<List<String>> = _favoriteGameFloatingApps.asStateFlow()

    private val _gameProfiles = MutableStateFlow<Map<String, GameProfile>>(emptyMap())
    val gameProfiles: StateFlow<Map<String, GameProfile>> = _gameProfiles.asStateFlow()

    private val _activeGameProfile = MutableStateFlow<GameProfile?>(null)
    val activeGameProfile: StateFlow<GameProfile?> = _activeGameProfile.asStateFlow()

    private val _preferredPreset = MutableStateFlow(WindowPreset.FLUTUANTE_CENTRAL)
    val preferredPreset: StateFlow<WindowPreset> = _preferredPreset.asStateFlow()

    private val _visualTheme = MutableStateFlow(OxyVisualTheme.LIQUID_GLASS)
    val visualTheme: StateFlow<OxyVisualTheme> = _visualTheme.asStateFlow()

    private val _selectedRefreshRateHz = MutableStateFlow(0)
    val selectedRefreshRateHz: StateFlow<Int> = _selectedRefreshRateHz.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    private val _openWindows = MutableStateFlow<List<RunningWindow>>(emptyList())
    val openWindows: StateFlow<List<RunningWindow>> = _openWindows.asStateFlow()

    private val _lastActionMessage = MutableStateFlow("")
    val lastActionMessage: StateFlow<String> = _lastActionMessage.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = p

        _pinnedPackages.value = readCsv(p.getString(KEY_PINNED, null))
        _desktopShortcuts.value = readCsv(p.getString(KEY_DESKTOP_SHORTCUTS, null))
        _favoriteGameFloatingApps.value = readCsv(p.getString(KEY_FAVORITE_GAME_APPS, null))

        val savedPreset = p.getString(KEY_PRESET, null)
        _preferredPreset.value = runCatching {
            if (savedPreset != null) WindowPreset.valueOf(savedPreset) else WindowPreset.FLUTUANTE_CENTRAL
        }.getOrDefault(WindowPreset.FLUTUANTE_CENTRAL)

        val savedTheme = p.getString(KEY_VISUAL_THEME, null)
        _visualTheme.value = runCatching {
            if (savedTheme != null) OxyVisualTheme.valueOf(savedTheme) else OxyVisualTheme.LIQUID_GLASS
        }.getOrDefault(OxyVisualTheme.LIQUID_GLASS)

        val savedHudLayout = p.getString(KEY_HUD_LAYOUT, null)
        _hudLayoutStyle.value = parseHudLayoutStyle(savedHudLayout)

        _isGameHubEnabled.value = p.getBoolean(KEY_GAME_HUB, false)
        _isTelemetryHudVisible.value = p.getBoolean(KEY_HUD, false)
        _isTelemetryHudLocked.value = p.getBoolean(KEY_HUD_LOCKED, false)
        _isTaskbarAutoHideEnabled.value = p.getBoolean(KEY_TASKBAR_AUTOHIDE, false)
        _taskbarConfig.value = decodeTaskbarConfig(p.getString(KEY_TASKBAR_CONFIG, null))
        _gameProfiles.value = decodeGameProfiles(p.getString(KEY_GAME_PROFILES, null))
    }

    suspend fun ensureAppsLoaded(context: Context) {
        if (_installedApps.value.isNotEmpty()) return
        val apps = AppRepository.loadInstalledApps(context)
        _installedApps.value = apps
        if (_pinnedPackages.value.isEmpty()) {
            val defaults = AppRepository.defaultPinnedPackages(apps)
            _pinnedPackages.value = defaults
            prefs?.edit()?.putString(KEY_PINNED, defaults.joinToString(","))?.apply()
        }
        if (_favoriteGameFloatingApps.value.isEmpty()) {
            val favs = AppRepository.defaultPinnedPackages(apps).take(6)
            _favoriteGameFloatingApps.value = favs
            prefs?.edit()?.putString(KEY_FAVORITE_GAME_APPS, favs.joinToString(","))?.apply()
        }
        if (_desktopShortcuts.value.isEmpty()) {
            val popularOrder = AppRepository.defaultPinnedPackages(apps) + listOf(
                "com.oneplus.gallery",
                "com.android.vending",
                "com.google.android.youtube",
                "com.oneplus.deskclock",
            )
            val available = apps.map { it.packageName }.toSet()
            val defaultDesktop = popularOrder.filter { it in available }.distinct().toMutableList()
            for (app in apps) {
                if (defaultDesktop.size >= 8) break
                if (app.packageName !in defaultDesktop) defaultDesktop.add(app.packageName)
            }
            _desktopShortcuts.value = defaultDesktop
            prefs?.edit()?.putString(KEY_DESKTOP_SHORTCUTS, defaultDesktop.joinToString(","))?.apply()
        }
    }

    fun setDesktopModeActive(active: Boolean) {
        _isDesktopModeActive.value = active
        if (!active) {
            _isStartMenuOpen.value = false
            _isControlCenterOpen.value = false
            _isAltTabOpen.value = false
            _isTaskbarForcedInGame.value = false
            _isTaskbarRevealedFromAutoHide.value = false
        }
    }

    fun setTaskbarAutoHideEnabled(enabled: Boolean) {
        _isTaskbarAutoHideEnabled.value = enabled
        if (!enabled) _isTaskbarRevealedFromAutoHide.value = false
        prefs?.edit()?.putBoolean(KEY_TASKBAR_AUTOHIDE, enabled)?.apply()
    }

    fun setTaskbarRevealedFromAutoHide(revealed: Boolean) {
        _isTaskbarRevealedFromAutoHide.value = revealed
    }

    fun setFullscreenAppActive(active: Boolean) {
        _isFullscreenAppActive.value = active
        _isAutoHiddenByFullscreen.value = active && _taskbarConfig.value.autoHideInFullscreen
        if (!active) {
            _isTaskbarRevealedFromAutoHide.value = false
        }
    }

    fun updateTaskbarConfig(transform: (TaskbarConfig) -> TaskbarConfig) {
        val next = transform(_taskbarConfig.value)
        _taskbarConfig.value = next
        _isAutoHiddenByFullscreen.value = if (next.autoHideInFullscreen) _isFullscreenAppActive.value else false
        prefs?.edit()?.putString(KEY_TASKBAR_CONFIG, encodeTaskbarConfig(next))?.apply()
    }

    fun setStartMenuOpen(open: Boolean) {
        _isStartMenuOpen.value = open
        if (open) _isControlCenterOpen.value = false
    }

    fun toggleStartMenu() {
        setStartMenuOpen(!_isStartMenuOpen.value)
    }

    fun setControlCenterOpen(open: Boolean) {
        _isControlCenterOpen.value = open
        if (open) _isStartMenuOpen.value = false
    }

    fun toggleControlCenter() {
        setControlCenterOpen(!_isControlCenterOpen.value)
    }

    fun openOrStepAltTab(windowCount: Int) {
        if (windowCount <= 0) {
            _isAltTabOpen.value = false
            return
        }
        if (!_isAltTabOpen.value) {
            _isAltTabOpen.value = true
            _altTabSelectedIndex.value = if (windowCount > 1) 1 else 0
        } else {
            _altTabSelectedIndex.value = (_altTabSelectedIndex.value + 1) % windowCount
        }
    }

    fun selectAltTabIndex(index: Int) {
        _altTabSelectedIndex.value = index.coerceAtLeast(0)
    }

    fun closeAltTab() {
        _isAltTabOpen.value = false
    }

    fun setGameHubEnabled(enabled: Boolean) {
        _isGameHubEnabled.value = enabled
        if (!enabled) {
            _isGamePanelOpen.value = false
        }
        prefs?.edit()?.putBoolean(KEY_GAME_HUB, enabled)?.apply()
    }

    fun setGamePanelOpen(open: Boolean) {
        _isGamePanelOpen.value = open
    }

    fun toggleGamePanel() {
        _isGamePanelOpen.value = !_isGamePanelOpen.value
    }

    fun setTelemetryHudVisible(visible: Boolean) {
        _isTelemetryHudVisible.value = visible
        prefs?.edit()?.putBoolean(KEY_HUD, visible)?.apply()
    }

    fun setTelemetryHudLocked(locked: Boolean) {
        _isTelemetryHudLocked.value = locked
        prefs?.edit()?.putBoolean(KEY_HUD_LOCKED, locked)?.apply()
    }

    fun setHudLayoutStyle(style: HudLayoutStyle) {
        _hudLayoutStyle.value = style
        prefs?.edit()?.putString(KEY_HUD_LAYOUT, style.name)?.apply()
    }

    fun setTaskbarForcedInGame(forced: Boolean) {
        _isTaskbarForcedInGame.value = forced
    }

    fun setForegroundPackage(pkg: String) {
        if (pkg.isNotBlank()) {
            _foregroundPackage.value = pkg
        }
    }

    fun setTargetDisplayId(displayId: Int) {
        _targetDisplayId.value = displayId.coerceAtLeast(0)
    }

    fun setPreferredPreset(preset: WindowPreset) {
        _preferredPreset.value = preset
        prefs?.edit()?.putString(KEY_PRESET, preset.name)?.apply()
    }

    fun setVisualTheme(theme: OxyVisualTheme) {
        _visualTheme.value = theme
        prefs?.edit()?.putString(KEY_VISUAL_THEME, theme.name)?.apply()
    }

    fun setSelectedRefreshRateHz(hz: Int) {
        _selectedRefreshRateHz.value = hz
    }

    fun togglePinPackage(pkg: String) {
        val current = _pinnedPackages.value.toMutableList()
        if (current.contains(pkg)) current.remove(pkg) else current.add(pkg)
        _pinnedPackages.value = current
        prefs?.edit()?.putString(KEY_PINNED, current.joinToString(","))?.apply()
    }

    fun toggleFavoriteGameApp(pkg: String) {
        val current = _favoriteGameFloatingApps.value.toMutableList()
        if (current.contains(pkg)) {
            current.remove(pkg)
        } else if (current.size < 6) {
            current.add(pkg)
        }
        _favoriteGameFloatingApps.value = current
        prefs?.edit()?.putString(KEY_FAVORITE_GAME_APPS, current.joinToString(","))?.apply()
    }

    fun saveGameProfile(profile: GameProfile) {
        val updated = _gameProfiles.value.toMutableMap()
        updated[profile.packageName] = profile
        _gameProfiles.value = updated
        prefs?.edit()?.putString(KEY_GAME_PROFILES, encodeGameProfiles(updated))?.apply()
    }

    fun removeGameProfile(packageName: String) {
        val updated = _gameProfiles.value.toMutableMap()
        if (updated.remove(packageName) != null) {
            _gameProfiles.value = updated
            prefs?.edit()?.putString(KEY_GAME_PROFILES, encodeGameProfiles(updated))?.apply()
        }
    }

    fun setActiveGameProfile(profile: GameProfile?) {
        _activeGameProfile.value = profile
    }

    fun addDesktopShortcut(pkg: String) {
        val current = _desktopShortcuts.value.toMutableList()
        if (!current.contains(pkg)) {
            current.add(pkg)
            _desktopShortcuts.value = current
            prefs?.edit()?.putString(KEY_DESKTOP_SHORTCUTS, current.joinToString(","))?.apply()
        }
    }

    fun removeDesktopShortcut(pkg: String) {
        val current = _desktopShortcuts.value.toMutableList()
        if (current.remove(pkg)) {
            _desktopShortcuts.value = current
            prefs?.edit()?.putString(KEY_DESKTOP_SHORTCUTS, current.joinToString(","))?.apply()
        }
    }

    fun updateOpenWindows(windows: List<RunningWindow>) {
        _openWindows.value = windows
    }

    fun setStatusMessage(msg: String) {
        _lastActionMessage.value = msg
    }

    private fun readCsv(raw: String?): List<String> =
        raw?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

    private fun encodeGameProfiles(map: Map<String, GameProfile>): String {
        val arr = JSONArray()
        for (p in map.values) {
            arr.put(
                JSONObject().apply {
                    put("packageName", p.packageName)
                    put("refreshRateHz", p.refreshRateHz)
                    put("gameMode", p.gameMode)
                    put("autoShowHud", p.autoShowHud)
                    put("hudLayout", p.hudLayout.name)
                },
            )
        }
        return arr.toString()
    }

    private fun encodeTaskbarConfig(cfg: TaskbarConfig): String = JSONObject().apply {
        put("style", cfg.style.name)
        put("alignment", cfg.alignment.name)
        put("density", cfg.density.name)
        put("showLayoutButton", cfg.showLayoutButton)
        put("showDesktopButton", cfg.showDesktopButton)
        put("showClock", cfg.showClock)
        put("showDate", cfg.showDate)
        put("showBattery", cfg.showBattery)
        put("showWifi", cfg.showWifi)
        put("showMiniTelemetry", cfg.showMiniTelemetry)
        put("autoHideInFullscreen", cfg.autoHideInFullscreen)
        put("launchAppsInFullscreen", cfg.launchAppsInFullscreen)
    }.toString()

    private fun decodeTaskbarConfig(raw: String?): TaskbarConfig {
        if (raw.isNullOrBlank()) return TaskbarConfig()
        return runCatching {
            val obj = JSONObject(raw)
            TaskbarConfig(
                style = runCatching { TaskbarStyle.valueOf(obj.optString("style", TaskbarStyle.FIXED_BAR.name)) }
                    .getOrDefault(TaskbarStyle.FIXED_BAR),
                alignment = runCatching { TaskbarAlignment.valueOf(obj.optString("alignment", TaskbarAlignment.CENTER.name)) }
                    .getOrDefault(TaskbarAlignment.CENTER),
                density = runCatching { TaskbarDensity.valueOf(obj.optString("density", TaskbarDensity.STANDARD.name)) }
                    .getOrDefault(TaskbarDensity.STANDARD),
                showLayoutButton = obj.optBoolean("showLayoutButton", true),
                showDesktopButton = obj.optBoolean("showDesktopButton", true),
                showClock = obj.optBoolean("showClock", true),
                showDate = obj.optBoolean("showDate", true),
                showBattery = obj.optBoolean("showBattery", true),
                showWifi = obj.optBoolean("showWifi", true),
                showMiniTelemetry = obj.optBoolean("showMiniTelemetry", false),
                autoHideInFullscreen = obj.optBoolean("autoHideInFullscreen", false),
                launchAppsInFullscreen = obj.optBoolean("launchAppsInFullscreen", false),
            )
        }.getOrDefault(TaskbarConfig())
    }

    private fun parseHudLayoutStyle(raw: String?): HudLayoutStyle {
        if (raw.isNullOrBlank()) return HudLayoutStyle.BAR_COMPACT
        if (raw == "CARD") return HudLayoutStyle.CARD_COMPACT
        return runCatching { HudLayoutStyle.valueOf(raw) }.getOrDefault(HudLayoutStyle.BAR_COMPACT)
    }

    private fun decodeGameProfiles(raw: String?): Map<String, GameProfile> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = linkedMapOf<String, GameProfile>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val pkg = obj.optString("packageName")
                if (pkg.isBlank()) continue
                val layout = parseHudLayoutStyle(obj.optString("hudLayout", HudLayoutStyle.BAR_COMPACT.name))
                result[pkg] = GameProfile(
                    packageName = pkg,
                    refreshRateHz = obj.optInt("refreshRateHz", 0),
                    gameMode = obj.optString("gameMode", "standard"),
                    autoShowHud = obj.optBoolean("autoShowHud", true),
                    hudLayout = layout,
                )
            }
        }
        return result
    }
}
