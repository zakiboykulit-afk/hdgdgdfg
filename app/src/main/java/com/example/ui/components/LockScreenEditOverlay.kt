package com.example.ui.components

import android.app.WallpaperManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.customization.AodClockStyle
import com.example.ui.customization.AppFontOption
import com.example.ui.customization.CustomizationConfig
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
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.roundToInt

private enum class LockEditorPanel {
    NONE,
    DATE,
    CLOCK,
    WALLPAPER,
    WIDGETS,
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
    val idleBorderColor = Color.White.copy(alpha = 0.56f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("lock_edit_overlay")
    ) {
        // Subtle vignette so outline frames remain crisp over bright wallpapers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.22f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.34f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Cancel / Done Frosted Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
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

            Spacer(modifier = Modifier.height(10.dp))

            // 2. Interactive Top Date Pill Outline (Tap to choose Date Format)
            val isDateActive = activePanel == LockEditorPanel.DATE
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = if (isDateActive) 0.16f else 0.07f))
                    .border(
                        width = if (isDateActive) 1.6.dp else 1.dp,
                        color = if (isDateActive) focusBorderColor else idleBorderColor,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable {
                        activePanel = if (activePanel == LockEditorPanel.DATE) LockEditorPanel.NONE else LockEditorPanel.DATE
                    }
                    .padding(horizontal = 16.dp, vertical = 7.dp)
                    .testTag("lock_edit_date_pill")
            ) {
                Text(
                    text = activeDateLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = fontFamilyFor(draft.lockClockFont),
                        fontWeight = FontWeight.Medium,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.45f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 6f
                        )
                    ),
                    color = Color(draft.lockClockColorHex).copy(alpha = draft.lockClockOpacity.coerceIn(0.60f, 1f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Interactive Clock Frame with Bottom-Right Curved Resize Handle
            val isClockActive = activePanel == LockEditorPanel.CLOCK || isDraggingResize
            val latestDraft by rememberUpdatedState(draft)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = if (isClockActive) 0.10f else 0.03f))
                    .border(
                        width = if (isClockActive) 1.8.dp else 1.2.dp,
                        color = if (isClockActive) focusBorderColor else idleBorderColor,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable {
                        activePanel = if (activePanel == LockEditorPanel.CLOCK) LockEditorPanel.NONE else LockEditorPanel.CLOCK
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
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
                    showDate = false
                )

                // Live dimension indicator when dragging resize handle
                if (isDraggingResize) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "${String.format("%.2f", draft.lockClockWidthScale)}× · ${String.format("%.2f", draft.lockClockHeightScale)}×",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Bottom-right curved iOS-style corner resize handle (keyed on Unit so gesture never resets mid-drag!)
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 12.dp, y = 10.dp)
                        .size(52.dp)
                        .testTag("lock_edit_clock_resize_handle")
                        .pointerInput(Unit) {
                            var w = latestDraft.lockClockWidthScale
                            var h = latestDraft.lockClockHeightScale
                            var s = latestDraft.lockClockSizeScale
                            detectDragGestures(
                                onDragStart = {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                    isDraggingResize = true
                                    w = latestDraft.lockClockWidthScale
                                    h = latestDraft.lockClockHeightScale
                                    s = latestDraft.lockClockSizeScale
                                },
                                onDragEnd = { isDraggingResize = false },
                                onDragCancel = { isDraggingResize = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    w = (w + dragAmount.x / 220f).coerceIn(0.55f, 1.65f)
                                    h = (h + dragAmount.y / 170f).coerceIn(0.70f, 2.50f)
                                    s = (s + (dragAmount.x + dragAmount.y) / 480f).coerceIn(0.72f, 1.45f)
                                    applyDraft(
                                        latestDraft.copy(
                                            lockClockWidthScale = w,
                                            lockClockHeightScale = h,
                                            lockClockSizeScale = s
                                        )
                                    )
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.size(34.dp).padding(4.dp)) {
                        drawArc(
                            color = if (isDraggingResize) Color.White else Color(0xFF7AD7FF),
                            startAngle = 0f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width, size.height),
                            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 4. Middle Floating Wallpaper Thumbnail + Depth & More Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Wallpaper Thumbnail Button
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = if (activePanel == LockEditorPanel.WALLPAPER) 2.2.dp else 1.5.dp,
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
                                    modifier = Modifier.size(20.dp)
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
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Right floating Depth Toggle + More (...) pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                            .size(42.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                            .testTag("lock_edit_depth_toggle")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Layers,
                                contentDescription = "Toggle Wallpaper Depth",
                                tint = if (draft.lockWallpaperDepth) Color.Black else Color.White,
                                modifier = Modifier.size(20.dp)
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
                            .size(42.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                            .testTag("lock_edit_more_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.MoreHoriz,
                                contentDescription = "More Lock Screen Options",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 5. Interactive Widgets Tray Box (Matches screenshot's rounded widget row!)
            val isWidgetsActive = activePanel == LockEditorPanel.WIDGETS
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Black.copy(alpha = if (isWidgetsActive) 0.34f else 0.18f))
                    .border(
                        width = if (isWidgetsActive) 1.6.dp else 1.1.dp,
                        color = if (isWidgetsActive) focusBorderColor else idleBorderColor,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clickable {
                        activePanel = if (activePanel == LockEditorPanel.WIDGETS) LockEditorPanel.NONE else LockEditorPanel.WIDGETS
                    }
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .testTag("lock_edit_widgets_tray")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val alphaMul = if (draft.lockWidgetsEnabled) 1f else 0.36f
                    // Slot 1: Focus / Weather Ring icon
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                if (draft.lockShowWeatherRingWidget && draft.lockWidgetsEnabled) {
                                    Color.White.copy(alpha = 0.20f)
                                } else {
                                    Color.White.copy(alpha = 0.08f)
                                }
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.35f * alphaMul), CircleShape)
                    ) {
                        Icon(
                            imageVector = if (draft.lockFocusLabel.isNotBlank()) Icons.Outlined.Tune else Icons.Outlined.AutoAwesome,
                            contentDescription = "Focus & Effects Widget",
                            tint = Color.White.copy(alpha = alphaMul),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Slot 2: Alarm Widget Circle
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f * alphaMul))
                            .border(1.dp, Color.White.copy(alpha = 0.35f * alphaMul), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = "Alarm Widget",
                            tint = Color.White.copy(alpha = alphaMul),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Slot 3: Battery Ring Progress Circle
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 4.5.dp.toPx()
                            drawCircle(
                                color = Color.White.copy(alpha = 0.22f * alphaMul),
                                style = Stroke(width = strokeW)
                            )
                            drawArc(
                                color = Color(0xFF7AD7FF).copy(alpha = 0.92f * alphaMul),
                                startAngle = -90f,
                                sweepAngle = 360f * (batteryPct / 100f),
                                useCenter = false,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "$batteryPct",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = alphaMul)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 6. Bottom Corner Shortcuts with (-) Remove Badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShortcutEditableSlot(
                    shortcut = draft.lockLeftShortcut,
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
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.80f),
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.28f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                )

                ShortcutEditableSlot(
                    shortcut = draft.lockRightShortcut,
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

        // 7. Tap-outside scrim + Compact Slide-Up Picker Panel
        AnimatedVisibility(
            visible = activePanel != LockEditorPanel.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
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
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            LockEditorBottomPickerSheet(
                panel = activePanel,
                config = draft,
                nowMillis = nowMillis,
                onUpdateConfig = ::applyDraft,
                onPickCustomPhoto = onPickCustomPhoto,
                onClose = { activePanel = LockEditorPanel.NONE }
            )
        }
    }
}

@Composable
private fun ShortcutEditableSlot(
    shortcut: LockCornerShortcut,
    isSelected: Boolean,
    testTag: String,
    onClickSlot: () -> Unit,
    onClearSlot: () -> Unit
) {
    Box(modifier = Modifier.size(62.dp)) {
        val icon = shortcutIcon(shortcut)
        if (shortcut == LockCornerShortcut.NONE) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(54.dp)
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
                    modifier = Modifier.size(22.dp)
                )
            }
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .border(
                        width = if (isSelected) 2.dp else 1.2.dp,
                        color = if (isSelected) Color(0xFF7AD7FF) else Color.White.copy(alpha = 0.65f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onClickSlot)
                    .testTag(testTag)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = shortcut.displayName,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Top-left (-) quick remove badge matching reference screenshot
            Surface(
                onClick = onClearSlot,
                shape = CircleShape,
                color = Color(0xFFE5E7EB).copy(alpha = 0.90f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(22.dp)
                    .testTag("${testTag}_remove")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Remove,
                        contentDescription = "Remove ${shortcut.displayName}",
                        tint = Color.Black,
                        modifier = Modifier.size(14.dp)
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
                                                lockClockFont = AppFontOption.CONDENSED_TALL,
                                                lockClockWidthScale = 0.94f,
                                                lockClockHeightScale = 1.50f,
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

                        // Vertical Height Stretch (1.0x -> 2.5x iOS Long Clock SeekBar)
                        Text(
                            "${appStrings.heightStretchLabel}: ${String.format("%.2fx", config.lockClockHeightScale)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Slider(
                            value = config.lockClockHeightScale.coerceIn(0.70f, 2.50f),
                            onValueChange = { onUpdateConfig(config.copy(lockClockHeightScale = it)) },
                            valueRange = 0.70f..2.50f,
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF4CA8FF)),
                            modifier = Modifier.testTag("lock_edit_height_stretch_slider")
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

                    LockEditorPanel.SHORTCUT_LEFT, LockEditorPanel.SHORTCUT_RIGHT -> {
                        val isLeft = panel == LockEditorPanel.SHORTCUT_LEFT
                        val current = if (isLeft) config.lockLeftShortcut else config.lockRightShortcut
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
                                        onClose()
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
