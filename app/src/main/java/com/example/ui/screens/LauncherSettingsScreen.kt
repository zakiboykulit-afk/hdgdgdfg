package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForwardIos
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.prefs.AnimationSpeed
import com.example.data.prefs.LauncherSettings
import com.example.data.system.IconPackShapeResult
import com.example.data.system.InstalledApp
import com.example.ui.components.AnimationLabBody
import com.example.ui.components.CombinedHomeGridDockPreviewCard
import com.example.ui.components.FullscreenLiveSwipeDemoOverlay
import com.example.ui.components.IconSizeAndCornerPreviewCard
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.SuitesDualPreviewCard
import com.example.ui.customization.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.GoogleSansFamily
import com.example.ui.theme.GoogleSansTextFamily
import com.example.ui.transition.AnimationConfig
import kotlin.math.roundToInt

enum class SettingsSubView(val title: String) {
    OVERVIEW("Settings"),
    DESKTOP_AND_GRID("Home screen"),
    SUPER_WALLPAPERS_AND_LOCK("Wallpaper & lock screen"),
    TRANSPARENT_WALLPAPER("Transparent wallpaper"),
    ANIMATIONS_AND_MOTION("App animation"),
    LANGUAGE("Language"),
    GESTURES_AND_LOCKING("Gestures & lock"),
    APPEARANCE_AND_DRAWER("Drawer & labels"),
    HIDDEN_APPS("Hidden apps"),
    DEVELOPER("Developer")
}

private val SettingsBg = Color(0xFF0E0F13)
private val SettingsCardBg = Color(0xFF1A1B20)
private val SettingsSectionLabel = Color(0xFF9EA4B0)
private val SettingsSubtitleColor = Color(0xFF8C929E)
private val SettingsDividerColor = Color(0xFFFFFFFF).copy(alpha = 0.06f)

private val SettingsDarkColors = darkColorScheme(
    primary = Color(0xFF56A8FF),
    onPrimary = Color(0xFF061B33),
    primaryContainer = Color(0xFF1E3758),
    onPrimaryContainer = Color(0xFFD6E8FF),
    secondary = Color(0xFF7AD4FF),
    secondaryContainer = Color(0xFF1E2D3D),
    onSecondaryContainer = Color(0xFFD6F2FF),
    tertiaryContainer = Color(0xFF332620),
    onTertiaryContainer = Color(0xFFFFD8C4),
    surface = SettingsBg,
    onSurface = Color(0xFFF3F5FA),
    surfaceVariant = Color(0xFF23252C),
    onSurfaceVariant = SettingsSubtitleColor,
    outlineVariant = Color(0xFF2E313B)
)

