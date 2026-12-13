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
