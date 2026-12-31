// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.state

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import dev.dfd.oxydesk.core.shizuku.ShizukuManager
import dev.dfd.oxydesk.core.shizuku.ShizukuStatus
import dev.dfd.oxydesk.desktop.OxyAccessibilityService

data class PermissionsSnapshot(
    val shizukuStatus: ShizukuStatus,
    val hasOverlay: Boolean,
    val hasAccessibility: Boolean,
    val hasUsageStats: Boolean,
    val hasNotifications: Boolean,
)

object PermissionsHelper {

    fun checkAll(context: Context): PermissionsSnapshot =
        PermissionsSnapshot(
            shizukuStatus = ShizukuManager.status.value,
            hasOverlay = Settings.canDrawOverlays(context),
            hasAccessibility = isAccessibilityServiceEnabled(context),
            hasUsageStats = hasUsageStatsPermission(context),
            hasNotifications = hasNotificationPermission(context),
        )

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val am = context.getSystemService(AccessibilityManager::class.java) ?: return false
        val expected = ComponentName(context, OxyAccessibilityService::class.java).flattenToString()
        val enabledList = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        if (enabledList.any { it.id == expected || it.resolveInfo?.serviceInfo?.name == OxyAccessibilityService::class.java.name }) {
            return true
        }
        val raw = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        return raw?.contains(OxyAccessibilityService::class.java.name) == true
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun overlaySettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun accessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun usageAccessSettingsIntent(): Intent =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun shizukuLaunchIntent(context: Context): Intent? {
        val pm = context.packageManager
        return pm.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            ?: pm.getLaunchIntentForPackage("moe.shizuku.manager")
    }
}