private data class SettingsRowItem(
    val title: String,
    val subtitle: String? = null,
    val keywords: String = "",
    val icon: ImageVector,
    val iconBg: Color,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun LauncherSettingsScreen(
    settings: LauncherSettings,
    hiddenApps: List<InstalledApp>,
    detectedIconPackShape: IconPackShapeResult? = null,
    isDefaultLauncher: Boolean,
    isAccessibilityLockEnabled: Boolean,
    onSetDefaultLauncher: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenCustomizationStudio: () -> Unit,
    onOpenLiquidGlass: () -> Unit = {},
    onOpenLockPreview: () -> Unit,
    onCustomizeLockScreen: () -> Unit = {},
    onOpenCustomIconPackStudio: () -> Unit = {},
    onOpenAnimationLab: () -> Unit,
    onUpdateAnimationConfig: (AnimationConfig) -> Unit,
    onUpdateAnimationSpeed: (AnimationSpeed) -> Unit,
    onUpdateTransitionSpeedScale: (Float) -> Unit,
    onUpdateHomeGrid: (Int, Int) -> Unit,
    onUpdateDockSlots: (Int) -> Unit,
    onUpdateDrawerColumns: (Int) -> Unit,
    onUpdateIconScale: (Float) -> Unit,
    onUpdateIconLabelSizeSp: (Float) -> Unit = {},
    onUpdateDoubleTapToLock: (Boolean) -> Unit,
    onUpdateSwipeDownNotifications: (Boolean) -> Unit,
    onUpdateShowHomeLabels: (Boolean) -> Unit,
    onUpdateShowDrawerLabels: (Boolean) -> Unit,
    onUpdateShowDockLabels: (Boolean) -> Unit,
    onUpdateShowAtAGlance: (Boolean) -> Unit,
    onUpdateShowRecentInDrawer: (Boolean) -> Unit,
    onUpdateAutoFocusSearch: (Boolean) -> Unit,
    onUpdateWallpaperScrim: (Float) -> Unit,
    onUnhideApp: (String) -> Unit,
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    onUpdateTransparentWallpaper: (Boolean) -> Unit = {},
    signedInEmail: String? = null,
    signedInDisplayName: String? = null,
    isAuthBusy: Boolean = false,
    authErrorMessage: String? = null,
    cloudBackupSummary: String? = null,
    hasCloudBackup: Boolean = false,
    isCloudBackupBusy: Boolean = false,
    cloudStatusMessage: String? = null,
    onSignInWithGmail: () -> Unit = {},
    onSignOutGmail: () -> Unit = {},
    onBackupToCloud: () -> Unit = {},
    onRestoreFromCloud: () -> Unit = {},
    onNavigateBack: () -> Unit
) {
    val appStrings = LocalAppStrings.current
    var currentSubView by remember { mutableStateOf(SettingsSubView.OVERVIEW) }
    var searchQuery by remember { mutableStateOf("") }
    val overviewScrollState = rememberScrollState()
    var showFullscreenSwipeDemo by remember { mutableStateOf(false) }
    var labOriginSlot by remember { mutableIntStateOf(12) }

    BackHandler {
        when {
            showFullscreenSwipeDemo -> showFullscreenSwipeDemo = false
            currentSubView != SettingsSubView.OVERVIEW -> currentSubView = SettingsSubView.OVERVIEW
            searchQuery.isNotEmpty() -> searchQuery = ""
            else -> onNavigateBack()
        }
    }

    MaterialTheme(colorScheme = SettingsDarkColors) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SettingsBg)
        ) {
            // Scrollable Sub-views & Overview content extending underneath the floating Liquid Glass bars
            AnimatedContent(
                targetState = currentSubView,
                transitionSpec = {
                    if (targetState != SettingsSubView.OVERVIEW) {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 3 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it / 3 } + fadeOut())
                    }
                },
                label = "settings_subview_transition",
                modifier = Modifier.fillMaxSize()
            ) { subView ->
                when (subView) {
                    SettingsSubView.OVERVIEW -> SettingsOverviewHub(
                        scrollState = overviewScrollState,
                        searchQuery = searchQuery,
                        settings = settings,
                        appStrings = appStrings,
                        hiddenAppsCount = hiddenApps.size,
                        isDefaultLauncher = isDefaultLauncher,
                        isAccessibilityLockEnabled = isAccessibilityLockEnabled,
                        signedInEmail = signedInEmail,
                        signedInDisplayName = signedInDisplayName,
                        isAuthBusy = isAuthBusy,
                        authErrorMessage = authErrorMessage,
                        cloudBackupSummary = cloudBackupSummary,
                        hasCloudBackup = hasCloudBackup,
                        isCloudBackupBusy = isCloudBackupBusy,
                        cloudStatusMessage = cloudStatusMessage,
                        onSignInWithGmail = onSignInWithGmail,
                        onSignOutGmail = onSignOutGmail,
                        onBackupToCloud = onBackupToCloud,
                        onRestoreFromCloud = onRestoreFromCloud,
                        onSetDefaultLauncher = onSetDefaultLauncher,
                        onOpenLiquidGlass = onOpenLiquidGlass,
                        onOpenCustomizationStudio = onOpenCustomizationStudio,
                        onSelectSubView = { currentSubView = it }
                    )
                    SettingsSubView.DESKTOP_AND_GRID -> DesktopAndGridSubView(
                        settings = settings,
                        detectedIconPackShape = detectedIconPackShape,
                        onUpdateHomeGrid = onUpdateHomeGrid,
                        onUpdateDockSlots = onUpdateDockSlots,
                        onUpdateDrawerColumns = onUpdateDrawerColumns,
                        onUpdateIconScale = onUpdateIconScale,
                        onUpdateIconLabelSizeSp = onUpdateIconLabelSizeSp,
                        onOpenCustomIconPackStudio = onOpenCustomIconPackStudio
                    )
                    SettingsSubView.SUPER_WALLPAPERS_AND_LOCK -> SuperWallpapersAndLockSubView(
                        settings = settings,
                        detectedIconPackShape = detectedIconPackShape,
                        onOpenWallpaperPicker = onOpenWallpaperPicker,
                        onOpenLockPreview = onOpenLockPreview,
                        onCustomizeLockScreen = onCustomizeLockScreen,
                        onOpenCustomizationStudio = onOpenCustomizationStudio,
                        onUpdateWallpaperScrim = onUpdateWallpaperScrim
                    )
                    SettingsSubView.TRANSPARENT_WALLPAPER -> TransparentWallpaperSubView(
                        settings = settings,
                        onUpdateTransparentWallpaper = onUpdateTransparentWallpaper,
                        onUpdateWallpaperScrim = onUpdateWallpaperScrim,
                        onOpenWallpaperPicker = onOpenWallpaperPicker
                    )
                    SettingsSubView.ANIMATIONS_AND_MOTION -> AnimationsAndMotionSubView(
                        settings = settings,
                        labOriginSlot = labOriginSlot,
                        onLabOriginSlotChange = { labOriginSlot = it },
                        onUpdateAnimationConfig = onUpdateAnimationConfig,
                        onUpdateAnimationSpeed = onUpdateAnimationSpeed,
                        onUpdateTransitionSpeedScale = onUpdateTransitionSpeedScale,
                        onOpenFullscreenSwipeDemo = { showFullscreenSwipeDemo = true }
                    )
                    SettingsSubView.LANGUAGE -> LanguageSubView(
                        selectedLanguage = settings.customization.appLanguage,
                        appStrings = appStrings,
                        onSelectLanguage = onSelectAppLanguage
                    )
                    SettingsSubView.GESTURES_AND_LOCKING -> GesturesAndLockingSubView(
                        settings = settings,
                        isAccessibilityLockEnabled = isAccessibilityLockEnabled,
                        onUpdateDoubleTapToLock = onUpdateDoubleTapToLock,
                        onUpdateSwipeDownNotifications = onUpdateSwipeDownNotifications,
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings
                    )
                    SettingsSubView.APPEARANCE_AND_DRAWER -> AppearanceAndDrawerSubView(
                        settings = settings,
                        onUpdateShowHomeLabels = onUpdateShowHomeLabels,
                        onUpdateShowDrawerLabels = onUpdateShowDrawerLabels,
                        onUpdateShowDockLabels = onUpdateShowDockLabels,
                        onUpdateIconLabelSizeSp = onUpdateIconLabelSizeSp,
                        onUpdateShowAtAGlance = onUpdateShowAtAGlance,
                        onUpdateShowRecentInDrawer = onUpdateShowRecentInDrawer,
                        onUpdateAutoFocusSearch = onUpdateAutoFocusSearch
                    )
                    SettingsSubView.HIDDEN_APPS -> HiddenAppsSubView(
                        hiddenApps = hiddenApps,
                        onUnhideApp = onUnhideApp
                    )
                    SettingsSubView.DEVELOPER -> DeveloperSubView()
                }
            }

            // Floating Top Liquid Glass Back Button + Header Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            if (currentSubView != SettingsSubView.OVERVIEW) {
                                currentSubView = SettingsSubView.OVERVIEW
                            } else {
                                onNavigateBack()
                            }
                        }
                        .testTag("settings_back_button")
                ) {
                    LiquidGlassSurface(
                        liquidGlass = settings.customization.liquidGlass,
                        shape = CircleShape,
                        baseTintColor = Color(0xFF20222A),
                        fallbackAlphaOverride = 0.56f,
                        modifier = Modifier
                            .size(44.dp)
                            .border(
                                width = 0.8.dp,
                                color = Color.White.copy(alpha = 0.16f),
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back_cd),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                LiquidGlassSurface(
                    liquidGlass = settings.customization.liquidGlass,
                    shape = CircleShape,
                    baseTintColor = Color(0xFF20222A),
                    fallbackAlphaOverride = 0.50f,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .border(
                            width = 0.8.dp,
                            color = Color.White.copy(alpha = 0.14f),
                            shape = CircleShape
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val barLabel = when (currentSubView) {
                            SettingsSubView.OVERVIEW ->
                                if (overviewScrollState.value > 90) appStrings.settingsTitle else "CrystalOSLauncher"
                            SettingsSubView.DESKTOP_AND_GRID -> appStrings.rowHomeScreenTitle
                            SettingsSubView.SUPER_WALLPAPERS_AND_LOCK -> appStrings.rowWallpaperLockTitle
                            SettingsSubView.TRANSPARENT_WALLPAPER -> "Transparent wallpaper"
                            SettingsSubView.ANIMATIONS_AND_MOTION -> appStrings.rowAppAnimationTitle
                            SettingsSubView.LANGUAGE -> appStrings.languageScreenHeader
                            SettingsSubView.GESTURES_AND_LOCKING -> appStrings.rowGesturesLockTitle
                            SettingsSubView.APPEARANCE_AND_DRAWER -> appStrings.rowLabelsDrawerTitle
                            SettingsSubView.HIDDEN_APPS -> appStrings.rowHiddenAppsTitle
                            SettingsSubView.DEVELOPER -> stringResource(R.string.developer_title)
                        }
                        Text(
                            text = barLabel,
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White.copy(
                                alpha = if (currentSubView == SettingsSubView.OVERVIEW && overviewScrollState.value <= 90) 0.72f else 0.96f
                            )
                        )
                        if (currentSubView == SettingsSubView.OVERVIEW && searchQuery.isNotEmpty()) {
                            Text(
                                text = appStrings.filteringBadge,
                                fontFamily = GoogleSansTextFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF7AD4FF)
                            )
                        }
                    }
                }
            }

            // Floating Bottom Liquid Glass Search Pill (matches reference Settings bottom bar)
            if (currentSubView == SettingsSubView.OVERVIEW) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    LiquidGlassSurface(
                        liquidGlass = settings.customization.liquidGlass,
                        shape = CircleShape,
                        baseTintColor = Color(0xFF1F222A),
                        fallbackAlphaOverride = 0.56f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .border(
                                width = 0.9.dp,
                                color = Color.White.copy(alpha = 0.22f),
                                shape = CircleShape
                            )
                            .testTag("settings_search_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = appStrings.searchPlaceholder,
                                        fontFamily = GoogleSansFamily,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White.copy(alpha = 0.65f)
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = GoogleSansFamily,
                                        color = Color.White
                                    ),
                                    cursorBrush = SolidColor(Color(0xFF56A8FF)),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = appStrings.clearSearchCd,
                                        tint = Color.White.copy(alpha = 0.82f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // Fullscreen Swipe Demo overlay launched from embedded Animation Lab
            if (showFullscreenSwipeDemo) {
                FullscreenLiveSwipeDemoOverlay(
                    config = settings.animationConfig,
                    selectedSlot = labOriginSlot,
                    onSelectSlot = { labOriginSlot = it },
                    onExit = { showFullscreenSwipeDemo = false }
                )
            }
        }
    }
}

