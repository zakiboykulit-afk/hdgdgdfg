package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwipeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.transition.AnimationConfig
import com.example.ui.transition.AnimationCurve
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class LabTab(val label: String) {
    OPEN("Open"),
    CLOSE("Close"),
    EFFECTS("Effects")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimationLabSheet(
    config: AnimationConfig,
    isOverlayPermissionGranted: Boolean,
    onUpdateConfig: (AnimationConfig) -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var showFullscreenSwipeDemo by remember { mutableStateOf(false) }
    var selectedOriginSlot by remember { mutableIntStateOf(12) }

    BackHandler {
        if (showFullscreenSwipeDemo) {
            showFullscreenSwipeDemo = false
        } else {
            onDismiss()
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("anim_lab_fullscreen_root"),
        color = MaterialTheme.colorScheme.background
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("anim_lab_close")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.navigate_back_cd)
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.anim_lab_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Edit Open & Close physics independently",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        FilledTonalButton(
                            onClick = { showFullscreenSwipeDemo = true },
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("anim_lab_fullscreen_demo_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwipeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Swipe Demo")
                        }
                        TextButton(
                            onClick = { onUpdateConfig(AnimationConfig.DEFAULT) },
                            modifier = Modifier.testTag("anim_lab_reset")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Reset")
                        }
                    }
                )
            }
        ) { innerPadding ->
            AnimationLabBody(
                config = config,
                isOverlayPermissionGranted = isOverlayPermissionGranted,
                selectedOriginSlot = selectedOriginSlot,
                onSelectedOriginSlotChange = { selectedOriginSlot = it },
                onUpdateConfig = onUpdateConfig,
                onOpenOverlaySettings = onOpenOverlaySettings,
                onOpenFullscreenSwipeDemo = { showFullscreenSwipeDemo = true },
                embeddedInParentScroll = false,
                showInlineActionBar = false,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }

        AnimatedVisibility(
            visible = showFullscreenSwipeDemo,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            FullscreenLiveSwipeDemoOverlay(
                config = config,
                selectedSlot = selectedOriginSlot,
                onSelectSlot = { selectedOriginSlot = it },
                onExit = { showFullscreenSwipeDemo = false }
            )
        }
    }
}

