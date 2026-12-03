package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import com.example.ui.customization.GrammaticalGenderPref
import com.example.ui.customization.HomePageTransition
import com.example.ui.customization.HomeUnlockAnimationStyle
import com.example.ui.customization.IconShapeMask
import com.example.ui.customization.LiquidGlassConfig
import com.example.ui.customization.LockClockStyle
import com.example.ui.customization.LockCornerShortcut
import com.example.ui.customization.LockDateFormat
import com.example.ui.customization.MoonQualityMode
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.customization.SuperWallpaperTimeMood
import com.example.ui.customization.ThemeAccentPalette
import com.example.ui.customization.ThemeMode
import com.example.ui.transition.AnimationConfig
import com.example.ui.transition.AnimationCurve
import com.example.ui.transition.CubicBezierCurve
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(name = "folio_home_prefs")

enum class AnimationSpeed(
    val stiffness: Float,
    val dampingRatio: Float,
    val durationMs: Int
) {
    FAST(stiffness = 620f, dampingRatio = 0.94f, durationMs = 240),
    BALANCED(stiffness = 420f, dampingRatio = 0.92f, durationMs = 439),
    SMOOTH(stiffness = 290f, dampingRatio = 0.90f, durationMs = 460);

    companion object {
        fun fromName(raw: String?): AnimationSpeed {
            return entries.firstOrNull { it.name == raw } ?: BALANCED
        }
    }
}

data class LauncherSettings(
    val homeColumns: Int = 5,
    val homeRows: Int = 6,
    val drawerColumns: Int = 4,
    val dockSlots: Int = 5,
    val pageCount: Int = 1,
    val showHomeLabels: Boolean = true,
    val showDrawerLabels: Boolean = true,
    val showDockLabels: Boolean = false,
    val showAtAGlance: Boolean = true,
    val showRecentAppsInDrawer: Boolean = true,
    val autoFocusDrawerSearch: Boolean = false,
    val wallpaperScrimAlpha: Float = 0.22f,
    val iconSizeScale: Float = 1.0f,
    val animationSpeed: AnimationSpeed = AnimationSpeed.BALANCED,
    val animationConfig: AnimationConfig = AnimationConfig.DEFAULT,
    val customization: CustomizationConfig = CustomizationConfig.DEFAULT,
    val doubleTapToLock: Boolean = true,
    val swipeDownForNotifications: Boolean = true,
    val hiddenPackages: Set<String> = emptySet(),
    val recentComponents: List<String> = emptyList(),
    val appTransitionScreenshots: Map<String, String> = emptyMap(),
    val defaultPromptDismissed: Boolean = false,
    val initialSeedCompleted: Boolean = false
)

class LauncherPreferences(context: Context) {
    private val dataStore = context.applicationContext.launcherDataStore

    private object Keys {
        val HOME_COLUMNS = intPreferencesKey("home_columns")
        val HOME_ROWS = intPreferencesKey("home_rows")
        val DRAWER_COLUMNS = intPreferencesKey("drawer_columns")
        val DOCK_SLOTS = intPreferencesKey("dock_slots")
        val PAGE_COUNT = intPreferencesKey("page_count")
        val SHOW_HOME_LABELS = booleanPreferencesKey("show_home_labels")
        val SHOW_DRAWER_LABELS = booleanPreferencesKey("show_drawer_labels")
        val SHOW_DOCK_LABELS = booleanPreferencesKey("show_dock_labels")
        val SHOW_AT_A_GLANCE = booleanPreferencesKey("show_at_a_glance")
        val SHOW_RECENT_DRAWER = booleanPreferencesKey("show_recent_drawer")
        val AUTO_FOCUS_SEARCH = booleanPreferencesKey("auto_focus_search")
        val WALLPAPER_SCRIM = floatPreferencesKey("wallpaper_scrim_alpha")
        val ICON_SCALE = floatPreferencesKey("icon_size_scale")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val ANIM_CURVE = stringPreferencesKey("anim_curve")
        val ANIM_DURATION_MS = intPreferencesKey("anim_duration_ms")
        val ANIM_STIFFNESS = floatPreferencesKey("anim_stiffness")
        val ANIM_DAMPING = floatPreferencesKey("anim_damping")
        val ANIM_WIDTH_PCT = floatPreferencesKey("anim_width_pct")
        val ANIM_HEIGHT_PCT = floatPreferencesKey("anim_height_pct")
        val ANIM_POS_X = floatPreferencesKey("anim_pos_x")
        val ANIM_POS_Y = floatPreferencesKey("anim_pos_y")
        val ANIM_ICON_CORNER = floatPreferencesKey("anim_icon_corner_dp")
        val ANIM_WINDOW_CORNER = floatPreferencesKey("anim_window_corner_dp")
        val ANIM_GRID_ZOOM = floatPreferencesKey("anim_grid_zoom")
        val ANIM_BLUR_DP = floatPreferencesKey("anim_blur_dp")
        val ANIM_WALLPAPER_SCALE = floatPreferencesKey("anim_wallpaper_scale")
        val ANIM_STRETCH_ICON = booleanPreferencesKey("anim_stretch_icon")
        val ANIM_MOTION_BLUR = floatPreferencesKey("anim_motion_blur_strength")
        val ANIM_HOME_RECOIL = floatPreferencesKey("anim_home_recoil_strength")
        val ANIM_CLOSING_ARC_LIFT = floatPreferencesKey("anim_closing_arc_lift_dp")
        val ANIM_CLOSE_CURVE = stringPreferencesKey("anim_close_curve")
        val ANIM_CLOSE_DURATION_MS = intPreferencesKey("anim_close_duration_ms")
        val ANIM_CLOSE_STIFFNESS = floatPreferencesKey("anim_close_stiffness")
        val ANIM_CLOSE_DAMPING = floatPreferencesKey("anim_close_damping")
        val ANIM_CLOSE_WIDTH_PCT = floatPreferencesKey("anim_close_width_pct")
        val ANIM_CLOSE_HEIGHT_PCT = floatPreferencesKey("anim_close_height_pct")
        val ANIM_CLOSE_POS_X = floatPreferencesKey("anim_close_pos_x")
        val ANIM_CLOSE_POS_Y = floatPreferencesKey("anim_close_pos_y")
        val ANIM_CLOSE_WINDOW_CORNER = floatPreferencesKey("anim_close_window_corner_dp")
        val ANIM_CLOSE_MOTION_BLUR = floatPreferencesKey("anim_close_motion_blur_strength")
        val ANIM_CLOSE_TRACK_NAV_SWIPE_X = booleanPreferencesKey("anim_close_track_nav_swipe_x")
        val ANIM_CLOSE_SWIPE_FOLLOW_STRENGTH = floatPreferencesKey("anim_close_swipe_follow_strength")
        val ANIM_JSON_CURVES = stringPreferencesKey("anim_json_curves")
        val ANIM_USE_BEZIER = booleanPreferencesKey("anim_use_bezier")
        val ANIM_LAUNCH_ENABLED = booleanPreferencesKey("anim_launch_enabled")