@Composable
private fun SettingsOverviewHub(
    scrollState: androidx.compose.foundation.ScrollState,
    searchQuery: String,
    settings: LauncherSettings,
    appStrings: AppStrings,
    hiddenAppsCount: Int,
    isDefaultLauncher: Boolean,
    isAccessibilityLockEnabled: Boolean,
    signedInEmail: String?,
    signedInDisplayName: String?,
    isAuthBusy: Boolean,
    authErrorMessage: String?,
    cloudBackupSummary: String?,
    hasCloudBackup: Boolean,
    isCloudBackupBusy: Boolean,
    cloudStatusMessage: String?,
    onSignInWithGmail: () -> Unit,
    onSignOutGmail: () -> Unit,
    onBackupToCloud: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onOpenLiquidGlass: () -> Unit,
    onOpenCustomizationStudio: () -> Unit,
    onSelectSubView: (SettingsSubView) -> Unit
) {
    val lgEff = settings.customization.liquidGlass.resolveEffective()
    val speedLabel = settings.animationSpeed.name.lowercase().replaceFirstChar { it.uppercase() }

    val personalizationRows = listOf(
        SettingsRowItem(
            title = appStrings.rowWallpaperLockTitle,
            subtitle = settings.customization.superWallpaper.displayName,
            keywords = "wallpaper lock aod super moon mars earth saturn clock depth tint",
            icon = Icons.Outlined.Wallpaper,
            iconBg = Color(0xFF6B53D6),
            testTag = "category_wallpapers_lock",
            onClick = { onSelectSubView(SettingsSubView.SUPER_WALLPAPERS_AND_LOCK) }
        ),
        SettingsRowItem(
            title = "Transparent wallpaper",
            subtitle = if (settings.customization.transparentSystemWallpaper) {
                "Active · System wallpaper behind home"
            } else {
                "Off · Launcher draws its own backdrop"
            },
            keywords = "transparent wallpaper system live wallpaper zero memory no second image",
            icon = Icons.Outlined.WaterDrop,
            iconBg = Color(0xFF14B8A6),
            testTag = "category_transparent_wallpaper",
            onClick = { onSelectSubView(SettingsSubView.TRANSPARENT_WALLPAPER) }
        ),
        SettingsRowItem(
            title = appStrings.rowHomeScreenTitle,
            subtitle = "${settings.homeColumns}×${settings.homeRows} · ${settings.dockSlots} dock",
            keywords = "home grid columns rows dock icon size drawer",
            icon = Icons.Outlined.Home,
            iconBg = Color(0xFF2B7BF6),
            testTag = "category_desktop_grid",
            onClick = { onSelectSubView(SettingsSubView.DESKTOP_AND_GRID) }
        ),
        SettingsRowItem(
            title = appStrings.rowHighlightTitle,
            subtitle = appStrings.rowHighlightSubtitle,
            keywords = "studio themes accent palette font icon mask",
            icon = Icons.Outlined.WbSunny,
            iconBg = Color(0xFF2989F8),
            testTag = "category_customization_studio",
            onClick = onOpenCustomizationStudio
        ),
        SettingsRowItem(
            title = appStrings.rowAppearanceTitle,
            subtitle = "Liquid glass · ${(lgEff.transparency * 100).roundToInt()}%",
            keywords = "liquid glass refraction blur transparency frost specular",
            icon = Icons.Outlined.WaterDrop,
            iconBg = Color(0xFF1CA3EC),
            testTag = "category_liquid_glass",
            onClick = onOpenLiquidGlass
        ),
        SettingsRowItem(
            title = appStrings.rowAppAnimationTitle,
            subtitle = "$speedLabel · ${String.format("%.1f", settings.customization.transitionSpeedScale)}×",
            keywords = "animation physics speed scale bezier motion curve morph",
            icon = Icons.Outlined.AutoAwesome,
            iconBg = Color(0xFF6F5CEB),
            testTag = "category_animations_motion",
            onClick = { onSelectSubView(SettingsSubView.ANIMATIONS_AND_MOTION) }
        ),
        SettingsRowItem(
            title = appStrings.rowLanguageTitle,
            subtitle = settings.customization.appLanguage.nativeName,
            keywords = "language locale chinese mandarin cantonese japanese korean spanish french german filipino",
            icon = Icons.Outlined.Language,
            iconBg = Color(0xFF0FA3B1),
            testTag = "category_language",
            onClick = { onSelectSubView(SettingsSubView.LANGUAGE) }
        )
    )

    val controlsRows = listOf(
        SettingsRowItem(
            title = appStrings.rowGesturesLockTitle,
            subtitle = if (isAccessibilityLockEnabled) appStrings.rowGesturesLockActive else appStrings.rowGesturesLockSetup,
            keywords = "double tap lock swipe notifications accessibility",
            icon = Icons.Outlined.Tune,
            iconBg = Color(0xFFE5533D),
            testTag = "category_gestures_locking",
            onClick = { onSelectSubView(SettingsSubView.GESTURES_AND_LOCKING) }
        ),
        SettingsRowItem(
            title = appStrings.rowLabelsDrawerTitle,
            subtitle = if (settings.showAtAGlance) appStrings.rowLabelsAtAGlanceOn else appStrings.rowLabelsStandard,
            keywords = "labels home drawer dock at a glance recent search focus",
            icon = Icons.Outlined.Palette,
            iconBg = Color(0xFF2882F5),
            testTag = "category_appearance_drawer",
            onClick = { onSelectSubView(SettingsSubView.APPEARANCE_AND_DRAWER) }
        )
    )

    val managementRows = listOf(
        SettingsRowItem(
            title = appStrings.rowHiddenAppsTitle,
            subtitle = if (hiddenAppsCount > 0) String.format(appStrings.rowHiddenCountFormat, hiddenAppsCount) else appStrings.rowHiddenNone,
            keywords = "hidden apps unhide privacy drawer",
            icon = Icons.Outlined.VisibilityOff,
            iconBg = Color(0xFF1BA3B4),
            testTag = "category_hidden_apps",
            onClick = { onSelectSubView(SettingsSubView.HIDDEN_APPS) }
        ),
        SettingsRowItem(
            title = stringResource(R.string.developer_title),
            subtitle = appStrings.rowDeveloperSubtitle,
            keywords = "developer about tikitikimasterfunk6767 young_techlittle solo animation lab parallel morph curve overlay",
            icon = Icons.Outlined.GridView,
            iconBg = Color(0xFF475C7A),
            testTag = "settings_open_anim_lab_row",
            onClick = { onSelectSubView(SettingsSubView.DEVELOPER) }
        )
    )

    val q = searchQuery.trim()
    val filteredPersonalization = remember(q, personalizationRows) {
        if (q.isEmpty()) personalizationRows
        else personalizationRows.filter {
            it.title.contains(q, ignoreCase = true) ||
                (it.subtitle?.contains(q, ignoreCase = true) == true) ||
                it.keywords.contains(q, ignoreCase = true)
        }
    }
    val filteredControls = remember(q, controlsRows) {
        if (q.isEmpty()) controlsRows
        else controlsRows.filter {
            it.title.contains(q, ignoreCase = true) ||
                (it.subtitle?.contains(q, ignoreCase = true) == true) ||
                it.keywords.contains(q, ignoreCase = true)
        }
    }
    val filteredManagement = remember(q, managementRows) {
        if (q.isEmpty()) managementRows
        else managementRows.filter {
            it.title.contains(q, ignoreCase = true) ||
                (it.subtitle?.contains(q, ignoreCase = true) == true) ||
                it.keywords.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 64.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Bold Display Title matching reference Settings screen
            Text(
                text = appStrings.settingsTitle,
                fontFamily = GoogleSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            // Top Gmail / Account Card (matches AnonID / Sign in card)
            if (q.isEmpty() || "gmail google account anonid sign in backup sync ${signedInEmail.orEmpty()}".contains(q, ignoreCase = true)) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SettingsCardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(enabled = signedInEmail == null && !isAuthBusy) {
                            onSignInWithGmail()
                        }
                        .testTag("settings_gmail_account_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (signedInEmail != null) Color(0xFF28558A) else Color(0xFF888C96)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (signedInEmail != null) {
                                    val initial = (signedInDisplayName?.takeIf { it.isNotBlank() } ?: signedInEmail)
                                        .trim()
                                        .firstOrNull()
                                        ?.uppercaseChar()
                                        ?: 'G'
                                    Text(
                                        text = initial.toString(),
                                        fontFamily = GoogleSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 20.sp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.PersonOutline,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (signedInEmail != null) {
                                        signedInDisplayName?.takeIf { it.isNotBlank() } ?: signedInEmail
                                    } else {
                                        stringResource(R.string.anon_id_title)
                                    },
                                    fontFamily = GoogleSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = when {
                                        signedInEmail != null && !cloudBackupSummary.isNullOrBlank() ->
                                            "$signedInEmail · Synced ($cloudBackupSummary)"
                                        signedInEmail != null -> signedInEmail
                                        else -> stringResource(R.string.sign_in_gmail_subtitle)
                                    },
                                    fontFamily = GoogleSansTextFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SettingsSubtitleColor
                                )
                            }
                            if (signedInEmail == null) {
                                FilledTonalButton(
                                    onClick = onSignInWithGmail,
                                    enabled = !isAuthBusy,
                                    modifier = Modifier.testTag("settings_gmail_sign_in_button")
                                ) {
                                    if (isAuthBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Text(
                                            text = "Gmail",
                                            fontFamily = GoogleSansFamily
                                        )
                                    }
                                }
                            } else {
                                TextButton(
                                    onClick = onSignOutGmail,
                                    modifier = Modifier.testTag("settings_gmail_sign_out_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.sign_out_cta),
                                        fontFamily = GoogleSansFamily
                                    )
                                }
                            }
                        }

                        if (!authErrorMessage.isNullOrBlank()) {
                            Text(
                                text = authErrorMessage,
                                fontFamily = GoogleSansTextFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFF8E8E)
                            )
                        }

                        if (signedInEmail != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onBackupToCloud,
                                    enabled = !isCloudBackupBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_cloud_backup_button")
                                ) {
                                    if (isCloudBackupBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudUpload,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.cloud_backup_cta),
                                        fontFamily = GoogleSansFamily
                                    )
                                }
                                if (hasCloudBackup) {
                                    FilledTonalButton(
                                        onClick = onRestoreFromCloud,
                                        enabled = !isCloudBackupBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_cloud_restore_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudDone,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.cloud_restore_cta),
                                            fontFamily = GoogleSansFamily
                                        )
                                    }
                                }
                            }
                            if (!cloudStatusMessage.isNullOrBlank()) {
                                Text(
                                    text = cloudStatusMessage,
                                    fontFamily = GoogleSansTextFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF7AD4FF)
                                )
                            }
                        }
                    }
                }
            }

            // Default Launcher Status Card
            if (q.isEmpty() || "default launcher crystaloslauncher folio home".contains(q, ignoreCase = true)) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SettingsCardBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDefaultLauncher) Color(0xFF284839) else Color(0xFF343844)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDefaultLauncher) Icons.Outlined.CheckCircle else Icons.Outlined.Home,
                                contentDescription = null,
                                tint = if (isDefaultLauncher) Color(0xFF7BE8A6) else Color.White.copy(alpha = 0.90f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDefaultLauncher) "CrystalOSLauncher" else stringResource(R.string.set_default_launcher),
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = if (isDefaultLauncher) appStrings.defaultLauncherActiveSub
                                else appStrings.defaultLauncherSetSub,
                                fontFamily = GoogleSansTextFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = SettingsSubtitleColor
                            )
                        }
                        FilledTonalButton(
                            onClick = onSetDefaultLauncher,
                            modifier = Modifier.testTag("settings_set_default_button")
                        ) {
                            Text(
                                text = if (isDefaultLauncher) appStrings.statusActive else appStrings.actionSet,
                                fontFamily = GoogleSansFamily
                            )
                        }
                    }
                }
            }

            if (filteredPersonalization.isNotEmpty()) {
                SettingsGroupSection(
                    header = appStrings.personalizationHeader,
                    rows = filteredPersonalization
                )
            }

            if (filteredControls.isNotEmpty()) {
                SettingsGroupSection(
                    header = appStrings.controlsHeader,
                    rows = filteredControls
                )
            }

            if (filteredManagement.isNotEmpty()) {
                SettingsGroupSection(
                    header = appStrings.managementHeader,
                    rows = filteredManagement
                )
            }

            if (filteredPersonalization.isEmpty() && filteredControls.isEmpty() && filteredManagement.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SettingsCardBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = appStrings.noMatchingSettings,
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = appStrings.noMatchingSettingsHint,
                            fontFamily = GoogleSansTextFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = SettingsSubtitleColor
                        )
                    }
                }
            }

            Spacer(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(84.dp)
            )
        }
    }
}