@Composable
fun AnimationLabBody(
    config: AnimationConfig,
    isOverlayPermissionGranted: Boolean,
    selectedOriginSlot: Int,
    onSelectedOriginSlotChange: (Int) -> Unit,
    onUpdateConfig: (AnimationConfig) -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenFullscreenSwipeDemo: () -> Unit,
    embeddedInParentScroll: Boolean = true,
    showInlineActionBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val parallelController = remember(scope) { DemoParallelController(scope) }
    var isPreviewOpened by remember { mutableStateOf(false) }
    var isClosingMotion by remember { mutableStateOf(false) }
    var autoLoop by remember { mutableStateOf(false) }
    var slowMoPreview by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(LabTab.OPEN) }
    var trackedSwipeBiasX by remember { mutableFloatStateOf(0f) }
    var isNavGestureActive by remember { mutableStateOf(false) }

    fun effectiveSpec(isClosing: Boolean): AnimationSpec<Float> {
        return if (slowMoPreview) {
            val baseDuration = if (isClosing) config.closeDurationMs else config.durationMs
            tween(
                durationMillis = (baseDuration * 2.8f).roundToInt().coerceIn(850, 1900),
                easing = FastOutSlowInEasing
            )
        } else {
            config.toComposeAnimationSpec(isClosing = isClosing)
        }
    }

    fun playOpen(slot: Int = selectedOriginSlot) {
        autoLoop = false
        isNavGestureActive = false
        onSelectedOriginSlotChange(slot)
        isClosingMotion = false
        isPreviewOpened = true
        parallelController.openSlot(
            slot = slot,
            openSpec = effectiveSpec(isClosing = false),
            closeSpec = effectiveSpec(isClosing = true)
        )
    }

    fun playClose(biasX: Float = trackedSwipeBiasX) {
        autoLoop = false
        isNavGestureActive = false
        trackedSwipeBiasX = biasX.coerceIn(-1f, 1f)
        isClosingMotion = true
        isPreviewOpened = false
        parallelController.closeTop(
            biasX = trackedSwipeBiasX,
            closeSpec = effectiveSpec(isClosing = true),
            spawnFallbackSlot = selectedOriginSlot
        )
    }

    fun playCascade() {
        autoLoop = false
        isNavGestureActive = false
        isClosingMotion = true
        isPreviewOpened = false
        parallelController.runParallelCascade(
            slots = listOf(12, 5, 1, 10, 14),
            openSpec = effectiveSpec(isClosing = false),
            closeSpec = effectiveSpec(isClosing = true),
            onSlotFocused = { onSelectedOriginSlotChange(it) },
            slowMo = slowMoPreview
        )
    }

    LaunchedEffect(autoLoop, config, slowMoPreview) {
        if (autoLoop) {
            while (autoLoop) {
                isClosingMotion = false
                isPreviewOpened = true
                parallelController.openSlot(
                    slot = selectedOriginSlot,
                    openSpec = effectiveSpec(isClosing = false),
                    closeSpec = effectiveSpec(isClosing = true)
                )
                delay(560L)
                if (!autoLoop) break
                isClosingMotion = true
                isPreviewOpened = false
                parallelController.closeTop(
                    biasX = trackedSwipeBiasX,
                    closeSpec = effectiveSpec(isClosing = true),
                    spawnFallbackSlot = selectedOriginSlot
                )
                delay(560L)
            }
        }
    }

    val previewStage: @Composable () -> Unit = {
        PortraitAnimationPreviewCard(
            config = config,
            parallelController = parallelController,
            isPreviewOpened = isPreviewOpened,
            isClosingMotion = isClosingMotion,
            trackedSwipeBiasX = trackedSwipeBiasX,
            isNavGestureActive = isNavGestureActive,
            selectedOriginSlot = selectedOriginSlot,
            autoLoop = autoLoop,
            slowMoPreview = slowMoPreview,
            onSelectOriginSlot = { slot -> playOpen(slot) },
            onTestOpen = {
                selectedTab = LabTab.OPEN
                playOpen(selectedOriginSlot)
            },
            onTestClose = {
                selectedTab = LabTab.CLOSE
                playClose(trackedSwipeBiasX)
            },
            onRunCascade = { playCascade() },
            onToggleAutoLoop = { autoLoop = !autoLoop },
            onToggleSlowMo = { slowMoPreview = !slowMoPreview },
            onScrubProgress = { scrubbed ->
                autoLoop = false
                isNavGestureActive = false
                isClosingMotion = selectedTab == LabTab.CLOSE
                isPreviewOpened = scrubbed >= 0.5f
                parallelController.snapManual(
                    slot = selectedOriginSlot,
                    targetProgress = scrubbed,
                    isClosing = isClosingMotion,
                    biasX = trackedSwipeBiasX
                )
            },
            onNavBarScrub = { backFrac, biasX ->
                autoLoop = false
                isNavGestureActive = true
                isClosingMotion = true
                selectedTab = LabTab.CLOSE
                trackedSwipeBiasX = biasX
                isPreviewOpened = true
                parallelController.scrubTop(backFrac, biasX, selectedOriginSlot)
            },
            onNavBarRelease = { biasX, upwardFling ->
                isNavGestureActive = false
                trackedSwipeBiasX = biasX
                if (upwardFling) {
                    playClose(biasX)
                } else {
                    parallelController.cancelTopScrub(effectiveSpec(isClosing = false))
                }
            },
            onQuickSwipeDirection = { biasX ->
                selectedTab = LabTab.CLOSE
                playClose(biasX)
            },
            onOpenFullscreenDemo = {
                autoLoop = false
                onOpenFullscreenSwipeDemo()
            }
        )
    }

    val presetsStrip: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val presets = listOf(
                "Balanced" to AnimationConfig.DEFAULT,
                "Origin Silk" to AnimationConfig.ORIGIN_SILK,
                "HyperOS Spring" to AnimationConfig.HYPEROS_SPRING,
                "iOS Silk" to AnimationConfig.IOS_SILK,
                "Shrink & Expand" to AnimationConfig.FLOATING_WINDOW,
                "Snappy Pop" to AnimationConfig.OVERSHOOT_POP,
                "JSON Bezier" to AnimationConfig.USER_BEZIER_PRESET,
                "Slow-Mo" to AnimationConfig.SLOW_MO_DEBUG
            )
            presets.forEach { (label, preset) ->
                val isSelected = config.copy(useSystemOverlay = false) == preset.copy(useSystemOverlay = false)
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        onUpdateConfig(preset.copy(useSystemOverlay = config.useSystemOverlay))
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("anim_preset_${label.lowercase().replace(" ", "_")}")
                )
            }
        }
    }

    val inlineActionsRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Animation Lab",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(
                onClick = {
                    autoLoop = false
                    onOpenFullscreenSwipeDemo()
                },
                modifier = Modifier.testTag("anim_lab_embedded_swipe_demo_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwipeUp,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Swipe Demo")
            }
            TextButton(
                onClick = {
                    autoLoop = false
                    trackedSwipeBiasX = 0f
                    onUpdateConfig(AnimationConfig.DEFAULT)
                    isClosingMotion = true
                    isPreviewOpened = false
                    parallelController.closeTop(
                        biasX = 0f,
                        closeSpec = AnimationConfig.DEFAULT.toCloseAnimationSpec()
                    )
                },
                modifier = Modifier.testTag("anim_lab_embedded_reset")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("Reset")
            }
        }
    }

    val editorTabsContent: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                LabTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = {
                            selectedTab = tab
                            if (tab == LabTab.OPEN) isClosingMotion = false
                            if (tab == LabTab.CLOSE) isClosingMotion = true
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = LabTab.entries.size
                        ),
                        modifier = Modifier.testTag("anim_tab_${tab.name.lowercase()}")
                    ) {
                        Text(tab.label)
                    }
                }
            }

            when (selectedTab) {
                LabTab.OPEN -> OpenAnimationEditor(
                    config = config,
                    onUpdateConfig = onUpdateConfig
                )
                LabTab.CLOSE -> CloseAnimationEditor(
                    config = config,
                    trackedSwipeBiasX = trackedSwipeBiasX,
                    onUpdateConfig = onUpdateConfig,
                    onTestClose = { playClose(trackedSwipeBiasX) }
                )
                LabTab.EFFECTS -> WorkspaceEffectsEditor(
                    config = config,
                    isOverlayPermissionGranted = isOverlayPermissionGranted,
                    onUpdateConfig = onUpdateConfig,
                    onOpenOverlaySettings = onOpenOverlaySettings
                )
            }
        }
    }

    if (embeddedInParentScroll) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showInlineActionBar) {
                inlineActionsRow()
            }
            presetsStrip()
            previewStage()
            editorTabsContent()
        }
    } else {
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val isWide = maxWidth >= 720.dp
            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (showInlineActionBar) {
                            inlineActionsRow()
                        }
                        presetsStrip()
                        previewStage()
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        editorTabsContent()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (showInlineActionBar) {
                        inlineActionsRow()
                    }
                    presetsStrip()
                    previewStage()
                    editorTabsContent()
                }
            }
        }
    }
}

