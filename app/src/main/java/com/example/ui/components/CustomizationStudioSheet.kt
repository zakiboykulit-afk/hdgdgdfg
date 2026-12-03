package com.example.ui.components

import android.app.GrammaticalInflectionManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.system.CustomIconPackProfile
import com.example.data.system.CustomIconPackSelection
import com.example.data.system.InstalledApp
import com.example.data.system.SystemAppsRepository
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
import com.example.ui.customization.LockCardProfile
import com.example.ui.customization.LockClockStyle
import com.example.ui.customization.LockCornerShortcut
import com.example.ui.customization.LockDateFormat
import com.example.ui.customization.LockPasswordCodec
import com.example.ui.customization.LockTimeZonePresets
import com.example.ui.customization.MoonQualityMode
import com.example.ui.customization.SuperWallpaperCategory
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.customization.SuperWallpaperTimeMood
import com.example.ui.customization.ThemeAccentPalette
import com.example.ui.customization.ThemeMode
import com.example.ui.customization.ThemeSuitePreset
import com.example.ui.customization.ThemeSuites
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.fontFamilyFor
import com.example.ui.transition.AnimationConfig
import kotlin.math.roundToInt

enum class StudioTab(val title: String) {
    SUITES("Suites"),
    THEME("Theme & Font"),
    HOME("Home & Folders"),
    LOCK("Lock & AOD"),
    MOTION("Motion")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationStudioSheet(
    config: CustomizationConfig,
    animConfig: AnimationConfig,
    dockSlots: Int = 5,
    iconSizeScale: Float = 1.0f,
    allApps: List<InstalledApp> = emptyList(),
    iconVersion: Int = 0,
    appsRepository: SystemAppsRepository? = null,
    customIconPacks: List<CustomIconPackProfile> = emptyList(),
    installedIconPacks: List<com.example.data.system.InstalledIconPack> = emptyList(),
    detectedIconPackShape: com.example.data.system.IconPackShapeResult? = null,
    initialTab: StudioTab = StudioTab.SUITES,
    onUpdateConfig: (CustomizationConfig) -> Unit,
    onUpdateDockSlots: (Int) -> Unit = {},
    onUpdateIconScale: (Float) -> Unit = {},
    onApplySuite: (ThemeSuitePreset) -> Unit,
    onSelectIconPack: (String) -> Unit = {},
    onDetectAndApplyIconShape: () -> Unit = {},
    onApplyRandomIconPack: () -> Unit = {},
    onRefreshIconPacks: () -> Unit = {},
    onOpenCustomIconPackStudio: () -> Unit = {},
    onOpenLockEditMode: () -> Unit = {},
    onOpenAnimationLab: () -> Unit,
    onPreviewUnlockAnimation: () -> Unit = {},
    onLaunchLockPreview: (startInAod: Boolean, startScreenOff: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appStrings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker for Lock/AOD wallpaper
    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Throwable) {
            }
            onUpdateConfig(
                LockCardProfile.syncActiveProfile(
                    config.copy(
                        lockCustomPhotoUri = uri.toString(),
                        lockUseSystemWallpaper = false,
                        superWallpaper = SuperWallpaperPreset.NONE
                    )
                )
            )
        }
    }

    // Zero-permission Android Photo Picker for custom fingerprint PNG icon
    val pickFingerprintLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = runCatching {
                context.filesDir.listFiles { _, name -> name.startsWith("custom_fingerprint_") }
                    ?.forEach { it.delete() }
                val outFile = java.io.File(context.filesDir, "custom_fingerprint_${System.currentTimeMillis()}.png")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val bmp = android.graphics.BitmapFactory.decodeStream(input)
                    if (bmp != null) {
                        java.io.FileOutputStream(outFile).use { fos ->
                            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos)
                        }
                        outFile.absolutePath
                    } else null
                }
            }.getOrNull()
            if (!savedPath.isNullOrBlank()) {
                onUpdateConfig(
                    config.copy(
                        fingerprintCustomImagePath = savedPath,
                        fingerprintIconPreset = FingerprintIconPreset.CUSTOM_PNG
                    )
                )
                Toast.makeText(context, "Custom fingerprint PNG imported", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not decode selected PNG", Toast.LENGTH_SHORT).show()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appStrings.studioTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = appStrings.studioSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { onUpdateConfig(CustomizationConfig.DEFAULT) },
                    modifier = Modifier.testTag("studio_reset_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(appStrings.studioReset)
                }
            }

            // Category Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTab.ordinal,
                edgePadding = 16.dp,
                containerColor = Color.Transparent,
                divider = {}
            ) {
                StudioTab.entries.forEach { tab ->
                    val tabLabel = when (tab) {
                        StudioTab.SUITES -> appStrings.tabSuites
                        StudioTab.THEME -> appStrings.tabThemeFont
                        StudioTab.HOME -> appStrings.tabHomeFolders
                        StudioTab.LOCK -> appStrings.tabLockAod
                        StudioTab.MOTION -> appStrings.tabMotion
                    }
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(tabLabel) },
                        modifier = Modifier.testTag("studio_tab_${tab.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    StudioTab.SUITES -> SuitesTabContent(
                        config = config,
                        iconSizeScale = iconSizeScale,
                        detectedIconPackShape = detectedIconPackShape,
                        onApplySuite = onApplySuite,
                        onExportJson = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("CrystalOSTheme", config.toJsonString()))
                            Toast.makeText(context, "Theme code copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        onOpenImport = {
                            importJsonText = ""
                            showImportDialog = true
                        }
                    )

                    StudioTab.THEME -> ThemeAndFontTabContent(
                        config = config,
                        onUpdateConfig = { updated ->
                            if (updated.grammaticalGender != config.grammaticalGender &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                            ) {
                                try {
                                    val gim = context.getSystemService(GrammaticalInflectionManager::class.java)
                                    gim?.setRequestedApplicationGrammaticalGender(updated.grammaticalGender.apiValue)
                                } catch (_: Throwable) {
                                }
                            }
                            onUpdateConfig(updated)
                        },
                        onOpenSystemLocale = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_LOCALE_SETTINGS))
                            } catch (_: Throwable) {
                            }
                        }
                    )

                    StudioTab.HOME -> HomeAndFoldersTabContent(
                        config = config,
                        dockSlots = dockSlots,
                        iconSizeScale = iconSizeScale,
                        allApps = allApps,
                        iconVersion = iconVersion,
                        appsRepository = appsRepository,
                        customIconPacks = customIconPacks,
                        installedIconPacks = installedIconPacks,
                        detectedIconPackShape = detectedIconPackShape,
                        onUpdateConfig = onUpdateConfig,
                        onUpdateDockSlots = onUpdateDockSlots,
                        onUpdateIconScale = onUpdateIconScale,
                        onSelectIconPack = onSelectIconPack,
                        onDetectAndApplyIconShape = onDetectAndApplyIconShape,
                        onApplyRandomIconPack = onApplyRandomIconPack,
                        onRefreshIconPacks = onRefreshIconPacks,
                        onOpenCustomIconPackStudio = {
                            onDismiss()
                            onOpenCustomIconPackStudio()
                        },
                        onPreviewUnlockAnimation = onPreviewUnlockAnimation
                    )

                    StudioTab.LOCK -> LockAndAodTabContent(
                        config = config,
                        onUpdateConfig = { updated ->
                            onUpdateConfig(LockCardProfile.syncActiveProfile(updated))
                        },
                        onOpenLockEditMode = onOpenLockEditMode,
                        onPickLockPhoto = {
                            pickPhotoLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearLockPhoto = {
                            onUpdateConfig(
                                LockCardProfile.syncActiveProfile(
                                    config.copy(
                                        lockCustomPhotoUri = "",
                                        lockUseSystemWallpaper = false
                                    )
                                )
                            )
                        },
                        onPickFingerprintPng = {
                            pickFingerprintLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearFingerprintPng = {
                            runCatching {
                                context.filesDir.listFiles { _, name -> name.startsWith("custom_fingerprint_") }
                                    ?.forEach { it.delete() }
                            }
                            onUpdateConfig(
                                config.copy(
                                    fingerprintCustomImagePath = "",
                                    fingerprintIconPreset = FingerprintIconPreset.ORIGINAL
                                )
                            )
                        },
                        onLaunchLockPreview = { aod, screenOff ->
                            onDismiss()
                            onLaunchLockPreview(aod, screenOff)
                        },
                        onOpenAccessibility = {
                            com.example.service.SystemGestureHelper.openAccessibilitySettings(context)
                        },
                        onOpenSystemSecurity = {
                            try {
                                context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                            } catch (_: Throwable) {
                            }
                        }
                    )

                    StudioTab.MOTION -> MotionTabContent(
                        config = config,
                        onUpdateConfig = onUpdateConfig,
                        animConfig = animConfig,
                        onOpenAnimationLab = {
                            onDismiss()
                            onOpenAnimationLab()
                        }
                    )
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Theme Code") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste a shared CrystalOSLauncher JSON theme code below:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = importJsonText,
                        onValueChange = { importJsonText = it },
                        minLines = 3,
                        maxLines = 6,
                        placeholder = { Text("{\"themeMode\": ...}") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = CustomizationConfig.fromJsonString(
                            importJsonText,
                            preservePhotoUri = config.lockCustomPhotoUri,
                            preserveFingerprintPath = config.fingerprintCustomImagePath
                        )
                        if (parsed != null) {
                            onUpdateConfig(parsed)
                            showImportDialog = false
                            Toast.makeText(context, "Theme applied", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Invalid theme code", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SuitesTabContent(
    config: CustomizationConfig,
    iconSizeScale: Float,
    detectedIconPackShape: com.example.data.system.IconPackShapeResult?,
    onApplySuite: (ThemeSuitePreset) -> Unit,
    onExportJson: () -> Unit,
    onOpenImport: () -> Unit
) {
    SuitesDualPreviewCard(
        config = config,
        iconSizeScale = iconSizeScale,
        detectedShape = detectedIconPackShape
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = "Complete Theme Suites",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary
    )
    ThemeSuites.ALL.forEach { suite ->
        val isActive = config.copy(lockCustomPhotoUri = "") == suite.config.copy(lockCustomPhotoUri = "")
        Surface(
            onClick = { onApplySuite(suite) },
            shape = RoundedCornerShape(18.dp),
            color = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("suite_${suite.id}")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(suite.config.accentPalette.previewHex)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isActive) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Active suite",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = suite.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = suite.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    StudioCard(title = "Share & Backup Theme Setup") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilledTonalButton(
                onClick = onExportJson,
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_export_json")
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copy Code")
            }
            OutlinedButton(
                onClick = onOpenImport,
                modifier = Modifier
                    .weight(1f)
                    .testTag("studio_import_json")
            ) {
                Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import")
            }
        }
    }
}

@Composable
private fun ThemeAndFontTabContent(
    config: CustomizationConfig,
    onUpdateConfig: (CustomizationConfig) -> Unit,
    onOpenSystemLocale: () -> Unit
) {
    ThemeAndFontPreviewCard(config = config)
    StudioCard(title = "Theme Mode & Dynamic Colors") {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                    selected = config.themeMode == mode,
                    onClick = { onUpdateConfig(config.copy(themeMode = mode)) },
                    shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                    modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                ) {
                    Text(mode.displayName)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeAccentPalette.entries.forEach { palette ->
                FilterChip(
                    selected = config.accentPalette == palette,
                    onClick = { onUpdateConfig(config.copy(accentPalette = palette)) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(palette.previewHex))
                        )
                    },
                    label = { Text(palette.displayName) },
                    modifier = Modifier.testTag("palette_${palette.name.lowercase()}")
                )
            }
        }
    }

    StudioCard(title = "System Fonts & Scale") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppFontOption.entries.forEach { font ->
                FilterChip(
                    selected = config.appFont == font,
                    onClick = { onUpdateConfig(config.copy(appFont = font)) },
                    label = {
                        Text(
                            text = font.displayName,
                            fontFamily = fontFamilyFor(font)
                        )
                    },
                    modifier = Modifier.testTag("font_${font.name.lowercase()}")
                )
            }
        }

        StudioSliderRow(
            label = "Font Scale",
            valueText = "${(config.fontScale * 100).roundToInt()}%",
            value = config.fontScale,
            valueRange = 0.85f..1.25f,
            onValueChange = { onUpdateConfig(config.copy(fontScale = it)) }
        )

        val weightLabels = listOf("Regular", "Medium", "Bold")
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            weightLabels.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = config.fontWeightBias == idx,
                    onClick = { onUpdateConfig(config.copy(fontWeightBias = idx)) },
                    shape = SegmentedButtonDefaults.itemShape(idx, weightLabels.size)
                ) {
                    Text(label)
                }
            }
        }
    }

    val appStrings = LocalAppStrings.current
    StudioCard(title = appStrings.appLanguageCardTitle) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = config.appLanguage == lang,
                    onClick = { onUpdateConfig(config.copy(appLanguage = lang)) },
                    label = {
                        Text(
                            text = if (lang == AppLanguage.SYSTEM || lang == AppLanguage.ENGLISH) {
                                lang.nativeName
                            } else {
                                "${lang.nativeName} · ${lang.englishName}"
                            }
                        )
                    },
                    modifier = Modifier.testTag("app_language_${lang.name.lowercase()}")
                )
            }
        }
    }

    StudioCard(title = appStrings.languageGenderCardTitle) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GrammaticalGenderPref.entries.forEach { pref ->
                FilterChip(
                    selected = config.grammaticalGender == pref,
                    onClick = { onUpdateConfig(config.copy(grammaticalGender = pref)) },
                    label = { Text(pref.displayName) },
                    modifier = Modifier.testTag("gender_${pref.name.lowercase()}")
                )
            }
        }
        OutlinedButton(
            onClick = onOpenSystemLocale,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(appStrings.systemLanguageSettingsBtn)
        }
    }
}