@Composable
private fun SettingsGroupSection(
    header: String,
    rows: List<SettingsRowItem>
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = header,
            fontFamily = GoogleSansFamily,
            fontWeight = FontWeight.Medium,
            style = MaterialTheme.typography.labelLarge,
            color = SettingsSectionLabel,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SettingsCardBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                rows.forEachIndexed { idx, row ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clickable(onClick = row.onClick)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag(row.testTag),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(row.iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = row.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = row.title,
                                fontFamily = GoogleSansFamily,
                                fontWeight = FontWeight.Medium,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White
                            )
                            if (!row.subtitle.isNullOrBlank()) {
                                Text(
                                    text = row.subtitle,
                                    fontFamily = GoogleSansTextFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SettingsSubtitleColor
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForwardIos,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.42f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (idx < rows.lastIndex) {
                        HorizontalDivider(
                            color = SettingsDividerColor,
                            modifier = Modifier.padding(start = 64.dp, end = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubViewScrollContainer(
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(top = 68.dp, bottom = 28.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun DesktopAndGridSubView(
    settings: LauncherSettings,
    detectedIconPackShape: IconPackShapeResult?,
    onUpdateHomeGrid: (Int, Int) -> Unit,
    onUpdateDockSlots: (Int) -> Unit,
    onUpdateDrawerColumns: (Int) -> Unit,
    onUpdateIconScale: (Float) -> Unit,
    onUpdateIconLabelSizeSp: (Float) -> Unit,
    onOpenCustomIconPackStudio: () -> Unit
) {
    val appStrings = LocalAppStrings.current
    SubViewScrollContainer {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SettingsCardBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Grid Presets",
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SettingsSubtitleColor
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(4 to 5, 4 to 6, 5 to 6, 5 to 7).forEach { (cols, rows) ->
                        val selected = settings.homeColumns == cols && settings.homeRows == rows
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateHomeGrid(cols, rows) },
                            label = {
                                Text(
                                    text = "${cols}×${rows}",
                                    fontFamily = GoogleSansFamily
                                )
                            },
                            modifier = Modifier.testTag("preset_${cols}x${rows}")
                        )
                    }
                }

                StepperSettingRow(
                    label = "Home Grid Columns",
                    value = settings.homeColumns,
                    min = 3,
                    max = 7,
                    testTagPrefix = "home_cols",
                    onValueChange = { onUpdateHomeGrid(it, settings.homeRows) }
                )
                StepperSettingRow(
                    label = "Home Grid Rows",
                    value = settings.homeRows,
                    min = 4,
                    max = 8,
                    testTagPrefix = "home_rows",
                    onValueChange = { onUpdateHomeGrid(settings.homeColumns, it) }
                )
                StepperSettingRow(
                    label = "Dock Slots",
                    value = settings.dockSlots,
                    min = 1,
                    max = 6,
                    testTagPrefix = "dock_slots",
                    onValueChange = onUpdateDockSlots
                )
                StepperSettingRow(
                    label = "App Drawer Columns",
                    value = settings.drawerColumns,
                    min = 3,
                    max = 7,
                    testTagPrefix = "drawer_cols",
                    onValueChange = onUpdateDrawerColumns
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Icon Size",
                            fontFamily = GoogleSansFamily,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                        Text(
                            "${(settings.iconSizeScale * 100).roundToInt()}%",
                            fontFamily = GoogleSansTextFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SettingsSubtitleColor
                        )
                    }
                    Slider(
                        value = settings.iconSizeScale.coerceIn(0.65f, 1.45f),
                        onValueChange = onUpdateIconScale,
                        valueRange = 0.65f..1.45f,
                        modifier = Modifier.testTag("icon_scale_slider")
                    )
                    IconLabelSizeSettingBlock(
                        title = appStrings.iconLabelSizeTitle,
                        labelSizeSp = settings.customization.iconLabelSizeSp,
                        onUpdateIconLabelSizeSp = onUpdateIconLabelSizeSp,
                        sliderTestTag = "desktop_icon_label_size_slider"
                    )
                    IconSizeAndCornerPreviewCard(
                        config = settings.customization,
                        iconSizeScale = settings.iconSizeScale,
                        detectedShape = detectedIconPackShape
                    )
                    CombinedHomeGridDockPreviewCard(
                        config = settings.customization,
                        iconSizeScale = settings.iconSizeScale,
                        detectedShape = detectedIconPackShape
                    )
                    FilledTonalButton(
                        onClick = onOpenCustomIconPackStudio,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_custom_icon_pack_studio")
                    ) {
                        Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Custom Icon Pack Studio", fontFamily = GoogleSansFamily)
                    }
                }
            }
        }
    }
}

@Composable
private fun SuperWallpapersAndLockSubView(
    settings: LauncherSettings,
    detectedIconPackShape: IconPackShapeResult?,
    onOpenWallpaperPicker: () -> Unit,
    onOpenLockPreview: () -> Unit,
    onCustomizeLockScreen: () -> Unit,
    onOpenCustomizationStudio: () -> Unit,
    onUpdateWallpaperScrim: (Float) -> Unit
) {
    SubViewScrollContainer {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SettingsCardBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val cust = settings.customization
                Text(
                    text = "Current Super Wallpaper",
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = "${cust.superWallpaper.displayName} · ${cust.superWallpaperTimeMood.displayName}",
                    fontFamily = GoogleSansTextFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SettingsSubtitleColor
                )

                SuitesDualPreviewCard(
                    config = cust,
                    iconSizeScale = settings.iconSizeScale,
                    detectedShape = detectedIconPackShape
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenLockPreview,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_open_lock_preview")
                    ) {
                        Icon(Icons.Outlined.NightsStay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lock & AOD", fontFamily = GoogleSansFamily)
                    }
                    FilledTonalButton(
                        onClick = onOpenWallpaperPicker,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_wallpaper_button")
                    ) {
                        Icon(Icons.Outlined.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("System Picker", fontFamily = GoogleSansFamily)
                    }
                }

                FilledTonalButton(
                    onClick = onCustomizeLockScreen,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_customize_lock_screen")
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Customize Lock Screen", fontFamily = GoogleSansFamily)
                }

                FilledTonalButton(
                    onClick = onOpenCustomizationStudio,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Customization Studio", fontFamily = GoogleSansFamily)
                }

                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Wallpaper Contrast Scrim",
                            fontFamily = GoogleSansFamily,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${(settings.wallpaperScrimAlpha * 100).roundToInt()}%",
                            fontFamily = GoogleSansTextFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SettingsSubtitleColor
                        )
                    }
                    Slider(
                        value = settings.wallpaperScrimAlpha,
                        onValueChange = onUpdateWallpaperScrim,
                        valueRange = 0f..0.65f,
                        modifier = Modifier.testTag("wallpaper_scrim_slider")
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimationsAndMotionSubView(
    settings: LauncherSettings,
    labOriginSlot: Int,
    onLabOriginSlotChange: (Int) -> Unit,
    onUpdateAnimationConfig: (AnimationConfig) -> Unit,
    onUpdateAnimationSpeed: (AnimationSpeed) -> Unit,
    onUpdateTransitionSpeedScale: (Float) -> Unit,
    onOpenFullscreenSwipeDemo: () -> Unit
) {
    SubViewScrollContainer {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SettingsCardBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Physics Presets",
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )

                val speedOptions = listOf(
                    AnimationSpeed.FAST to stringResource(R.string.speed_fast),
                    AnimationSpeed.BALANCED to stringResource(R.string.speed_balanced),
                    AnimationSpeed.SMOOTH to stringResource(R.string.speed_smooth)
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    speedOptions.forEachIndexed { index, (speed, label) ->
                        SegmentedButton(
                            selected = settings.animationSpeed == speed,
                            onClick = { onUpdateAnimationSpeed(speed) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = speedOptions.size
                            ),
                            modifier = Modifier.testTag("speed_${speed.name.lowercase()}")
                        ) {
                            Text(label, fontFamily = GoogleSansFamily)
                        }
                    }
                }

                val speedScale = settings.customization.transitionSpeedScale.coerceIn(0.25f, 2.50f)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Custom Transition Multiplier",
                            fontFamily = GoogleSansFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                        Text(
                            text = "${String.format("%.2f", speedScale)}× · ${settings.customization.scaledTransitionMs(540)} ms",
                            fontFamily = GoogleSansTextFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = speedScale,
                        onValueChange = { raw ->
                            val stepped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.25f, 2.50f)
                            onUpdateTransitionSpeedScale(stepped)
                        },
                        valueRange = 0.25f..2.50f,
                        modifier = Modifier.testTag("settings_custom_transition_speed_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.50f to "0.5×", 1.00f to "1.0×", 1.50f to "1.5×", 2.20f to "2.2×").forEach { (presetScale, chipLabel) ->
                            FilterChip(
                                selected = kotlin.math.abs(speedScale - presetScale) < 0.03f,
                                onClick = { onUpdateTransitionSpeedScale(presetScale) },
                                label = { Text(chipLabel, fontFamily = GoogleSansFamily) }
                            )
                        }
                    }
                }
            }
        }

        // Animation Lab embedded directly inside App animation view
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SettingsCardBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            AnimationLabBody(
                config = settings.animationConfig,
                selectedOriginSlot = labOriginSlot,
                onSelectedOriginSlotChange = onLabOriginSlotChange,
                onUpdateConfig = onUpdateAnimationConfig,
                onOpenFullscreenSwipeDemo = onOpenFullscreenSwipeDemo,
                embeddedInParentScroll = true,
                showInlineActionBar = true,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Composable
private fun DeveloperSubView() {
    SubViewScrollContainer {
        // About Launcher Card with CrystalOS Alpha Banner Artwork
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SettingsCardBg,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("developer_about_launcher_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CrystalOsAlphaBanner(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(184.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(18.dp)
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "About Launcher",
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "CrystalOSLauncher · Alpha 5.14v",
                            fontFamily = GoogleSansTextFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB3C3D9)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF1E2532),
                        modifier = Modifier.border(
                            1.dp,
                            Color(0xFF8AA4C8).copy(alpha = 0.35f),
                            RoundedCornerShape(999.dp)
                        )
                    ) {
                        Text(
                            text = "Alpha 5.14v",
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFDCE7F7),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // About Developer Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SettingsCardBg,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("developer_about_card")
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF475C7A)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.about_developer_label),
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = stringResource(R.string.about_developer_value),
                        fontFamily = GoogleSansTextFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF7AD4FF)
                    )
                }
            }
        }
    }
}

