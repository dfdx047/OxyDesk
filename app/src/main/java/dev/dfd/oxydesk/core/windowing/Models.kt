// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under GPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

package dev.dfd.oxydesk.core.windowing

import android.graphics.Bitmap
import android.graphics.Rect

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isGame: Boolean,
    val iconBitmap: Bitmap?,
) {
    val componentName: String
        get() = "$packageName/$activityName"
}

data class RunningWindow(
    val taskId: Int,
    val displayId: Int = 0,
    val packageName: String,
    val componentName: String,
    val label: String,
    val windowingMode: String,
    val visible: Boolean,
    val isFocused: Boolean = false,
    val bounds: Rect,
    val iconBitmap: Bitmap?,
) {
    val isFreeform: Boolean
        get() = windowingMode == "freeform"
}