@Composable
private fun HomeAndFoldersTabContent(
    config: CustomizationConfig,
    dockSlots: Int,
    iconSizeScale: Float,
    allApps: List<InstalledApp>,
    iconVersion: Int,
    appsRepository: SystemAppsRepository?,
    customIconPacks: List<CustomIconPackProfile>,
    installedIconPacks: List<com.example.data.system.InstalledIconPack>,
    detectedIconPackShape: com.example.data.system.IconPackShapeResult?,
    onUpdateConfig: (CustomizationConfig) -> Unit,
    onUpdateDockSlots: (Int) -> Unit,
    onUpdateIconScale: (Float) -> Unit,
    onSelectIconPack: (String) -> Unit,
    onDetectAndApplyIconShape: () -> Unit,
    onApplyRandomIconPack: () -> Unit,
    onRefreshIconPacks: () -> Unit,
    onOpenCustomIconPackStudio: () -> Unit,
    onPreviewUnlockAnimation: () -> Unit
) {
    val appStrings = LocalAppStrings.current
    CombinedHomeGridDockPreviewCard(
        config = config,
        iconSizeScale = iconSizeScale,
        detectedShape = detectedIconPackShape
    )

    StudioCard(title = "Entire Home Screen Padding & Vertical Position") {
        StudioSliderRow(
            label = "Entire Screen Horizontal Padding",
            valueText = "${config.homeScreenPaddingHorizontalDp.roundToInt()} dp",
            value = config.homeScreenPaddingHorizontalDp,
            valueRange = 0f..48f,
            onValueChange = { onUpdateConfig(config.copy(homeScreenPaddingHorizontalDp = it)) }
        )
        StudioSliderRow(
            label = "Entire Screen Vertical Padding",
            valueText = "${config.homeScreenPaddingVerticalDp.roundToInt()} dp",
            value = config.homeScreenPaddingVerticalDp,
            valueRange = 0f..64f,
            onValueChange = { onUpdateConfig(config.copy(homeScreenPaddingVerticalDp = it)) }
        )
        StudioSliderRow(
            label = "Home Screen Vertical Position",
            valueText = formatSignedDp(config.homeGridVerticalOffsetDp),
            value = config.homeGridVerticalOffsetDp,
            valueRange = -120f..120f,
            onValueChange = { onUpdateConfig(config.copy(homeGridVerticalOffsetDp = it)) }
        )
        StudioSliderRow(
            label = "Grid Inner Horizontal Margin",
            valueText = "${config.homeGridPaddingHorizontalDp.roundToInt()} dp",
            value = config.homeGridPaddingHorizontalDp,
            valueRange = 0f..48f,
            onValueChange = { onUpdateConfig(config.copy(homeGridPaddingHorizontalDp = it)) }
        )
        StudioSliderRow(
            label = "Grid Inner Vertical Margin",
            valueText = "${config.homeGridPaddingVerticalDp.roundToInt()} dp",
            value = config.homeGridPaddingVerticalDp,
            valueRange = 0f..36f,
            onValueChange = { onUpdateConfig(config.copy(homeGridPaddingVerticalDp = it)) }
        )
    }

    StudioCard(title = "Custom Icon Size & Shape Mask") {
        IconSizeAndCornerPreviewCard(
            config = config,
            iconSizeScale = iconSizeScale,
            detectedShape = detectedIconPackShape
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("detected_icon_shape_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val detectedLabel = if (detectedIconPackShape != null) {
                        val cornerSuffix = if (detectedIconPackShape.category == com.example.data.system.DetectedShapeCategory.TEARDROP) {
                            " (${detectedIconPackShape.teardropCorner.displayName})"
                        } else ""
                        "Detected: ${detectedIconPackShape.category.displayName}$cornerSuffix"
                    } else {
                        "Analyzing installed icons…"
                    }
                    Text(
                        text = detectedLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    val meta = if (detectedIconPackShape != null) {
                        val confPct = (detectedIconPackShape.confidence * 100).roundToInt()
                        "${detectedIconPackShape.source} · $confPct% match · ${detectedIconPackShape.sampleCount} sampled"
                    } else {
                        "Inspects active icon pack mask or system adaptive masks"
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                }
                FilledTonalButton(
                    onClick = onDetectAndApplyIconShape,
                    modifier = Modifier.testTag("detect_apply_icon_shape_button")
                ) {
                    Text(
                        if (config.iconShapeMask == IconShapeMask.MATCH_PACK) "Re-Detect"
                        else "Match Pack"
                    )
                }
            }
        }
        StudioSliderRow(
            label = "Icon Size",
            valueText = "${(iconSizeScale * 100).roundToInt()}%",
            value = iconSizeScale,
            valueRange = 0.65f..1.45f,
            onValueChange = onUpdateIconScale
        )
        val roundedLabelSp = ((config.iconLabelSizeSp * 2f).roundToInt() / 2f).coerceIn(8f, 18f)
        val labelSpText = if (roundedLabelSp % 1f == 0f) {
            "${roundedLabelSp.toInt()} sp"
        } else {
            String.format(java.util.Locale.US, "%.1f sp", roundedLabelSp)
        }
        StudioSliderRow(
            label = appStrings.iconLabelSizeTitle,
            valueText = labelSpText,
            value = roundedLabelSp,
            valueRange = 8f..18f,
            steps = 19,
            onValueChange = { raw ->
                val snapped = ((raw * 2f).roundToInt() / 2f).coerceIn(8f, 18f)
                onUpdateConfig(config.copy(iconLabelSizeSp = snapped))
            }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconShapeMask.entries.forEach { shape ->
                val chipLabel = if (shape == IconShapeMask.MATCH_PACK && detectedIconPackShape != null) {
                    "Auto (${detectedIconPackShape.category.displayName})"
                } else {
                    shape.displayName
                }
                FilterChip(
                    selected = config.iconShapeMask == shape,
                    onClick = { onUpdateConfig(config.copy(iconShapeMask = shape)) },
                    label = { Text(chipLabel) },
                    modifier = Modifier.testTag("icon_shape_${shape.name.lowercase()}")
                )
            }
        }
        StudioSliderRow(
            label = "Custom Icon Corner Radius",
            valueText = "${config.iconCornerRadiusPercent.roundToInt()}%",
            value = config.iconCornerRadiusPercent,
            valueRange = 0f..50f,
            onValueChange = {
                onUpdateConfig(
                    config.copy(
                        iconShapeMask = IconShapeMask.CUSTOM,
                        iconCornerRadiusPercent = it
                    )
                )
            }
        )
    }

    StudioCard(title = "App Background (Icon Color & Gradient)") {
        Text(
            text = "Copies each app icon's background color or gradient behind the icon so resized tiles (1×2, 2×1, 2×2, 4×2, 2×4) fill seamlessly while keeping labels clean below.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        StudioSwitchRow(
            label = "Copy App Icon Color or Gradient",
            checked = config.appBackgroundEnabled,
            onCheckedChange = { onUpdateConfig(config.copy(appBackgroundEnabled = it)) }
        )
        if (config.appBackgroundEnabled) {
            StudioSliderRow(
                label = "App Background Opacity",
                valueText = "${(config.appBackgroundOpacity * 100).roundToInt()}%",
                value = config.appBackgroundOpacity,
                valueRange = 0.20f..1.0f,
                onValueChange = { onUpdateConfig(config.copy(appBackgroundOpacity = it)) }
            )
        }
    }

    StudioCard(title = "Custom & Installed Icon Packs (${allApps.size} Apps)") {
        Text(
            text = "Build your own icon pack using every real app on your device (Gallery PNGs, custom colors, or installed Nova/ADW icon packs).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (appsRepository != null && allApps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                allApps.take(8).forEach { app ->
                    val bmp = remember(app.componentKey, iconVersion) {
                        appsRepository.getIcon(app)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(48.dp)
                    ) {
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = app.label,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        androidx.compose.material3.Button(
            onClick = onOpenCustomIconPackStudio,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_custom_icon_pack_studio_button")
        ) {
            Text("Open Custom Icon Pack Studio (${allApps.size} Apps)")
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onApplyRandomIconPack,
                modifier = Modifier.weight(1f)
            ) {
                Text("Random Icon Pack")
            }
            OutlinedButton(
                onClick = onRefreshIconPacks,
                modifier = Modifier.weight(1f)
            ) {
                Text("Refresh Packs")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = config.selectedIconPackPackage.isBlank(),
                onClick = { onSelectIconPack("") },
                label = { Text("System Default") }
            )
            customIconPacks.forEach { pack ->
                val selectionKey = CustomIconPackSelection.toSelectionKey(pack.id)
                FilterChip(
                    selected = config.selectedIconPackPackage == selectionKey,
                    onClick = { onSelectIconPack(selectionKey) },
                    label = { Text("${pack.name} (${pack.customizedCount})") },
                    modifier = Modifier.testTag("studio_custom_pack_${pack.id}")
                )
            }
            installedIconPacks.forEach { pack ->
                val shapeTag = pack.detectedShape?.category?.displayName
                val chipText = if (shapeTag != null) "${pack.label} · $shapeTag" else pack.label
                FilterChip(
                    selected = config.selectedIconPackPackage == pack.packageName,
                    onClick = { onSelectIconPack(pack.packageName) },
                    label = { Text(chipText) },
                    modifier = Modifier.testTag("icon_pack_${pack.packageName}")
                )
            }
        }
    }

    StudioCard(title = "Home Pages & Scroll Effects") {
        PageAndUnlockPreviewCard(config = config, detectedShape = detectedIconPackShape)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HomePageTransition.entries.forEach { fx ->
                FilterChip(
                    selected = config.homePageTransition == fx,
                    onClick = { onUpdateConfig(config.copy(homePageTransition = fx)) },
                    label = { Text(fx.displayName) }
                )
            }
        }

        StudioSwitchRow(
            label = "Infinite Loop Page Scroll",
            checked = config.infiniteHomeScroll,
            onCheckedChange = { onUpdateConfig(config.copy(infiniteHomeScroll = it)) }
        )
    }

    StudioCard(title = "Home Unlock Entrance Animation") {
        Text(
            text = "Cascades icons, header & dock smoothly when unlocking to Home",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HomeUnlockAnimationStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.homeUnlockAnimation == style,
                    onClick = { onUpdateConfig(config.copy(homeUnlockAnimation = style)) },
                    label = { Text(style.displayName) },
                    modifier = Modifier.testTag("unlock_anim_${style.name.lowercase()}")
                )
            }
        }
        StudioSwitchRow(
            label = "Unlock Icon Motion Blur",
            checked = config.homeUnlockMotionBlur,
            onCheckedChange = { onUpdateConfig(config.copy(homeUnlockMotionBlur = it)) }
        )
        CustomTransitionSpeedControls(
            config = config,
            onUpdateConfig = onUpdateConfig
        )
        FilledTonalButton(
            onClick = onPreviewUnlockAnimation,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("studio_preview_unlock_button")
        ) {
            Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Preview Unlock Animation")
        }
    }

    StudioCard(title = "Dock & App Drawer Styling") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DockStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.dockStyle == style,
                    onClick = { onUpdateConfig(config.copy(dockStyle = style)) },
                    label = { Text(style.displayName) }
                )
            }
        }

        Text("Dock App Count", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (1..6).forEach { count ->
                FilterChip(
                    selected = dockSlots == count,
                    onClick = { onUpdateDockSlots(count) },
                    label = { Text(if (count == 1) "1 app" else "$count apps") },
                    modifier = Modifier.testTag("dock_slots_chip_$count")
                )
            }
        }

        StudioSliderRow(
            label = "Dock Horizontal Padding",
            valueText = "${config.dockPaddingHorizontalDp.roundToInt()} dp",
            value = config.dockPaddingHorizontalDp,
            valueRange = 0f..48f,
            onValueChange = { onUpdateConfig(config.copy(dockPaddingHorizontalDp = it)) }
        )
        StudioSliderRow(
            label = "Dock Vertical Padding",
            valueText = "${config.dockPaddingVerticalDp.roundToInt()} dp",
            value = config.dockPaddingVerticalDp,
            valueRange = 0f..28f,
            onValueChange = { onUpdateConfig(config.copy(dockPaddingVerticalDp = it)) }
        )
        StudioSliderRow(
            label = "Separated Dock Vertical Position",
            valueText = formatSignedDp(config.dockVerticalOffsetDp),
            value = config.dockVerticalOffsetDp,
            valueRange = -120f..120f,
            onValueChange = { onUpdateConfig(config.copy(dockVerticalOffsetDp = it)) }
        )
        StudioSliderRow(
            label = "Dock Corner Radius",
            valueText = "${config.dockCornerDp.roundToInt()} dp",
            value = config.dockCornerDp,
            valueRange = 0f..36f,
            onValueChange = { onUpdateConfig(config.copy(dockCornerDp = it)) }
        )
        StudioSliderRow(
            label = "Dock Surface Opacity",
            valueText = "${(config.dockOpacity * 100).roundToInt()}%",
            value = config.dockOpacity,
            valueRange = 0f..0.95f,
            onValueChange = { onUpdateConfig(config.copy(dockOpacity = it)) }
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            DrawerStyle.entries.forEachIndexed { idx, style ->
                SegmentedButton(
                    selected = config.drawerStyle == style,
                    onClick = { onUpdateConfig(config.copy(drawerStyle = style)) },
                    shape = SegmentedButtonDefaults.itemShape(idx, DrawerStyle.entries.size)
                ) {
                    Text(style.displayName)
                }
            }
        }
        StudioSliderRow(
            label = "Drawer Surface Opacity",
            valueText = "${(config.drawerOpacity * 100).roundToInt()}%",
            value = config.drawerOpacity,
            valueRange = 0.60f..1.0f,
            onValueChange = { onUpdateConfig(config.copy(drawerOpacity = it)) }
        )
        StudioSliderRow(
            label = "Display Corner Radius",
            valueText = "${config.screenCornerDp.roundToInt()} dp",
            value = config.screenCornerDp,
            valueRange = 0f..44f,
            onValueChange = { onUpdateConfig(config.copy(screenCornerDp = it)) }
        )
    }

    StudioCard(title = "Folders & Widgets") {
        FolderAndWidgetPreviewCard(
            config = config,
            iconSizeScale = iconSizeScale,
            detectedShape = detectedIconPackShape
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FolderCoverStyle.entries.forEach { cover ->
                FilterChip(
                    selected = config.folderCoverStyle == cover,
                    onClick = { onUpdateConfig(config.copy(folderCoverStyle = cover)) },
                    label = { Text("Cover: ${cover.displayName}") }
                )
            }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            FolderOpenStyle.entries.forEachIndexed { idx, style ->
                SegmentedButton(
                    selected = config.folderOpenStyle == style,
                    onClick = { onUpdateConfig(config.copy(folderOpenStyle = style)) },
                    shape = SegmentedButtonDefaults.itemShape(idx, FolderOpenStyle.entries.size)
                ) {
                    Text(style.displayName)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(2, 3, 4).forEach { cols ->
                FilterChip(
                    selected = config.folderGridCols == cols,
                    onClick = { onUpdateConfig(config.copy(folderGridCols = cols)) },
                    label = { Text("${cols}×$cols Folder") }
                )
            }
        }

        StudioSliderRow(
            label = "Folder Corner Radius",
            valueText = "${config.folderCornerDp.roundToInt()} dp",
            value = config.folderCornerDp,
            valueRange = 8f..32f,
            onValueChange = { onUpdateConfig(config.copy(folderCornerDp = it)) }
        )
        StudioSliderRow(
            label = "Widget Corner Radius",
            valueText = "${config.widgetCornerDp.roundToInt()} dp",
            value = config.widgetCornerDp,
            valueRange = 0f..32f,
            onValueChange = { onUpdateConfig(config.copy(widgetCornerDp = it)) }
        )
        StudioSliderRow(
            label = "Widget Frosted Backing",
            valueText = "${(config.widgetBackdropAlpha * 100).roundToInt()}%",
            value = config.widgetBackdropAlpha,
            valueRange = 0f..0.65f,
            onValueChange = { onUpdateConfig(config.copy(widgetBackdropAlpha = it)) }
        )
    }
}

@Composable
private fun LockAndAodTabContent(
    config: CustomizationConfig,
    onUpdateConfig: (CustomizationConfig) -> Unit,
    onOpenLockEditMode: () -> Unit,
    onPickLockPhoto: () -> Unit,
    onClearLockPhoto: () -> Unit,
    onPickFingerprintPng: () -> Unit,
    onClearFingerprintPng: () -> Unit,
    onLaunchLockPreview: (Boolean, Boolean) -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenSystemSecurity: () -> Unit
) {
    val context = LocalContext.current
    val accessibilityEnabled = com.example.service.FolioLockAccessibilityService.isServiceEnabled(context)
    var showPasswordSetupDialog by remember { mutableStateOf(false) }

    DualLockAndAodShrinkPreviewCard(
        config = config,
        onOpenLockPreview = { onLaunchLockPreview(false, false) },
        onOpenAodPreview = { onLaunchLockPreview(true, false) }
    )

    androidx.compose.material3.Button(
        onClick = onOpenLockEditMode,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("studio_customize_lock_button")
    ) {
        Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text("Customize Lock Screen")
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilledTonalButton(
            onClick = { onLaunchLockPreview(false, false) },
            modifier = Modifier
                .weight(1f)
                .testTag("launch_lock_screen_button")
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Lock View")
        }
        OutlinedButton(
            onClick = { onLaunchLockPreview(true, false) },
            enabled = config.aodEnabled,
            modifier = Modifier
                .weight(1f)
                .testTag("launch_aod_screen_button")
        ) {
            Icon(Icons.Outlined.NightsStay, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("AOD View")
        }
    }
    OutlinedButton(
        onClick = { onLaunchLockPreview(true, true) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("launch_screen_off_aod_button")
    ) {
        Text("Screen-Off → Auto AOD")
    }

    var selectedSuperCategory by remember { mutableStateOf<SuperWallpaperCategory?>(null) }

    StudioCard(title = "CrystalOS Super Wallpapers (18 Live 3D Scenes)") {
        Text(
            text = config.superWallpaper.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedSuperCategory == null,
                onClick = { selectedSuperCategory = null },
                label = { Text("All (18)") }
            )
            listOf(
                SuperWallpaperCategory.MOUNTAIN_NATURE,
                SuperWallpaperCategory.COSMOS_PLANETS,
                SuperWallpaperCategory.GEOMETRY_CYBER
            ).forEach { cat ->
                FilterChip(
                    selected = selectedSuperCategory == cat,
                    onClick = { selectedSuperCategory = cat },
                    label = { Text(cat.displayName) }
                )
            }
        }
        val visiblePresets = remember(selectedSuperCategory) {
            when (selectedSuperCategory) {
                null -> SuperWallpaperPreset.entries
                else -> listOf(SuperWallpaperPreset.NONE) +
                    SuperWallpaperPreset.entries.filter { it.category == selectedSuperCategory }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visiblePresets.forEach { preset ->
                FilterChip(
                    selected = config.superWallpaper == preset,
                    onClick = {
                        val updated = if (preset.isProceduralPlanet && config.superWallpaper == SuperWallpaperPreset.NONE) {
                            config.copy(
                                superWallpaper = preset,
                                lockCustomPhotoUri = "",
                                lockClockStyle = LockClockStyle.LUNAR_MINIMAL,
                                lockClockWidthScale = 1.0f,
                                lockClockHeightScale = 1.0f,
                                lockClockWeight = 200,
                                lockClockOpacity = 0.92f
                            )
                        } else {
                            config.copy(
                                superWallpaper = preset,
                                lockCustomPhotoUri = if (preset != SuperWallpaperPreset.NONE) "" else config.lockCustomPhotoUri
                            )
                        }
                        onUpdateConfig(updated)
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(preset.swatchColorHex))
                        )
                    },
                    label = { Text(preset.displayName) },
                    modifier = Modifier.testTag("super_wallpaper_chip_${preset.name.lowercase()}")
                )
            }
        }

        if (config.superWallpaper != SuperWallpaperPreset.NONE) {
            Text(
                text = when (config.superWallpaper.category) {
                    SuperWallpaperCategory.MOUNTAIN_NATURE -> "Atmosphere & Lighting"
                    SuperWallpaperCategory.GEOMETRY_CYBER -> "Crystal & Ambient Light"
                    else -> "Planetary Lighting"
                },
                style = MaterialTheme.typography.labelMedium
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SuperWallpaperTimeMood.entries.forEach { mood ->
                    FilterChip(
                        selected = config.superWallpaperTimeMood == mood,
                        onClick = { onUpdateConfig(config.copy(superWallpaperTimeMood = mood)) },
                        label = { Text(mood.displayName) },
                        modifier = Modifier.testTag("super_wallpaper_mood_${mood.name.lowercase()}")
                    )
                }
            }

            Text(
                text = "Render Quality (Crisp · Zero Blur)",
                style = MaterialTheme.typography.labelMedium
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MoonQualityMode.entries.forEach { mode ->
                    FilterChip(
                        selected = config.moonQualityMode == mode,
                        onClick = { onUpdateConfig(config.copy(moonQualityMode = mode)) },
                        label = { Text(mode.displayName) },
                        modifier = Modifier.testTag("moon_quality_chip_${mode.name.lowercase()}")
                    )
                }
            }
            Text(
                text = config.moonQualityMode.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            StudioSwitchRow(
                label = when (config.superWallpaper.category) {
                    SuperWallpaperCategory.COSMOS_PLANETS -> "Razor-Sharp 3D Orbit Fly-Through (Unlock)"
                    SuperWallpaperCategory.GEOMETRY_CYBER -> "Razor-Sharp 3D Depth Fly-Through (Unlock)"
                    else -> "Razor-Sharp 3D Summit Fly-Through (Unlock)"
                },
                checked = config.superWallpaperNoBlur,
                onCheckedChange = { onUpdateConfig(config.copy(superWallpaperNoBlur = it)) }
            )
        }
        CustomTransitionSpeedControls(
            config = config,
            onUpdateConfig = onUpdateConfig
        )
    }

    StudioCard(title = "Lock Clock Style, Geometry, Blur & Opacity") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LockClockStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.lockClockStyle == style,
                    onClick = {
                        val updated = when {
                            style == LockClockStyle.IOS_LONG && config.lockClockStyle != LockClockStyle.IOS_LONG -> config.copy(
                                lockClockStyle = style,
                                lockClockFont = AppFontOption.ANTONIO,
                                lockClockWidthScale = 1.0f,
                                lockClockHeightScale = 1.0f,
                                lockClockWeight = 700,
                                lockClockOpacity = 0.96f,
                                lockShowTimeZoneLabel = true
                            )
                            style == LockClockStyle.TALL_GLASS && config.lockClockStyle != LockClockStyle.TALL_GLASS -> config.copy(
                                lockClockStyle = style,
                                lockClockWidthScale = 0.94f,
                                lockClockHeightScale = 1.55f,
                                lockClockWeight = 300,
                                lockClockOpacity = 0.80f
                            )
                            style == LockClockStyle.LUNAR_MINIMAL && config.lockClockStyle != LockClockStyle.LUNAR_MINIMAL -> config.copy(
                                lockClockStyle = style,
                                lockClockWidthScale = 1.0f,
                                lockClockHeightScale = 1.0f,
                                lockClockWeight = 200,
                                lockClockOpacity = 0.92f
                            )
                            else -> config.copy(lockClockStyle = style)
                        }
                        onUpdateConfig(updated)
                    },
                    label = { Text(style.displayName) },
                    modifier = Modifier.testTag("lock_clock_style_${style.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppFontOption.entries.forEach { font ->
                FilterChip(
                    selected = config.lockClockFont == font,
                    onClick = { onUpdateConfig(config.copy(lockClockFont = font)) },
                    label = { Text(font.displayName, fontFamily = fontFamilyFor(font)) }
                )
            }
        }

        val clockColors = listOf(
            0xFFFFFFFFL,
            0xFFD5E1DFL,
            0xFFF2DFCEL,
            0xFFCDE5F7L,
            0xFFEADDFFL,
            0xFFC4EED0L,
            0xFFFFD8C8L,
            0xFF20242AL
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            clockColors.forEach { hex ->
                val selected = config.lockClockColorHex == hex
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                        .clickable { onUpdateConfig(config.copy(lockClockColorHex = hex)) }
                )
            }
        }

        StudioSliderRow(
            label = "Clock Size",
            valueText = "${(config.lockClockSizeScale * 100).roundToInt()}%",
            value = config.lockClockSizeScale,
            valueRange = 0.65f..1.60f,
            onValueChange = { onUpdateConfig(config.copy(lockClockSizeScale = it)) }
        )

        StudioSliderRow(
            label = "Clock Width",
            valueText = "${(config.lockClockWidthScale * 100).roundToInt()}%",
            value = config.lockClockWidthScale,
            valueRange = 0.55f..1.65f,
            onValueChange = { onUpdateConfig(config.copy(lockClockWidthScale = it)) }
        )

        StudioSliderRow(
            label = "Clock Height (Stretch)",
            valueText = "${(config.lockClockHeightScale * 100).roundToInt()}%",
            value = config.lockClockHeightScale.coerceIn(0.70f, 2.50f),
            valueRange = 0.70f..2.50f,
            onValueChange = { onUpdateConfig(config.copy(lockClockHeightScale = it)) }
        )

        StudioSliderRow(
            label = "Clock Font Weight",
            valueText = "${config.lockClockWeight}",
            value = config.lockClockWeight.toFloat(),
            valueRange = 100f..900f,
            onValueChange = {
                val snapped = ((it / 50f).roundToInt() * 50).coerceIn(100, 900)
                onUpdateConfig(config.copy(lockClockWeight = snapped))
            }
        )

        StudioSliderRow(
            label = "Clock Opacity",
            valueText = "${(config.lockClockOpacity * 100).roundToInt()}%",
            value = config.lockClockOpacity,
            valueRange = 0.15f..1.0f,
            onValueChange = { onUpdateConfig(config.copy(lockClockOpacity = it)) }
        )

        StudioSliderRow(
            label = "Clock Text Blur",
            valueText = "${config.lockClockBlurDp.roundToInt()} dp",
            value = config.lockClockBlurDp,
            valueRange = 0f..20f,
            onValueChange = { onUpdateConfig(config.copy(lockClockBlurDp = it)) }
        )

        Text(
            text = "Clock Time Zone Offset",
            style = MaterialTheme.typography.labelMedium
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LockTimeZonePresets.options.forEach { (zoneId, label) ->
                FilterChip(
                    selected = config.lockClockTimeZoneId == zoneId,
                    onClick = {
                        onUpdateConfig(
                            config.copy(
                                lockClockTimeZoneId = zoneId,
                                lockShowTimeZoneLabel = if (zoneId.isNotEmpty()) true else config.lockShowTimeZoneLabel
                            )
                        )
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("lock_clock_tz_${label.lowercase().replace(" ", "_")}")
                )
            }
        }
        StudioSwitchRow(
            label = "Show Timezone Label Below Clock",
            checked = config.lockShowTimeZoneLabel || config.lockClockTimeZoneId.isNotBlank(),
            onCheckedChange = { enabled ->
                onUpdateConfig(
                    config.copy(
                        lockShowTimeZoneLabel = enabled,
                        lockClockTimeZoneId = if (!enabled) "" else config.lockClockTimeZoneId
                    )
                )
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LockDateFormat.entries.forEach { fmt ->
                FilterChip(
                    selected = config.lockDateFormat == fmt,
                    onClick = { onUpdateConfig(config.copy(lockDateFormat = fmt)) },
                    label = { Text(fmt.displayName) }
                )
            }
        }
    }

    StudioCard(title = "Wallpaper, Widgets & Shortcuts") {
        StudioSwitchRow(
            label = "Copy Device Wallpaper (Scenic Fallback)",
            checked = config.lockUseSystemWallpaper,
            onCheckedChange = { onUpdateConfig(config.copy(lockUseSystemWallpaper = it)) }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onPickLockPhoto,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Pick Photo Wallpaper")
            }
            if (config.lockCustomPhotoUri.isNotBlank()) {
                OutlinedButton(onClick = onClearLockPhoto) {
                    Text("Use Default")
                }
            }
        }

        StudioSwitchRow(
            label = "Depth Wallpaper Scale",
            checked = config.lockWallpaperDepth,
            onCheckedChange = { onUpdateConfig(config.copy(lockWallpaperDepth = it)) }
        )
        StudioSwitchRow(
            label = "Live Battery & Alarm Widgets",
            checked = config.lockWidgetsEnabled,
            onCheckedChange = { onUpdateConfig(config.copy(lockWidgetsEnabled = it)) }
        )

        OutlinedTextField(
            value = config.lockPersonalNote,
            onValueChange = { onUpdateConfig(config.copy(lockPersonalNote = it.take(64))) },
            label = { Text("Lock Screen Note / Signature") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Left Corner Shortcut", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LockCornerShortcut.entries.forEach { s ->
                FilterChip(
                    selected = config.lockLeftShortcut == s,
                    onClick = { onUpdateConfig(config.copy(lockLeftShortcut = s)) },
                    label = { Text(s.displayName) }
                )
            }
        }

        Text("Right Corner Shortcut", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LockCornerShortcut.entries.forEach { s ->
                FilterChip(
                    selected = config.lockRightShortcut == s,
                    onClick = { onUpdateConfig(config.copy(lockRightShortcut = s)) },
                    label = { Text(s.displayName) }
                )
            }
        }

        StudioSliderRow(
            label = "Left Button Size",
            valueText = "${config.lockLeftShortcutSizeDp.roundToInt()} dp",
            value = config.lockLeftShortcutSizeDp.coerceIn(36f, 76f),
            valueRange = 36f..76f,
            onValueChange = {
                onUpdateConfig(config.copy(lockLeftShortcutSizeDp = it.roundToInt().toFloat()))
            }
        )

        StudioSliderRow(
            label = "Right Button Size",
            valueText = "${config.lockRightShortcutSizeDp.roundToInt()} dp",
            value = config.lockRightShortcutSizeDp.coerceIn(36f, 76f),
            valueRange = 36f..76f,
            onValueChange = {
                onUpdateConfig(config.copy(lockRightShortcutSizeDp = it.roundToInt().toFloat()))
            }
        )
    }

    StudioCard(title = "Real Hardware AOD, Power Button & Security") {
        StudioSwitchRow(
            label = "Enable Always-On Display Mode",
            checked = config.aodEnabled,
            onCheckedChange = { onUpdateConfig(config.copy(aodEnabled = it)) }
        )
        StudioSwitchRow(
            label = "Turn Off Screen → Auto-Wake Real AOD",
            checked = config.realScreenOffAutoAod,
            onCheckedChange = { onUpdateConfig(config.copy(realScreenOffAutoAod = it)) }
        )
        StudioSwitchRow(
            label = "Show Lock Screen on Power Button Wake",
            checked = config.powerButtonLockScreen,
            onCheckedChange = { onUpdateConfig(config.copy(powerButtonLockScreen = it)) }
        )
        if (config.powerButtonLockScreen && config.aodEnabled) {
            StudioSwitchRow(
                label = "Auto-Wake AOD After Power Button Off",
                checked = config.autoAodOnPowerButtonOff,
                onCheckedChange = { onUpdateConfig(config.copy(autoAodOnPowerButtonOff = it)) }
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (accessibilityEnabled) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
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
                    text = if (accessibilityEnabled) {
                        "Hardware screen-off & Power button lock active"
                    } else {
                        "Enable Accessibility Lock Service for real Power button & screen-off auto-AOD"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onOpenAccessibility,
                    modifier = Modifier.testTag("studio_enable_accessibility")
                ) {
                    Text(if (accessibilityEnabled) "Active" else "Enable")
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AodClockStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.aodStyle == style,
                    onClick = { onUpdateConfig(config.copy(aodStyle = style)) },
                    label = { Text(style.displayName) }
                )
            }
        }
        if (config.aodStyle == AodClockStyle.MONOGRAM_BADGE) {
            OutlinedTextField(
                value = config.aodMonogramText,
                onValueChange = { onUpdateConfig(config.copy(aodMonogramText = it.take(12))) },
                label = { Text("AOD Monogram Badge") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        StudioSwitchRow(
            label = "AOD Wallpaper Shrink Animation",
            checked = config.aodWallpaperShrink,
            onCheckedChange = { onUpdateConfig(config.copy(aodWallpaperShrink = it)) }
        )
        if (config.aodEnabled && config.aodWallpaperShrink) {
            Text("AOD Shrunken Wallpaper Shape", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AodWallpaperShape.entries.forEach { shape ->
                    FilterChip(
                        selected = config.aodWallpaperShape == shape,
                        onClick = { onUpdateConfig(config.copy(aodWallpaperShape = shape)) },
                        label = { Text(shape.displayName) },
                        modifier = Modifier.testTag("aod_shrink_shape_${shape.name.lowercase()}")
                    )
                }
            }
            StudioSliderRow(
                label = "AOD Shrunken Portal Size",
                valueText = "${(config.aodPortalSizeFraction * 100).roundToInt()}%",
                value = config.aodPortalSizeFraction,
                valueRange = 0.26f..0.54f,
                onValueChange = { onUpdateConfig(config.copy(aodPortalSizeFraction = it)) }
            )
        }
        StudioSwitchRow(
            label = "OLED Pixel Burn-In Shift",
            checked = config.aodShiftBurnIn,
            onCheckedChange = { onUpdateConfig(config.copy(aodShiftBurnIn = it)) }
        )
        StudioSwitchRow(
            label = "Double-Tap Home Opens AOD / Screen Off",
            checked = config.doubleTapOpensBuiltInAod,
            onCheckedChange = { onUpdateConfig(config.copy(doubleTapOpensBuiltInAod = it)) }
        )
        StudioSliderRow(
            label = "Rounded Screen Corners",
            valueText = "${config.screenCornerDp.roundToInt()} dp",
            value = config.screenCornerDp,
            valueRange = 0f..44f,
            onValueChange = { onUpdateConfig(config.copy(screenCornerDp = it)) }
        )

        OutlinedButton(
            onClick = onOpenSystemSecurity,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Outlined.Security, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Android Lock & Security Settings")
        }
    }

    StudioCard(title = "Fingerprint Icon, Glyph & Hold Animation") {
        FingerprintStylePreviewCard(config = config)

        Text("Fingerprint Icon Style", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FingerprintIconPreset.entries.forEach { preset ->
                if (preset != FingerprintIconPreset.CUSTOM_PNG || config.fingerprintCustomImagePath.isNotBlank()) {
                    FilterChip(
                        selected = config.fingerprintIconPreset == preset,
                        onClick = { onUpdateConfig(config.copy(fingerprintIconPreset = preset)) },
                        label = { Text(preset.displayName) },
                        modifier = Modifier.testTag("fp_icon_preset_${preset.name.lowercase()}")
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onPickFingerprintPng,
                modifier = Modifier
                    .weight(1f)
                    .testTag("import_fingerprint_png_button")
            ) {
                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (config.fingerprintCustomImagePath.isNotBlank()) "Change PNG" else "Import PNG")
            }
            if (config.fingerprintCustomImagePath.isNotBlank()) {
                OutlinedButton(
                    onClick = onClearFingerprintPng,
                    modifier = Modifier.testTag("reset_fingerprint_png_button")
                ) {
                    Text("Reset Icon")
                }
            }
        }

        if (config.fingerprintIconPreset == FingerprintIconPreset.CHINESE_SEAL ||
            config.fingerprintAnimStyle == FingerprintAnimStyle.CHINESE_GLYPH
        ) {
            OutlinedTextField(
                value = config.fingerprintCustomGlyph,
                onValueChange = { onUpdateConfig(config.copy(fingerprintCustomGlyph = it.take(2))) },
                label = { Text("Chinese Glyph / Character") },
                placeholder = { Text("印") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fingerprint_custom_glyph_field")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("印", "龍", "光", "雪", "晶", "心", "月").forEach { ch ->
                    FilterChip(
                        selected = config.fingerprintCustomGlyph == ch,
                        onClick = { onUpdateConfig(config.copy(fingerprintCustomGlyph = ch)) },
                        label = { Text(ch) }
                    )
                }
            }
        }

        OutlinedTextField(
            value = config.fingerprintCustomText,
            onValueChange = { onUpdateConfig(config.copy(fingerprintCustomText = it.take(28))) },
            label = { Text("Fingerprint Label Text") },
            placeholder = { Text("Optional text below fingerprint") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fingerprint_custom_text_field")
        )

        Text("Hold & Scan Animation", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FingerprintAnimStyle.entries.forEach { style ->
                FilterChip(
                    selected = config.fingerprintAnimStyle == style,
                    onClick = { onUpdateConfig(config.copy(fingerprintAnimStyle = style)) },
                    label = { Text(style.displayName) },
                    modifier = Modifier.testTag("fp_anim_style_${style.name.lowercase()}")
                )
            }
        }
    }

    StudioCard(title = "Lock Screen Password / PIN (Bypassed by Fingerprint)") {
        LockPasswordPreviewCard(config = config)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { showPasswordSetupDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("setup_lock_password_button")
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (config.lockPasswordEnabled && config.lockPasswordHash.isNotBlank()) "Change PIN / Password" else "Set PIN / Password")
            }
            if (config.lockPasswordEnabled && config.lockPasswordHash.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        onUpdateConfig(
                            config.copy(
                                lockPasswordEnabled = false,
                                lockPasswordHash = ""
                            )
                        )
                    },
                    modifier = Modifier.testTag("disable_lock_password_button")
                ) {
                    Text("Remove")
                }
            }
        }
    }

    if (showPasswordSetupDialog) {
        SetLockPasswordDialog(
            onConfirm = { rawSecret ->
                val isNumeric = LockPasswordCodec.isNumericOnly(rawSecret)
                onUpdateConfig(
                    config.copy(
                        lockPasswordEnabled = true,
                        lockPasswordHash = LockPasswordCodec.hashPassword(rawSecret),
                        lockPasswordIsNumeric = isNumeric,
                        lockPasswordLength = rawSecret.length.coerceIn(4, 16)
                    )
                )
                showPasswordSetupDialog = false
                Toast.makeText(context, "Lock password set (fingerprint bypasses it)", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showPasswordSetupDialog = false }
        )
    }
}

@Composable
private fun SetLockPasswordDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var useNumericPin by remember { mutableStateOf(true) }
    var secret by remember { mutableStateOf("") }
    var confirmSecret by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Lock PIN / Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Asked on swipe-up or double-tap unlock. Holding the fingerprint sensor unlocks directly without password.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = useNumericPin,
                        onClick = {
                            useNumericPin = true
                            secret = ""
                            confirmSecret = ""
                            errorMsg = null
                        },
                        label = { Text("Numeric PIN") }
                    )
                    FilterChip(
                        selected = !useNumericPin,
                        onClick = {
                            useNumericPin = false
                            secret = ""
                            confirmSecret = ""
                            errorMsg = null
                        },
                        label = { Text("Text Password") }
                    )
                }
                OutlinedTextField(
                    value = secret,
                    onValueChange = { input ->
                        val filtered = if (useNumericPin) input.filter { it.isDigit() }.take(8) else input.take(24)
                        secret = filtered
                        errorMsg = null
                    },
                    label = { Text(if (useNumericPin) "PIN (4–8 digits)" else "Password (4+ characters)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (useNumericPin) KeyboardType.NumberPassword else KeyboardType.Password
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_password_input")
                )
                OutlinedTextField(
                    value = confirmSecret,
                    onValueChange = { input ->
                        val filtered = if (useNumericPin) input.filter { it.isDigit() }.take(8) else input.take(24)
                        confirmSecret = filtered
                        errorMsg = null
                    },
                    label = { Text("Confirm") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (useNumericPin) KeyboardType.NumberPassword else KeyboardType.Password
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_password_confirm")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        secret.length < 4 -> errorMsg = "Enter at least 4 characters"
                        secret != confirmSecret -> errorMsg = "Entries do not match"
                        else -> onConfirm(secret)
                    }
                },
                modifier = Modifier.testTag("setup_password_save")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun MotionTabContent(
    config: CustomizationConfig,
    onUpdateConfig: (CustomizationConfig) -> Unit,
    animConfig: AnimationConfig,
    onOpenAnimationLab: () -> Unit
) {
    EmbeddedMotionPreviewCard(animConfig = animConfig, onOpenAnimationLab = onOpenAnimationLab)
    StudioCard(title = "Custom Transition Speed (AOD · Lock · Home)") {
        Text(
            text = "Adjust how fast the Moon, Lock Screen, AOD shrink, Unlock dive, and Drawer animate.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CustomTransitionSpeedControls(
            config = config,
            onUpdateConfig = onUpdateConfig
        )
    }
    StudioCard(title = "App Open & Close Motion Engine") {
        Text(
            text = "Current curve: ${animConfig.curve.displayName} · Morph frame ${(animConfig.widthPercent * 100).roundToInt()}%×${(animConfig.heightPercent * 100).roundToInt()}% · Grid zoom ${String.format("%.2fx", animConfig.gridZoom)} · Blur ${animConfig.blurRadiusDp.roundToInt()} dp",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FilledTonalButton(
            onClick = onOpenAnimationLab,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("studio_open_anim_lab")
        ) {
            Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Open Full Animation Lab")
        }
    }
}

@Composable
private fun CustomTransitionSpeedControls(
    config: CustomizationConfig,
    onUpdateConfig: (CustomizationConfig) -> Unit
) {
    val speedScale = config.transitionSpeedScale.coerceIn(0.25f, 2.50f)
    val aodMs = config.scaledTransitionMs(540, minMs = 100, maxMs = 2200)
    val flyMs = config.scaledTransitionMs(680, minMs = 140, maxMs = 2600)
    StudioSliderRow(
        label = "Custom Transition Speed",
        valueText = "${String.format("%.2f", speedScale)}× ($aodMs ms AOD · $flyMs ms Fly)",
        value = speedScale,
        valueRange = 0.25f..2.50f,
        onValueChange = { raw ->
            val stepped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.25f, 2.50f)
            onUpdateConfig(config.copy(transitionSpeedScale = stepped))
        }
    )
    val presets = listOf(
        0.50f to "0.5× Slow",
        0.75f to "0.75× Calm",
        1.00f to "1.0× Normal",
        1.50f to "1.5× Fast",
        2.20f to "2.2× Snap"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        presets.forEach { (presetScale, label) ->
            FilterChip(
                selected = kotlin.math.abs(speedScale - presetScale) < 0.03f,
                onClick = { onUpdateConfig(config.copy(transitionSpeedScale = presetScale)) },
                label = { Text(label) },
                modifier = Modifier.testTag("transition_speed_preset_${(presetScale * 100).roundToInt()}")
            )
        }
    }
}

@Composable
private fun StudioCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}

@Composable
fun StudioSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

private fun formatSignedDp(dp: Float): String {
    val v = dp.roundToInt()
    return if (v > 0) "+$v dp" else "$v dp"
}