@Composable
private fun CrystalOsAlphaBanner(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0A0D13),
                        Color(0xFF040508),
                        Color(0xFF08080D),
                        Color(0xFF130E1A)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft obsidian ambient glow spots
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF283446).copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.18f),
                    radius = w * 0.42f
                ),
                center = Offset(w * 0.14f, h * 0.18f),
                radius = w * 0.42f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2B213D).copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.56f),
                    radius = w * 0.36f
                ),
                center = Offset(w * 0.88f, h * 0.56f),
                radius = w * 0.36f
            )

            // Primary sculpted dark smoked-glass swirl ribbon sweeping top-left -> bottom-right -> loop back
            val mainRibbonFill = Path().apply {
                moveTo(w * 0.08f, -h * 0.06f)
                cubicTo(w * 0.16f, h * 0.45f, w * 0.46f, h * 0.88f, w * 0.78f, h * 0.72f)
                cubicTo(w * 0.96f, h * 0.62f, w * 1.03f, h * 0.34f, w * 0.99f, h * 0.18f)
                cubicTo(w * 0.92f, h * 0.44f, w * 0.72f, h * 0.64f, w * 0.50f, h * 0.54f)
                cubicTo(w * 0.34f, h * 0.46f, w * 0.22f, h * 0.22f, w * 0.15f, -h * 0.06f)
                close()
            }
            drawPath(
                path = mainRibbonFill,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF202733).copy(alpha = 0.72f),
                        Color(0xFF0A0C12).copy(alpha = 0.88f),
                        Color(0xFF1A202D).copy(alpha = 0.76f)
                    ),
                    start = Offset(w * 0.1f, 0f),
                    end = Offset(w, h)
                )
            )

            // Secondary crossing elliptical glass dish in center-right
            val upperArcRibbon = Path().apply {
                moveTo(w * 0.34f, h * 0.52f)
                cubicTo(w * 0.44f, h * 0.24f, w * 0.74f, h * 0.14f, w * 0.97f, h * 0.30f)
                cubicTo(w * 0.95f, h * 0.48f, w * 0.84f, h * 0.74f, w * 0.54f, h * 0.88f)
                cubicTo(w * 0.40f, h * 0.94f, w * 0.28f, h * 0.86f, w * 0.22f, h * 0.74f)
                cubicTo(w * 0.42f, h * 0.82f, w * 0.68f, h * 0.64f, w * 0.82f, h * 0.44f)
                cubicTo(w * 0.66f, h * 0.30f, w * 0.46f, h * 0.38f, w * 0.34f, h * 0.52f)
                close()
            }
            drawPath(
                path = upperArcRibbon,
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF262E3D).copy(alpha = 0.56f),
                        Color(0xFF0B0E14).copy(alpha = 0.82f),
                        Color(0xFF181D29).copy(alpha = 0.45f)
                    ),
                    center = Offset(w * 0.66f, h * 0.52f),
                    radius = w * 0.48f
                )
            )

            // Lower sweeping dark loop curve (bottom-left curl)
            val lowerLoop = Path().apply {
                moveTo(w * 0.16f, h * 1.04f)
                cubicTo(w * 0.28f, h * 0.72f, w * 0.56f, h * 0.68f, w * 0.78f, h * 0.78f)
                cubicTo(w * 0.90f, h * 0.84f, w * 0.97f, h * 0.96f, w * 1.02f, h * 1.04f)
                lineTo(w * 0.62f, h * 1.04f)
                cubicTo(w * 0.52f, h * 0.86f, w * 0.34f, h * 0.86f, w * 0.26f, h * 1.04f)
                close()
            }
            drawPath(
                path = lowerLoop,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0E121A).copy(alpha = 0.92f),
                        Color(0xFF1D2433).copy(alpha = 0.72f),
                        Color(0xFF090B10).copy(alpha = 0.95f)
                    ),
                    start = Offset(w * 0.2f, h * 0.7f),
                    end = Offset(w * 0.9f, h)
                )
            )

            // Crisp specular silver-white rim highlights tracing glass edges
            val rimOuterLeft = Path().apply {
                moveTo(w * 0.085f, -h * 0.04f)
                cubicTo(w * 0.18f, h * 0.48f, w * 0.50f, h * 0.90f, w * 0.86f, h * 0.68f)
                cubicTo(w * 0.95f, h * 0.62f, w * 1.00f, h * 0.44f, w * 1.01f, h * 0.22f)
            }
            drawPath(
                path = rimOuterLeft,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.58f),
                        Color(0xFFD6E2F5).copy(alpha = 0.22f),
                        Color(0xFFE4EEFF).copy(alpha = 0.72f)
                    )
                ),
                style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
            )

            val rimInnerCrest = Path().apply {
                moveTo(w * 0.145f, -h * 0.02f)
                cubicTo(w * 0.24f, h * 0.34f, w * 0.42f, h * 0.58f, w * 0.68f, h * 0.59f)
                cubicTo(w * 0.84f, h * 0.60f, w * 0.95f, h * 0.44f, w * 0.99f, h * 0.20f)
            }
            drawPath(
                path = rimInnerCrest,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFC8D7EC).copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.15f),
                        Color(0xFFD6E4FA).copy(alpha = 0.55f)
                    )
                ),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )

            val rimOvalBowl = Path().apply {
                moveTo(w * 0.33f, h * 0.53f)
                cubicTo(w * 0.45f, h * 0.22f, w * 0.76f, h * 0.13f, w * 0.98f, h * 0.29f)
            }
            drawPath(
                path = rimOvalBowl,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFE3ECFA).copy(alpha = 0.62f),
                        Color(0xFFC2D2EB).copy(alpha = 0.35f)
                    )
                ),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )

            val rimLowerTail = Path().apply {
                moveTo(w * 0.18f, h * 1.03f)
                cubicTo(w * 0.30f, h * 0.72f, w * 0.58f, h * 0.69f, w * 0.82f, h * 0.81f)
            }
            drawPath(
                path = rimLowerTail,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF9EB0CA).copy(alpha = 0.30f),
                        Color(0xFFE4EEFF).copy(alpha = 0.64f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Crisp metallic gradient Alpha 5.14v + CrystalOS typography centered-left
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 34.dp, end = 24.dp),
            verticalArrangement = Arrangement.spacedBy((-4).dp)
        ) {
            Text(
                text = "Alpha 5.14v",
                style = TextStyle(
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    letterSpacing = (-0.8).sp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF6F9FF),
                            Color(0xFFC8D5E8),
                            Color(0xFF9FB1CA)
                        )
                    ),
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.75f),
                        offset = Offset(0f, 3f),
                        blurRadius = 10f
                    )
                )
            )
            Text(
                text = "CrystalOS",
                style = TextStyle(
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 21.sp,
                    letterSpacing = 0.2.sp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFB8C6DB),
                            Color(0xFF8C9BB2)
                        )
                    ),
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.65f),
                        offset = Offset(0f, 2f),
                        blurRadius = 8f
                    )
                )
            )
        }
    }
}