@Composable
private fun OpenAnimationEditor(
    config: AnimationConfig,
    onUpdateConfig: (AnimationConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabSectionCard(
            title = "Open Curve & Feel",
            subtitle = "Independent opening kinematics when launching an app from its icon"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = config.widthPercent > 0.98f && config.heightPercent > 0.98f && config.posYOffset == 0f,
                    onClick = {
                        onUpdateConfig(
                            config.copy(
                                widthPercent = 1.0f,
                                heightPercent = 1.0f,
                                posXOffset = 0f,
                                posYOffset = 0f,
                                windowCornerDp = 28f
                            )
                        )
                    },
                    label = { Text("Direct Bloom") }
                )
                FilterChip(
                    selected = config.widthPercent in 0.85f..0.95f,
                    onClick = {
                        onUpdateConfig(
                            config.copy(
                                widthPercent = 0.90f,
                                heightPercent = 0.88f,
                                posXOffset = 0f,
                                posYOffset = 0.04f,
                                windowCornerDp = 34f
                            )
                        )
                    },
                    label = { Text("Silk Mid-Frame") }
                )
                FilterChip(
                    selected = config.widthPercent < 0.72f,
                    onClick = {
                        onUpdateConfig(
                            config.copy(
                                widthPercent = 0.65f,
                                heightPercent = 0.56f,
                                posXOffset = 0f,
                                posYOffset = -0.12f,
                                windowCornerDp = 32f
                            )
                        )
                    },
                    label = { Text("Floating Pop") }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimationCurve.entries.forEach { curve ->
                    FilterChip(
                        selected = config.curve == curve,
                        onClick = { onUpdateConfig(config.copy(curve = curve)) },
                        label = { Text(curve.displayName) },
                        modifier = Modifier.testTag("anim_open_curve_${curve.name.lowercase()}")
                    )
                }
            }

            if (config.curve == AnimationCurve.SPRING) {
                LabSliderRow(
                    label = "Open Spring Stiffness",
                    valueText = "${config.stiffness.roundToInt()}",
                    value = config.stiffness,
                    valueRange = 120f..950f,
                    testTag = "anim_slider_stiffness",
                    onValueChange = { onUpdateConfig(config.copy(stiffness = it)) }
                )
                LabSliderRow(
                    label = "Open Damping Ratio",
                    valueText = String.format("%.2f", config.dampingRatio),
                    value = config.dampingRatio,
                    valueRange = 0.50f..1.05f,
                    testTag = "anim_slider_damping",
                    onValueChange = { onUpdateConfig(config.copy(dampingRatio = it)) }
                )
            } else {
                LabSliderRow(
                    label = "Open Duration",
                    valueText = "${config.durationMs} ms",
                    value = config.durationMs.toFloat(),
                    valueRange = 150f..1000f,
                    testTag = "anim_slider_duration",
                    onValueChange = { onUpdateConfig(config.copy(durationMs = it.roundToInt())) }
                )
            }

            LabSliderRow(
                label = "Icon Corner Radius",
                valueText = "${config.iconCornerDp.roundToInt()} dp",
                value = config.iconCornerDp,
                valueRange = 0f..32f,
                testTag = "anim_slider_icon_corner",
                onValueChange = { onUpdateConfig(config.copy(iconCornerDp = it)) }
            )
            LabSliderRow(
                label = "Open Window Corner Radius",
                valueText = "${config.windowCornerDp.roundToInt()} dp",
                value = config.windowCornerDp,
                valueRange = 0f..44f,
                testTag = "anim_slider_window_corner",
                onValueChange = { onUpdateConfig(config.copy(windowCornerDp = it)) }
            )
            LabSliderRow(
                label = "Open Motion Blur",
                valueText = "${(config.motionBlurStrength * 100).roundToInt()}%",
                value = config.motionBlurStrength,
                valueRange = 0f..1.50f,
                testTag = "anim_slider_motion_blur",
                onValueChange = { onUpdateConfig(config.copy(motionBlurStrength = it)) }
            )
        }

        LabSectionCard(
            title = "Open Mid-Flight Shape & Position",
            subtitle = "Optional shrunk target frame before expanding to 100% fullscreen"
        ) {
            LabSliderRow(
                label = "Open Width",
                valueText = "${(config.widthPercent * 100).roundToInt()}%",
                value = config.widthPercent,
                valueRange = 0.30f..1.0f,
                testTag = "anim_slider_width",
                onValueChange = { onUpdateConfig(config.copy(widthPercent = it)) }
            )
            LabSliderRow(
                label = "Open Height",
                valueText = "${(config.heightPercent * 100).roundToInt()}%",
                value = config.heightPercent,
                valueRange = 0.30f..1.0f,
                testTag = "anim_slider_height",
                onValueChange = { onUpdateConfig(config.copy(heightPercent = it)) }
            )
            LabSliderRow(
                label = "Open Horizontal Offset (X)",
                valueText = formatSignedPercent(config.posXOffset),
                value = config.posXOffset,
                valueRange = -1.0f..1.0f,
                testTag = "anim_slider_pos_x",
                onValueChange = { onUpdateConfig(config.copy(posXOffset = it)) }
            )
            LabSliderRow(
                label = "Open Vertical Offset (Y)",
                valueText = formatSignedPercent(config.posYOffset),
                value = config.posYOffset,
                valueRange = -1.0f..1.0f,
                testTag = "anim_slider_pos_y",
                onValueChange = { onUpdateConfig(config.copy(posYOffset = it)) }
            )
        }
    }
}

