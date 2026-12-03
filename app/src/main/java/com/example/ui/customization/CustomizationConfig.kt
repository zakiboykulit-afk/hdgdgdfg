package com.example.ui.customization

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

enum class ThemeMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(raw: String?): ThemeMode = entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class ThemeAccentPalette(val displayName: String, val previewHex: Long) {
    DYNAMIC_YOU("Material You", 0xFF52796FL),
    SLATE_SAGE("Mineral Slate", 0xFF2C373BL),
    WARM_TERRACOTTA("Warm Sand", 0xFF9E5A40L),
    OCEAN_STEEL("Ocean Steel", 0xFF2E5C76L),
    BOTANIC_FOREST("Botanic Sage", 0xFF3E6B53L),
    LAVENDER_DUSK("Soft Lavender", 0xFF65558FL),
    MONOCHROME("Monochrome", 0xFF3A3C3EL);

    companion object {
        fun fromName(raw: String?): ThemeAccentPalette =
            entries.firstOrNull { it.name == raw } ?: DYNAMIC_YOU
    }
}

enum class AppFontOption(val displayName: String) {
    GOOGLE_SANS("Google Sans"),
    PLUS_JAKARTA("Jakarta Sans"),
    INTER("Inter"),
    OUTFIT("Outfit"),
    SPACE_GROTESK("Space Grotesk"),
    PLAYFAIR("Playfair Serif"),
    JETBRAINS_MONO("JetBrains Mono"),
    CONDENSED_TALL("iOS Condensed"),
    ANTONIO("Antonio");

    companion object {
        fun fromName(raw: String?): AppFontOption =
            entries.firstOrNull { it.name == raw } ?: GOOGLE_SANS
    }
}

enum class IconShapeMask(val displayName: String) {
    MATCH_PACK("Auto · Pack"),
    SYSTEM("System"),
    SQUARE("Square"),
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded"),
    TEARDROP("Teardrop"),
    PEBBLE("Pebble"),
    CUSTOM("Custom");

    fun toShape(
        customCornerPercent: Float = 24f,
        teardropCorner: com.example.data.system.TeardropCorner = com.example.data.system.TeardropCorner.BOTTOM_END
    ): Shape? = when (this) {
        MATCH_PACK -> null
        SYSTEM -> null
        SQUARE -> RoundedCornerShape(percent = 6)
        CIRCLE -> CircleShape
        SQUIRCLE -> RoundedCornerShape(percent = 30)
        ROUNDED_SQUARE -> RoundedCornerShape(percent = 18)
        TEARDROP -> teardropShape(teardropCorner, sharpPercent = 12)
        PEBBLE -> RoundedCornerShape(
            topStartPercent = 44,
            topEndPercent = 28,
            bottomEndPercent = 46,
            bottomStartPercent = 30
        )
        CUSTOM -> RoundedCornerShape(percent = customCornerPercent.toInt().coerceIn(0, 50))
    }

    fun toSizedRoundedShape(
        referenceDp: androidx.compose.ui.unit.Dp,
        customCornerPercent: Float = 24f,
        teardropCorner: com.example.data.system.TeardropCorner = com.example.data.system.TeardropCorner.BOTTOM_END
    ): Shape {
        return when (this) {
            TEARDROP -> {
                val sharp = referenceDp * 0.12f
                val round = referenceDp * 0.50f
                when (teardropCorner) {
                    com.example.data.system.TeardropCorner.BOTTOM_END ->
                        RoundedCornerShape(topStart = round, topEnd = round, bottomEnd = sharp, bottomStart = round)
                    com.example.data.system.TeardropCorner.BOTTOM_START ->
                        RoundedCornerShape(topStart = round, topEnd = round, bottomEnd = round, bottomStart = sharp)
                    com.example.data.system.TeardropCorner.TOP_END ->
                        RoundedCornerShape(topStart = round, topEnd = sharp, bottomEnd = round, bottomStart = round)
                    com.example.data.system.TeardropCorner.TOP_START ->
                        RoundedCornerShape(topStart = sharp, topEnd = round, bottomEnd = round, bottomStart = round)
                }
            }
            PEBBLE -> RoundedCornerShape(
                topStart = referenceDp * 0.44f,
                topEnd = referenceDp * 0.28f,
                bottomEnd = referenceDp * 0.46f,
                bottomStart = referenceDp * 0.30f
            )
            else -> {
                val pct = when (this) {
                    SQUARE -> 6
                    CIRCLE -> 50
                    SQUIRCLE -> 30
                    ROUNDED_SQUARE -> 18
                    CUSTOM -> customCornerPercent.toInt().coerceIn(0, 50)
                    TEARDROP, PEBBLE, MATCH_PACK, SYSTEM -> 24
                }
                RoundedCornerShape(referenceDp * (pct / 100f))
            }
        }
    }

    companion object {
        fun teardropShape(
            corner: com.example.data.system.TeardropCorner,
            sharpPercent: Int = 12
        ): RoundedCornerShape {
            val s = sharpPercent.coerceIn(0, 28)
            return when (corner) {
                com.example.data.system.TeardropCorner.BOTTOM_END -> RoundedCornerShape(
                    topStartPercent = 50,
                    topEndPercent = 50,
                    bottomEndPercent = s,
                    bottomStartPercent = 50
                )
                com.example.data.system.TeardropCorner.BOTTOM_START -> RoundedCornerShape(
                    topStartPercent = 50,
                    topEndPercent = 50,
                    bottomEndPercent = 50,
                    bottomStartPercent = s
                )
                com.example.data.system.TeardropCorner.TOP_END -> RoundedCornerShape(
                    topStartPercent = 50,
                    topEndPercent = s,
                    bottomEndPercent = 50,
                    bottomStartPercent = 50
                )
                com.example.data.system.TeardropCorner.TOP_START -> RoundedCornerShape(
                    topStartPercent = s,
                    topEndPercent = 50,
                    bottomEndPercent = 50,
                    bottomStartPercent = 50
                )
            }
        }

        fun fromName(raw: String?): IconShapeMask =
            entries.firstOrNull { it.name == raw } ?: MATCH_PACK
    }
}

enum class FingerprintIconPreset(val displayName: String) {
    ORIGINAL("Original"),
    CLASSIC_BIOMETRIC("Classic Rings"),
    CONCENTRIC_SONAR("Sonar"),
    CHINESE_SEAL("Chinese Glyph"),
    CRYSTAL_PRISM("Crystal"),
    CYBER_RETICLE("Reticle"),
    PURE_HALO_RING("Halo Ring"),
    STARLIGHT_ORB("Starlight"),
    CUSTOM_PNG("Custom PNG");

    companion object {
        fun fromName(raw: String?): FingerprintIconPreset =
            entries.firstOrNull { it.name == raw } ?: ORIGINAL
    }
}

enum class FingerprintAnimStyle(val displayName: String) {
    AURORA_WAVE("Aurora Wave"),
    WHITE_WAVE("White Wave"),
    SCAN_WHITE("Scan White"),
    EVERYTHING_WHITE("Everything White"),
    CHINESE_GLYPH("Chinese Glyph"),
    HALO_GLOWING("Halo Glowing"),
    CYBER_BEAM("Laser Scan"),
    OPTICAL_PULSE("Optical Ripple"),
    MINIMAL_HALO("Minimal Halo"),
    WATER_DROPLET("Water Droplet");

    companion object {
        fun fromName(raw: String?): FingerprintAnimStyle =
            entries.firstOrNull { it.name == raw } ?: AURORA_WAVE
    }
}

object LockPasswordCodec {
    private const val SALT = "folio_lock_v1:"

