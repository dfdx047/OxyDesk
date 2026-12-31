// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.state

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

object HomeLauncherHelper {

    fun isOxyDeskDefaultHome(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val info = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return info?.activityInfo?.packageName == context.packageName
    }

    fun getCurrentDefaultHomeLabel(context: Context): String {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val info = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) ?: return "Não definido"
        val pkg = info.activityInfo?.packageName ?: return "Não definido"
        if (pkg == context.packageName) return "OxyDesk (Área de Trabalho)"
        return runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
    }

    fun homeSettingsIntent(): Intent =
        Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
