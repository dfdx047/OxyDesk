// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.windowing

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AppRepository {

    private val preferredQuickPackages = listOf(
        "com.android.chrome",
        "com.android.settings",
        "com.oneplus.note",
        "com.oneplus.filemanager",
        "com.oneplus.calculator",
        "com.discord",
        "com.whatsapp",
        "org.telegram.messenger",
        "uz.unnarsx.cherrygram",
        "com.google.android.youtube",
    )

    suspend fun loadInstalledApps(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val seen = HashSet<String>()
        val result = ArrayList<InstalledApp>(resolveInfos.size)

        for (info in resolveInfos) {
            val ai = info.activityInfo ?: continue
            val pkg = ai.packageName ?: continue
            if (pkg == context.packageName || !seen.add(pkg)) continue

            val label = info.loadLabel(pm)?.toString()?.trim().takeUnless { it.isNullOrBlank() } ?: pkg
            val appInfo = ai.applicationInfo
            val isGame = isGameApp(appInfo)
            val iconBitmap = runCatching { drawableToBitmap(info.loadIcon(pm), 96) }.getOrNull()

            result.add(
                InstalledApp(
                    packageName = pkg,
                    activityName = ai.name,
                    label = label,
                    isGame = isGame,
                    iconBitmap = iconBitmap,
                ),
            )
        }

        result.sortBy { it.label.lowercase() }
        result
    }

    fun defaultPinnedPackages(installed: List<InstalledApp>): List<String> {
        val available = installed.associateBy { it.packageName }
        val picked = mutableListOf<String>()
        for (pkg in preferredQuickPackages) {
            if (available.containsKey(pkg) && picked.size < 6) {
                picked.add(pkg)
            }
        }
        if (picked.size < 5) {
            for (app in installed) {
                if (app.packageName !in picked) {
                    picked.add(app.packageName)
                    if (picked.size >= 6) break
                }
            }
        }
        return picked
    }

    @Suppress("DEPRECATION")
    private fun isGameApp(appInfo: ApplicationInfo?): Boolean {
        if (appInfo == null) return false
        return appInfo.category == ApplicationInfo.CATEGORY_GAME ||
            (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap
    }
}