@Composable
private fun GesturesAndLockingSubView(
    settings: LauncherSettings,
    isAccessibilityLockEnabled: Boolean,
    onUpdateDoubleTapToLock: (Boolean) -> Unit,
    onUpdateSwipeDownNotifications: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    SubViewScrollContainer {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SettingsCardBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = SettingsSubtitleColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.double_tap_lock_title),
                            fontFamily = GoogleSansFamily,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.double_tap_lock_subtitle),
                            fontFamily = GoogleSansTextFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SettingsSubtitleColor
                        )
                    }
                    Switch(
                        checked = settings.doubleTapToLock,
                        onCheckedChange = onUpdateDoubleTapToLock,
                        modifier = Modifier.testTag("switch_double_tap_lock")
                    )
                }

                if (settings.doubleTapToLock) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAccessibilityLockEnabled) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isAccessibilityLockEnabled) {
                                    "Real Screen-Off → Auto AOD & Power Button Lock active"
                                } else {
                                    "Enable Accessibility for real hardware Screen-Off"
                                },
                                fontFamily = GoogleSansTextFamily,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onOpenAccessibilitySettings,
                                modifier = Modifier.testTag("open_accessibility_settings")
                            ) {
                                Text(
                                    text = if (isAccessibilityLockEnabled) stringResource(R.string.accessibility_enabled_badge)
                                    else stringResource(R.string.enable_accessibility_cta),
                                    fontFamily = GoogleSansFamily
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = SettingsDividerColor)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = null,
                        tint = SettingsSubtitleColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.swipe_down_notif_title),
                            fontFamily = GoogleSansFamily,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.swipe_down_notif_subtitle),
                            fontFamily = GoogleSansTextFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SettingsSubtitleColor
                        )
                    }
                    Switch(
                        checked = settings.swipeDownForNotifications,
                        onCheckedChange = onUpdateSwipeDownNotifications,
                        modifier = Modifier.testTag("switch_swipe_down_notif")
                    )
                }
            }
        }
    }
}

