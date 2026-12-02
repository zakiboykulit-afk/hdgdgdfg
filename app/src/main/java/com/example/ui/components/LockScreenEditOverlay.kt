package com.example.ui.components

import android.app.WallpaperManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.ui.customization.AodClockStyle
import com.example.ui.customization.AppFontOption
import com.example.ui.customization.CustomizationConfig
import com.example.ui.customization.FingerprintAnimStyle
import com.example.ui.customization.FingerprintIconPreset
import com.example.ui.customization.LockCardProfile
import com.example.ui.customization.LockClockStyle
import com.example.ui.customization.LockCornerShortcut
import com.example.ui.customization.LockDateFormat
import com.example.ui.customization.LockTimeZonePresets
import com.example.ui.customization.MoonQualityMode
import com.example.ui.customization.SuperWallpaperCategory
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.customization.SuperWallpaperTimeMood
import com.example.ui.i18n.LocalAppLocale
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.fontFamilyFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class LockEditorPanel {
    NONE,
    DATE,
    CLOCK,
    WALLPAPER,
    WIDGETS,
    FINGERPRINT,
    SHORTCUT_LEFT,
    SHORTCUT_RIGHT,
    MORE
}

private val LOCK_CLOCK_COLOR_SWATCHES = listOf(
    0xFFFFFFFFL, // Pure White
    0xFF9BE7D8L, // Mint Glass (iOS style)
    0xFF7AD7FFL, // Sky Ice
    0xFFFFD88AL, // Warm Sand
    0xFFFF9E9EL, // Coral Sunset
    0xFFD3B8FFL, // Lavender Tint
    0xFF22262EL  // Charcoal Ink
)

private val LOCK_WALL_TINT_SWATCHES = listOf(
    0xFF1A5A78L,
    0xFF0F2942L,
    0xFF3E5F4CL,
    0xFF6B3A42L,
    0xFF473766L,
    0xFF1A1D24L
)