@Composable
private fun CloseAnimationEditor(
    config: AnimationConfig,
    trackedSwipeBiasX: Float,
    onUpdateConfig: (AnimationConfig) -> Unit,
    onTestClose: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabSectionCard(
            title = "Fake Navigation Bar Swipe Tracking",
            subtitle = "Closing horizontally follows wherever you swipe on the navigation bar (currently ${formatSwipeLabel(trackedSwipeBiasX)})"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Track Horizontal Swipe Position",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Swiping right swings the closing window right; left swings left; middle stays centered",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = config.closeTrackNavSwipeX,
                    onCheckedChange = { onUpdateConfig(config.copy(closeTrackNavSwipeX = it)) },
                    modifier = Modifier.testTag("anim_switch_close_track_nav_x")
                )
            }

            if (config.closeTrackNavSwipeX) {
                LabSliderRow(
                    label = "Horizontal Follow Strength",
                    valueText = "${(config.closeSwipeFollowStrength * 100).roundToInt()}%",
                    value = config.closeSwipeFollowStrength,
                    valueRange = 0f..1.50f,
                    testTag = "anim_slider_close_swipe_strength",
                    onValueChange = { onUpdateConfig(config.copy(closeSwipeFollowStrength = it)) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onUpdateConfig(
                            config.copy(
                                closeCurve = config.curve,
                                closeDurationMs = config.durationMs,
                                closeStiffness = config.stiffness,
                                closeDampingRatio = config.dampingRatio,
                                closeWidthPercent = config.widthPercent,
                                closeHeightPercent = config.heightPercent,
                                closePosXOffset = config.posXOffset,
                                closePosYOffset = config.posYOffset,
                                closeWindowCornerDp = config.windowCornerDp,
                                closeMotionBlurStrength = config.motionBlurStrength
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("anim_close_copy_open_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy Open")
                }
                FilledTonalButton(
                    onClick = onTestClose,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("anim_close_test_btn")
                ) {
                    Text("Replay Close")
                }
            }
        }

        LabSectionCard(
            title = "Close Curve, Arc & Corners",
            subtitle = "Completely separate from Opening so returning feels crisp and aerodynamic"
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimationCurve.entries.forEach { curve ->
                    FilterChip(
                        selected = config.closeCurve == curve,
                        onClick = { onUpdateConfig(config.copy(closeCurve = curve)) },
                        label = { Text(curve.displayName) },
                        modifier = Modifier.testTag("anim_close_curve_${curve.name.lowercase()}")
                    )
                }
            }

            if (config.closeCurve == AnimationCurve.SPRING) {
                LabSliderRow(
                    label = "Close Spring Stiffness",
                    valueText = "${config.closeStiffness.roundToInt()}",
                    value = config.closeStiffness,
                    valueRange = 120f..950f,
                    testTag = "anim_slider_close_stiffness",
                    onValueChange = { onUpdateConfig(config.copy(closeStiffness = it)) }
                )
                LabSliderRow(
                    label = "Close Damping Ratio",
                    valueText = String.format("%.2f", config.closeDampingRatio),
                    value = config.closeDampingRatio,
                    valueRange = 0.50f..1.05f,
                    testTag = "anim_slider_close_damping",
                    onValueChange = { onUpdateConfig(config.copy(closeDampingRatio = it)) }
                )
            } else {
                LabSliderRow(
                    label = "Close Duration",
                    valueText = "${config.closeDurationMs} ms",
                    value = config.closeDurationMs.toFloat(),
                    valueRange = 150f..1000f,
                    testTag = "anim_slider_close_duration",
                    onValueChange = { onUpdateConfig(config.copy(closeDurationMs = it.roundToInt())) }
                )
            }

            LabSliderRow(
                label = "Closing Arc Lift",
                valueText = "${config.closingArcLiftDp.roundToInt()} dp",
                value = config.closingArcLiftDp,
                valueRange = 0f..84f,
                testTag = "anim_slider_closing_arc",
                onValueChange = { onUpdateConfig(config.copy(closingArcLiftDp = it)) }
            )
            LabSliderRow(
                label = "Close Window Corner Radius",
                valueText = "${config.closeWindowCornerDp.roundToInt()} dp",
                value = config.closeWindowCornerDp,
                valueRange = 0f..48f,
                testTag = "anim_slider_close_window_corner",
                onValueChange = { onUpdateConfig(config.copy(closeWindowCornerDp = it)) }
            )
            LabSliderRow(
                label = "Close Motion Blur",
                valueText = "${(config.closeMotionBlurStrength * 100).roundToInt()}%",
                value = config.closeMotionBlurStrength,
                valueRange = 0f..1.50f,
                testTag = "anim_slider_close_motion_blur",
                onValueChange = { onUpdateConfig(config.copy(closeMotionBlurStrength = it)) }
            )
        }

        LabSectionCard(
            title = "Close Mid-Flight Shrink Frame",
            subtitle = "Customize where & how small the closing card shrinks mid-return"
        ) {
            LabSliderRow(
                label = "Close Width",
                valueText = "${(config.closeWidthPercent * 100).roundToInt()}%",
                value = config.closeWidthPercent,
                valueRange = 0.30f..1.0f,
                testTag = "anim_slider_close_width",
                onValueChange = { onUpdateConfig(config.copy(closeWidthPercent = it)) }
            )
            LabSliderRow(
                label = "Close Height",
                valueText = "${(config.closeHeightPercent * 100).roundToInt()}%",
                value = config.closeHeightPercent,
                valueRange = 0.30f..1.0f,
                testTag = "anim_slider_close_height",
                onValueChange = { onUpdateConfig(config.copy(closeHeightPercent = it)) }
            )
            LabSliderRow(
                label = "Base Close Horizontal Bias (X)",
                valueText = formatSignedPercent(config.closePosXOffset),
                value = config.closePosXOffset,
                valueRange = -1.0f..1.0f,
                testTag = "anim_slider_close_pos_x",
                onValueChange = { onUpdateConfig(config.copy(closePosXOffset = it)) }
            )
            LabSliderRow(
                label = "Base Close Vertical Bias (Y)",
                valueText = formatSignedPercent(config.closePosYOffset),
                value = config.closePosYOffset,
                valueRange = -1.0f..1.0f,
                testTag = "anim_slider_close_pos_y",
                onValueChange = { onUpdateConfig(config.copy(closePosYOffset = it)) }
            )
        }
    }
}

