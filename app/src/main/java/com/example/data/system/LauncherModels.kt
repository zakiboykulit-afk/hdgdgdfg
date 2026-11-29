package com.example.data.system

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import kotlin.math.ceil
import kotlin.math.max

@Immutable
data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val userHandle: UserHandle,
    val userSerialNumber: Long,
    val isSystemApp: Boolean,
    val sectionChar: Char
) {
    val componentName: ComponentName
        get() = ComponentName(packageName, activityName)

    val componentKey: String
        get() = "$packageName/$activityName#$userSerialNumber"
}

@Immutable
data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val label: String,
    val userHandle: UserHandle,
    val icon: ImageBitmap?
)

@Immutable
data class WidgetProviderItem(
    val providerInfo: AppWidgetProviderInfo,
    val appName: String,
    val widgetLabel: String,
    val providerKey: String,
    val defaultSpanX: Int,
    val defaultSpanY: Int,
    val minSpanX: Int,
    val minSpanY: Int,
    val resizeMode: Int,
    val supportsConfigure: Boolean
)

object WidgetSpanCalculator {
    fun cellsForDp(dp: Int): Int {
        if (dp <= 0) return 1
        // Standard Android AOSP cell size formula: 70*n - 30
        return max(1, ceil((dp + 30) / 70.0).toInt())
    }
}