        // Customization Studio keys
        val CUST_THEME_MODE = stringPreferencesKey("cust_theme_mode")
        val CUST_ACCENT_PALETTE = stringPreferencesKey("cust_accent_palette")
        val CUST_APP_FONT = stringPreferencesKey("cust_app_font")
        val CUST_FONT_SCALE = floatPreferencesKey("cust_font_scale")
        val CUST_FONT_WEIGHT_BIAS = intPreferencesKey("cust_font_weight_bias")
        val CUST_GRAMMATICAL_GENDER = stringPreferencesKey("cust_grammatical_gender")
        val CUST_APP_LANGUAGE = stringPreferencesKey("cust_app_language")
        val CUST_ICON_SHAPE = stringPreferencesKey("cust_icon_shape")
        val CUST_ICON_CORNER_PERCENT = floatPreferencesKey("cust_icon_corner_percent")
        val CUST_ICON_PACK_PKG = stringPreferencesKey("cust_icon_pack_pkg")
        val CUST_ICON_LABEL_SIZE_SP = floatPreferencesKey("cust_icon_label_size_sp")
        val CUST_APP_BG_ENABLED = booleanPreferencesKey("cust_app_bg_enabled")
        val CUST_APP_BG_OPACITY = floatPreferencesKey("cust_app_bg_opacity")
        val CUST_PAGE_TRANSITION = stringPreferencesKey("cust_page_transition")
        val CUST_INFINITE_SCROLL = booleanPreferencesKey("cust_infinite_scroll")
        val CUST_HOME_SCREEN_PAD_H = floatPreferencesKey("cust_home_screen_pad_h")
        val CUST_HOME_SCREEN_PAD_V = floatPreferencesKey("cust_home_screen_pad_v")
        val CUST_HOME_GRID_PAD_H = floatPreferencesKey("cust_home_grid_pad_h")
        val CUST_HOME_GRID_PAD_V = floatPreferencesKey("cust_home_grid_pad_v")
        val CUST_HOME_GRID_OFFSET_V = floatPreferencesKey("cust_home_grid_offset_v")
        val CUST_HOME_DOCK_LINK_PAD = booleanPreferencesKey("cust_home_dock_link_pad")
        val CUST_DOCK_STYLE = stringPreferencesKey("cust_dock_style")
        val CUST_DOCK_CORNER = floatPreferencesKey("cust_dock_corner")
        val CUST_DOCK_OPACITY = floatPreferencesKey("cust_dock_opacity")
        val CUST_DOCK_PADDING_H = floatPreferencesKey("cust_dock_padding_h")
        val CUST_DOCK_PADDING_V = floatPreferencesKey("cust_dock_padding_v")
        val CUST_DOCK_VERTICAL_OFFSET = floatPreferencesKey("cust_dock_vertical_offset")
        val CUST_DRAWER_STYLE = stringPreferencesKey("cust_drawer_style")
        val CUST_DRAWER_OPACITY = floatPreferencesKey("cust_drawer_opacity")
        val CUST_WIDGET_CORNER = floatPreferencesKey("cust_widget_corner")
        val CUST_WIDGET_BACKDROP = floatPreferencesKey("cust_widget_backdrop")
        val CUST_FOLDER_COLS = intPreferencesKey("cust_folder_cols")
        val CUST_FOLDER_COVER = stringPreferencesKey("cust_folder_cover")
        val CUST_FOLDER_OPEN = stringPreferencesKey("cust_folder_open")
        val CUST_FOLDER_CORNER = floatPreferencesKey("cust_folder_corner")
        val CUST_LOCK_CLOCK_STYLE = stringPreferencesKey("cust_lock_clock_style")
        val CUST_LOCK_CLOCK_FONT = stringPreferencesKey("cust_lock_clock_font")
        val CUST_LOCK_CLOCK_COLOR = longPreferencesKey("cust_lock_clock_color")
        val CUST_LOCK_CLOCK_SCALE = floatPreferencesKey("cust_lock_clock_scale")
        val CUST_LOCK_CLOCK_WIDTH = floatPreferencesKey("cust_lock_clock_width")
        val CUST_LOCK_CLOCK_HEIGHT = floatPreferencesKey("cust_lock_clock_height")
        val CUST_LOCK_CLOCK_WEIGHT = intPreferencesKey("cust_lock_clock_weight")
        val CUST_LOCK_CLOCK_OPACITY = floatPreferencesKey("cust_lock_clock_opacity")
        val CUST_LOCK_CLOCK_BLUR = floatPreferencesKey("cust_lock_clock_blur")
        val CUST_LOCK_CLOCK_TZ = stringPreferencesKey("cust_lock_clock_tz")
        val CUST_LOCK_SHOW_TZ_LABEL = booleanPreferencesKey("cust_lock_show_tz_label")
        val CUST_LOCK_USE_SYS_WALLPAPER = booleanPreferencesKey("cust_lock_use_sys_wallpaper")
        val CUST_LOCK_DATE_FORMAT = stringPreferencesKey("cust_lock_date_format")
        val CUST_LOCK_DEPTH = booleanPreferencesKey("cust_lock_depth")
        val CUST_LOCK_PHOTO_URI = stringPreferencesKey("cust_lock_photo_uri")
        val CUST_LOCK_TINT_HEX = longPreferencesKey("cust_lock_tint_hex")
        val CUST_LOCK_TINT_ALPHA = floatPreferencesKey("cust_lock_tint_alpha")
        val CUST_LOCK_WIDGETS = booleanPreferencesKey("cust_lock_widgets")
        val CUST_LOCK_WEATHER_RING = booleanPreferencesKey("cust_lock_weather_ring")
        val CUST_LOCK_FOCUS_LABEL = stringPreferencesKey("cust_lock_focus_label")
        val CUST_LOCK_NOTE = stringPreferencesKey("cust_lock_note")
        val CUST_LOCK_LEFT_SHORTCUT = stringPreferencesKey("cust_lock_left_shortcut")
        val CUST_LOCK_RIGHT_SHORTCUT = stringPreferencesKey("cust_lock_right_shortcut")
        val CUST_LOCK_LEFT_SHORTCUT_SIZE = floatPreferencesKey("cust_lock_left_shortcut_size")
        val CUST_LOCK_RIGHT_SHORTCUT_SIZE = floatPreferencesKey("cust_lock_right_shortcut_size")
        val CUST_AOD_ENABLED = booleanPreferencesKey("cust_aod_enabled")
        val CUST_AOD_STYLE = stringPreferencesKey("cust_aod_style")
        val CUST_AOD_BRIGHTNESS = floatPreferencesKey("cust_aod_brightness")
        val CUST_AOD_CLOCK_OPACITY = floatPreferencesKey("cust_aod_clock_opacity")
        val CUST_AOD_NOTIF_DOTS = booleanPreferencesKey("cust_aod_notif_dots")
        val CUST_AOD_FP_ICON = booleanPreferencesKey("cust_aod_fp_icon")
        val CUST_AOD_ACCENT_COLOR = longPreferencesKey("cust_aod_accent_color")
        val CUST_AOD_PORTAL_FRACTION = floatPreferencesKey("cust_aod_portal_fraction")
        val CUST_AOD_WALLPAPER_SHRINK = booleanPreferencesKey("cust_aod_wallpaper_shrink")
        val CUST_AOD_WALLPAPER_SHAPE = stringPreferencesKey("cust_aod_wallpaper_shape")
        val CUST_AOD_SHIFT = booleanPreferencesKey("cust_aod_shift")
        val CUST_AOD_MONOGRAM = stringPreferencesKey("cust_aod_monogram")
        val CUST_FP_ICON_PRESET = stringPreferencesKey("cust_fp_icon_preset")
        val CUST_FINGERPRINT_ANIM_STYLE = stringPreferencesKey("cust_fingerprint_anim_style")
        val CUST_FP_CUSTOM_IMAGE_PATH = stringPreferencesKey("cust_fp_custom_image_path")
        val CUST_FP_CUSTOM_TEXT = stringPreferencesKey("cust_fp_custom_text")
        val CUST_FP_CUSTOM_GLYPH = stringPreferencesKey("cust_fp_custom_glyph")
        val CUST_LOCK_PASSWORD_ENABLED = booleanPreferencesKey("cust_lock_password_enabled")
        val CUST_LOCK_PASSWORD_HASH = stringPreferencesKey("cust_lock_password_hash")
        val CUST_LOCK_PASSWORD_NUMERIC = booleanPreferencesKey("cust_lock_password_numeric")
        val CUST_LOCK_PASSWORD_LENGTH = intPreferencesKey("cust_lock_password_length")
        val CUST_SCREEN_CORNER_DP = floatPreferencesKey("cust_screen_corner_dp")
        val CUST_DOUBLE_TAP_BUILT_IN_AOD = booleanPreferencesKey("cust_double_tap_built_in_aod")
        val CUST_REAL_SCREEN_OFF_AUTO_AOD = booleanPreferencesKey("cust_real_screen_off_auto_aod")
        val CUST_POWER_BTN_LOCK_SCREEN = booleanPreferencesKey("cust_power_btn_lock_screen")
        val CUST_AUTO_AOD_POWER_OFF = booleanPreferencesKey("cust_auto_aod_power_off")
        val CUST_ACTIVE_LOCK_PROFILE_ID = stringPreferencesKey("cust_active_lock_profile_id")
        val CUST_LOCK_PROFILES_JSON = stringPreferencesKey("cust_lock_profiles_json")
        val CUST_SUPER_WALLPAPER = stringPreferencesKey("cust_super_wallpaper")
        val CUST_SUPER_WALLPAPER_MOOD = stringPreferencesKey("cust_super_wallpaper_mood")
        val CUST_SUPER_WALLPAPER_NO_BLUR = booleanPreferencesKey("cust_super_wallpaper_no_blur")
        val CUST_MOON_QUALITY_MODE = stringPreferencesKey("cust_moon_quality_mode")
        val CUST_TRANSPARENT_SYS_WALLPAPER = booleanPreferencesKey("cust_transparent_sys_wallpaper")
        val CUST_HOME_UNLOCK_ANIM = stringPreferencesKey("cust_home_unlock_anim")
        val CUST_HOME_UNLOCK_BLUR = booleanPreferencesKey("cust_home_unlock_blur")
        val CUST_TRANSITION_SPEED_SCALE = floatPreferencesKey("cust_transition_speed_scale")