@Composable
private fun AppearanceAndDrawerSubView(
    settings: LauncherSettings,
    onUpdateShowHomeLabels: (Boolean) -> Unit,
    onUpdateShowDrawerLabels: (Boolean) -> Unit,
    onUpdateShowDockLabels: (Boolean) -> Unit,
    onUpdateIconLabelSizeSp: (Float) -> Unit,
    onUpdateShowAtAGlance: (Boolean) -> Unit,
    onUpdateShowRecentInDrawer: (Boolean) -> Unit,
    onUpdateAutoFocusSearch: (Boolean) -> Unit
) {
    val appStrings = LocalAppStrings.current
    SubViewScrollContainer {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SettingsCardBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SwitchSettingRow(
                    label = "Home Screen Icon Labels",
                    checked = settings.showHomeLabels,
                    testTag = "switch_home_labels",
                    onCheckedChange = onUpdateShowHomeLabels
                )
                SwitchSettingRow(
                    label = "App Drawer Icon Labels",
                    checked = settings.showDrawerLabels,
                    testTag = "switch_drawer_labels",
                    onCheckedChange = onUpdateShowDrawerLabels
                )
                SwitchSettingRow(
                    label = "Dock Icon Labels",
                    checked = settings.showDockLabels,
                    testTag = "switch_dock_labels",
                    onCheckedChange = onUpdateShowDockLabels
                )
                IconLabelSizeSettingBlock(
                    title = appStrings.iconLabelSizeTitle,
                    labelSizeSp = settings.customization.iconLabelSizeSp,
                    onUpdateIconLabelSizeSp = onUpdateIconLabelSizeSp,
                    sliderTestTag = "appearance_icon_label_size_slider"
                )
                SwitchSettingRow(
                    label = "At a Glance Clock & Date",
                    checked = settings.showAtAGlance,
                    testTag = "switch_at_a_glance",
                    onCheckedChange = onUpdateShowAtAGlance
                )
                SwitchSettingRow(
                    label = "Recent Apps in Drawer",
                    checked = settings.showRecentAppsInDrawer,
                    testTag = "switch_recent_apps",
                    onCheckedChange = onUpdateShowRecentInDrawer
                )
                SwitchSettingRow(
                    label = "Auto-Focus Drawer Search",
                    checked = settings.autoFocusDrawerSearch,
                    testTag = "switch_autofocus_search",
                    onCheckedChange = onUpdateAutoFocusSearch
                )
            }
        }
    }
}