@Composable
private fun WorkspaceEffectsEditor(
    config: AnimationConfig,
    isOverlayPermissionGranted: Boolean,
    onUpdateConfig: (AnimationConfig) -> Unit,
    onOpenOverlaySettings: () -> Unit
) {
    var showJsonEditor by remember { mutableStateOf(false) }
    var jsonDraft by remember(config) { mutableStateOf(config.toJsonString()) }
    var jsonStatus by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LabSectionCard(
            title = "JSON Cubic-Bezier Engine",
            subtitle = "Per-channel position, width, height & corner splines with open/close JSON schema import"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "App Launch Animation",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Toggle morph animation on/off globally",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = config.appLaunchAnimationEnabled,
                    onCheckedChange = { onUpdateConfig(config.copy(appLaunchAnimationEnabled = it)) },
                    modifier = Modifier.testTag("anim_switch_launch_enabled")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Use JSON Bezier Curves",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Drives position, width, height & corner channels independently with overshoot",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = config.useJsonBezierCurves,
                    onCheckedChange = { onUpdateConfig(config.copy(useJsonBezierCurves = it)) },
                    modifier = Modifier.testTag("anim_switch_use_json_bezier")
                )
            }

            if (config.useJsonBezierCurves) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Advanced Window Texture",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Rich preview surface & chrome during window flight",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.advancedTexture,
                        onCheckedChange = { onUpdateConfig(config.copy(advancedTexture = it)) },
                        modifier = Modifier.testTag("anim_switch_advanced_texture")
                    )
                }

                LabSliderRow(
                    label = "Advanced Blur",
                    valueText = "${config.advancedBlur}%",
                    value = config.advancedBlur.toFloat(),
                    valueRange = 0f..100f,
                    testTag = "anim_slider_advanced_blur",
                    onValueChange = { onUpdateConfig(config.copy(advancedBlur = it.roundToInt().coerceIn(0, 100))) }
                )
                LabSliderRow(
                    label = "Advanced Scale",
                    valueText = "${config.advancedScale}%",
                    value = config.advancedScale.toFloat(),
                    valueRange = 0f..100f,
                    testTag = "anim_slider_advanced_scale",
                    onValueChange = { onUpdateConfig(config.copy(advancedScale = it.roundToInt().coerceIn(0, 100))) }
                )
                LabSliderRow(
                    label = "Advanced Smoothing",
                    valueText = "${config.advancedSmoothing}%",
                    value = config.advancedSmoothing.toFloat(),
                    valueRange = 0f..100f,
                    testTag = "anim_slider_advanced_smoothing",
                    onValueChange = { onUpdateConfig(config.copy(advancedSmoothing = it.roundToInt().coerceIn(0, 100))) }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onUpdateConfig(AnimationConfig.USER_BEZIER_PRESET.copy(useSystemOverlay = config.useSystemOverlay))
                        jsonStatus = "Loaded default JSON Bezier preset"
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("anim_load_user_json_btn")
                ) {
                    Text("Load User JSON")
                }
                FilledTonalButton(
                    onClick = { showJsonEditor = !showJsonEditor },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("anim_toggle_json_editor_btn")
                ) {
                    Text(if (showJsonEditor) "Hide JSON" else "Edit / Paste JSON")
                }
            }

            if (showJsonEditor) {
                OutlinedTextField(
                    value = jsonDraft,
                    onValueChange = {
                        jsonDraft = it
                        jsonStatus = null
                    },
                    label = { Text("Animation Curve JSON (v1)") },
                    minLines = 6,
                    maxLines = 12,
                    textStyle = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("anim_json_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = jsonStatus ?: "Supports open/close duration & cubic-bezier arrays",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (jsonStatus?.startsWith("Invalid") == true) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            val parsed = AnimationConfig.fromJsonString(jsonDraft)
                            if (parsed != null) {
                                onUpdateConfig(
                                    parsed.copy(
                                        useSystemOverlay = config.useSystemOverlay,
                                        useJsonBezierCurves = true
                                    )
                                )
                                jsonStatus = "Applied JSON v${parsed.version} (${parsed.durationMs}ms / ${parsed.closeDurationMs}ms)"
                            } else {
                                jsonStatus = "Invalid JSON format"
                            }
                        },
                        modifier = Modifier.testTag("anim_apply_json_btn")
                    ) {
                        Text("Apply JSON")
                    }
                }
            }
        }

        LabSectionCard(
            title = "Workspace Depth, Recoil & Overlay",
            subtitle = "Shared background response behind both Open and Close transitions"
        ) {
        LabSliderRow(
            label = "Home Grid Zoom",
            valueText = String.format("%.2fx", config.gridZoom),
            value = config.gridZoom,
            valueRange = 0.78f..1.05f,
            testTag = "anim_slider_grid_zoom",
            onValueChange = { onUpdateConfig(config.copy(gridZoom = it)) }
        )
        LabSliderRow(
            label = "Background Blur",
            valueText = "${config.blurRadiusDp.roundToInt()} dp",
            value = config.blurRadiusDp,
            valueRange = 0f..32f,
            testTag = "anim_slider_blur",
            onValueChange = { onUpdateConfig(config.copy(blurRadiusDp = it)) }
        )
        LabSliderRow(
            label = "Neighbor Icon Recoil",
            valueText = "${(config.homeRecoilStrength * 100).roundToInt()}%",
            value = config.homeRecoilStrength,
            valueRange = 0f..1.0f,
            testTag = "anim_slider_home_recoil",
            onValueChange = { onUpdateConfig(config.copy(homeRecoilStrength = it)) }
        )
        LabSliderRow(
            label = "Wallpaper Zoom",
            valueText = String.format("%.2fx", config.wallpaperScale),
            value = config.wallpaperScale,
            valueRange = 1.00f..1.25f,
            testTag = "anim_slider_wallpaper_scale",
            onValueChange = { onUpdateConfig(config.copy(wallpaperScale = it)) }
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Stretch icon with background",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Icon scales smoothly inside the resizing frame",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = config.stretchIconWithWindow,
                onCheckedChange = { onUpdateConfig(config.copy(stretchIconWithWindow = it)) },
                modifier = Modifier.testTag("anim_switch_stretch_icon")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.overlay_transition_title),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Render morph window above launching and returning apps",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = config.useSystemOverlay,
                onCheckedChange = { enabled ->
                    onUpdateConfig(config.copy(useSystemOverlay = enabled))
                    if (enabled && !isOverlayPermissionGranted) {
                        onOpenOverlaySettings()
                    }
                },
                modifier = Modifier.testTag("anim_switch_overlay")
            )
        }

        if (config.useSystemOverlay && !isOverlayPermissionGranted) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Grant Display over other apps to use overlay mode",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onOpenOverlaySettings,
                        modifier = Modifier.testTag("anim_lab_grant_overlay")
                    ) {
                        Text(stringResource(R.string.grant_overlay_cta))
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun LabSectionCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}

@Composable
private fun LabSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium
            )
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
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun formatSignedPercent(offset: Float): String {
    val pct = (offset * 100f).roundToInt()
    return when {
        pct > 0 -> "+$pct%"
        else -> "$pct%"
    }
}