    fun hashPassword(raw: String): String {
        if (raw.isEmpty()) return ""
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest((SALT + raw).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(raw: String, expectedHash: String): Boolean {
        if (expectedHash.isBlank() || raw.isEmpty()) return false
        return hashPassword(raw) == expectedHash
    }

    fun isNumericOnly(raw: String): Boolean = raw.isNotEmpty() && raw.all { it.isDigit() }
}

enum class HomePageTransition(val displayName: String) {
    STANDARD("Standard"),
    DEPTH_SCALE("Depth Scale"),
    TILT_CAROUSEL("Tilt"),
    CROSSFADE("Crossfade");

    companion object {
        fun fromName(raw: String?): HomePageTransition =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class DockStyle(val displayName: String) {
    FROSTED_PILL("Frosted Pill"),
    FLOATING_CAPSULE("Floating Bar"),
    SOLID_SURFACE("Tonal Card"),
    TRANSPARENT("Transparent"),
    HIDDEN("Hidden");

    companion object {
        fun fromName(raw: String?): DockStyle =
            entries.firstOrNull { it.name == raw } ?: FROSTED_PILL
    }
}

enum class DrawerStyle(val displayName: String) {
    GRID("App Grid"),
    LIST("A–Z List");

    companion object {
        fun fromName(raw: String?): DrawerStyle =
            entries.firstOrNull { it.name == raw } ?: GRID
    }
}

enum class FolderCoverStyle(val displayName: String) {
    MINI_GRID("2×2 Grid"),
    STACKED("Stacked"),
    PILL_RING("Glass Ring");

    companion object {
        fun fromName(raw: String?): FolderCoverStyle =
            entries.firstOrNull { it.name == raw } ?: MINI_GRID
    }
}

enum class FolderOpenStyle(val displayName: String) {
    POPUP_CARD("Floating Card"),
    EXPANDED_SHEET("Bottom Sheet");

    companion object {
        fun fromName(raw: String?): FolderOpenStyle =
            entries.firstOrNull { it.name == raw } ?: POPUP_CARD
    }
}

enum class LockClockStyle(val displayName: String) {
    LUNAR_MINIMAL("Lunar Minimal"),
    IOS_LONG("iOS Long Clock"),
    TALL_GLASS("Tall Glass"),
    STENCIL_POSTER("Stencil"),
    DIGITAL_BOLD("Bold Digital"),
    STACKED_TWO_LINE("Stacked Split"),
    EDITORIAL_SERIF("Editorial"),
    ANALOG_CLASSIC("Classic Analog"),
    NEON_OUTLINE("Outline Glass"),
    MINIMAL_PILL("Minimal Pill");

    companion object {
        fun fromName(raw: String?): LockClockStyle =
            entries.firstOrNull { it.name == raw } ?: LUNAR_MINIMAL
    }
}

object LockTimeZonePresets {
    val options: List<Pair<String, String>> = listOf(
        "" to "System",
        "GMT-8" to "GMT-8",
        "GMT+8" to "GMT+8",
        "UTC" to "UTC",
        "America/Los_Angeles" to "Los Angeles",
        "America/New_York" to "New York",
        "Europe/London" to "London",
        "Asia/Manila" to "Manila",
        "Asia/Tokyo" to "Tokyo"
    )
}

enum class LockDateFormat(val displayName: String, val pattern: String) {
    DAY_MONTH_NUM("Short (Mon, Nov 14)", "EEE, MMM d"),
    FULL_WEEKDAY("Full (Monday, November 14)", "EEEE, MMMM d"),
    ISO_COMPACT("Numeric (2026 · 11 · 14)", "yyyy · MM · dd"),
    DAY_ONLY("Weekday Only", "EEEE");

    companion object {
        fun fromName(raw: String?): LockDateFormat =
            entries.firstOrNull { it.name == raw } ?: DAY_MONTH_NUM
    }
}

enum class LockCornerShortcut(val displayName: String) {
    FLASHLIGHT("Flashlight"),
    CAMERA("Camera"),
    PHONE("Phone"),
    SETTINGS("Settings"),
    NONE("None");

    companion object {
        fun fromName(raw: String?): LockCornerShortcut =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class AodClockStyle(val displayName: String) {
    MINIMAL_CLOCK("Minimal Clock"),
    BATTERY_RING("Battery Ring"),
    HORIZON_EDGE("Edge Horizon"),
    ANALOG_AMBIENT("Ambient Analog"),
    DUAL_TIME("Dual Metric"),
    MONOGRAM_BADGE("Monogram Badge"),
    PHOTO_DIM("Dimmed Photo");

    companion object {
        fun fromName(raw: String?): AodClockStyle =
            entries.firstOrNull { it.name == raw } ?: MINIMAL_CLOCK
    }
}

enum class AodWallpaperShape(val displayName: String) {
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded"),
    SQUIRCLE("Squircle"),
    ARCH("Arch");

    companion object {
        fun fromName(raw: String?): AodWallpaperShape =
            entries.firstOrNull { it.name == raw } ?: CIRCLE
    }
}

enum class GrammaticalGenderPref(val displayName: String, val apiValue: Int) {
    NOT_SPECIFIED("System Default", 0),
    NEUTER("Neutral", 1),
    FEMININE("Feminine", 2),
    MASCULINE("Masculine", 3);

    companion object {
        fun fromName(raw: String?): GrammaticalGenderPref =
            entries.firstOrNull { it.name == raw } ?: NOT_SPECIFIED
    }
}

enum class AppLanguage(
    val englishName: String,
    val nativeName: String,
    val languageTag: String
) {
    SYSTEM("System Default", "System", ""),
    ENGLISH("English", "English", "en"),
    CHINESE_MANDARIN("Mandarin (Simplified)", "简体中文 · 普通话", "zh-CN"),
    CHINESE_TRADITIONAL("Chinese (Traditional)", "繁體中文", "zh-TW"),
    CANTONESE("Cantonese", "粵語 · 廣東話", "zh-HK"),
    JAPANESE("Japanese", "日本語", "ja"),
    KOREAN("Korean", "한국어", "ko"),
    SPANISH("Spanish", "Español", "es"),
    FRENCH("French", "Français", "fr"),
    GERMAN("German", "Deutsch", "de"),
    FILIPINO("Filipino", "Filipino", "fil");

    fun toLocale(systemFallback: Locale = Locale.getDefault()): Locale = when (this) {
        SYSTEM -> systemFallback
        ENGLISH -> Locale.ENGLISH
        CHINESE_MANDARIN -> Locale.SIMPLIFIED_CHINESE
        CHINESE_TRADITIONAL -> Locale.TRADITIONAL_CHINESE
        CANTONESE -> Locale("zh", "HK")
        JAPANESE -> Locale.JAPANESE
        KOREAN -> Locale.KOREAN
        SPANISH -> Locale("es")
        FRENCH -> Locale.FRENCH
        GERMAN -> Locale.GERMAN
        FILIPINO -> Locale("fil")
    }

    companion object {
        fun fromName(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class SuperWallpaperCategory(val displayName: String) {
    GENERAL("Standard"),
    MOUNTAIN_NATURE("Mountains & Nature"),
    COSMOS_PLANETS("Space & Planets"),
    GEOMETRY_CYBER("Crystal & Silk")
}

enum class SuperWallpaperPreset(
    val displayName: String,
    val subtitle: String,
    val category: SuperWallpaperCategory,
    val swatchColorHex: Long
) {
    NONE(
        "Normal Wallpaper",
        "Fast static wallpaper with zero 3D lag",
        SuperWallpaperCategory.GENERAL,
        0xFF3E4A59L
    ),
    SNOW_MOUNTAIN(
        "Snow Mountain",
        "Mount Siguniang 3D fly-through (AOD · Lock · Home)",
        SuperWallpaperCategory.MOUNTAIN_NATURE,
        0xFF7CA7E0L
    ),
    GLACIER_FJORD(
        "Arctic Aurora",
        "3D glacier peaks, fjord reflections & live Aurora",
        SuperWallpaperCategory.MOUNTAIN_NATURE,
        0xFF2CE5A7L
    ),
    RED_CANYON(
        "Red Canyon",
        "3D sandstone mesas & sunlit desert gorge",
        SuperWallpaperCategory.MOUNTAIN_NATURE,
        0xFFD96B3CL
    ),
    VOLCANIC_PEAK(
        "Obsidian Caldera",
        "Basalt volcano ridge & glowing lava fissures",
        SuperWallpaperCategory.MOUNTAIN_NATURE,
        0xFFFF5C28L
    ),
    OCEAN_ABYSS(
        "Deep Ocean",
        "Subsurface sun rays & bioluminescent reefs",
        SuperWallpaperCategory.MOUNTAIN_NATURE,
        0xFF14A4D8L
    ),
    CLOUDS(
        "Clouds",
        "Sunlit multi-layer stratosphere clouds (AOD · Lock · Home)",
        SuperWallpaperCategory.MOUNTAIN_NATURE,
        0xFF6DA8E8L
    ),
    MOON(
        "Moon",
        "Rotating 3D lunar sphere (AOD · Lock · Home)",
        SuperWallpaperCategory.COSMOS_PLANETS,
        0xFFB8C2D1L
    ),
    MARS(
        "Mars",
        "Red Planet canyons & 3D Martian craters (AOD · Lock · Home)",
        SuperWallpaperCategory.COSMOS_PLANETS,
        0xFFC75B38L
    ),
    EARTH(
        "Earth",
        "Live oceans, continents & swirling clouds (AOD · Lock · Home)",
        SuperWallpaperCategory.COSMOS_PLANETS,
        0xFF2B82E6L
    ),
    SATURN(
        "Saturn",
        "3D icy rings & Home asteroids (AOD · Lock · Home)",
        SuperWallpaperCategory.COSMOS_PLANETS,
        0xFFD9B87AL
    ),
    JUPITER(
        "Jupiter",
        "3D banded gas giant & swirling Great Red Spot",
        SuperWallpaperCategory.COSMOS_PLANETS,
        0xFFD98B5FL
    ),
    NEPTUNE(
        "Neptune",
        "Cobalt ice giant & supersonic methane cirrus",
        SuperWallpaperCategory.COSMOS_PLANETS,
        0xFF2D6BF6L
    ),
    BLACK_HOLE(
        "Gargantua",
        "3D gravitational lensing, photon ring & accretion disk",
        SuperWallpaperCategory.COSMOS_PLANETS,
        0xFFFFAA44L
    ),
    SOLAR_ECLIPSE(
        "Solar Eclipse",
        "Total lunar occultation, diamond flare & corona",
        SuperWallpaperCategory.COSMOS_PLANETS,
        0xFFFFCF70L
    ),
    NEBULA_CORE(
        "Orion Nebula",
        "Volumetric cosmic dust clouds & bright star cluster",
        SuperWallpaperCategory.COSMOS_PLANETS,
        0xFFC854FFL
    ),
    GEOMETRY_PRISM(
        "Crystal Geometry",
        "3D faceted floating crystal shards & specular light",
        SuperWallpaperCategory.GEOMETRY_CYBER,
        0xFF56E4FFL
    ),
    LIQUID_SILK(
        "HyperOS Silk",
        "Iridescent 3D liquid satin ribbon waves",
        SuperWallpaperCategory.GEOMETRY_CYBER,
        0xFF7B68FFL
    ),
    CYBER_CITY(
        "Neon Horizon",
        "3D synthwave grid, chrome sun & neon skyline",
        SuperWallpaperCategory.GEOMETRY_CYBER,
        0xFFFF3D9AL
    );

    val isProceduralPlanet: Boolean
        get() = category == SuperWallpaperCategory.COSMOS_PLANETS || this == CLOUDS

    val isSuperScene: Boolean
        get() = this != NONE

    companion object {
        fun fromName(raw: String?): SuperWallpaperPreset =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class SuperWallpaperTimeMood(val displayName: String) {
    CRISP_DAY("Crisp Alpine"),
    DAWN("Alpenglow Dawn"),
    NIGHT("Starlit Night"),
    AUTO("Auto Time");

    companion object {
        fun fromName(raw: String?): SuperWallpaperTimeMood =
            entries.firstOrNull { it.name == raw } ?: CRISP_DAY
    }
}

enum class MoonQualityMode(
    val displayName: String,
    val subtitle: String,
    val shaderLevel: Float
) {
    LOW("Low · Fast", "2× zoom-adaptive 3D detail · silky speed", 0f),
    MEDIUM("Medium", "3× zoom-adaptive 3D relief · balanced", 1f),
    HIGH("High · Ultra 3D", "Full 5× 3D clouds, craters, lighting & debris", 2f);

    companion object {
        fun fromName(raw: String?): MoonQualityMode =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class HomeUnlockAnimationStyle(val displayName: String) {
    WATERFALL_CASCADE("Waterfall"),
    FLY_ZOOM("Fly Zoom"),
    RADIAL_BURST("Radial Burst"),
    NONE("Off");

    companion object {
        fun fromName(raw: String?): HomeUnlockAnimationStyle =
            entries.firstOrNull { it.name == raw } ?: WATERFALL_CASCADE
    }
}

@Immutable
data class CustomizationConfig(
    // System Theme, Colors & Fonts
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: ThemeAccentPalette = ThemeAccentPalette.DYNAMIC_YOU,
    val appFont: AppFontOption = AppFontOption.GOOGLE_SANS,
    val fontScale: Float = 1.0f,
    val fontWeightBias: Int = 0, // 0 = Normal, 1 = Medium, 2 = Bold
    val grammaticalGender: GrammaticalGenderPref = GrammaticalGenderPref.NOT_SPECIFIED,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,

    // Home, Icons, Dock, Drawer, Widgets & Folders
    val iconShapeMask: IconShapeMask = IconShapeMask.MATCH_PACK,
    val iconCornerRadiusPercent: Float = 24f,
    val iconLabelSizeSp: Float = 11.5f,
    val selectedIconPackPackage: String = "",
    val appBackgroundEnabled: Boolean = true,
    val appBackgroundOpacity: Float = 1.0f,
    val homePageTransition: HomePageTransition = HomePageTransition.STANDARD,
    val infiniteHomeScroll: Boolean = false,
    val homeScreenPaddingHorizontalDp: Float = 0f,
    val homeScreenPaddingVerticalDp: Float = 0f,
    val homeGridPaddingHorizontalDp: Float = 12f,
    val homeGridPaddingVerticalDp: Float = 4f,
    val homeGridVerticalOffsetDp: Float = 0f,
    val homeDockLinkPadding: Boolean = true,
    val dockStyle: DockStyle = DockStyle.FROSTED_PILL,
    val dockCornerDp: Float = 26f,
    val dockOpacity: Float = 0.24f,
    val dockPaddingHorizontalDp: Float = 12f,
    val dockPaddingVerticalDp: Float = 8f,
    val dockVerticalOffsetDp: Float = 0f,
    val drawerStyle: DrawerStyle = DrawerStyle.GRID,
    val drawerOpacity: Float = 0.96f,
    val widgetCornerDp: Float = 16f,
    val widgetBackdropAlpha: Float = 0.0f,
    val folderGridCols: Int = 3,
    val folderCoverStyle: FolderCoverStyle = FolderCoverStyle.MINI_GRID,
    val folderOpenStyle: FolderOpenStyle = FolderOpenStyle.POPUP_CARD,
    val folderCornerDp: Float = 24f,

    // Lock Screen & AOD Studio
    val lockClockStyle: LockClockStyle = LockClockStyle.LUNAR_MINIMAL,
    val lockClockFont: AppFontOption = AppFontOption.OUTFIT,
    val lockClockColorHex: Long = 0xFFFFFFFFL,
    val lockClockSizeScale: Float = 1.0f,
    val lockClockWidthScale: Float = 1.0f,
    val lockClockHeightScale: Float = 1.0f,
    val lockClockWeight: Int = 200, // 100..900
    val lockClockOpacity: Float = 0.92f, // 0.15..1.0
    val lockClockBlurDp: Float = 0f, // 0..20
    val lockClockTimeZoneId: String = "", // "" = system default, or "GMT+8", "GMT-8", "Asia/Manila", etc.
    val lockShowTimeZoneLabel: Boolean = false,
    val lockUseSystemWallpaper: Boolean = true,
    val lockDateFormat: LockDateFormat = LockDateFormat.DAY_MONTH_NUM,
    val lockWallpaperDepth: Boolean = true,
    val lockCustomPhotoUri: String = "",
    val lockWallpaperTintHex: Long = 0xFF1A5A78L,
    val lockWallpaperTintAlpha: Float = 0f,
    val lockWidgetsEnabled: Boolean = true,
    val lockShowWeatherRingWidget: Boolean = true,
    val lockFocusLabel: String = "",
    val lockPersonalNote: String = "",
    val lockLeftShortcut: LockCornerShortcut = LockCornerShortcut.FLASHLIGHT,
    val lockRightShortcut: LockCornerShortcut = LockCornerShortcut.CAMERA,
    val lockLeftShortcutSizeDp: Float = 48f,
    val lockRightShortcutSizeDp: Float = 48f,
    val aodEnabled: Boolean = true,
    val aodStyle: AodClockStyle = AodClockStyle.MINIMAL_CLOCK,
    val aodBrightness: Float = 0.04f,
    val aodClockOpacity: Float = 0.85f,
    val aodShowNotificationDots: Boolean = true,
    val aodShowFingerprintIcon: Boolean = true,
    val aodAccentColorHex: Long = 0xFF56F0FFL,
    val aodPortalSizeFraction: Float = 0.39f,
    val aodWallpaperShrink: Boolean = true,
    val aodWallpaperShape: AodWallpaperShape = AodWallpaperShape.CIRCLE,
    val aodShiftBurnIn: Boolean = true,
    val aodMonogramText: String = "CRYSTAL",
    val fingerprintIconPreset: FingerprintIconPreset = FingerprintIconPreset.ORIGINAL,
    val fingerprintAnimStyle: FingerprintAnimStyle = FingerprintAnimStyle.AURORA_WAVE,
    val fingerprintCustomImagePath: String = "",
    val fingerprintCustomText: String = "",
    val fingerprintCustomGlyph: String = "印",
    val lockPasswordEnabled: Boolean = false,
    val lockPasswordHash: String = "",
    val lockPasswordIsNumeric: Boolean = true,
    val lockPasswordLength: Int = 4,
    val screenCornerDp: Float = 28f,
    val doubleTapOpensBuiltInAod: Boolean = true,
    val realScreenOffAutoAod: Boolean = true,
    val powerButtonLockScreen: Boolean = true,
    val autoAodOnPowerButtonOff: Boolean = false,
    val activeLockProfileId: String = "active",
    val lockProfilesJson: String = "",

    // Default to Normal Wallpaper for smooth zero-lag performance (Super Wallpapers optional)
    val superWallpaper: SuperWallpaperPreset = SuperWallpaperPreset.NONE,
    val superWallpaperTimeMood: SuperWallpaperTimeMood = SuperWallpaperTimeMood.CRISP_DAY,
    val superWallpaperNoBlur: Boolean = true,
    val moonQualityMode: MoonQualityMode = MoonQualityMode.MEDIUM,
    val transparentSystemWallpaper: Boolean = false,

    // Home Screen Unlock Entrance Animation, Motion Blur & Custom Transition Speed
    val homeUnlockAnimation: HomeUnlockAnimationStyle = HomeUnlockAnimationStyle.WATERFALL_CASCADE,
    val homeUnlockMotionBlur: Boolean = true,
    val transitionSpeedScale: Float = 1.0f, // 0.25x (Slow Cinematic) .. 2.50x (Ultra Snappy)
    val liquidGlass: LiquidGlassConfig = LiquidGlassConfig.DEFAULT
) {
    fun scaledTransitionMs(baseMs: Int, minMs: Int = 80, maxMs: Int = 2600): Int =
        (baseMs / transitionSpeedScale.coerceIn(0.25f, 2.50f)).roundToInt().coerceIn(minMs, maxMs)

    fun resolvedEffectiveMask(
        detectedShape: com.example.data.system.IconPackShapeResult? = null
    ): IconShapeMask {
        return when (iconShapeMask) {
            IconShapeMask.MATCH_PACK -> {
                detectedShape?.category?.toIconShapeMask() ?: IconShapeMask.ROUNDED_SQUARE
            }
            else -> iconShapeMask
        }
    }

    fun resolvedTeardropCorner(
        detectedShape: com.example.data.system.IconPackShapeResult? = null
    ): com.example.data.system.TeardropCorner {
        return detectedShape?.teardropCorner ?: com.example.data.system.TeardropCorner.BOTTOM_END
    }

    fun resolvedIconShape(
        detectedShape: com.example.data.system.IconPackShapeResult? = null
    ): Shape? {
        val effective = resolvedEffectiveMask(detectedShape)
        return effective.toShape(
            customCornerPercent = iconCornerRadiusPercent,
            teardropCorner = resolvedTeardropCorner(detectedShape)
        )
    }

    fun resolvedIconCornerPercent(
        detectedShape: com.example.data.system.IconPackShapeResult? = null
    ): Int? {
        val effective = resolvedEffectiveMask(detectedShape)
        return when (effective) {
            IconShapeMask.MATCH_PACK, IconShapeMask.SYSTEM -> null
            IconShapeMask.SQUARE -> 6
            IconShapeMask.CIRCLE -> 50
            IconShapeMask.SQUIRCLE -> 30
            IconShapeMask.ROUNDED_SQUARE -> 18
            IconShapeMask.TEARDROP, IconShapeMask.PEBBLE -> 34
            IconShapeMask.CUSTOM -> iconCornerRadiusPercent.roundToInt().coerceIn(0, 50)
        }
    }
    fun toJsonString(): String {
        return JSONObject().apply {
            put("themeMode", themeMode.name)
            put("accentPalette", accentPalette.name)
            put("appFont", appFont.name)
            put("fontScale", fontScale.toDouble())
            put("fontWeightBias", fontWeightBias)
            put("grammaticalGender", grammaticalGender.name)
            put("appLanguage", appLanguage.name)
            put("iconShapeMask", iconShapeMask.name)
            put("iconCornerRadiusPercent", iconCornerRadiusPercent.toDouble())
            put("iconLabelSizeSp", iconLabelSizeSp.toDouble())
            put("selectedIconPackPackage", selectedIconPackPackage)
            put("appBackgroundEnabled", appBackgroundEnabled)
            put("appBackgroundOpacity", appBackgroundOpacity.toDouble())
            put("homePageTransition", homePageTransition.name)
            put("infiniteHomeScroll", infiniteHomeScroll)
            put("homeScreenPaddingHorizontalDp", homeScreenPaddingHorizontalDp.toDouble())
            put("homeScreenPaddingVerticalDp", homeScreenPaddingVerticalDp.toDouble())
            put("homeGridPaddingHorizontalDp", homeGridPaddingHorizontalDp.toDouble())
            put("homeGridPaddingVerticalDp", homeGridPaddingVerticalDp.toDouble())
            put("homeGridVerticalOffsetDp", homeGridVerticalOffsetDp.toDouble())
            put("homeDockLinkPadding", homeDockLinkPadding)
            put("dockStyle", dockStyle.name)
            put("dockCornerDp", dockCornerDp.toDouble())
            put("dockOpacity", dockOpacity.toDouble())
            put("dockPaddingHorizontalDp", dockPaddingHorizontalDp.toDouble())
            put("dockPaddingVerticalDp", dockPaddingVerticalDp.toDouble())
            put("dockVerticalOffsetDp", dockVerticalOffsetDp.toDouble())
            put("drawerStyle", drawerStyle.name)
            put("drawerOpacity", drawerOpacity.toDouble())
            put("widgetCornerDp", widgetCornerDp.toDouble())
            put("widgetBackdropAlpha", widgetBackdropAlpha.toDouble())
            put("folderGridCols", folderGridCols)
            put("folderCoverStyle", folderCoverStyle.name)
            put("folderOpenStyle", folderOpenStyle.name)
            put("folderCornerDp", folderCornerDp.toDouble())
            put("lockClockStyle", lockClockStyle.name)
            put("lockClockFont", lockClockFont.name)
            put("lockClockColorHex", lockClockColorHex)
            put("lockClockSizeScale", lockClockSizeScale.toDouble())
            put("lockClockWidthScale", lockClockWidthScale.toDouble())
            put("lockClockHeightScale", lockClockHeightScale.toDouble())
            put("lockClockWeight", lockClockWeight)
            put("lockClockOpacity", lockClockOpacity.toDouble())
            put("lockClockBlurDp", lockClockBlurDp.toDouble())
            put("lockClockTimeZoneId", lockClockTimeZoneId)
            put("lockShowTimeZoneLabel", lockShowTimeZoneLabel)
            put("lockUseSystemWallpaper", lockUseSystemWallpaper)
            put("lockDateFormat", lockDateFormat.name)
            put("lockWallpaperDepth", lockWallpaperDepth)
            put("lockWallpaperTintHex", lockWallpaperTintHex)
            put("lockWallpaperTintAlpha", lockWallpaperTintAlpha.toDouble())
            put("lockWidgetsEnabled", lockWidgetsEnabled)
            put("lockShowWeatherRingWidget", lockShowWeatherRingWidget)
            put("lockFocusLabel", lockFocusLabel)
            put("lockPersonalNote", lockPersonalNote)
            put("lockLeftShortcut", lockLeftShortcut.name)
            put("lockRightShortcut", lockRightShortcut.name)
            put("lockLeftShortcutSizeDp", lockLeftShortcutSizeDp.toDouble())
            put("lockRightShortcutSizeDp", lockRightShortcutSizeDp.toDouble())
            put("aodEnabled", aodEnabled)
            put("aodStyle", aodStyle.name)
            put("aodBrightness", aodBrightness.toDouble())
            put("aodClockOpacity", aodClockOpacity.toDouble())
            put("aodShowNotificationDots", aodShowNotificationDots)
            put("aodShowFingerprintIcon", aodShowFingerprintIcon)
            put("aodAccentColorHex", aodAccentColorHex)
            put("aodPortalSizeFraction", aodPortalSizeFraction.toDouble())
            put("aodWallpaperShrink", aodWallpaperShrink)
            put("aodWallpaperShape", aodWallpaperShape.name)
            put("aodShiftBurnIn", aodShiftBurnIn)
            put("aodMonogramText", aodMonogramText)
            put("fingerprintIconPreset", fingerprintIconPreset.name)
            put("fingerprintAnimStyle", fingerprintAnimStyle.name)
            put("fingerprintCustomText", fingerprintCustomText)
            put("fingerprintCustomGlyph", fingerprintCustomGlyph)
            put("screenCornerDp", screenCornerDp.toDouble())
            put("doubleTapOpensBuiltInAod", doubleTapOpensBuiltInAod)
            put("realScreenOffAutoAod", realScreenOffAutoAod)
            put("powerButtonLockScreen", powerButtonLockScreen)
            put("autoAodOnPowerButtonOff", autoAodOnPowerButtonOff)
            put("activeLockProfileId", activeLockProfileId)
            put("lockProfilesJson", lockProfilesJson)
            put("superWallpaper", superWallpaper.name)
            put("superWallpaperTimeMood", superWallpaperTimeMood.name)
            put("superWallpaperNoBlur", superWallpaperNoBlur)
            put("moonQualityMode", moonQualityMode.name)
            put("transparentSystemWallpaper", transparentSystemWallpaper)
            put("homeUnlockAnimation", homeUnlockAnimation.name)
            put("homeUnlockMotionBlur", homeUnlockMotionBlur)
            put("transitionSpeedScale", transitionSpeedScale.toDouble())
            put("liquidGlass", liquidGlass.toJsonObject())
        }.toString()
    }

    companion object {
        val DEFAULT = CustomizationConfig()

        fun fromJsonString(
            raw: String,
            preservePhotoUri: String = "",
            preserveFingerprintPath: String = ""
        ): CustomizationConfig? {
            return try {
                val obj = JSONObject(raw.trim())
                CustomizationConfig(
                    themeMode = ThemeMode.fromName(obj.optString("themeMode")),
                    accentPalette = ThemeAccentPalette.fromName(obj.optString("accentPalette")),
                    appFont = AppFontOption.fromName(obj.optString("appFont")),
                    fontScale = obj.optDouble("fontScale", 1.0).toFloat().coerceIn(0.85f, 1.25f),
                    fontWeightBias = obj.optInt("fontWeightBias", 0).coerceIn(0, 2),
                    grammaticalGender = GrammaticalGenderPref.fromName(obj.optString("grammaticalGender")),
                    appLanguage = AppLanguage.fromName(obj.optString("appLanguage")),
                    iconShapeMask = IconShapeMask.fromName(obj.optString("iconShapeMask")),
                    iconCornerRadiusPercent = obj.optDouble("iconCornerRadiusPercent", 24.0).toFloat().coerceIn(0f, 50f),
                    iconLabelSizeSp = obj.optDouble("iconLabelSizeSp", 11.5).toFloat().coerceIn(8f, 18f),
                    selectedIconPackPackage = obj.optString("selectedIconPackPackage", ""),
                    appBackgroundEnabled = obj.optBoolean("appBackgroundEnabled", true),
                    appBackgroundOpacity = obj.optDouble("appBackgroundOpacity", 1.0).toFloat().coerceIn(0.20f, 1.0f),
                    homePageTransition = HomePageTransition.fromName(obj.optString("homePageTransition")),
                    infiniteHomeScroll = obj.optBoolean("infiniteHomeScroll", false),
                    homeScreenPaddingHorizontalDp = obj.optDouble("homeScreenPaddingHorizontalDp", 0.0).toFloat().coerceIn(0f, 48f),
                    homeScreenPaddingVerticalDp = obj.optDouble("homeScreenPaddingVerticalDp", 0.0).toFloat().coerceIn(0f, 64f),
                    homeGridPaddingHorizontalDp = obj.optDouble("homeGridPaddingHorizontalDp", 12.0).toFloat().coerceIn(0f, 48f),
                    homeGridPaddingVerticalDp = obj.optDouble("homeGridPaddingVerticalDp", 4.0).toFloat().coerceIn(0f, 36f),
                    homeGridVerticalOffsetDp = obj.optDouble("homeGridVerticalOffsetDp", 0.0).toFloat().coerceIn(-120f, 120f),
                    homeDockLinkPadding = obj.optBoolean("homeDockLinkPadding", true),
                    dockStyle = DockStyle.fromName(obj.optString("dockStyle")),
                    dockCornerDp = obj.optDouble("dockCornerDp", 26.0).toFloat().coerceIn(0f, 36f),
                    dockOpacity = obj.optDouble("dockOpacity", 0.24).toFloat().coerceIn(0f, 0.95f),
                    dockPaddingHorizontalDp = obj.optDouble("dockPaddingHorizontalDp", 12.0).toFloat().coerceIn(0f, 48f),
                    dockPaddingVerticalDp = obj.optDouble("dockPaddingVerticalDp", 8.0).toFloat().coerceIn(0f, 28f),
                    dockVerticalOffsetDp = obj.optDouble("dockVerticalOffsetDp", 0.0).toFloat().coerceIn(-120f, 120f),
                    drawerStyle = DrawerStyle.fromName(obj.optString("drawerStyle")),
                    drawerOpacity = obj.optDouble("drawerOpacity", 0.96).toFloat().coerceIn(0.60f, 1.0f),
                    widgetCornerDp = obj.optDouble("widgetCornerDp", 16.0).toFloat().coerceIn(0f, 32f),
                    widgetBackdropAlpha = obj.optDouble("widgetBackdropAlpha", 0.0).toFloat().coerceIn(0f, 0.65f),
                    folderGridCols = obj.optInt("folderGridCols", 3).coerceIn(2, 4),
                    folderCoverStyle = FolderCoverStyle.fromName(obj.optString("folderCoverStyle")),
                    folderOpenStyle = FolderOpenStyle.fromName(obj.optString("folderOpenStyle")),
                    folderCornerDp = obj.optDouble("folderCornerDp", 24.0).toFloat().coerceIn(8f, 32f),
                    lockClockStyle = LockClockStyle.fromName(obj.optString("lockClockStyle")),
                    lockClockFont = AppFontOption.fromName(obj.optString("lockClockFont")),
                    lockClockColorHex = obj.optLong("lockClockColorHex", 0xFFFFFFFFL),
                    lockClockSizeScale = obj.optDouble("lockClockSizeScale", 1.0).toFloat().coerceIn(0.65f, 1.60f),
                    lockClockWidthScale = obj.optDouble("lockClockWidthScale", 1.0).toFloat().coerceIn(0.55f, 1.65f),
                    lockClockHeightScale = obj.optDouble("lockClockHeightScale", 1.0).toFloat().coerceIn(0.70f, 2.50f),
                    lockClockWeight = obj.optInt("lockClockWeight", 200).coerceIn(100, 900),
                    lockClockOpacity = obj.optDouble("lockClockOpacity", 0.92).toFloat().coerceIn(0.15f, 1.0f),
                    lockClockBlurDp = obj.optDouble("lockClockBlurDp", 0.0).toFloat().coerceIn(0f, 20f),
                    lockClockTimeZoneId = obj.optString("lockClockTimeZoneId", "").take(48),
                    lockShowTimeZoneLabel = obj.optBoolean("lockShowTimeZoneLabel", false),
                    lockUseSystemWallpaper = obj.optBoolean("lockUseSystemWallpaper", true),
                    lockDateFormat = LockDateFormat.fromName(obj.optString("lockDateFormat")),
                    lockWallpaperDepth = obj.optBoolean("lockWallpaperDepth", true),
                    lockCustomPhotoUri = preservePhotoUri,
                    lockWallpaperTintHex = obj.optLong("lockWallpaperTintHex", 0xFF1A5A78L),
                    lockWallpaperTintAlpha = obj.optDouble("lockWallpaperTintAlpha", 0.0).toFloat().coerceIn(0f, 0.72f),
                    lockWidgetsEnabled = obj.optBoolean("lockWidgetsEnabled", true),
                    lockShowWeatherRingWidget = obj.optBoolean("lockShowWeatherRingWidget", true),
                    lockFocusLabel = obj.optString("lockFocusLabel", "").take(18),
                    lockPersonalNote = obj.optString("lockPersonalNote", "").take(64),
                    lockLeftShortcut = LockCornerShortcut.fromName(obj.optString("lockLeftShortcut")),
                    lockRightShortcut = LockCornerShortcut.fromName(obj.optString("lockRightShortcut")),
                    lockLeftShortcutSizeDp = obj.optDouble("lockLeftShortcutSizeDp", 48.0).toFloat().coerceIn(36f, 76f),
                    lockRightShortcutSizeDp = obj.optDouble("lockRightShortcutSizeDp", 48.0).toFloat().coerceIn(36f, 76f),
                    aodEnabled = obj.optBoolean("aodEnabled", true),
                    aodStyle = AodClockStyle.fromName(obj.optString("aodStyle")),
                    aodBrightness = obj.optDouble("aodBrightness", 0.04).toFloat().coerceIn(0.01f, 0.45f),
                    aodClockOpacity = obj.optDouble("aodClockOpacity", 0.85).toFloat().coerceIn(0.35f, 1.0f),
                    aodShowNotificationDots = obj.optBoolean("aodShowNotificationDots", true),
                    aodShowFingerprintIcon = obj.optBoolean("aodShowFingerprintIcon", true),
                    aodAccentColorHex = obj.optLong("aodAccentColorHex", 0xFF56F0FFL),
                    aodPortalSizeFraction = obj.optDouble("aodPortalSizeFraction", 0.39).toFloat().coerceIn(0.26f, 0.54f),
                    aodWallpaperShrink = obj.optBoolean("aodWallpaperShrink", true),
                    aodWallpaperShape = AodWallpaperShape.fromName(obj.optString("aodWallpaperShape")),
                    aodShiftBurnIn = obj.optBoolean("aodShiftBurnIn", true),
                    aodMonogramText = obj.optString("aodMonogramText", "CRYSTAL").take(12),
                    fingerprintIconPreset = FingerprintIconPreset.fromName(obj.optString("fingerprintIconPreset")),
                    fingerprintAnimStyle = FingerprintAnimStyle.fromName(obj.optString("fingerprintAnimStyle")),
                    fingerprintCustomImagePath = preserveFingerprintPath,
                    fingerprintCustomText = obj.optString("fingerprintCustomText", "").take(28),
                    fingerprintCustomGlyph = obj.optString("fingerprintCustomGlyph", "印").take(4).ifBlank { "印" },
                    screenCornerDp = obj.optDouble("screenCornerDp", 28.0).toFloat().coerceIn(0f, 44f),
                    doubleTapOpensBuiltInAod = obj.optBoolean("doubleTapOpensBuiltInAod", true),
                    realScreenOffAutoAod = obj.optBoolean("realScreenOffAutoAod", true),
                    powerButtonLockScreen = obj.optBoolean("powerButtonLockScreen", true),
                    autoAodOnPowerButtonOff = obj.optBoolean("autoAodOnPowerButtonOff", false),
                    activeLockProfileId = obj.optString("activeLockProfileId", "active"),
                    lockProfilesJson = obj.optString("lockProfilesJson", ""),
                    superWallpaper = SuperWallpaperPreset.fromName(obj.optString("superWallpaper", SuperWallpaperPreset.NONE.name)),
                    superWallpaperTimeMood = SuperWallpaperTimeMood.fromName(obj.optString("superWallpaperTimeMood", SuperWallpaperTimeMood.CRISP_DAY.name)),
                    superWallpaperNoBlur = obj.optBoolean("superWallpaperNoBlur", true),
                    moonQualityMode = MoonQualityMode.fromName(obj.optString("moonQualityMode", MoonQualityMode.MEDIUM.name)),
                    transparentSystemWallpaper = obj.optBoolean("transparentSystemWallpaper", false),
                    homeUnlockAnimation = HomeUnlockAnimationStyle.fromName(obj.optString("homeUnlockAnimation", HomeUnlockAnimationStyle.WATERFALL_CASCADE.name)),
                    homeUnlockMotionBlur = obj.optBoolean("homeUnlockMotionBlur", true),
                    transitionSpeedScale = obj.optDouble("transitionSpeedScale", 1.0).toFloat().coerceIn(0.25f, 2.50f),
                    liquidGlass = LiquidGlassConfig.fromJsonObject(obj.optJSONObject("liquidGlass"))
                )
            } catch (_: Throwable) {
                null
            }
        }
    }
}

@Immutable
data class LockCardProfile(
    val id: String,
    val title: String,
    val lockClockStyle: LockClockStyle = LockClockStyle.STENCIL_POSTER,
    val lockClockFont: AppFontOption = AppFontOption.OUTFIT,
    val lockClockColorHex: Long = 0xFFD9F2FFL,
    val lockClockSizeScale: Float = 1.0f,
    val lockClockWidthScale: Float = 0.96f,
    val lockClockHeightScale: Float = 1.15f,
    val lockClockWeight: Int = 700,
    val lockClockOpacity: Float = 0.92f,
    val lockClockBlurDp: Float = 0f,
    val lockDateFormat: LockDateFormat = LockDateFormat.DAY_MONTH_NUM,
    val superWallpaper: SuperWallpaperPreset = SuperWallpaperPreset.SNOW_MOUNTAIN,
    val superWallpaperTimeMood: SuperWallpaperTimeMood = SuperWallpaperTimeMood.CRISP_DAY,
    val moonQualityMode: MoonQualityMode = MoonQualityMode.MEDIUM,
    val lockUseSystemWallpaper: Boolean = false,
    val lockWallpaperDepth: Boolean = true,
    val lockCustomPhotoUri: String = "",
    val lockWallpaperTintHex: Long = 0xFF1A5A78L,
    val lockWallpaperTintAlpha: Float = 0.42f,
    val lockWidgetsEnabled: Boolean = true,
    val lockShowWeatherRingWidget: Boolean = true,
    val lockFocusLabel: String = "Focus",
    val lockPersonalNote: String = "",
    val lockLeftShortcut: LockCornerShortcut = LockCornerShortcut.FLASHLIGHT,
    val lockRightShortcut: LockCornerShortcut = LockCornerShortcut.CAMERA,
    val aodWallpaperShrink: Boolean = true,
    val aodStyle: AodClockStyle = AodClockStyle.HORIZON_EDGE,
    val aodWallpaperShape: AodWallpaperShape = AodWallpaperShape.SQUIRCLE,
    val aodAccentColorHex: Long = 0xFF56F0FFL
) {
    fun applyTo(base: CustomizationConfig): CustomizationConfig = base.copy(
        activeLockProfileId = id,
        lockClockStyle = lockClockStyle,
        lockClockFont = lockClockFont,
        lockClockColorHex = lockClockColorHex,
        lockClockSizeScale = lockClockSizeScale,
        lockClockWidthScale = lockClockWidthScale,
        lockClockHeightScale = lockClockHeightScale,
        lockClockWeight = lockClockWeight,
        lockClockOpacity = lockClockOpacity,
        lockClockBlurDp = lockClockBlurDp,
        lockDateFormat = lockDateFormat,
        superWallpaper = superWallpaper,
        superWallpaperTimeMood = superWallpaperTimeMood,
        moonQualityMode = moonQualityMode,
        lockUseSystemWallpaper = lockUseSystemWallpaper,
        lockWallpaperDepth = lockWallpaperDepth,
        lockCustomPhotoUri = lockCustomPhotoUri,
        lockWallpaperTintHex = lockWallpaperTintHex,
        lockWallpaperTintAlpha = lockWallpaperTintAlpha,
        lockWidgetsEnabled = lockWidgetsEnabled,
        lockShowWeatherRingWidget = lockShowWeatherRingWidget,
        lockFocusLabel = lockFocusLabel,
        lockPersonalNote = lockPersonalNote,
        lockLeftShortcut = lockLeftShortcut,
        lockRightShortcut = lockRightShortcut,
        aodWallpaperShrink = aodWallpaperShrink,
        aodStyle = aodStyle,
        aodWallpaperShape = aodWallpaperShape,
        aodAccentColorHex = aodAccentColorHex
    )

    companion object {
        fun fromConfig(id: String, title: String, c: CustomizationConfig): LockCardProfile = LockCardProfile(
            id = id,
            title = title,
            lockClockStyle = c.lockClockStyle,
            lockClockFont = c.lockClockFont,
            lockClockColorHex = c.lockClockColorHex,
            lockClockSizeScale = c.lockClockSizeScale,
            lockClockWidthScale = c.lockClockWidthScale,
            lockClockHeightScale = c.lockClockHeightScale,
            lockClockWeight = c.lockClockWeight,
            lockClockOpacity = c.lockClockOpacity,
            lockClockBlurDp = c.lockClockBlurDp,
            lockDateFormat = c.lockDateFormat,
            superWallpaper = c.superWallpaper,
            superWallpaperTimeMood = c.superWallpaperTimeMood,
            moonQualityMode = c.moonQualityMode,
            lockUseSystemWallpaper = c.lockUseSystemWallpaper,
            lockWallpaperDepth = c.lockWallpaperDepth,
            lockCustomPhotoUri = c.lockCustomPhotoUri,
            lockWallpaperTintHex = c.lockWallpaperTintHex,
            lockWallpaperTintAlpha = c.lockWallpaperTintAlpha,
            lockWidgetsEnabled = c.lockWidgetsEnabled,
            lockShowWeatherRingWidget = c.lockShowWeatherRingWidget,
            lockFocusLabel = c.lockFocusLabel,
            lockPersonalNote = c.lockPersonalNote,
            lockLeftShortcut = c.lockLeftShortcut,
            lockRightShortcut = c.lockRightShortcut,
            aodWallpaperShrink = c.aodWallpaperShrink,
            aodStyle = c.aodStyle,
            aodWallpaperShape = c.aodWallpaperShape,
            aodAccentColorHex = c.aodAccentColorHex
        )

        fun defaultPresets(current: CustomizationConfig): List<LockCardProfile> = listOf(
            fromConfig("lunar", "LUNAR ORBIT", current.copy(
                superWallpaper = SuperWallpaperPreset.MOON,
                superWallpaperTimeMood = SuperWallpaperTimeMood.CRISP_DAY,
                lockCustomPhotoUri = "",
                lockUseSystemWallpaper = false,
                lockClockStyle = LockClockStyle.LUNAR_MINIMAL,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFFFFFFFL,
                lockClockWidthScale = 1.0f,
                lockClockHeightScale = 1.0f,
                lockClockWeight = 200,
                lockClockOpacity = 0.94f,
                lockWallpaperTintAlpha = 0f,
                lockFocusLabel = ""
            )),
            fromConfig("mars_red", "RED PLANET", current.copy(
                superWallpaper = SuperWallpaperPreset.MARS,
                superWallpaperTimeMood = SuperWallpaperTimeMood.CRISP_DAY,
                lockCustomPhotoUri = "",
                lockUseSystemWallpaper = false,
                lockClockStyle = LockClockStyle.LUNAR_MINIMAL,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFFFE4D6L,
                lockClockWidthScale = 1.0f,
                lockClockHeightScale = 1.0f,
                lockClockWeight = 250,
                lockClockOpacity = 0.94f,
                lockWallpaperTintAlpha = 0f,
                lockFocusLabel = ""
            )),
            fromConfig("earth_blue", "BLUE MARBLE", current.copy(
                superWallpaper = SuperWallpaperPreset.EARTH,
                superWallpaperTimeMood = SuperWallpaperTimeMood.CRISP_DAY,
                lockCustomPhotoUri = "",
                lockUseSystemWallpaper = false,
                lockClockStyle = LockClockStyle.TALL_GLASS,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFE6F4FFL,
                lockClockWidthScale = 0.96f,
                lockClockHeightScale = 1.30f,
                lockClockWeight = 300,
                lockClockOpacity = 0.88f,
                lockWallpaperTintAlpha = 0f,
                lockFocusLabel = ""
            )),
            fromConfig("saturn_rings", "SATURN RINGS", current.copy(
                superWallpaper = SuperWallpaperPreset.SATURN,
                superWallpaperTimeMood = SuperWallpaperTimeMood.NIGHT,
                lockCustomPhotoUri = "",
                lockUseSystemWallpaper = false,
                lockClockStyle = LockClockStyle.LUNAR_MINIMAL,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFE6F6EEL,
                lockClockWidthScale = 1.0f,
                lockClockHeightScale = 1.0f,
                lockClockWeight = 200,
                lockClockOpacity = 0.94f,
                lockWallpaperTintAlpha = 0f,
                lockFocusLabel = ""
            )),
            fromConfig("clouds_sky", "STRATOSPHERE", current.copy(
                superWallpaper = SuperWallpaperPreset.CLOUDS,
                superWallpaperTimeMood = SuperWallpaperTimeMood.DAWN,
                lockCustomPhotoUri = "",
                lockUseSystemWallpaper = false,
                lockClockStyle = LockClockStyle.TALL_GLASS,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFFFFFFFL,
                lockClockWidthScale = 0.95f,
                lockClockHeightScale = 1.40f,
                lockClockWeight = 300,
                lockClockOpacity = 0.86f,
                lockWallpaperTintAlpha = 0f,
                lockFocusLabel = ""
            )),
            fromConfig("ios_long", "iOS LONG CLOCK", current.copy(
                superWallpaper = SuperWallpaperPreset.SNOW_MOUNTAIN,
                superWallpaperTimeMood = SuperWallpaperTimeMood.CRISP_DAY,
                lockCustomPhotoUri = "",
                lockUseSystemWallpaper = false,
                lockClockStyle = LockClockStyle.IOS_LONG,
                lockClockFont = AppFontOption.ANTONIO,
                lockClockColorHex = 0xFFFFFFFFL,
                lockClockWidthScale = 1.0f,
                lockClockHeightScale = 1.0f,
                lockClockWeight = 700,
                lockClockOpacity = 0.96f,
                lockShowTimeZoneLabel = true,
                lockWallpaperTintAlpha = 0f,
                lockFocusLabel = ""
            )),
            fromConfig("alpine", "ALPINE PEAK", current.copy(
                superWallpaper = SuperWallpaperPreset.SNOW_MOUNTAIN,
                superWallpaperTimeMood = SuperWallpaperTimeMood.CRISP_DAY,
                lockCustomPhotoUri = "",
                lockUseSystemWallpaper = false,
                lockClockStyle = LockClockStyle.TALL_GLASS,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFFFFFFFL,
                lockClockWidthScale = 0.94f,
                lockClockHeightScale = 1.55f,
                lockClockWeight = 300,
                lockClockOpacity = 0.80f,
                lockWallpaperTintAlpha = 0f,
                lockFocusLabel = ""
            )),
            LockCardProfile(
                id = "photo_focus",
                title = "PHOTO",
                lockClockStyle = LockClockStyle.STENCIL_POSTER,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFD9F2FFL,
                lockClockSizeScale = 1.08f,
                lockClockWidthScale = 0.96f,
                lockClockHeightScale = 1.12f,
                lockClockWeight = 800,
                lockClockOpacity = 0.92f,
                lockDateFormat = LockDateFormat.FULL_WEEKDAY,
                superWallpaper = SuperWallpaperPreset.SNOW_MOUNTAIN,
                superWallpaperTimeMood = SuperWallpaperTimeMood.DAWN,
                lockUseSystemWallpaper = false,
                lockWallpaperTintHex = 0xFF1A5A78L,
                lockWallpaperTintAlpha = 0.44f,
                lockWidgetsEnabled = true,
                lockShowWeatherRingWidget = true,
                lockFocusLabel = "Focus",
                aodStyle = AodClockStyle.HORIZON_EDGE,
                aodWallpaperShape = AodWallpaperShape.SQUIRCLE,
                aodAccentColorHex = 0xFF56F0FFL
            ),
            LockCardProfile(
                id = "starlit_glass",
                title = "STARLIT NIGHT",
                lockClockStyle = LockClockStyle.NEON_OUTLINE,
                lockClockFont = AppFontOption.SPACE_GROTESK,
                lockClockColorHex = 0xFFCDE5F7L,
                lockClockSizeScale = 1.06f,
                lockClockWidthScale = 0.94f,
                lockClockHeightScale = 1.48f,
                lockClockWeight = 400,
                lockClockOpacity = 0.88f,
                superWallpaper = SuperWallpaperPreset.SNOW_MOUNTAIN,
                superWallpaperTimeMood = SuperWallpaperTimeMood.NIGHT,
                lockWallpaperTintAlpha = 0f,
                lockFocusLabel = "Sleep",
                aodStyle = AodClockStyle.BATTERY_RING,
                aodWallpaperShape = AodWallpaperShape.CIRCLE,
                aodAccentColorHex = 0xFF7B88FFL
            ),
            LockCardProfile(
                id = "editorial_system",
                title = "SYSTEM",
                lockClockStyle = LockClockStyle.EDITORIAL_SERIF,
                lockClockFont = AppFontOption.PLAYFAIR,
                lockClockColorHex = 0xFFF2DFCEL,
                lockClockSizeScale = 1.0f,
                lockClockWidthScale = 1.0f,
                lockClockHeightScale = 1.05f,
                lockClockWeight = 500,
                lockClockOpacity = 0.95f,
                superWallpaper = SuperWallpaperPreset.NONE,
                lockUseSystemWallpaper = true,
                lockWallpaperTintAlpha = 0.14f,
                lockWallpaperTintHex = 0xFF282018L,
                lockFocusLabel = "Minimal",
                aodStyle = AodClockStyle.ANALOG_AMBIENT,
                aodWallpaperShape = AodWallpaperShape.ARCH,
                aodAccentColorHex = 0xFFF2DFCEL
            ),
            fromConfig("gargantua_void", "GARGANTUA", current.copy(
                superWallpaper = SuperWallpaperPreset.BLACK_HOLE,
                superWallpaperTimeMood = SuperWallpaperTimeMood.NIGHT,
                lockCustomPhotoUri = "",
                lockUseSystemWallpaper = false,
                lockClockStyle = LockClockStyle.LUNAR_MINIMAL,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFFFE7C4L,
                lockClockWidthScale = 1.0f,
                lockClockHeightScale = 1.0f,
                lockClockWeight = 200,
                lockClockOpacity = 0.95f,
                lockWallpaperTintAlpha = 0f,
                lockFocusLabel = ""
            )),
            fromConfig("arctic_aurora", "AURORA", current.copy(
                superWallpaper = SuperWallpaperPreset.GLACIER_FJORD,
                superWallpaperTimeMood = SuperWallpaperTimeMood.NIGHT,
                lockCustomPhotoUri = "",
                lockUseSystemWallpaper = false,
                lockClockStyle = LockClockStyle.TALL_GLASS,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFD9FFF0L,
                lockClockWidthScale = 0.94f,
                lockClockHeightScale = 1.45f,
                lockClockWeight = 300,
                lockClockOpacity = 0.88f,
                lockWallpaperTintAlpha = 0f,
                lockFocusLabel = ""
            )),
            fromConfig("crystal_geom", "CRYSTAL", current.copy(
                superWallpaper = SuperWallpaperPreset.GEOMETRY_PRISM,
                superWallpaperTimeMood = SuperWallpaperTimeMood.CRISP_DAY,
                lockCustomPhotoUri = "",
                lockUseSystemWallpaper = false,
                lockClockStyle = LockClockStyle.NEON_OUTLINE,
                lockClockFont = AppFontOption.SPACE_GROTESK,
                lockClockColorHex = 0xFFCFF6FFL,
                lockClockWidthScale = 0.98f,
                lockClockHeightScale = 1.25f,
                lockClockWeight = 400,
                lockClockOpacity = 0.92f,
                lockWallpaperTintAlpha = 0f,
                lockFocusLabel = ""
            ))
        )

        fun decodeProfiles(rawJson: String): List<LockCardProfile> {
            if (rawJson.isBlank()) return emptyList()
            return try {
                val arr = org.json.JSONArray(rawJson)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            LockCardProfile(
                                id = o.optString("id", "custom_$i"),
                                title = o.optString("title", "CUSTOM"),
                                lockClockStyle = LockClockStyle.fromName(o.optString("lockClockStyle")),
                                lockClockFont = AppFontOption.fromName(o.optString("lockClockFont")),
                                lockClockColorHex = o.optLong("lockClockColorHex", 0xFFFFFFFFL),
                                lockClockSizeScale = o.optDouble("lockClockSizeScale", 1.0).toFloat(),
                                lockClockWidthScale = o.optDouble("lockClockWidthScale", 0.94).toFloat(),
                                lockClockHeightScale = o.optDouble("lockClockHeightScale", 1.55).toFloat(),
                                lockClockWeight = o.optInt("lockClockWeight", 400),
                                lockClockOpacity = o.optDouble("lockClockOpacity", 0.88).toFloat(),
                                lockClockBlurDp = o.optDouble("lockClockBlurDp", 0.0).toFloat(),
                                lockDateFormat = LockDateFormat.fromName(o.optString("lockDateFormat")),
                                superWallpaper = SuperWallpaperPreset.fromName(o.optString("superWallpaper")),
                                superWallpaperTimeMood = SuperWallpaperTimeMood.fromName(o.optString("superWallpaperTimeMood")),
                                moonQualityMode = MoonQualityMode.fromName(o.optString("moonQualityMode")),
                                lockUseSystemWallpaper = o.optBoolean("lockUseSystemWallpaper", false),
                                lockWallpaperDepth = o.optBoolean("lockWallpaperDepth", true),
                                lockCustomPhotoUri = o.optString("lockCustomPhotoUri", ""),
                                lockWallpaperTintHex = o.optLong("lockWallpaperTintHex", 0xFF1A5A78L),
                                lockWallpaperTintAlpha = o.optDouble("lockWallpaperTintAlpha", 0.0).toFloat(),
                                lockWidgetsEnabled = o.optBoolean("lockWidgetsEnabled", true),
                                lockShowWeatherRingWidget = o.optBoolean("lockShowWeatherRingWidget", true),
                                lockFocusLabel = o.optString("lockFocusLabel", ""),
                                lockPersonalNote = o.optString("lockPersonalNote", ""),
                                lockLeftShortcut = LockCornerShortcut.fromName(o.optString("lockLeftShortcut")),
                                lockRightShortcut = LockCornerShortcut.fromName(o.optString("lockRightShortcut")),
                                aodWallpaperShrink = o.optBoolean("aodWallpaperShrink", true),
                                aodStyle = AodClockStyle.fromName(o.optString("aodStyle")),
                                aodWallpaperShape = AodWallpaperShape.fromName(o.optString("aodWallpaperShape")),
                                aodAccentColorHex = o.optLong("aodAccentColorHex", 0xFF56F0FFL)
                            )
                        )
                    }
                }
            } catch (_: Throwable) {
                emptyList()
            }
        }

        fun encodeProfiles(profiles: List<LockCardProfile>): String {
            val arr = org.json.JSONArray()
            profiles.take(10).forEach { p ->
                arr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("title", p.title)
                        put("lockClockStyle", p.lockClockStyle.name)
                        put("lockClockFont", p.lockClockFont.name)
                        put("lockClockColorHex", p.lockClockColorHex)
                        put("lockClockSizeScale", p.lockClockSizeScale.toDouble())
                        put("lockClockWidthScale", p.lockClockWidthScale.toDouble())
                        put("lockClockHeightScale", p.lockClockHeightScale.toDouble())
                        put("lockClockWeight", p.lockClockWeight)
                        put("lockClockOpacity", p.lockClockOpacity.toDouble())
                        put("lockClockBlurDp", p.lockClockBlurDp.toDouble())
                        put("lockDateFormat", p.lockDateFormat.name)
                        put("superWallpaper", p.superWallpaper.name)
                        put("superWallpaperTimeMood", p.superWallpaperTimeMood.name)
                        put("moonQualityMode", p.moonQualityMode.name)
                        put("lockUseSystemWallpaper", p.lockUseSystemWallpaper)
                        put("lockWallpaperDepth", p.lockWallpaperDepth)
                        put("lockCustomPhotoUri", p.lockCustomPhotoUri)
                        put("lockWallpaperTintHex", p.lockWallpaperTintHex)
                        put("lockWallpaperTintAlpha", p.lockWallpaperTintAlpha.toDouble())
                        put("lockWidgetsEnabled", p.lockWidgetsEnabled)
                        put("lockShowWeatherRingWidget", p.lockShowWeatherRingWidget)
                        put("lockFocusLabel", p.lockFocusLabel)
                        put("lockPersonalNote", p.lockPersonalNote)
                        put("lockLeftShortcut", p.lockLeftShortcut.name)
                        put("lockRightShortcut", p.lockRightShortcut.name)
                        put("aodWallpaperShrink", p.aodWallpaperShrink)
                        put("aodStyle", p.aodStyle.name)
                        put("aodWallpaperShape", p.aodWallpaperShape.name)
                        put("aodAccentColorHex", p.aodAccentColorHex)
                    }
                )
            }
            return arr.toString()
        }

        fun syncActiveProfile(c: CustomizationConfig): CustomizationConfig {
            val decoded = decodeProfiles(c.lockProfilesJson)
            val baseList = if (decoded.isEmpty()) defaultPresets(c) else decoded
            val idx = baseList.indexOfFirst { it.id == c.activeLockProfileId }
            val nextList = if (idx >= 0) {
                baseList.toMutableList().apply {
                    set(idx, fromConfig(baseList[idx].id, baseList[idx].title, c))
                }
            } else {
                val activeId = c.activeLockProfileId.ifBlank { "custom_active" }
                val cleanTitle = if (activeId == "active" || activeId == "custom_active") "MY LOCK" else activeId.uppercase().take(14)
                val updated = fromConfig(activeId, cleanTitle, c)
                listOf(updated) + baseList.take(9)
            }
            return c.copy(
                activeLockProfileId = if (idx >= 0) baseList[idx].id else c.activeLockProfileId.ifBlank { "custom_active" },
                lockProfilesJson = encodeProfiles(nextList)
            )
        }
    }
}

@Immutable
data class ThemeSuitePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val config: CustomizationConfig
)

object ThemeSuites {
    val ALL: List<ThemeSuitePreset> = listOf(
        ThemeSuitePreset(
            id = "mineral_default",
            title = "Snow Mountain Super",
            subtitle = "Razor-sharp alpine peak across AOD, Lock & Home (no blur)",
            config = CustomizationConfig.DEFAULT
        ),
        ThemeSuitePreset(
            id = "editorial_serif",
            title = "Editorial Paper",
            subtitle = "Warm sand, Playfair Serif lock clock & squircle icons",
            config = CustomizationConfig(
                themeMode = ThemeMode.LIGHT,
                accentPalette = ThemeAccentPalette.WARM_TERRACOTTA,
                appFont = AppFontOption.OUTFIT,
                iconShapeMask = IconShapeMask.SQUIRCLE,
                homePageTransition = HomePageTransition.DEPTH_SCALE,
                dockStyle = DockStyle.SOLID_SURFACE,
                dockCornerDp = 28f,
                dockOpacity = 0.72f,
                folderCoverStyle = FolderCoverStyle.STACKED,
                lockClockStyle = LockClockStyle.EDITORIAL_SERIF,
                lockClockFont = AppFontOption.PLAYFAIR,
                lockClockColorHex = 0xFFF2DFCEL,
                lockClockWidthScale = 1.0f,
                lockClockHeightScale = 1.0f,
                lockClockWeight = 500,
                lockClockOpacity = 0.94f,
                lockDateFormat = LockDateFormat.FULL_WEEKDAY
            )
        ),
        ThemeSuitePreset(
            id = "studio_mono",
            title = "Studio Technical",
            subtitle = "Monochrome dark, JetBrains Mono & list drawer",
            config = CustomizationConfig(
                themeMode = ThemeMode.DARK,
                accentPalette = ThemeAccentPalette.MONOCHROME,
                appFont = AppFontOption.SPACE_GROTESK,
                iconShapeMask = IconShapeMask.ROUNDED_SQUARE,
                homePageTransition = HomePageTransition.TILT_CAROUSEL,
                infiniteHomeScroll = true,
                dockStyle = DockStyle.FLOATING_CAPSULE,
                dockCornerDp = 16f,
                dockOpacity = 0.45f,
                drawerStyle = DrawerStyle.LIST,
                widgetBackdropAlpha = 0.25f,
                folderCoverStyle = FolderCoverStyle.PILL_RING,
                lockClockStyle = LockClockStyle.STACKED_TWO_LINE,
                lockClockFont = AppFontOption.JETBRAINS_MONO,
                lockClockWidthScale = 1.0f,
                lockClockHeightScale = 1.05f,
                lockClockWeight = 600,
                lockClockOpacity = 0.92f,
                lockDateFormat = LockDateFormat.ISO_COMPACT,
                aodStyle = AodClockStyle.BATTERY_RING
            )
        ),
        ThemeSuitePreset(
            id = "botanic_calm",
            title = "Botanic Calm",
            subtitle = "Forest sage, Outfit Rounded & pebble icons",
            config = CustomizationConfig(
                themeMode = ThemeMode.SYSTEM,
                accentPalette = ThemeAccentPalette.BOTANIC_FOREST,
                appFont = AppFontOption.OUTFIT,
                iconShapeMask = IconShapeMask.PEBBLE,
                homePageTransition = HomePageTransition.DEPTH_SCALE,
                dockStyle = DockStyle.FROSTED_PILL,
                dockCornerDp = 32f,
                dockOpacity = 0.34f,
                folderCoverStyle = FolderCoverStyle.MINI_GRID,
                lockClockStyle = LockClockStyle.ANALOG_CLASSIC,
                lockClockColorHex = 0xFFC4EED0L,
                lockClockWidthScale = 1.0f,
                lockClockHeightScale = 1.0f,
                lockClockOpacity = 0.95f,
                aodStyle = AodClockStyle.MONOGRAM_BADGE
            )
        ),
        ThemeSuitePreset(
            id = "ocean_glass",
            title = "Ocean Glass",
            subtitle = "Ocean steel, Tall Glass tall clock & teardrop icons",
            config = CustomizationConfig(
                themeMode = ThemeMode.DARK,
                accentPalette = ThemeAccentPalette.OCEAN_STEEL,
                appFont = AppFontOption.SPACE_GROTESK,
                iconShapeMask = IconShapeMask.TEARDROP,
                homePageTransition = HomePageTransition.CROSSFADE,
                dockStyle = DockStyle.TRANSPARENT,
                folderOpenStyle = FolderOpenStyle.EXPANDED_SHEET,
                lockClockStyle = LockClockStyle.TALL_GLASS,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFBFD7EAL,
                lockClockWidthScale = 0.90f,
                lockClockHeightScale = 1.85f,
                lockClockWeight = 250,
                lockClockOpacity = 0.72f,
                lockClockBlurDp = 1.5f
            )
        ),
        ThemeSuitePreset(
            id = "lavender_compact",
            title = "Soft Lavender",
            subtitle = "Circular icons, Inter UI & floating card folders",
            config = CustomizationConfig(
                themeMode = ThemeMode.SYSTEM,
                accentPalette = ThemeAccentPalette.LAVENDER_DUSK,
                appFont = AppFontOption.INTER,
                iconShapeMask = IconShapeMask.CIRCLE,
                homePageTransition = HomePageTransition.STANDARD,
                dockStyle = DockStyle.FROSTED_PILL,
                dockCornerDp = 30f,
                dockOpacity = 0.28f,
                folderGridCols = 4,
                lockClockStyle = LockClockStyle.DIGITAL_BOLD,
                lockClockColorHex = 0xFFEADDFFL,
                lockClockWidthScale = 1.0f,
                lockClockHeightScale = 1.0f,
                lockClockWeight = 700,
                lockClockOpacity = 0.95f
            )
        ),
        ThemeSuitePreset(
            id = "gargantua_cosmos",
            title = "Gargantua Cosmos",
            subtitle = "3D black hole accretion disk, Lunar clock & dark glass",
            config = CustomizationConfig(
                themeMode = ThemeMode.DARK,
                accentPalette = ThemeAccentPalette.WARM_TERRACOTTA,
                appFont = AppFontOption.OUTFIT,
                iconShapeMask = IconShapeMask.SQUIRCLE,
                homePageTransition = HomePageTransition.DEPTH_SCALE,
                superWallpaper = SuperWallpaperPreset.BLACK_HOLE,
                superWallpaperTimeMood = SuperWallpaperTimeMood.NIGHT,
                lockClockStyle = LockClockStyle.LUNAR_MINIMAL,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFFFE5BFL,
                aodAccentColorHex = 0xFFFFAA44L
            )
        ),
        ThemeSuitePreset(
            id = "arctic_aurora_suite",
            title = "Arctic Aurora",
            subtitle = "3D glacier fjord, Borealis ribbons & crisp alpine clock",
            config = CustomizationConfig(
                themeMode = ThemeMode.DARK,
                accentPalette = ThemeAccentPalette.DYNAMIC_YOU,
                appFont = AppFontOption.SPACE_GROTESK,
                iconShapeMask = IconShapeMask.PEBBLE,
                homePageTransition = HomePageTransition.DEPTH_SCALE,
                superWallpaper = SuperWallpaperPreset.GLACIER_FJORD,
                superWallpaperTimeMood = SuperWallpaperTimeMood.NIGHT,
                lockClockStyle = LockClockStyle.TALL_GLASS,
                lockClockFont = AppFontOption.OUTFIT,
                lockClockColorHex = 0xFFD9FFF0L,
                lockClockHeightScale = 1.48f,
                aodAccentColorHex = 0xFF2CE5A7L
            )
        ),
        ThemeSuitePreset(
            id = "crystal_os_prism",
            title = "CrystalOS Prism",
            subtitle = "3D faceted crystal geometry, Space Grotesk & outline clock",
            config = CustomizationConfig(
                themeMode = ThemeMode.DARK,
                accentPalette = ThemeAccentPalette.OCEAN_STEEL,
                appFont = AppFontOption.SPACE_GROTESK,
                iconShapeMask = IconShapeMask.ROUNDED_SQUARE,
                homePageTransition = HomePageTransition.TILT_CAROUSEL,
                superWallpaper = SuperWallpaperPreset.GEOMETRY_PRISM,
                superWallpaperTimeMood = SuperWallpaperTimeMood.CRISP_DAY,
                lockClockStyle = LockClockStyle.NEON_OUTLINE,
                lockClockFont = AppFontOption.SPACE_GROTESK,
                lockClockColorHex = 0xFFCFF6FFL,
                aodAccentColorHex = 0xFF56E4FFL
            )
        )
    )
}