        // Liquid Glass keys
        val LG_IS_ADVANCED = booleanPreferencesKey("lg_is_advanced")
        val LG_EASY_TRANSPARENCY = floatPreferencesKey("lg_easy_transparency")
        val LG_EASY_BLUR = floatPreferencesKey("lg_easy_blur")
        val LG_ENABLE_DEPTH = booleanPreferencesKey("lg_enable_depth")
        val LG_REFRACTION = floatPreferencesKey("lg_refraction")
        val LG_ADV_BLUR = floatPreferencesKey("lg_adv_blur")
        val LG_HIGHLIGHT = floatPreferencesKey("lg_highlight")
        val LG_REFRACTION_HEIGHT = floatPreferencesKey("lg_refraction_height")
        val LG_VIBRANCY = floatPreferencesKey("lg_vibrancy")
        val LG_DEPTH = floatPreferencesKey("lg_depth")

        val DOUBLE_TAP_LOCK = booleanPreferencesKey("double_tap_to_lock")
        val SWIPE_DOWN_NOTIFS = booleanPreferencesKey("swipe_down_notifications")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val RECENT_COMPONENTS = stringPreferencesKey("recent_components")
        val DEFAULT_PROMPT_DISMISSED = booleanPreferencesKey("default_prompt_dismissed")
        val INITIAL_SEED_COMPLETED = booleanPreferencesKey("initial_seed_completed")
        val PREF_LUNAR_CLOCK_MIGRATED = booleanPreferencesKey("pref_lunar_clock_migrated")
        val PREF_NORMAL_WALLPAPER_DEFAULT_MIGRATED = booleanPreferencesKey("pref_normal_wallpaper_default_migrated")
        val PREF_CUSTOM_DEFAULT_ANIM_V2_MIGRATED = booleanPreferencesKey("pref_custom_default_anim_v2_migrated")
        val APP_TRANSITION_SCREENSHOTS_JSON = stringPreferencesKey("app_transition_screenshots_json")
    }