@Composable
private fun IconLabelSizeSettingBlock(
    title: String,
    labelSizeSp: Float,
    onUpdateIconLabelSizeSp: (Float) -> Unit,
    sliderTestTag: String
) {
    val snappedSp = ((labelSizeSp * 2f).roundToInt() / 2f).coerceIn(8f, 18f)
    val labelValueText = if (snappedSp % 1f == 0f) {
        "${snappedSp.toInt()} sp"
    } else {
        String.format(java.util.Locale.US, "%.1f sp", snappedSp)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = GoogleSansFamily,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
            Text(
                text = labelValueText,
                fontFamily = GoogleSansTextFamily,
                style = MaterialTheme.typography.bodyMedium,
                color = SettingsSubtitleColor
            )
        }
        Slider(
            value = snappedSp,
            onValueChange = { raw ->
                val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(8f, 18f)
                onUpdateIconLabelSizeSp(snapped)
            },
            valueRange = 8f..18f,
            steps = 19,
            modifier = Modifier.testTag(sliderTestTag)
        )
    }
}

@Composable
private fun HiddenAppsSubView(
    hiddenApps: List<InstalledApp>,
    onUnhideApp: (String) -> Unit
) {
    SubViewScrollContainer {
        if (hiddenApps.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SettingsCardBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        tint = SettingsSubtitleColor,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No Hidden Apps",
                        fontFamily = GoogleSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Long-press any app in the drawer to hide it.",
                        fontFamily = GoogleSansTextFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SettingsSubtitleColor
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SettingsCardBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    hiddenApps.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = app.label,
                                fontFamily = GoogleSansFamily,
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onUnhideApp(app.packageName) }) {
                                Text(
                                    text = stringResource(R.string.unhide_app),
                                    fontFamily = GoogleSansFamily
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageSubView(
    selectedLanguage: AppLanguage,
    appStrings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    SubViewScrollContainer {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SettingsCardBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = appStrings.languageScreenHeader,
                    fontFamily = GoogleSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = appStrings.languageScreenSubtitle,
                    fontFamily = GoogleSansTextFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = SettingsSubtitleColor
                )
                Spacer(modifier = Modifier.height(14.dp))

                AppLanguage.entries.forEachIndexed { idx, lang ->
                    val isSelected = selectedLanguage == lang
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) Color(0xFF56A8FF).copy(alpha = 0.16f)
                                else Color.Transparent
                            )
                            .clickable { onSelectLanguage(lang) }
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .testTag("settings_language_${lang.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lang.nativeName,
                                fontFamily = GoogleSansFamily,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) Color(0xFF7AD4FF) else Color.White
                            )
                            if (lang != AppLanguage.ENGLISH) {
                                Text(
                                    text = if (lang.languageTag.isNotEmpty()) "${lang.englishName} (${lang.languageTag})" else lang.englishName,
                                    fontFamily = GoogleSansTextFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SettingsSubtitleColor
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = appStrings.statusActive,
                                tint = Color(0xFF7AD4FF),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (idx < AppLanguage.entries.lastIndex) {
                        HorizontalDivider(
                            color = SettingsDividerColor,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransparentWallpaperSubView(
    settings: LauncherSettings,
    onUpdateTransparentWallpaper: (Boolean) -> Unit,
    onUpdateWallpaperScrim: (Float) -> Unit,
    onOpenWallpaperPicker: () -> Unit
) {
    val enabled = settings.customization.transparentSystemWallpaper
    SubViewScrollContainer {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SettingsCardBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Transparent Home Wallpaper",
                            fontFamily = GoogleSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Uses Android's real system & live wallpaper directly behind CrystalOSLauncher without loading a second wallpaper image.",
                            fontFamily = GoogleSansTextFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = SettingsSubtitleColor
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = onUpdateTransparentWallpaper,
                        modifier = Modifier.testTag("switch_transparent_wallpaper")
                    )
                }

                HorizontalDivider(color = SettingsDividerColor)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Wallpaper Dim / Scrim",
                            fontFamily = GoogleSansFamily,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${(settings.wallpaperScrimAlpha * 100).roundToInt()}%",
                            fontFamily = GoogleSansTextFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SettingsSubtitleColor
                        )
                    }
                    Slider(
                        value = settings.wallpaperScrimAlpha.coerceIn(0f, 0.65f),
                        onValueChange = onUpdateWallpaperScrim,
                        valueRange = 0f..0.65f,
                        modifier = Modifier.testTag("transparent_wallpaper_scrim_slider")
                    )
                }

                FilledTonalButton(
                    onClick = onOpenWallpaperPicker,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transparent_wallpaper_system_picker_btn")
                ) {
                    Icon(Icons.Outlined.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Change System Wallpaper", fontFamily = GoogleSansFamily)
                }
            }
        }
    }
}

@Composable
private fun StepperSettingRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    testTagPrefix: String,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = GoogleSansFamily,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalIconButton(
                onClick = { if (value > min) onValueChange(value - 1) },
                enabled = value > min,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("${testTagPrefix}_minus")
            ) {
                Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label")
            }
            Text(
                text = value.toString(),
                fontFamily = GoogleSansFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.width(22.dp)
            )
            FilledTonalIconButton(
                onClick = { if (value < max) onValueChange(value + 1) },
                enabled = value < max,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("${testTagPrefix}_plus")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Increase $label")
            }
        }
    }
}

@Composable
private fun SwitchSettingRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontFamily = GoogleSansFamily,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
