package com.example.data.cloud

import android.util.Log
import androidx.annotation.Keep
import com.example.data.prefs.LauncherSettings
import com.example.ui.customization.AodClockStyle
import com.example.ui.customization.AodWallpaperShape
import com.example.ui.customization.AppFontOption
import com.example.ui.customization.AppLanguage
import com.example.ui.customization.CustomizationConfig
import com.example.ui.customization.DockStyle
import com.example.ui.customization.DrawerStyle
import com.example.ui.customization.FingerprintAnimStyle
import com.example.ui.customization.FingerprintIconPreset
import com.example.ui.customization.FolderCoverStyle
import com.example.ui.customization.FolderOpenStyle
import com.example.ui.customization.HomePageTransition
import com.example.ui.customization.HomeUnlockAnimationStyle
import com.example.ui.customization.IconShapeMask
import com.example.ui.customization.LiquidGlassConfig
import com.example.ui.customization.LockClockStyle
import com.example.ui.customization.LockDateFormat
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.customization.SuperWallpaperTimeMood
import com.example.ui.customization.ThemeAccentPalette
import com.example.ui.customization.ThemeMode
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String? = null,
    val photoUrl: String? = null,
    val role: String = "user",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LauncherBackup(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceLabel: String = "",
    val themeSuiteSummary: String = "",
    val animationPresetSummary: String = "",
    val customizationJson: String = "{}",
    val animationJson: String = "{}",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface CloudSyncState<out T> {
    data object Loading : CloudSyncState<Nothing>
    data class Success<T>(val data: T) : CloudSyncState<T>
    data class Error(val message: String) : CloudSyncState<Nothing>
}

object LauncherCloudCodec {
    fun encodeCustomizationJson(config: CustomizationConfig): String {
        val lg = config.liquidGlass
        val obj = JSONObject().apply {
            put("themeMode", config.themeMode.name)
            put("accentPalette", config.accentPalette.name)
            put("appFont", config.appFont.name)
            put("fontScale", config.fontScale.toDouble())
            put("fontWeightBias", config.fontWeightBias)
            put("appLanguage", config.appLanguage.name)
            put("iconShapeMask", config.iconShapeMask.name)
            put("iconCornerRadiusPercent", config.iconCornerRadiusPercent.toDouble())
            put("iconLabelSizeSp", config.iconLabelSizeSp.toDouble())
            put("dockStyle", config.dockStyle.name)
            put("dockCornerDp", config.dockCornerDp.toDouble())
            put("dockOpacity", config.dockOpacity.toDouble())
            put("drawerStyle", config.drawerStyle.name)
            put("drawerOpacity", config.drawerOpacity.toDouble())
            put("folderCoverStyle", config.folderCoverStyle.name)
            put("folderOpenStyle", config.folderOpenStyle.name)
            put("homePageTransition", config.homePageTransition.name)
            put("infiniteHomeScroll", config.infiniteHomeScroll)
            put("superWallpaper", config.superWallpaper.name)
            put("superWallpaperTimeMood", config.superWallpaperTimeMood.name)
            put("lockClockStyle", config.lockClockStyle.name)
            put("lockClockFont", config.lockClockFont.name)
            put("lockClockColorHex", config.lockClockColorHex)
            put("lockClockSizeScale", config.lockClockSizeScale.toDouble())
            put("lockClockOpacity", config.lockClockOpacity.toDouble())
            put("lockClockBlurDp", config.lockClockBlurDp.toDouble())
            put("lockDateFormat", config.lockDateFormat.name)
            put("lockWallpaperDepth", config.lockWallpaperDepth)
            put("aodEnabled", config.aodEnabled)
            put("aodStyle", config.aodStyle.name)
            put("aodWallpaperShape", config.aodWallpaperShape.name)
            put("lockLeftShortcutSizeDp", config.lockLeftShortcutSizeDp.toDouble())
            put("lockRightShortcutSizeDp", config.lockRightShortcutSizeDp.toDouble())
            put("fingerprintIconPreset", config.fingerprintIconPreset.name)
            put("fingerprintAnimStyle", config.fingerprintAnimStyle.name)
            put("fingerprintCustomGlyph", config.fingerprintCustomGlyph)
            put("homeUnlockAnimation", config.homeUnlockAnimation.name)
            put("transitionSpeedScale", config.transitionSpeedScale.toDouble())
            put("lgAdvanced", lg.isAdvancedMode)
            put("lgTransparency", lg.easyTransparency.toDouble())
            put("lgBlur", lg.easyBlur.toDouble())
            put("lgDepth", lg.enableDepth)
            put("lgRefraction", lg.refraction.toDouble())
            put("lgAdvBlur", lg.blur.toDouble())
            put("lgHighlight", lg.highlight.toDouble())
            put("lgRefHeight", lg.refractionHeight.toDouble())
            put("lgVibrancy", lg.vibrancy.toDouble())
            put("lgAdvDepth", lg.depth.toDouble())
        }
        return obj.toString().take(16000)
    }

    fun decodeCustomizationJson(current: CustomizationConfig, raw: String): CustomizationConfig? {
        if (raw.isBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val currentLg = current.liquidGlass
            val restoredLg = currentLg.copy(
                isAdvancedMode = obj.optBoolean("lgAdvanced", currentLg.isAdvancedMode),
                easyTransparency = obj.optDouble("lgTransparency", currentLg.easyTransparency.toDouble()).toFloat().coerceIn(0f, 1f),
                easyBlur = obj.optDouble("lgBlur", currentLg.easyBlur.toDouble()).toFloat().coerceIn(0f, 1f),
                enableDepth = obj.optBoolean("lgDepth", currentLg.enableDepth),
                refraction = obj.optDouble("lgRefraction", currentLg.refraction.toDouble()).toFloat().coerceIn(0f, 1f),
                blur = obj.optDouble("lgAdvBlur", currentLg.blur.toDouble()).toFloat().coerceIn(0f, 1f),
                highlight = obj.optDouble("lgHighlight", currentLg.highlight.toDouble()).toFloat().coerceIn(0f, 1f),
                refractionHeight = obj.optDouble("lgRefHeight", currentLg.refractionHeight.toDouble()).toFloat().coerceIn(0f, 1f),
                vibrancy = obj.optDouble("lgVibrancy", currentLg.vibrancy.toDouble()).toFloat().coerceIn(0f, 1f),
                depth = obj.optDouble("lgAdvDepth", currentLg.depth.toDouble()).toFloat().coerceIn(0f, 1f)
            )
            current.copy(
                themeMode = safeEnum(obj.optString("themeMode"), current.themeMode),
                accentPalette = safeEnum(obj.optString("accentPalette"), current.accentPalette),
                appFont = safeEnum(obj.optString("appFont"), current.appFont),
                fontScale = obj.optDouble("fontScale", current.fontScale.toDouble()).toFloat().coerceIn(0.8f, 1.4f),
                fontWeightBias = obj.optInt("fontWeightBias", current.fontWeightBias).coerceIn(0, 2),
                appLanguage = safeEnum(obj.optString("appLanguage"), current.appLanguage),
                iconShapeMask = safeEnum(obj.optString("iconShapeMask"), current.iconShapeMask),
                iconCornerRadiusPercent = obj.optDouble("iconCornerRadiusPercent", current.iconCornerRadiusPercent.toDouble()).toFloat().coerceIn(0f, 50f),
                iconLabelSizeSp = obj.optDouble("iconLabelSizeSp", current.iconLabelSizeSp.toDouble()).toFloat().coerceIn(8f, 18f),
                dockStyle = safeEnum(obj.optString("dockStyle"), current.dockStyle),
                dockCornerDp = obj.optDouble("dockCornerDp", current.dockCornerDp.toDouble()).toFloat().coerceIn(0f, 40f),
                dockOpacity = obj.optDouble("dockOpacity", current.dockOpacity.toDouble()).toFloat().coerceIn(0f, 1f),
                drawerStyle = safeEnum(obj.optString("drawerStyle"), current.drawerStyle),
                drawerOpacity = obj.optDouble("drawerOpacity", current.drawerOpacity.toDouble()).toFloat().coerceIn(0.2f, 1f),
                folderCoverStyle = safeEnum(obj.optString("folderCoverStyle"), current.folderCoverStyle),
                folderOpenStyle = safeEnum(obj.optString("folderOpenStyle"), current.folderOpenStyle),
                homePageTransition = safeEnum(obj.optString("homePageTransition"), current.homePageTransition),
                infiniteHomeScroll = obj.optBoolean("infiniteHomeScroll", current.infiniteHomeScroll),
                superWallpaper = safeEnum(obj.optString("superWallpaper"), current.superWallpaper),
                superWallpaperTimeMood = safeEnum(obj.optString("superWallpaperTimeMood"), current.superWallpaperTimeMood),
                lockClockStyle = safeEnum(obj.optString("lockClockStyle"), current.lockClockStyle),
                lockClockFont = safeEnum(obj.optString("lockClockFont"), current.lockClockFont),
                lockClockColorHex = obj.optLong("lockClockColorHex", current.lockClockColorHex),
                lockClockSizeScale = obj.optDouble("lockClockSizeScale", current.lockClockSizeScale.toDouble()).toFloat().coerceIn(0.5f, 1.8f),
                lockClockOpacity = obj.optDouble("lockClockOpacity", current.lockClockOpacity.toDouble()).toFloat().coerceIn(0.15f, 1f),
                lockClockBlurDp = obj.optDouble("lockClockBlurDp", current.lockClockBlurDp.toDouble()).toFloat().coerceIn(0f, 20f),
                lockDateFormat = safeEnum(obj.optString("lockDateFormat"), current.lockDateFormat),
                lockWallpaperDepth = obj.optBoolean("lockWallpaperDepth", current.lockWallpaperDepth),
                aodEnabled = obj.optBoolean("aodEnabled", current.aodEnabled),
                aodStyle = safeEnum(obj.optString("aodStyle"), current.aodStyle),
                aodWallpaperShape = safeEnum(obj.optString("aodWallpaperShape"), current.aodWallpaperShape),
                lockLeftShortcutSizeDp = obj.optDouble("lockLeftShortcutSizeDp", current.lockLeftShortcutSizeDp.toDouble()).toFloat().coerceIn(36f, 76f),
                lockRightShortcutSizeDp = obj.optDouble("lockRightShortcutSizeDp", current.lockRightShortcutSizeDp.toDouble()).toFloat().coerceIn(36f, 76f),
                fingerprintIconPreset = safeEnum(obj.optString("fingerprintIconPreset"), current.fingerprintIconPreset),
                fingerprintAnimStyle = safeEnum(obj.optString("fingerprintAnimStyle"), current.fingerprintAnimStyle),
                fingerprintCustomGlyph = obj.optString("fingerprintCustomGlyph", current.fingerprintCustomGlyph).take(4).ifBlank { "印" },
                homeUnlockAnimation = safeEnum(obj.optString("homeUnlockAnimation"), current.homeUnlockAnimation),
                transitionSpeedScale = obj.optDouble("transitionSpeedScale", current.transitionSpeedScale.toDouble()).toFloat().coerceIn(0.25f, 2.5f),
                liquidGlass = restoredLg
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun buildThemeSummary(settings: LauncherSettings): String {
        val c = settings.customization
        return "${c.superWallpaper.displayName} · ${c.lockClockStyle.displayName}".take(118)
    }

    fun buildAnimationSummary(settings: LauncherSettings): String {
        val a = settings.animationConfig
        return "${a.curve.displayName} · ${String.format("%.2f", settings.customization.transitionSpeedScale)}x".take(118)
    }

    private inline fun <reified T : Enum<T>> safeEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return enumValues<T>().firstOrNull { it.name == raw } ?: fallback
    }
}