    val settings: Flow<LauncherSettings> = dataStore.data.map { prefs ->
        val recentRaw = prefs[Keys.RECENT_COMPONENTS].orEmpty()
        val recentList = if (recentRaw.isBlank()) emptyList() else recentRaw.split("|").filter { it.isNotBlank() }
        val speed = AnimationSpeed.fromName(prefs[Keys.ANIMATION_SPEED])
        val animDefault = AnimationConfig.DEFAULT
        val shouldMigrateAnimDefaults = prefs[Keys.PREF_CUSTOM_DEFAULT_ANIM_V2_MIGRATED] != true
        val finalAnimConfig = if (shouldMigrateAnimDefaults) {
            animDefault
        } else {
            val animConfig = AnimationConfig(
                curve = AnimationCurve.fromName(prefs[Keys.ANIM_CURVE], animDefault.curve),
                durationMs = (prefs[Keys.ANIM_DURATION_MS] ?: animDefault.durationMs).coerceIn(150, 1000),
                stiffness = (prefs[Keys.ANIM_STIFFNESS] ?: speed.stiffness).coerceIn(120f, 950f),
                dampingRatio = (prefs[Keys.ANIM_DAMPING] ?: speed.dampingRatio).coerceIn(0.50f, 1.05f),
                widthPercent = (prefs[Keys.ANIM_WIDTH_PCT] ?: animDefault.widthPercent).coerceIn(0.30f, 1.0f),
                heightPercent = (prefs[Keys.ANIM_HEIGHT_PCT] ?: animDefault.heightPercent).coerceIn(0.30f, 1.0f),
                posXOffset = (prefs[Keys.ANIM_POS_X] ?: animDefault.posXOffset).coerceIn(-1.0f, 1.0f),
                posYOffset = (prefs[Keys.ANIM_POS_Y] ?: animDefault.posYOffset).coerceIn(-1.0f, 1.0f),
                iconCornerDp = (prefs[Keys.ANIM_ICON_CORNER] ?: animDefault.iconCornerDp).coerceIn(0f, 32f),
                windowCornerDp = (prefs[Keys.ANIM_WINDOW_CORNER] ?: animDefault.windowCornerDp).coerceIn(0f, 44f),
                gridZoom = (prefs[Keys.ANIM_GRID_ZOOM] ?: animDefault.gridZoom).coerceIn(0.78f, 1.05f),
                blurRadiusDp = (prefs[Keys.ANIM_BLUR_DP] ?: animDefault.blurRadiusDp).coerceIn(0f, 32f),
                wallpaperScale = (prefs[Keys.ANIM_WALLPAPER_SCALE] ?: animDefault.wallpaperScale).coerceIn(1.0f, 1.25f),
                stretchIconWithWindow = prefs[Keys.ANIM_STRETCH_ICON] ?: animDefault.stretchIconWithWindow,
                motionBlurStrength = (prefs[Keys.ANIM_MOTION_BLUR] ?: animDefault.motionBlurStrength).coerceIn(0f, 1.5f),
                closeCurve = AnimationCurve.fromName(prefs[Keys.ANIM_CLOSE_CURVE], animDefault.closeCurve),
                closeDurationMs = (prefs[Keys.ANIM_CLOSE_DURATION_MS] ?: animDefault.closeDurationMs).coerceIn(150, 1000),
                closeStiffness = (prefs[Keys.ANIM_CLOSE_STIFFNESS] ?: animDefault.closeStiffness).coerceIn(120f, 950f),
                closeDampingRatio = (prefs[Keys.ANIM_CLOSE_DAMPING] ?: animDefault.closeDampingRatio).coerceIn(0.50f, 1.05f),
                closeWidthPercent = (prefs[Keys.ANIM_CLOSE_WIDTH_PCT] ?: animDefault.closeWidthPercent).coerceIn(0.30f, 1.0f),
                closeHeightPercent = (prefs[Keys.ANIM_CLOSE_HEIGHT_PCT] ?: animDefault.closeHeightPercent).coerceIn(0.30f, 1.0f),
                closePosXOffset = (prefs[Keys.ANIM_CLOSE_POS_X] ?: animDefault.closePosXOffset).coerceIn(-1.0f, 1.0f),
                closePosYOffset = (prefs[Keys.ANIM_CLOSE_POS_Y] ?: animDefault.closePosYOffset).coerceIn(-1.0f, 1.0f),
                closeWindowCornerDp = (prefs[Keys.ANIM_CLOSE_WINDOW_CORNER] ?: animDefault.closeWindowCornerDp).coerceIn(0f, 48f),
                closeMotionBlurStrength = (prefs[Keys.ANIM_CLOSE_MOTION_BLUR] ?: animDefault.closeMotionBlurStrength).coerceIn(0f, 1.5f),
                closingArcLiftDp = (prefs[Keys.ANIM_CLOSING_ARC_LIFT] ?: animDefault.closingArcLiftDp).coerceIn(0f, 84f),
                closeTrackNavSwipeX = prefs[Keys.ANIM_CLOSE_TRACK_NAV_SWIPE_X] ?: animDefault.closeTrackNavSwipeX,
                closeSwipeFollowStrength = (prefs[Keys.ANIM_CLOSE_SWIPE_FOLLOW_STRENGTH] ?: animDefault.closeSwipeFollowStrength).coerceIn(0f, 1.5f),
                homeRecoilStrength = (prefs[Keys.ANIM_HOME_RECOIL] ?: animDefault.homeRecoilStrength).coerceIn(0f, 1.0f)
            )
            val rawJsonAnim = prefs[Keys.ANIM_JSON_CURVES]
            if (!rawJsonAnim.isNullOrBlank()) {
                (AnimationConfig.fromJsonString(rawJsonAnim, animConfig) ?: animConfig).copy(
                    useJsonBezierCurves = prefs[Keys.ANIM_USE_BEZIER] ?: true,
                    appLaunchAnimationEnabled = prefs[Keys.ANIM_LAUNCH_ENABLED] ?: true
                )
            } else {
                animConfig.copy(
                    useJsonBezierCurves = prefs[Keys.ANIM_USE_BEZIER] ?: false,
                    appLaunchAnimationEnabled = prefs[Keys.ANIM_LAUNCH_ENABLED] ?: true
                )
            }
        }
        val storedSuperWallpaperRaw = prefs[Keys.CUST_SUPER_WALLPAPER]
        val shouldMigrateToNormalWallpaper = prefs[Keys.PREF_NORMAL_WALLPAPER_DEFAULT_MIGRATED] != true &&
            (storedSuperWallpaperRaw == null || storedSuperWallpaperRaw == SuperWallpaperPreset.MOON.name)
        val resolvedSuperWallpaper = if (shouldMigrateToNormalWallpaper) {
            SuperWallpaperPreset.NONE
        } else {
            SuperWallpaperPreset.fromName(storedSuperWallpaperRaw ?: SuperWallpaperPreset.NONE.name)
        }
        val storedClockStyleRaw = prefs[Keys.CUST_LOCK_CLOCK_STYLE]
        val shouldMigrateLunarClock = prefs[Keys.PREF_LUNAR_CLOCK_MIGRATED] != true &&
            resolvedSuperWallpaper == SuperWallpaperPreset.MOON &&
            (storedClockStyleRaw == null || storedClockStyleRaw == LockClockStyle.TALL_GLASS.name)
        val customization = CustomizationConfig(
            themeMode = ThemeMode.fromName(prefs[Keys.CUST_THEME_MODE]),
            accentPalette = ThemeAccentPalette.fromName(prefs[Keys.CUST_ACCENT_PALETTE]),
            appFont = AppFontOption.fromName(prefs[Keys.CUST_APP_FONT]),
            fontScale = (prefs[Keys.CUST_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            fontWeightBias = (prefs[Keys.CUST_FONT_WEIGHT_BIAS] ?: 0).coerceIn(0, 2),
            grammaticalGender = GrammaticalGenderPref.fromName(prefs[Keys.CUST_GRAMMATICAL_GENDER]),
            appLanguage = AppLanguage.fromName(prefs[Keys.CUST_APP_LANGUAGE]),
            iconShapeMask = IconShapeMask.fromName(prefs[Keys.CUST_ICON_SHAPE]),
            iconCornerRadiusPercent = (prefs[Keys.CUST_ICON_CORNER_PERCENT] ?: 24f).coerceIn(0f, 50f),
            iconLabelSizeSp = (prefs[Keys.CUST_ICON_LABEL_SIZE_SP] ?: 11.5f).coerceIn(8f, 18f),
            selectedIconPackPackage = prefs[Keys.CUST_ICON_PACK_PKG].orEmpty(),
            appBackgroundEnabled = prefs[Keys.CUST_APP_BG_ENABLED] ?: true,
            appBackgroundOpacity = (prefs[Keys.CUST_APP_BG_OPACITY] ?: 1.0f).coerceIn(0.20f, 1.0f),
            homePageTransition = HomePageTransition.fromName(prefs[Keys.CUST_PAGE_TRANSITION]),
            infiniteHomeScroll = prefs[Keys.CUST_INFINITE_SCROLL] ?: false,
            homeScreenPaddingHorizontalDp = (prefs[Keys.CUST_HOME_SCREEN_PAD_H] ?: 0f).coerceIn(0f, 48f),
            homeScreenPaddingVerticalDp = (prefs[Keys.CUST_HOME_SCREEN_PAD_V] ?: 0f).coerceIn(0f, 64f),
            homeGridPaddingHorizontalDp = (prefs[Keys.CUST_HOME_GRID_PAD_H] ?: 12f).coerceIn(0f, 48f),
            homeGridPaddingVerticalDp = (prefs[Keys.CUST_HOME_GRID_PAD_V] ?: 4f).coerceIn(0f, 36f),
            homeGridVerticalOffsetDp = (prefs[Keys.CUST_HOME_GRID_OFFSET_V] ?: 0f).coerceIn(-120f, 120f),
            homeDockLinkPadding = prefs[Keys.CUST_HOME_DOCK_LINK_PAD] ?: true,
            dockStyle = DockStyle.fromName(prefs[Keys.CUST_DOCK_STYLE]),
            dockCornerDp = (prefs[Keys.CUST_DOCK_CORNER] ?: 26f).coerceIn(0f, 36f),
            dockOpacity = (prefs[Keys.CUST_DOCK_OPACITY] ?: 0.24f).coerceIn(0f, 0.95f),
            dockPaddingHorizontalDp = (prefs[Keys.CUST_DOCK_PADDING_H] ?: 12f).coerceIn(0f, 48f),
            dockPaddingVerticalDp = (prefs[Keys.CUST_DOCK_PADDING_V] ?: 8f).coerceIn(0f, 28f),
            dockVerticalOffsetDp = (prefs[Keys.CUST_DOCK_VERTICAL_OFFSET] ?: 0f).coerceIn(-120f, 120f),
            drawerStyle = DrawerStyle.fromName(prefs[Keys.CUST_DRAWER_STYLE]),
            drawerOpacity = (prefs[Keys.CUST_DRAWER_OPACITY] ?: 0.96f).coerceIn(0.60f, 1.0f),
            widgetCornerDp = (prefs[Keys.CUST_WIDGET_CORNER] ?: 16f).coerceIn(0f, 32f),
            widgetBackdropAlpha = (prefs[Keys.CUST_WIDGET_BACKDROP] ?: 0f).coerceIn(0f, 0.65f),
            folderGridCols = (prefs[Keys.CUST_FOLDER_COLS] ?: 3).coerceIn(2, 4),
            folderCoverStyle = FolderCoverStyle.fromName(prefs[Keys.CUST_FOLDER_COVER]),
            folderOpenStyle = FolderOpenStyle.fromName(prefs[Keys.CUST_FOLDER_OPEN]),
            folderCornerDp = (prefs[Keys.CUST_FOLDER_CORNER] ?: 24f).coerceIn(8f, 32f),
            lockClockStyle = if (shouldMigrateLunarClock) {
                LockClockStyle.LUNAR_MINIMAL
            } else {
                LockClockStyle.fromName(storedClockStyleRaw ?: LockClockStyle.LUNAR_MINIMAL.name)
            },
            lockClockFont = AppFontOption.fromName(prefs[Keys.CUST_LOCK_CLOCK_FONT] ?: AppFontOption.OUTFIT.name),
            lockClockColorHex = prefs[Keys.CUST_LOCK_CLOCK_COLOR] ?: 0xFFFFFFFFL,
            lockClockSizeScale = (prefs[Keys.CUST_LOCK_CLOCK_SCALE] ?: 1.0f).coerceIn(0.65f, 1.60f),
            lockClockWidthScale = if (shouldMigrateLunarClock) 1.0f else (prefs[Keys.CUST_LOCK_CLOCK_WIDTH] ?: 1.0f).coerceIn(0.55f, 1.65f),
            lockClockHeightScale = if (shouldMigrateLunarClock) 1.0f else (prefs[Keys.CUST_LOCK_CLOCK_HEIGHT] ?: 1.0f).coerceIn(0.70f, 2.50f),
            lockClockWeight = if (shouldMigrateLunarClock) 200 else (prefs[Keys.CUST_LOCK_CLOCK_WEIGHT] ?: 200).coerceIn(100, 900),
            lockClockOpacity = if (shouldMigrateLunarClock) 0.92f else (prefs[Keys.CUST_LOCK_CLOCK_OPACITY] ?: 0.92f).coerceIn(0.15f, 1.0f),
            lockClockBlurDp = (prefs[Keys.CUST_LOCK_CLOCK_BLUR] ?: 0f).coerceIn(0f, 20f),
            lockClockTimeZoneId = prefs[Keys.CUST_LOCK_CLOCK_TZ].orEmpty(),
            lockShowTimeZoneLabel = prefs[Keys.CUST_LOCK_SHOW_TZ_LABEL] ?: false,
            lockUseSystemWallpaper = prefs[Keys.CUST_LOCK_USE_SYS_WALLPAPER] ?: true,
            lockDateFormat = LockDateFormat.fromName(prefs[Keys.CUST_LOCK_DATE_FORMAT]),
            lockWallpaperDepth = prefs[Keys.CUST_LOCK_DEPTH] ?: true,
            lockCustomPhotoUri = prefs[Keys.CUST_LOCK_PHOTO_URI].orEmpty(),
            lockWallpaperTintHex = prefs[Keys.CUST_LOCK_TINT_HEX] ?: 0xFF1A5A78L,
            lockWallpaperTintAlpha = (prefs[Keys.CUST_LOCK_TINT_ALPHA] ?: 0f).coerceIn(0f, 0.72f),
            lockWidgetsEnabled = prefs[Keys.CUST_LOCK_WIDGETS] ?: true,
            lockShowWeatherRingWidget = prefs[Keys.CUST_LOCK_WEATHER_RING] ?: true,
            lockFocusLabel = prefs[Keys.CUST_LOCK_FOCUS_LABEL].orEmpty(),
            lockPersonalNote = prefs[Keys.CUST_LOCK_NOTE].orEmpty(),
            lockLeftShortcut = LockCornerShortcut.fromName(prefs[Keys.CUST_LOCK_LEFT_SHORTCUT] ?: LockCornerShortcut.FLASHLIGHT.name),
            lockRightShortcut = LockCornerShortcut.fromName(prefs[Keys.CUST_LOCK_RIGHT_SHORTCUT] ?: LockCornerShortcut.CAMERA.name),
            lockLeftShortcutSizeDp = (prefs[Keys.CUST_LOCK_LEFT_SHORTCUT_SIZE] ?: 48f).coerceIn(36f, 76f),
            lockRightShortcutSizeDp = (prefs[Keys.CUST_LOCK_RIGHT_SHORTCUT_SIZE] ?: 48f).coerceIn(36f, 76f),
            aodEnabled = prefs[Keys.CUST_AOD_ENABLED] ?: true,
            aodStyle = AodClockStyle.fromName(prefs[Keys.CUST_AOD_STYLE]),
            aodBrightness = (prefs[Keys.CUST_AOD_BRIGHTNESS] ?: 0.04f).coerceIn(0.01f, 0.45f),
            aodClockOpacity = (prefs[Keys.CUST_AOD_CLOCK_OPACITY] ?: 0.85f).coerceIn(0.35f, 1.0f),
            aodShowNotificationDots = prefs[Keys.CUST_AOD_NOTIF_DOTS] ?: true,
            aodShowFingerprintIcon = prefs[Keys.CUST_AOD_FP_ICON] ?: true,
            aodAccentColorHex = prefs[Keys.CUST_AOD_ACCENT_COLOR] ?: 0xFF56F0FFL,
            aodPortalSizeFraction = (prefs[Keys.CUST_AOD_PORTAL_FRACTION] ?: 0.39f).coerceIn(0.26f, 0.54f),
            aodWallpaperShrink = prefs[Keys.CUST_AOD_WALLPAPER_SHRINK] ?: true,
            aodWallpaperShape = AodWallpaperShape.fromName(prefs[Keys.CUST_AOD_WALLPAPER_SHAPE]),
            aodShiftBurnIn = prefs[Keys.CUST_AOD_SHIFT] ?: true,
            aodMonogramText = prefs[Keys.CUST_AOD_MONOGRAM] ?: "CRYSTAL",
            fingerprintIconPreset = FingerprintIconPreset.fromName(prefs[Keys.CUST_FP_ICON_PRESET]),
            fingerprintAnimStyle = FingerprintAnimStyle.fromName(prefs[Keys.CUST_FINGERPRINT_ANIM_STYLE]),
            fingerprintCustomImagePath = prefs[Keys.CUST_FP_CUSTOM_IMAGE_PATH].orEmpty(),
            fingerprintCustomText = prefs[Keys.CUST_FP_CUSTOM_TEXT].orEmpty().take(28),
            fingerprintCustomGlyph = (prefs[Keys.CUST_FP_CUSTOM_GLYPH] ?: "印").take(4).ifBlank { "印" },
            lockPasswordEnabled = prefs[Keys.CUST_LOCK_PASSWORD_ENABLED] ?: false,
            lockPasswordHash = prefs[Keys.CUST_LOCK_PASSWORD_HASH].orEmpty(),
            lockPasswordIsNumeric = prefs[Keys.CUST_LOCK_PASSWORD_NUMERIC] ?: true,
            lockPasswordLength = (prefs[Keys.CUST_LOCK_PASSWORD_LENGTH] ?: 4).coerceIn(4, 16),
            screenCornerDp = (prefs[Keys.CUST_SCREEN_CORNER_DP] ?: 28f).coerceIn(0f, 44f),
            doubleTapOpensBuiltInAod = prefs[Keys.CUST_DOUBLE_TAP_BUILT_IN_AOD] ?: true,
            realScreenOffAutoAod = prefs[Keys.CUST_REAL_SCREEN_OFF_AUTO_AOD] ?: true,
            powerButtonLockScreen = prefs[Keys.CUST_POWER_BTN_LOCK_SCREEN] ?: true,
            autoAodOnPowerButtonOff = prefs[Keys.CUST_AUTO_AOD_POWER_OFF] ?: false,
            activeLockProfileId = prefs[Keys.CUST_ACTIVE_LOCK_PROFILE_ID] ?: "active",
            lockProfilesJson = prefs[Keys.CUST_LOCK_PROFILES_JSON].orEmpty(),
            superWallpaper = resolvedSuperWallpaper,
            superWallpaperTimeMood = SuperWallpaperTimeMood.fromName(prefs[Keys.CUST_SUPER_WALLPAPER_MOOD]),
            superWallpaperNoBlur = prefs[Keys.CUST_SUPER_WALLPAPER_NO_BLUR] ?: true,
            moonQualityMode = MoonQualityMode.fromName(prefs[Keys.CUST_MOON_QUALITY_MODE]),
            transparentSystemWallpaper = prefs[Keys.CUST_TRANSPARENT_SYS_WALLPAPER] ?: false,
            homeUnlockAnimation = HomeUnlockAnimationStyle.fromName(prefs[Keys.CUST_HOME_UNLOCK_ANIM]),
            homeUnlockMotionBlur = prefs[Keys.CUST_HOME_UNLOCK_BLUR] ?: true,
            transitionSpeedScale = (prefs[Keys.CUST_TRANSITION_SPEED_SCALE] ?: 1.0f).coerceIn(0.25f, 2.50f),
            liquidGlass = LiquidGlassConfig(
                isAdvancedMode = prefs[Keys.LG_IS_ADVANCED] ?: false,
                easyTransparency = (prefs[Keys.LG_EASY_TRANSPARENCY] ?: 0.28f).coerceIn(0f, 1f),
                easyBlur = (prefs[Keys.LG_EASY_BLUR] ?: 0.55f).coerceIn(0f, 1f),
                enableDepth = prefs[Keys.LG_ENABLE_DEPTH] ?: true,
                refraction = (prefs[Keys.LG_REFRACTION] ?: 0.48f).coerceIn(0f, 1f),
                blur = (prefs[Keys.LG_ADV_BLUR] ?: 0.55f).coerceIn(0f, 1f),
                highlight = (prefs[Keys.LG_HIGHLIGHT] ?: 0.65f).coerceIn(0f, 1f),
                refractionHeight = (prefs[Keys.LG_REFRACTION_HEIGHT] ?: 0.42f).coerceIn(0f, 1f),
                vibrancy = (prefs[Keys.LG_VIBRANCY] ?: 0.52f).coerceIn(0f, 1f),
                depth = (prefs[Keys.LG_DEPTH] ?: 0.60f).coerceIn(0f, 1f)
            )
        )
        LauncherSettings(
            homeColumns = (prefs[Keys.HOME_COLUMNS] ?: 5).coerceIn(3, 7),
            homeRows = (prefs[Keys.HOME_ROWS] ?: 6).coerceIn(4, 8),
            drawerColumns = (prefs[Keys.DRAWER_COLUMNS] ?: 4).coerceIn(3, 7),
            dockSlots = (prefs[Keys.DOCK_SLOTS] ?: 5).coerceIn(1, 6),
            pageCount = (prefs[Keys.PAGE_COUNT] ?: 1).coerceIn(1, 6),
            showHomeLabels = prefs[Keys.SHOW_HOME_LABELS] ?: true,
            showDrawerLabels = prefs[Keys.SHOW_DRAWER_LABELS] ?: true,
            showDockLabels = prefs[Keys.SHOW_DOCK_LABELS] ?: false,
            showAtAGlance = prefs[Keys.SHOW_AT_A_GLANCE] ?: true,
            showRecentAppsInDrawer = prefs[Keys.SHOW_RECENT_DRAWER] ?: true,
            autoFocusDrawerSearch = prefs[Keys.AUTO_FOCUS_SEARCH] ?: false,
            wallpaperScrimAlpha = (prefs[Keys.WALLPAPER_SCRIM] ?: 0.22f).coerceIn(0f, 0.65f),
            iconSizeScale = (prefs[Keys.ICON_SCALE] ?: 1.0f).coerceIn(0.65f, 1.45f),
            animationSpeed = speed,
            animationConfig = finalAnimConfig,
            customization = customization,
            doubleTapToLock = prefs[Keys.DOUBLE_TAP_LOCK] ?: true,
            swipeDownForNotifications = prefs[Keys.SWIPE_DOWN_NOTIFS] ?: true,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            recentComponents = recentList,
            appTransitionScreenshots = decodeStringMapJson(prefs[Keys.APP_TRANSITION_SCREENSHOTS_JSON]),
            defaultPromptDismissed = prefs[Keys.DEFAULT_PROMPT_DISMISSED] ?: false,
            initialSeedCompleted = prefs[Keys.INITIAL_SEED_COMPLETED] ?: false
        )
    }

    suspend fun updateHomeColumns(columns: Int) {
        dataStore.edit { it[Keys.HOME_COLUMNS] = columns.coerceIn(3, 7) }
    }

    suspend fun updateHomeRows(rows: Int) {
        dataStore.edit { it[Keys.HOME_ROWS] = rows.coerceIn(4, 8) }
    }

    suspend fun updateDrawerColumns(columns: Int) {
        dataStore.edit { it[Keys.DRAWER_COLUMNS] = columns.coerceIn(3, 7) }
    }

    suspend fun updateDockSlots(slots: Int) {
        dataStore.edit { it[Keys.DOCK_SLOTS] = slots.coerceIn(1, 6) }
    }

    suspend fun updatePageCount(count: Int) {
        dataStore.edit { it[Keys.PAGE_COUNT] = count.coerceIn(1, 6) }
    }

    suspend fun updateShowHomeLabels(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_HOME_LABELS] = show }
    }