@Composable
fun LockScreenEditOverlay(
    config: CustomizationConfig,
    nowMillis: Long,
    batteryPct: Int,
    isCharging: Boolean,
    nextAlarmText: String? = null,
    activeWallpaperBitmap: ImageBitmap?,
    onUpdateConfig: (CustomizationConfig) -> Unit,
    onPickCustomPhoto: () -> Unit,
    onExitEditMode: () -> Unit
) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val scope = rememberCoroutineScope()
    val appLocale = LocalAppLocale.current
    val appStrings = LocalAppStrings.current
    val initialSnapshot = remember { config }
    var draft by remember { mutableStateOf(config) }
    var activePanel by remember { mutableStateOf(LockEditorPanel.NONE) }
    var isDraggingResize by remember { mutableStateOf(false) }

    // Fingerprint live hold/preview state inside edit mode
    val fpAsset = rememberFingerprintAsset(draft.fingerprintCustomImagePath)
    val fpPreviewPress = remember { Animatable(0f) }
    val fpWaveRadius = remember { Animatable(0f) }
    val fpWaveAmp = remember { Animatable(0f) }
    var fpSensorCenter by remember { mutableStateOf(Offset.Zero) }
    var showFpRipplePreview by remember { mutableStateOf(false) }
    val infTransition = rememberInfiniteTransition(label = "lockEditFpScan")
    val fpScanPhase by infTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1250, easing = LinearEasing), RepeatMode.Restart),
        label = "lockEditFpScanPhase"
    )

    val pickFpPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val outFile = File(context.filesDir, "custom_fingerprint_${System.currentTimeMillis()}.png")
                context.filesDir.listFiles { _, name -> name.startsWith("custom_fingerprint_") }
                    ?.forEach { if (it.absolutePath != outFile.absolutePath) it.delete() }
                context.contentResolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
                val updated = draft.copy(
                    fingerprintCustomImagePath = outFile.absolutePath,
                    fingerprintIconPreset = FingerprintIconPreset.CUSTOM_PNG
                )
                draft = updated
                onUpdateConfig(updated)
            }
        }
    }

    fun triggerFingerprintPreviewBurst() {
        showFpRipplePreview = true
        scope.launch {
            fpWaveRadius.snapTo(48f)
            fpWaveAmp.snapTo(0.95f)
            fpPreviewPress.snapTo(0.92f)
            launch {
                fpWaveRadius.animateTo(
                    targetValue = 720f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }
            fpPreviewPress.animateTo(0f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
            fpWaveAmp.animateTo(0f, tween(durationMillis = 260))
            showFpRipplePreview = false
        }
    }

    // Keep external photo-picker results synced into local draft without clobbering active edits
    LaunchedEffect(config.lockCustomPhotoUri) {
        if (config.lockCustomPhotoUri != draft.lockCustomPhotoUri) {
            draft = draft.copy(
                lockCustomPhotoUri = config.lockCustomPhotoUri,
                lockUseSystemWallpaper = config.lockUseSystemWallpaper,
                superWallpaper = config.superWallpaper,
                lockProfilesJson = config.lockProfilesJson
            )
        }
    }

    fun applyDraft(updated: CustomizationConfig) {
        draft = updated
        onUpdateConfig(updated)
    }

    fun cancelAndExit() {
        draft = initialSnapshot
        onUpdateConfig(initialSnapshot)
        onExitEditMode()
    }

    fun saveAndExit() {
        val synced = LockCardProfile.syncActiveProfile(draft)
        draft = synced
        onUpdateConfig(synced)
        scope.launch(Dispatchers.IO) {
            syncSystemLockWallpaper(context, synced)
        }
        Toast.makeText(context, "Lock screen set", Toast.LENGTH_SHORT).show()
        onExitEditMode()
    }

    BackHandler {
        if (activePanel != LockEditorPanel.NONE) {
            activePanel = LockEditorPanel.NONE
        } else {
            cancelAndExit()
        }
    }

    val activeDateLabel = remember(nowMillis, draft.lockDateFormat, appLocale) {
        SimpleDateFormat(draft.lockDateFormat.pattern, appLocale).format(Date(nowMillis))
    }

    val focusBorderColor = Color(0xFF8CD3FF)
    val idleBorderColor = Color.White.copy(alpha = 0.52f)
    val isLunarClock = draft.lockClockStyle == LockClockStyle.LUNAR_MINIMAL

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_edit_overlay")
    ) {
        // Subtle vignette strictly around edges so lock styling stays 1:1 with live lock screen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.14f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.18f)
                        )
                    )
                )
        )

        // 1:1 Lock Screen Layout Replica (exact same padding & clock top position as LockScreenAndAodView)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            val lockTopY = if (isLunarClock) 46.dp else 54.dp

            // A. Shared Top Clock + Real Widgets Column (1:1 alignment & spacing)
            Column(
                horizontalAlignment = if (isLunarClock) Alignment.Start else Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(if (isLunarClock) Alignment.TopStart else Alignment.TopCenter)
                    .padding(top = lockTopY)
            ) {
                val isClockActive = activePanel == LockEditorPanel.CLOCK || isDraggingResize
                val latestDraft by rememberUpdatedState(draft)
                Box(
                    contentAlignment = if (isLunarClock) Alignment.TopStart else Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = if (isClockActive) 0.08f else 0.02f))
                        .border(
                            width = if (isClockActive) 1.8.dp else 1.dp,
                            color = if (isClockActive) focusBorderColor else idleBorderColor,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable {
                            activePanel = if (activePanel == LockEditorPanel.CLOCK) LockEditorPanel.NONE else LockEditorPanel.CLOCK
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("lock_edit_clock_box")
                ) {
                    LockClockDisplay(
                        config = draft,
                        nowMillis = nowMillis,
                        isAmbient = false,
                        scaleMultiplier = 1f,
                        ambientFraction = 0f,
                        batteryPct = batteryPct,
                        isCharging = isCharging,
                        showDate = true
                    )

                    if (isDraggingResize) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(4.dp)
                        ) {
                            Text(
                                text = "${String.format("%.2f", draft.lockClockSizeScale)}×",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Bottom-right curved resize handle adjusts uniform clock size (no glyph distortion)
                    Box(
                        contentAlignment = Alignment.BottomEnd,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 8.dp, y = 8.dp)
                            .size(48.dp)
                            .testTag("lock_edit_clock_resize_handle")
                            .pointerInput(Unit) {
                                var s = latestDraft.lockClockSizeScale
                                detectDragGestures(
                                    onDragStart = {
                                        hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                        isDraggingResize = true
                                        s = latestDraft.lockClockSizeScale
                                    },
                                    onDragEnd = { isDraggingResize = false },
                                    onDragCancel = { isDraggingResize = false },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        s = (s + (dragAmount.x + dragAmount.y) / 360f).coerceIn(0.65f, 1.60f)
                                        applyDraft(latestDraft.copy(lockClockSizeScale = s))
                                    }
                                )
                            }
                    ) {
                        Canvas(modifier = Modifier.size(30.dp).padding(4.dp)) {
                            drawArc(
                                color = if (isDraggingResize) Color.White else Color(0xFF7AD7FF),
                                startAngle = 0f,
                                sweepAngle = 90f,
                                useCenter = false,
                                topLeft = Offset(0f, 0f),
                                size = Size(size.width, size.height),
                                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                // Real Telemetry Widgets Column (1:1 match with LockScreenAndAodView)
                val isWidgetsActive = activePanel == LockEditorPanel.WIDGETS
                Column(
                    horizontalAlignment = if (isLunarClock) Alignment.Start else Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            width = if (isWidgetsActive) 1.6.dp else 1.dp,
                            color = if (isWidgetsActive) focusBorderColor else idleBorderColor,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable {
                            activePanel = if (activePanel == LockEditorPanel.WIDGETS) LockEditorPanel.NONE else LockEditorPanel.WIDGETS
                        }
                        .padding(6.dp)
                        .testTag("lock_edit_widgets_tray")
                ) {
                    val hasAnyWidgetContent = draft.lockFocusLabel.isNotBlank() ||
                        draft.lockWidgetsEnabled ||
                        draft.lockPersonalNote.isNotBlank()

                    if (!hasAnyWidgetContent) {
                        LiquidGlassSurface(
                            liquidGlass = draft.liquidGlass,
                            shape = CircleShape,
                            baseTintColor = Color(0xFFF6FAFF)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                Text("Add Lock Widgets", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    } else {
                        if (draft.lockFocusLabel.isNotBlank()) {
                            LockTelemetryPill(
                                icon = Icons.Outlined.Tune,
                                text = draft.lockFocusLabel,
                                liquidGlass = draft.liquidGlass
                            )
                        }
                        if (draft.lockWidgetsEnabled) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (draft.lockShowWeatherRingWidget) {
                                    LockWeatherActivityWidgetChip(
                                        batteryPct = batteryPct,
                                        accentColor = Color(draft.aodAccentColorHex),
                                        liquidGlass = draft.liquidGlass
                                    )
                                }
                                LockTelemetryPill(
                                    icon = if (isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                                    text = "$batteryPct%",
                                    liquidGlass = draft.liquidGlass
                                )
                                if (nextAlarmText != null) {
                                    LockTelemetryPill(
                                        icon = Icons.Outlined.Alarm,
                                        text = nextAlarmText,
                                        liquidGlass = draft.liquidGlass
                                    )
                                }
                            }
                        }
                        if (draft.lockPersonalNote.isNotBlank()) {
                            LiquidGlassSurface(
                                liquidGlass = draft.liquidGlass,
                                shape = RoundedCornerShape(16.dp),
                                baseTintColor = Color(0xFFF6FAFF)
                            ) {
                                Text(
                                    text = draft.lockPersonalNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = if (isLunarClock) TextAlign.Start else TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // B. Bottom Area: 1:1 Fingerprint Sensor (Tap/Hold to customize) + Customizable Bottom Shortcuts
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val isFpActive = activePanel == LockEditorPanel.FINGERPRINT
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (isFpActive) 2.dp else 1.2.dp,
                            color = if (isFpActive) focusBorderColor else Color.White.copy(alpha = 0.42f),
                            shape = CircleShape
                        )
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            fpSensorCenter = Offset(
                                pos.x + coords.size.width / 2f,
                                pos.y + coords.size.height / 2f
                            )
                        }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                showFpRipplePreview = true
                                val animJob = scope.launch {
                                    fpWaveRadius.snapTo(42f)
                                    fpWaveAmp.snapTo(0.85f)
                                    launch {
                                        fpWaveRadius.animateTo(
                                            targetValue = 680f,
                                            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                                        )
                                    }
                                    fpPreviewPress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(durationMillis = 440, easing = LinearEasing)
                                    )
                                }
                                val up = waitForUpOrCancellation()
                                up?.consume()
                                animJob.cancel()
                                activePanel = LockEditorPanel.FINGERPRINT
                                scope.launch {
                                    launch { fpPreviewPress.animateTo(0f, tween(300, easing = FastOutSlowInEasing)) }
                                    launch { fpWaveAmp.animateTo(0f, tween(280)) }
                                    kotlinx.coroutines.delay(300)
                                    showFpRipplePreview = false
                                }
                            }
                        }
                        .testTag("lock_edit_fingerprint_sensor")
                ) {
                    BiometricFingerprintVisual(
                        style = draft.fingerprintAnimStyle,
                        iconPreset = draft.fingerprintIconPreset,
                        customGlyph = draft.fingerprintCustomGlyph,
                        fingerprintBitmap = fpAsset.bitmap,
                        originalBitmap = fpAsset.originalBitmap,
                        isCustomPng = fpAsset.isCustomPng,
                        customText = draft.fingerprintCustomText,
                        pressProgress = 0f,
                        scanPhase = 0f,
                        wakeProgress = 1f,
                        isAmbient = false,
                        accentColor = Color(draft.aodAccentColorHex),
                        pressProgressProvider = { fpPreviewPress.value },
                        scanPhaseProvider = { fpScanPhase }
                    )
                }

                if (draft.fingerprintCustomText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = draft.fingerprintCustomText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShortcutEditableSlot(
                        shortcut = draft.lockLeftShortcut,
                        buttonSizeDp = draft.lockLeftShortcutSizeDp,
                        liquidGlass = draft.liquidGlass,
                        isSelected = activePanel == LockEditorPanel.SHORTCUT_LEFT,
                        testTag = "lock_edit_left_shortcut",
                        onClickSlot = {
                            activePanel = if (activePanel == LockEditorPanel.SHORTCUT_LEFT) {
                                LockEditorPanel.NONE
                            } else {
                                LockEditorPanel.SHORTCUT_LEFT
                            }
                        },
                        onClearSlot = {
                            applyDraft(draft.copy(lockLeftShortcut = LockCornerShortcut.NONE))
                        }
                    )

                    Text(
                        text = appStrings.tapAnyItemHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.24f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )

                    ShortcutEditableSlot(
                        shortcut = draft.lockRightShortcut,
                        buttonSizeDp = draft.lockRightShortcutSizeDp,
                        liquidGlass = draft.liquidGlass,
                        isSelected = activePanel == LockEditorPanel.SHORTCUT_RIGHT,
                        testTag = "lock_edit_right_shortcut",
                        onClickSlot = {
                            activePanel = if (activePanel == LockEditorPanel.SHORTCUT_RIGHT) {
                                LockEditorPanel.NONE
                            } else {
                                LockEditorPanel.SHORTCUT_RIGHT
                            }
                        },
                        onClearSlot = {
                            applyDraft(draft.copy(lockRightShortcut = LockCornerShortcut.NONE))
                        }
                    )
                }
            }
        }

        // Live preview ripple/scan/glyph effect overlay when testing fingerprint in edit mode
        if (showFpRipplePreview || fpPreviewPress.value > 0.01f || fpWaveAmp.value > 0.01f) {
            FingerprintRippleEffectOverlay(
                style = draft.fingerprintAnimStyle,
                customGlyph = draft.fingerprintCustomGlyph,
                accentColor = Color(draft.aodAccentColorHex),
                center = fpSensorCenter,
                pressProgressProvider = { fpPreviewPress.value },
                waveRadiusProvider = { fpWaveRadius.value },
                waveAmpProvider = { fpWaveAmp.value },
                scanPhaseProvider = { fpScanPhase },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(3f)
            )
        }

        // Floating Top Cancel / Set Lock Action Bar (never displaces lock clock!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .zIndex(5f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { cancelAndExit() },
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.36f),
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                    .testTag("lock_edit_cancel_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = appStrings.cancelButton,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            Surface(
                onClick = { saveAndExit() },
                shape = CircleShape,
                color = Color(0xFF4CA8FF).copy(alpha = 0.90f),
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                    .testTag("lock_edit_done_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = appStrings.setLockButton,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Compact Floating Middle Controls (Wallpaper, Date Format, Depth, More) in open center void
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp)
                .padding(bottom = 178.dp)
                .zIndex(4f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Wallpaper Thumb + Date Format quick pill
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = if (activePanel == LockEditorPanel.WALLPAPER) 2.2.dp else 1.4.dp,
                            color = if (activePanel == LockEditorPanel.WALLPAPER) focusBorderColor else Color.White.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable {
                            activePanel = if (activePanel == LockEditorPanel.WALLPAPER) LockEditorPanel.NONE else LockEditorPanel.WALLPAPER
                        }
                        .testTag("lock_edit_wallpaper_thumb")
                ) {
                    when {
                        activeWallpaperBitmap != null -> {
                            Image(
                                bitmap = activeWallpaperBitmap,
                                contentDescription = "Change Lock Wallpaper",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        draft.superWallpaper != SuperWallpaperPreset.NONE -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(draft.superWallpaper.swatchColorHex),
                                                Color(0xFF0A1120)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = "Change Lock Wallpaper",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(draft.aodAccentColorHex),
                                                Color(draft.lockWallpaperTintHex),
                                                Color(0xFF101622)
                                            )
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = "Change Lock Wallpaper",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                val isDateActive = activePanel == LockEditorPanel.DATE
                Surface(
                    onClick = {
                        activePanel = if (activePanel == LockEditorPanel.DATE) LockEditorPanel.NONE else LockEditorPanel.DATE
                    },
                    shape = CircleShape,
                    color = if (isDateActive) Color(0xFF4CA8FF).copy(alpha = 0.86f) else Color.Black.copy(alpha = 0.38f),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .border(
                            width = if (isDateActive) 1.6.dp else 1.dp,
                            color = if (isDateActive) focusBorderColor else Color.White.copy(alpha = 0.42f),
                            shape = CircleShape
                        )
                        .testTag("lock_edit_date_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Date Format",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = activeDateLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Right: Depth Toggle + More (...) pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        applyDraft(draft.copy(lockWallpaperDepth = !draft.lockWallpaperDepth))
                    },
                    shape = CircleShape,
                    color = if (draft.lockWallpaperDepth) Color.White.copy(alpha = 0.90f) else Color.Black.copy(alpha = 0.44f),
                    modifier = Modifier
                        .size(40.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        .testTag("lock_edit_depth_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = "Toggle Wallpaper Depth",
                            tint = if (draft.lockWallpaperDepth) Color.Black else Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Surface(
                    onClick = {
                        activePanel = if (activePanel == LockEditorPanel.MORE) LockEditorPanel.NONE else LockEditorPanel.MORE
                    },
                    shape = CircleShape,
                    color = if (activePanel == LockEditorPanel.MORE) Color(0xFF4CA8FF) else Color.Black.copy(alpha = 0.44f),
                    modifier = Modifier
                        .size(40.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                        .testTag("lock_edit_more_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.MoreHoriz,
                            contentDescription = "More Lock Screen Options",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Tap-outside scrim + Compact Slide-Up Picker Panel
        AnimatedVisibility(
            visible = activePanel != LockEditorPanel.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(8f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { activePanel = LockEditorPanel.NONE }
                    )
            )
        }

        AnimatedVisibility(
            visible = activePanel != LockEditorPanel.NONE,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(stiffness = 420f, dampingRatio = 0.86f)
            ) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(9f)
        ) {
            LockEditorBottomPickerSheet(
                panel = activePanel,
                config = draft,
                nowMillis = nowMillis,
                onUpdateConfig = ::applyDraft,
                onPickCustomPhoto = onPickCustomPhoto,
                onPickFingerprintPng = {
                    pickFpPngLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClearFingerprintPng = {
                    runCatching {
                        context.filesDir.listFiles { _, name -> name.startsWith("custom_fingerprint_") }
                            ?.forEach { it.delete() }
                    }
                    applyDraft(
                        draft.copy(
                            fingerprintCustomImagePath = "",
                            fingerprintIconPreset = FingerprintIconPreset.ORIGINAL
                        )
                    )
                },
                onPreviewFingerprintAnim = { triggerFingerprintPreviewBurst() },
                onClose = { activePanel = LockEditorPanel.NONE }
            )
        }
    }
}

@Composable
private fun ShortcutEditableSlot(
    shortcut: LockCornerShortcut,
    buttonSizeDp: Float,
    liquidGlass: com.example.ui.customization.LiquidGlassConfig,
    isSelected: Boolean,
    testTag: String,
    onClickSlot: () -> Unit,
    onClearSlot: () -> Unit
) {
    val clamped = buttonSizeDp.coerceIn(36f, 76f)
    val btnDp = clamped.dp
    val iconDp = (clamped * 0.45f).dp
    val slotContainerDp = (clamped + 10f).dp
    Box(modifier = Modifier.size(slotContainerDp)) {
        val icon = shortcutIcon(shortcut)
        if (shortcut == LockCornerShortcut.NONE) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(btnDp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(onClick = onClickSlot)
                    .testTag(testTag)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = if (isSelected) Color(0xFF7AD7FF) else Color.White.copy(alpha = 0.58f),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Add Shortcut",
                    tint = Color.White,
                    modifier = Modifier.size(iconDp)
                )
            }
        } else {
            LiquidGlassSurface(
                liquidGlass = liquidGlass,
                shape = CircleShape,
                baseTintColor = Color(0xFFF6FAFF),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(btnDp)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 2.dp else 1.2.dp,
                        color = if (isSelected) Color(0xFF7AD7FF) else Color.White.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onClickSlot)
                    .testTag(testTag)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = shortcut.displayName,
                    tint = Color.White,
                    modifier = Modifier.size(iconDp)
                )
            }

            // Top-left (-) quick remove badge
            Surface(
                onClick = onClearSlot,
                shape = CircleShape,
                color = Color(0xFFE5E7EB).copy(alpha = 0.90f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(20.dp)
                    .testTag("${testTag}_remove")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = "Remove ${shortcut.displayName}",
                        tint = Color.Black,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

private fun shortcutIcon(shortcut: LockCornerShortcut): ImageVector = when (shortcut) {
    LockCornerShortcut.FLASHLIGHT -> Icons.Outlined.FlashlightOn
    LockCornerShortcut.CAMERA -> Icons.Outlined.CameraAlt
    LockCornerShortcut.PHONE -> Icons.Outlined.Phone
    LockCornerShortcut.SETTINGS -> Icons.Outlined.Tune
    LockCornerShortcut.NONE -> Icons.Outlined.Add
}

@Composable
private fun LockEditorBottomPickerSheet(
    panel: LockEditorPanel,
    config: CustomizationConfig,
    nowMillis: Long,
    onUpdateConfig: (CustomizationConfig) -> Unit,
    onPickCustomPhoto: () -> Unit,
    onPickFingerprintPng: () -> Unit,
    onClearFingerprintPng: () -> Unit,
    onPreviewFingerprintAnim: () -> Unit,
    onClose: () -> Unit
) {
    val appLocale = LocalAppLocale.current
    val appStrings = LocalAppStrings.current
    val title = when (panel) {
        LockEditorPanel.NONE -> ""
        LockEditorPanel.DATE -> appStrings.panelDateFormat
        LockEditorPanel.CLOCK -> appStrings.panelFontColor
        LockEditorPanel.WALLPAPER -> appStrings.panelLockWallpaper
        LockEditorPanel.WIDGETS -> appStrings.panelWidgetsFocus
        LockEditorPanel.FINGERPRINT -> "Fingerprint Icon & Hold Animation"
        LockEditorPanel.SHORTCUT_LEFT -> appStrings.panelLeftShortcut
        LockEditorPanel.SHORTCUT_RIGHT -> appStrings.panelRightShortcut
        LockEditorPanel.MORE -> appStrings.panelMore
    }

    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = Color(0xFF17191F).copy(alpha = 0.95f),
        tonalElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Picker",
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (panel) {
                    LockEditorPanel.DATE -> {
                        LockDateFormat.entries.forEach { fmt ->
                            val selected = config.lockDateFormat == fmt
                            val sample = remember(nowMillis, fmt, appLocale) {
                                SimpleDateFormat(fmt.pattern, appLocale).format(Date(nowMillis))
                            }
                            Surface(
                                onClick = { onUpdateConfig(config.copy(lockDateFormat = fmt)) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) Color(0xFF4CA8FF).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) Color(0xFF7AD7FF) else Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(sample, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = Color.White)
                                        Text(fmt.displayName, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                                    }
                                    if (selected) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = Color(0xFF7AD7FF))
                                    }
                                }
                            }
                        }
                    }

                    LockEditorPanel.CLOCK -> {
                        // Color Swatch Circles
                        Text(appStrings.clockColorLabel, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LOCK_CLOCK_COLOR_SWATCHES.forEach { hex ->
                                val selected = config.lockClockColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (selected) 3.dp else 1.5.dp,
                                            color = if (selected) Color(0xFF4CA8FF) else Color.White.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                        .clickable { onUpdateConfig(config.copy(lockClockColorHex = hex)) }
                                )
                            }
                        }

                        // Fonts
                        Text(appStrings.clockFontLabel, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppFontOption.entries.forEach { font ->
                                DarkEditorChip(
                                    label = font.displayName,
                                    selected = config.lockClockFont == font,
                                    onClick = { onUpdateConfig(config.copy(lockClockFont = font)) }
                                )
                            }
                        }

                        // Clock Style
                        Text(appStrings.clockLayoutLabel, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LockClockStyle.entries.forEach { style ->
                                DarkEditorChip(
                                    label = style.displayName,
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
                                            else -> config.copy(lockClockStyle = style)
                                        }
                                        onUpdateConfig(updated)
                                    }
                                )
                            }
                        }

                        // Clock Size (uniform) & Text Frosted Blur
                        Text(
                            "Clock Size: ${(config.lockClockSizeScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Slider(
                            value = config.lockClockSizeScale.coerceIn(0.65f, 1.60f),
                            onValueChange = { onUpdateConfig(config.copy(lockClockSizeScale = it)) },
                            valueRange = 0.65f..1.60f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF4CA8FF)),
                            modifier = Modifier.testTag("lock_edit_clock_size_slider")
                        )

                        Text(
                            "Text Frosted Blur: ${config.lockClockBlurDp.roundToInt()} dp",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Slider(
                            value = config.lockClockBlurDp.coerceIn(0f, 20f),
                            onValueChange = { onUpdateConfig(config.copy(lockClockBlurDp = it)) },
                            valueRange = 0f..20f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF4CA8FF)),
                            modifier = Modifier.testTag("lock_edit_clock_blur_slider")
                        )

                        // Timezone Offset & Label
                        Text(appStrings.timeZoneLabel, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LockTimeZonePresets.options.forEach { (zoneId, label) ->
                                DarkEditorChip(
                                    label = label,
                                    selected = config.lockClockTimeZoneId == zoneId,
                                    onClick = {
                                        onUpdateConfig(
                                            config.copy(
                                                lockClockTimeZoneId = zoneId,
                                                lockShowTimeZoneLabel = if (zoneId.isNotEmpty()) true else config.lockShowTimeZoneLabel
                                            )
                                        )
                                    }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(appStrings.showTimeZoneLabelSwitch, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Switch(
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
                        }

                        // Thickness & Opacity
                        Text("${appStrings.weightLabel}: ${config.lockClockWeight}", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
                        Slider(
                            value = config.lockClockWeight.toFloat(),
                            onValueChange = { w ->
                                val snapped = ((w / 100f).roundToInt() * 100).coerceIn(100, 900)
                                onUpdateConfig(config.copy(lockClockWeight = snapped))
                            },
                            valueRange = 100f..900f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF4CA8FF))
                        )

                        Text("${appStrings.glassOpacityLabel}: ${(config.lockClockOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
                        Slider(
                            value = config.lockClockOpacity,
                            onValueChange = { onUpdateConfig(config.copy(lockClockOpacity = it)) },
                            valueRange = 0.25f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF4CA8FF))
                        )
                    }

                    LockEditorPanel.WALLPAPER -> {
                        FilledTonalButton(
                            onClick = onPickCustomPhoto,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose Photo from Gallery")
                        }

                        var wallCategory by remember { mutableStateOf<SuperWallpaperCategory?>(null) }
                        Text("Super Wallpapers (18 Live 3D Scenes)", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DarkEditorChip(
                                label = "All",
                                selected = wallCategory == null,
                                onClick = { wallCategory = null }
                            )
                            listOf(
                                SuperWallpaperCategory.MOUNTAIN_NATURE to "Mountains",
                                SuperWallpaperCategory.COSMOS_PLANETS to "Space",
                                SuperWallpaperCategory.GEOMETRY_CYBER to "Crystal"
                            ).forEach { (cat, shortLabel) ->
                                DarkEditorChip(
                                    label = shortLabel,
                                    selected = wallCategory == cat,
                                    onClick = { wallCategory = cat }
                                )
                            }
                        }
                        val filteredWallPresets = remember(wallCategory) {
                            if (wallCategory == null) SuperWallpaperPreset.entries
                            else listOf(SuperWallpaperPreset.NONE) +
                                SuperWallpaperPreset.entries.filter { it.category == wallCategory }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            filteredWallPresets.forEach { preset ->
                                DarkEditorChip(
                                    label = preset.displayName,
                                    selected = config.lockCustomPhotoUri.isBlank() && config.superWallpaper == preset,
                                    swatchColor = Color(preset.swatchColorHex),
                                    onClick = {
                                        onUpdateConfig(
                                            config.copy(
                                                superWallpaper = preset,
                                                lockUseSystemWallpaper = false,
                                                lockCustomPhotoUri = if (preset != SuperWallpaperPreset.NONE) "" else config.lockCustomPhotoUri
                                            )
                                        )
                                    }
                                )
                            }
                            DarkEditorChip(
                                label = "System Wall",
                                selected = config.lockUseSystemWallpaper && config.superWallpaper == SuperWallpaperPreset.NONE && config.lockCustomPhotoUri.isBlank(),
                                onClick = {
                                    onUpdateConfig(
                                        config.copy(
                                            superWallpaper = SuperWallpaperPreset.NONE,
                                            lockCustomPhotoUri = "",
                                            lockUseSystemWallpaper = true
                                        )
                                    )
                                }
                            )
                        }

                        if (config.superWallpaper != SuperWallpaperPreset.NONE && config.lockCustomPhotoUri.isBlank()) {
                            Text("Time Mood", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SuperWallpaperTimeMood.entries.forEach { mood ->
                                    DarkEditorChip(
                                        label = mood.displayName,
                                        selected = config.superWallpaperTimeMood == mood,
                                        onClick = { onUpdateConfig(config.copy(superWallpaperTimeMood = mood)) }
                                    )
                                }
                            }

                            Text("3D Render Detail", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MoonQualityMode.entries.forEach { mode ->
                                    DarkEditorChip(
                                        label = mode.displayName,
                                        selected = config.moonQualityMode == mode,
                                        onClick = { onUpdateConfig(config.copy(moonQualityMode = mode)) }
                                    )
                                }
                            }
                        }

                        Text("Tint Wash: ${(config.lockWallpaperTintAlpha * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LOCK_WALL_TINT_SWATCHES.forEach { hex ->
                                val selected = config.lockWallpaperTintHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.3f),
                                            shape = CircleShape
                                        )
                                        .clickable { onUpdateConfig(config.copy(lockWallpaperTintHex = hex)) }
                                )
                            }
                        }
                        Slider(
                            value = config.lockWallpaperTintAlpha,
                            onValueChange = { onUpdateConfig(config.copy(lockWallpaperTintAlpha = it)) },
                            valueRange = 0f..0.72f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF4CA8FF))
                        )
                    }

                    LockEditorPanel.WIDGETS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Show Lock Widgets", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                            Switch(
                                checked = config.lockWidgetsEnabled,
                                onCheckedChange = { onUpdateConfig(config.copy(lockWidgetsEnabled = it)) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Weather & Activity Ring", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                            Switch(
                                checked = config.lockShowWeatherRingWidget,
                                onCheckedChange = { onUpdateConfig(config.copy(lockShowWeatherRingWidget = it)) }
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("", "Focus", "Work", "Sleep", "Fitness").forEach { preset ->
                                DarkEditorChip(
                                    label = if (preset.isEmpty()) "No Focus" else preset,
                                    selected = config.lockFocusLabel == preset,
                                    onClick = { onUpdateConfig(config.copy(lockFocusLabel = preset)) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = config.lockPersonalNote,
                            onValueChange = { onUpdateConfig(config.copy(lockPersonalNote = it.take(64))) },
                            label = { Text("Lock Screen Note") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF7AD7FF),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                                focusedLabelColor = Color(0xFF7AD7FF),
                                unfocusedLabelColor = Color.White.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    LockEditorPanel.FINGERPRINT -> {
                        Text("Fingerprint Icon Style", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FingerprintIconPreset.entries.forEach { preset ->
                                DarkEditorChip(
                                    label = preset.displayName,
                                    selected = config.fingerprintIconPreset == preset,
                                    onClick = {
                                        onUpdateConfig(config.copy(fingerprintIconPreset = preset))
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onPickFingerprintPng,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (config.fingerprintCustomImagePath.isNotBlank()) "Change PNG" else "Import PNG")
                            }
                            if (config.fingerprintCustomImagePath.isNotBlank()) {
                                OutlinedButton(onClick = onClearFingerprintPng) {
                                    Text("Reset PNG", color = Color.White)
                                }
                            }
                        }

                        Text("Hold Animation (Tap to Preview)", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FingerprintAnimStyle.entries.forEach { style ->
                                DarkEditorChip(
                                    label = style.displayName,
                                    selected = config.fingerprintAnimStyle == style,
                                    onClick = {
                                        onUpdateConfig(config.copy(fingerprintAnimStyle = style))
                                        onPreviewFingerprintAnim()
                                    }
                                )
                            }
                        }

                        if (config.fingerprintIconPreset == FingerprintIconPreset.CHINESE_SEAL ||
                            config.fingerprintAnimStyle == FingerprintAnimStyle.CHINESE_GLYPH
                        ) {
                            Text("Chinese Character Glyph", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("印", "龍", "光", "雪", "晶", "心", "月").forEach { ch ->
                                    DarkEditorChip(
                                        label = ch,
                                        selected = config.fingerprintCustomGlyph == ch,
                                        onClick = {
                                            onUpdateConfig(config.copy(fingerprintCustomGlyph = ch))
                                            onPreviewFingerprintAnim()
                                        }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = config.fingerprintCustomGlyph,
                                onValueChange = { raw ->
                                    onUpdateConfig(config.copy(fingerprintCustomGlyph = raw.take(2)))
                                },
                                label = { Text("Custom Chinese Glyph") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFF7AD7FF),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                                    focusedLabelColor = Color(0xFF7AD7FF),
                                    unfocusedLabelColor = Color.White.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        OutlinedTextField(
                            value = config.fingerprintCustomText,
                            onValueChange = { onUpdateConfig(config.copy(fingerprintCustomText = it.take(28))) },
                            label = { Text("Fingerprint Label Text") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFF7AD7FF),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                                focusedLabelColor = Color(0xFF7AD7FF),
                                unfocusedLabelColor = Color.White.copy(alpha = 0.65f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    LockEditorPanel.SHORTCUT_LEFT, LockEditorPanel.SHORTCUT_RIGHT -> {
                        val isLeft = panel == LockEditorPanel.SHORTCUT_LEFT
                        val current = if (isLeft) config.lockLeftShortcut else config.lockRightShortcut
                        val currentSize = if (isLeft) config.lockLeftShortcutSizeDp else config.lockRightShortcutSizeDp
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LockCornerShortcut.entries.forEach { shortcut ->
                                val selected = current == shortcut
                                Surface(
                                    onClick = {
                                        onUpdateConfig(
                                            if (isLeft) config.copy(lockLeftShortcut = shortcut)
                                            else config.copy(lockRightShortcut = shortcut)
                                        )
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) Color(0xFF4CA8FF).copy(alpha = 0.30f) else Color.White.copy(alpha = 0.08f),
                                    modifier = Modifier
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) Color(0xFF7AD7FF) else Color.White.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = shortcutIcon(shortcut),
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = shortcut.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Button Size: ${currentSize.roundToInt()} dp",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Slider(
                            value = currentSize.coerceIn(36f, 76f),
                            onValueChange = { sz ->
                                onUpdateConfig(
                                    if (isLeft) config.copy(lockLeftShortcutSizeDp = sz)
                                    else config.copy(lockRightShortcutSizeDp = sz)
                                )
                            },
                            valueRange = 36f..76f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF4CA8FF)),
                            modifier = Modifier.testTag(if (isLeft) "lock_edit_left_size_slider" else "lock_edit_right_size_slider")
                        )
                    }

                    LockEditorPanel.MORE -> {
                        val profiles = remember(config.lockProfilesJson) {
                            val decoded = LockCardProfile.decodeProfiles(config.lockProfilesJson)
                            if (decoded.isEmpty()) LockCardProfile.defaultPresets(config) else decoded
                        }
                        Text("Saved Lock Styles", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            profiles.forEach { profile ->
                                DarkEditorChip(
                                    label = profile.title,
                                    selected = profile.id == config.activeLockProfileId,
                                    onClick = { onUpdateConfig(profile.applyTo(config)) }
                                )
                            }
                            DarkEditorChip(
                                label = "+ Save New",
                                selected = false,
                                onClick = {
                                    val newId = "custom_${System.currentTimeMillis()}"
                                    val newProfile = LockCardProfile.fromConfig(newId, "STYLE ${profiles.size + 1}", config)
                                    val updatedList = profiles + newProfile
                                    onUpdateConfig(
                                        config.copy(
                                            activeLockProfileId = newId,
                                            lockProfilesJson = LockCardProfile.encodeProfiles(updatedList)
                                        )
                                    )
                                }
                            )
                        }

                        Text("Always-On Display Style", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AodClockStyle.entries.forEach { style ->
                                DarkEditorChip(
                                    label = style.displayName,
                                    selected = config.aodStyle == style,
                                    onClick = { onUpdateConfig(config.copy(aodStyle = style)) }
                                )
                            }
                        }

                        val speed = config.transitionSpeedScale.coerceIn(0.25f, 2.50f)
                        Text(
                            text = "Animation Speed: ${String.format("%.2f", speed)}×",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Slider(
                            value = speed,
                            onValueChange = { raw ->
                                val stepped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.25f, 2.50f)
                                onUpdateConfig(config.copy(transitionSpeedScale = stepped))
                            },
                            valueRange = 0.25f..2.50f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF4CA8FF))
                        )

                        if (profiles.size > 1) {
                            val activeIdx = profiles.indexOfFirst { it.id == config.activeLockProfileId }
                            if (activeIdx >= 0) {
                                OutlinedButton(
                                    onClick = {
                                        val newList = profiles.toMutableList().apply { removeAt(activeIdx) }
                                        val nextActive = newList.first()
                                        onUpdateConfig(nextActive.applyTo(config).copy(lockProfilesJson = LockCardProfile.encodeProfiles(newList)))
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Delete Current Saved Style", color = Color.White)
                                }
                            }
                        }
                    }

                    LockEditorPanel.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun DarkEditorChip(
    label: String,
    selected: Boolean,
    swatchColor: Color? = null,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = if (swatchColor != null) {
            {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                )
            }
        } else null,
        label = { Text(label, maxLines = 1) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.White.copy(alpha = 0.08f),
            labelColor = Color.White.copy(alpha = 0.85f),
            selectedContainerColor = Color(0xFF4CA8FF).copy(alpha = 0.34f),
            selectedLabelColor = Color.White
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Color.White.copy(alpha = 0.20f),
            selectedBorderColor = Color(0xFF7AD7FF)
        )
    )
}

private fun syncSystemLockWallpaper(context: Context, config: CustomizationConfig) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
    val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull() ?: return
    if (config.lockCustomPhotoUri.isNotBlank()) {
        runCatching {
            val uri = Uri.parse(config.lockCustomPhotoUri)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                wm.setStream(stream, null, true, WallpaperManager.FLAG_LOCK)
            }
        }
    } else if (config.superWallpaper == SuperWallpaperPreset.SNOW_MOUNTAIN) {
        runCatching {
            val bmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_mountain_lock)
            if (bmp != null) {
                wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
                if (!bmp.isRecycled) bmp.recycle()
            }
        }
    }
}