    suspend fun updateShowDrawerLabels(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_DRAWER_LABELS] = show }
    }

    suspend fun updateShowDockLabels(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_DOCK_LABELS] = show }
    }

    suspend fun updateShowAtAGlance(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_AT_A_GLANCE] = show }
    }

    suspend fun updateShowRecentInDrawer(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_RECENT_DRAWER] = show }
    }

    suspend fun updateAutoFocusSearch(autoFocus: Boolean) {
        dataStore.edit { it[Keys.AUTO_FOCUS_SEARCH] = autoFocus }
    }

    suspend fun updateWallpaperScrimAlpha(alpha: Float) {
        dataStore.edit { it[Keys.WALLPAPER_SCRIM] = alpha.coerceIn(0f, 0.65f) }
    }

    suspend fun updateIconSizeScale(scale: Float) {
        dataStore.edit { it[Keys.ICON_SCALE] = scale.coerceIn(0.65f, 1.45f) }
    }

    suspend fun updateIconLabelSizeSp(sizeSp: Float) {
        dataStore.edit { it[Keys.CUST_ICON_LABEL_SIZE_SP] = sizeSp.coerceIn(8f, 18f) }
    }

    suspend fun updateAnimationSpeed(speed: AnimationSpeed) {
        dataStore.edit {
            it[Keys.ANIMATION_SPEED] = speed.name
            it[Keys.ANIM_STIFFNESS] = speed.stiffness
            it[Keys.ANIM_DAMPING] = speed.dampingRatio
            it[Keys.ANIM_DURATION_MS] = speed.durationMs
            it[Keys.PREF_CUSTOM_DEFAULT_ANIM_V2_MIGRATED] = true
        }
    }

    suspend fun updateAnimationConfig(config: AnimationConfig) {
        dataStore.edit {
            it[Keys.ANIM_CURVE] = config.curve.name
            it[Keys.ANIM_DURATION_MS] = config.durationMs.coerceIn(150, 1000)
            it[Keys.ANIM_STIFFNESS] = config.stiffness.coerceIn(120f, 950f)
            it[Keys.ANIM_DAMPING] = config.dampingRatio.coerceIn(0.50f, 1.05f)
            it[Keys.ANIM_WIDTH_PCT] = config.widthPercent.coerceIn(0.30f, 1.0f)
            it[Keys.ANIM_HEIGHT_PCT] = config.heightPercent.coerceIn(0.30f, 1.0f)
            it[Keys.ANIM_POS_X] = config.posXOffset.coerceIn(-1f, 1f)
            it[Keys.ANIM_POS_Y] = config.posYOffset.coerceIn(-1f, 1f)
            it[Keys.ANIM_ICON_CORNER] = config.iconCornerDp.coerceIn(0f, 32f)
            it[Keys.ANIM_WINDOW_CORNER] = config.windowCornerDp.coerceIn(0f, 44f)
            it[Keys.ANIM_GRID_ZOOM] = config.gridZoom.coerceIn(0.78f, 1.05f)
            it[Keys.ANIM_BLUR_DP] = config.blurRadiusDp.coerceIn(0f, 32f)
            it[Keys.ANIM_WALLPAPER_SCALE] = config.wallpaperScale.coerceIn(1.0f, 1.25f)
            it[Keys.ANIM_STRETCH_ICON] = config.stretchIconWithWindow
            it[Keys.ANIM_MOTION_BLUR] = config.motionBlurStrength.coerceIn(0f, 1.5f)
            it[Keys.ANIM_HOME_RECOIL] = config.homeRecoilStrength.coerceIn(0f, 1.0f)
            it[Keys.ANIM_CLOSING_ARC_LIFT] = config.closingArcLiftDp.coerceIn(0f, 84f)
            it[Keys.ANIM_CLOSE_CURVE] = config.closeCurve.name
            it[Keys.ANIM_CLOSE_DURATION_MS] = config.closeDurationMs.coerceIn(150, 1000)
            it[Keys.ANIM_CLOSE_STIFFNESS] = config.closeStiffness.coerceIn(120f, 950f)
            it[Keys.ANIM_CLOSE_DAMPING] = config.closeDampingRatio.coerceIn(0.50f, 1.05f)
            it[Keys.ANIM_CLOSE_WIDTH_PCT] = config.closeWidthPercent.coerceIn(0.30f, 1.0f)
            it[Keys.ANIM_CLOSE_HEIGHT_PCT] = config.closeHeightPercent.coerceIn(0.30f, 1.0f)
            it[Keys.ANIM_CLOSE_POS_X] = config.closePosXOffset.coerceIn(-1f, 1f)
            it[Keys.ANIM_CLOSE_POS_Y] = config.closePosYOffset.coerceIn(-1f, 1f)
            it[Keys.ANIM_CLOSE_WINDOW_CORNER] = config.closeWindowCornerDp.coerceIn(0f, 48f)
            it[Keys.ANIM_CLOSE_MOTION_BLUR] = config.closeMotionBlurStrength.coerceIn(0f, 1.5f)
            it[Keys.ANIM_CLOSE_TRACK_NAV_SWIPE_X] = config.closeTrackNavSwipeX
            it[Keys.ANIM_CLOSE_SWIPE_FOLLOW_STRENGTH] = config.closeSwipeFollowStrength.coerceIn(0f, 1.5f)
            it[Keys.ANIM_USE_BEZIER] = config.useJsonBezierCurves
            it[Keys.ANIM_LAUNCH_ENABLED] = config.appLaunchAnimationEnabled
            it[Keys.ANIM_JSON_CURVES] = config.toJsonString()
            it[Keys.PREF_CUSTOM_DEFAULT_ANIM_V2_MIGRATED] = true
        }
    }

    suspend fun updateCustomizationConfig(config: CustomizationConfig) {
        dataStore.edit {
            it[Keys.CUST_THEME_MODE] = config.themeMode.name
            it[Keys.CUST_ACCENT_PALETTE] = config.accentPalette.name
            it[Keys.CUST_APP_FONT] = config.appFont.name
            it[Keys.CUST_FONT_SCALE] = config.fontScale.coerceIn(0.85f, 1.25f)
            it[Keys.CUST_FONT_WEIGHT_BIAS] = config.fontWeightBias.coerceIn(0, 2)
            it[Keys.CUST_GRAMMATICAL_GENDER] = config.grammaticalGender.name
            it[Keys.CUST_APP_LANGUAGE] = config.appLanguage.name
            it[Keys.CUST_ICON_SHAPE] = config.iconShapeMask.name
            it[Keys.CUST_ICON_CORNER_PERCENT] = config.iconCornerRadiusPercent.coerceIn(0f, 50f)
            it[Keys.CUST_ICON_LABEL_SIZE_SP] = config.iconLabelSizeSp.coerceIn(8f, 18f)
            it[Keys.CUST_ICON_PACK_PKG] = config.selectedIconPackPackage
            it[Keys.CUST_APP_BG_ENABLED] = config.appBackgroundEnabled
            it[Keys.CUST_APP_BG_OPACITY] = config.appBackgroundOpacity.coerceIn(0.20f, 1.0f)
            it[Keys.CUST_PAGE_TRANSITION] = config.homePageTransition.name
            it[Keys.CUST_INFINITE_SCROLL] = config.infiniteHomeScroll
            it[Keys.CUST_HOME_SCREEN_PAD_H] = config.homeScreenPaddingHorizontalDp.coerceIn(0f, 48f)
            it[Keys.CUST_HOME_SCREEN_PAD_V] = config.homeScreenPaddingVerticalDp.coerceIn(0f, 64f)
            it[Keys.CUST_HOME_GRID_PAD_H] = config.homeGridPaddingHorizontalDp.coerceIn(0f, 48f)
            it[Keys.CUST_HOME_GRID_PAD_V] = config.homeGridPaddingVerticalDp.coerceIn(0f, 36f)
            it[Keys.CUST_HOME_GRID_OFFSET_V] = config.homeGridVerticalOffsetDp.coerceIn(-120f, 120f)
            it[Keys.CUST_HOME_DOCK_LINK_PAD] = config.homeDockLinkPadding
            it[Keys.CUST_DOCK_STYLE] = config.dockStyle.name
            it[Keys.CUST_DOCK_CORNER] = config.dockCornerDp.coerceIn(0f, 36f)
            it[Keys.CUST_DOCK_OPACITY] = config.dockOpacity.coerceIn(0f, 0.95f)
            it[Keys.CUST_DOCK_PADDING_H] = config.dockPaddingHorizontalDp.coerceIn(0f, 48f)
            it[Keys.CUST_DOCK_PADDING_V] = config.dockPaddingVerticalDp.coerceIn(0f, 28f)
            it[Keys.CUST_DOCK_VERTICAL_OFFSET] = config.dockVerticalOffsetDp.coerceIn(-120f, 120f)
            it[Keys.CUST_DRAWER_STYLE] = config.drawerStyle.name
            it[Keys.CUST_DRAWER_OPACITY] = config.drawerOpacity.coerceIn(0.60f, 1.0f)
            it[Keys.CUST_WIDGET_CORNER] = config.widgetCornerDp.coerceIn(0f, 32f)
            it[Keys.CUST_WIDGET_BACKDROP] = config.widgetBackdropAlpha.coerceIn(0f, 0.65f)
            it[Keys.CUST_FOLDER_COLS] = config.folderGridCols.coerceIn(2, 4)
            it[Keys.CUST_FOLDER_COVER] = config.folderCoverStyle.name
            it[Keys.CUST_FOLDER_OPEN] = config.folderOpenStyle.name
            it[Keys.CUST_FOLDER_CORNER] = config.folderCornerDp.coerceIn(8f, 32f)
            it[Keys.CUST_LOCK_CLOCK_STYLE] = config.lockClockStyle.name
            it[Keys.CUST_LOCK_CLOCK_FONT] = config.lockClockFont.name
            it[Keys.CUST_LOCK_CLOCK_COLOR] = config.lockClockColorHex
            it[Keys.CUST_LOCK_CLOCK_SCALE] = config.lockClockSizeScale.coerceIn(0.65f, 1.60f)
            it[Keys.CUST_LOCK_CLOCK_WIDTH] = config.lockClockWidthScale.coerceIn(0.55f, 1.65f)
            it[Keys.CUST_LOCK_CLOCK_HEIGHT] = config.lockClockHeightScale.coerceIn(0.70f, 2.50f)
            it[Keys.CUST_LOCK_CLOCK_WEIGHT] = config.lockClockWeight.coerceIn(100, 900)
            it[Keys.CUST_LOCK_CLOCK_OPACITY] = config.lockClockOpacity.coerceIn(0.15f, 1.0f)
            it[Keys.CUST_LOCK_CLOCK_BLUR] = config.lockClockBlurDp.coerceIn(0f, 20f)
            it[Keys.CUST_LOCK_CLOCK_TZ] = config.lockClockTimeZoneId.take(48)
            it[Keys.CUST_LOCK_SHOW_TZ_LABEL] = config.lockShowTimeZoneLabel
            it[Keys.CUST_LOCK_USE_SYS_WALLPAPER] = config.lockUseSystemWallpaper
            it[Keys.CUST_LOCK_DATE_FORMAT] = config.lockDateFormat.name
            it[Keys.CUST_LOCK_DEPTH] = config.lockWallpaperDepth
            it[Keys.CUST_LOCK_PHOTO_URI] = config.lockCustomPhotoUri
            it[Keys.CUST_LOCK_TINT_HEX] = config.lockWallpaperTintHex
            it[Keys.CUST_LOCK_TINT_ALPHA] = config.lockWallpaperTintAlpha.coerceIn(0f, 0.72f)
            it[Keys.CUST_LOCK_WIDGETS] = config.lockWidgetsEnabled
            it[Keys.CUST_LOCK_WEATHER_RING] = config.lockShowWeatherRingWidget
            it[Keys.CUST_LOCK_FOCUS_LABEL] = config.lockFocusLabel.take(18)
            it[Keys.CUST_LOCK_NOTE] = config.lockPersonalNote.take(64)
            it[Keys.CUST_LOCK_LEFT_SHORTCUT] = config.lockLeftShortcut.name
            it[Keys.CUST_LOCK_RIGHT_SHORTCUT] = config.lockRightShortcut.name
            it[Keys.CUST_LOCK_LEFT_SHORTCUT_SIZE] = config.lockLeftShortcutSizeDp.coerceIn(36f, 76f)
            it[Keys.CUST_LOCK_RIGHT_SHORTCUT_SIZE] = config.lockRightShortcutSizeDp.coerceIn(36f, 76f)
            it[Keys.CUST_AOD_ENABLED] = config.aodEnabled
            it[Keys.CUST_AOD_STYLE] = config.aodStyle.name
            it[Keys.CUST_AOD_BRIGHTNESS] = config.aodBrightness.coerceIn(0.01f, 0.45f)
            it[Keys.CUST_AOD_CLOCK_OPACITY] = config.aodClockOpacity.coerceIn(0.35f, 1.0f)
            it[Keys.CUST_AOD_NOTIF_DOTS] = config.aodShowNotificationDots
            it[Keys.CUST_AOD_FP_ICON] = config.aodShowFingerprintIcon
            it[Keys.CUST_AOD_ACCENT_COLOR] = config.aodAccentColorHex
            it[Keys.CUST_AOD_PORTAL_FRACTION] = config.aodPortalSizeFraction.coerceIn(0.26f, 0.54f)
            it[Keys.CUST_AOD_WALLPAPER_SHRINK] = config.aodWallpaperShrink
            it[Keys.CUST_AOD_WALLPAPER_SHAPE] = config.aodWallpaperShape.name
            it[Keys.CUST_AOD_SHIFT] = config.aodShiftBurnIn
            it[Keys.CUST_AOD_MONOGRAM] = config.aodMonogramText.take(12)
            it[Keys.CUST_FP_ICON_PRESET] = config.fingerprintIconPreset.name
            it[Keys.CUST_FINGERPRINT_ANIM_STYLE] = config.fingerprintAnimStyle.name
            it[Keys.CUST_FP_CUSTOM_IMAGE_PATH] = config.fingerprintCustomImagePath
            it[Keys.CUST_FP_CUSTOM_TEXT] = config.fingerprintCustomText.take(28)
            it[Keys.CUST_FP_CUSTOM_GLYPH] = config.fingerprintCustomGlyph.take(4).ifBlank { "印" }
            it[Keys.CUST_LOCK_PASSWORD_ENABLED] = config.lockPasswordEnabled
            it[Keys.CUST_LOCK_PASSWORD_HASH] = config.lockPasswordHash
            it[Keys.CUST_LOCK_PASSWORD_NUMERIC] = config.lockPasswordIsNumeric
            it[Keys.CUST_LOCK_PASSWORD_LENGTH] = config.lockPasswordLength.coerceIn(4, 16)
            it[Keys.CUST_SCREEN_CORNER_DP] = config.screenCornerDp.coerceIn(0f, 44f)
            it[Keys.CUST_DOUBLE_TAP_BUILT_IN_AOD] = config.doubleTapOpensBuiltInAod
            it[Keys.CUST_REAL_SCREEN_OFF_AUTO_AOD] = config.realScreenOffAutoAod
            it[Keys.CUST_POWER_BTN_LOCK_SCREEN] = config.powerButtonLockScreen
            it[Keys.CUST_AUTO_AOD_POWER_OFF] = config.autoAodOnPowerButtonOff
            it[Keys.CUST_ACTIVE_LOCK_PROFILE_ID] = config.activeLockProfileId
            it[Keys.CUST_LOCK_PROFILES_JSON] = config.lockProfilesJson
            it[Keys.CUST_SUPER_WALLPAPER] = config.superWallpaper.name
            it[Keys.CUST_SUPER_WALLPAPER_MOOD] = config.superWallpaperTimeMood.name
            it[Keys.CUST_SUPER_WALLPAPER_NO_BLUR] = config.superWallpaperNoBlur
            it[Keys.CUST_MOON_QUALITY_MODE] = config.moonQualityMode.name
            it[Keys.CUST_TRANSPARENT_SYS_WALLPAPER] = config.transparentSystemWallpaper
            it[Keys.CUST_HOME_UNLOCK_ANIM] = config.homeUnlockAnimation.name
            it[Keys.CUST_HOME_UNLOCK_BLUR] = config.homeUnlockMotionBlur
            it[Keys.CUST_TRANSITION_SPEED_SCALE] = config.transitionSpeedScale.coerceIn(0.25f, 2.50f)
            it[Keys.LG_IS_ADVANCED] = config.liquidGlass.isAdvancedMode
            it[Keys.LG_EASY_TRANSPARENCY] = config.liquidGlass.easyTransparency.coerceIn(0f, 1f)
            it[Keys.LG_EASY_BLUR] = config.liquidGlass.easyBlur.coerceIn(0f, 1f)
            it[Keys.LG_ENABLE_DEPTH] = config.liquidGlass.enableDepth
            it[Keys.LG_REFRACTION] = config.liquidGlass.refraction.coerceIn(0f, 1f)
            it[Keys.LG_ADV_BLUR] = config.liquidGlass.blur.coerceIn(0f, 1f)
            it[Keys.LG_HIGHLIGHT] = config.liquidGlass.highlight.coerceIn(0f, 1f)
            it[Keys.LG_REFRACTION_HEIGHT] = config.liquidGlass.refractionHeight.coerceIn(0f, 1f)
            it[Keys.LG_VIBRANCY] = config.liquidGlass.vibrancy.coerceIn(0f, 1f)
            it[Keys.LG_DEPTH] = config.liquidGlass.depth.coerceIn(0f, 1f)
            it[Keys.PREF_LUNAR_CLOCK_MIGRATED] = true
            it[Keys.PREF_NORMAL_WALLPAPER_DEFAULT_MIGRATED] = true
        }
    }

    suspend fun updateTransitionSpeedScale(scale: Float) {
        dataStore.edit {
            it[Keys.CUST_TRANSITION_SPEED_SCALE] = scale.coerceIn(0.25f, 2.50f)
        }
    }

    suspend fun updateDoubleTapToLock(enabled: Boolean) {
        dataStore.edit { it[Keys.DOUBLE_TAP_LOCK] = enabled }
    }

    suspend fun updateSwipeDownForNotifications(enabled: Boolean) {
        dataStore.edit { it[Keys.SWIPE_DOWN_NOTIFS] = enabled }
    }

    suspend fun hidePackage(packageName: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()
            prefs[Keys.HIDDEN_PACKAGES] = current + packageName
        }
    }

    suspend fun unhidePackage(packageName: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet()
            prefs[Keys.HIDDEN_PACKAGES] = current - packageName
        }
    }

    suspend fun recordAppLaunch(componentKey: String) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_COMPONENTS].orEmpty()
                .split("|")
                .filter { it.isNotBlank() && it != componentKey }
            val updated = (listOf(componentKey) + current).take(8)
            prefs[Keys.RECENT_COMPONENTS] = updated.joinToString("|")
        }
    }

    suspend fun dismissDefaultPrompt() {
        dataStore.edit { it[Keys.DEFAULT_PROMPT_DISMISSED] = true }
    }

    suspend fun markInitialSeedCompleted() {
        dataStore.edit { it[Keys.INITIAL_SEED_COMPLETED] = true }
    }

    suspend fun setAppTransitionScreenshot(componentKey: String, filePath: String) {
        dataStore.edit { prefs ->
            val updated = decodeStringMapJson(prefs[Keys.APP_TRANSITION_SCREENSHOTS_JSON]).toMutableMap()
            updated[componentKey] = filePath
            prefs[Keys.APP_TRANSITION_SCREENSHOTS_JSON] = encodeStringMapJson(updated)
        }
    }

    suspend fun removeAppTransitionScreenshot(componentKey: String) {
        dataStore.edit { prefs ->
            val updated = decodeStringMapJson(prefs[Keys.APP_TRANSITION_SCREENSHOTS_JSON]).toMutableMap()
            updated.remove(componentKey)
            prefs[Keys.APP_TRANSITION_SCREENSHOTS_JSON] = encodeStringMapJson(updated)
        }
    }

    private fun decodeStringMapJson(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k, "")
                if (k.isNotBlank() && v.isNotBlank()) {
                    result[k] = v
                }
            }
            result
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun encodeStringMapJson(map: Map<String, String>): String {
        val obj = JSONObject()
        for ((k, v) in map) {
            if (k.isNotBlank() && v.isNotBlank()) {
                obj.put(k, v)
            }
        }
        return obj.toString()
    }
}
