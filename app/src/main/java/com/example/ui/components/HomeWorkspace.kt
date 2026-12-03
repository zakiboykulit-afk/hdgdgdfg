package com.example.ui.components

import android.graphics.Rect
import android.graphics.RuntimeShader
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dock
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.db.GridPlacementHelper
import com.example.data.db.HomeItemEntity
import com.example.data.db.HomeItemType
import com.example.data.system.InstalledApp
import com.example.data.system.LauncherWidgetHostManager
import com.example.data.system.SystemAppsRepository
import com.example.ui.LauncherUiState
import com.example.ui.customization.CustomizationConfig
import com.example.ui.customization.DockStyle
import com.example.ui.customization.HomePageTransition
import com.example.ui.customization.HomeUnlockAnimationStyle
import com.example.ui.transition.MotionBlurHelper
import com.example.ui.transition.rememberMotionBlurShader
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class DragSession(
    val item: HomeItemEntity,
    val batchItems: List<HomeItemEntity>,
    val pointerInRoot: Offset,
    val startPointerInRoot: Offset,
    val hasMovedBeyondSlop: Boolean
)

@Composable
fun HomeWorkspace(
    uiState: LauncherUiState,
    pagerState: PagerState,
    appsRepository: SystemAppsRepository,
    widgetHostManager: LauncherWidgetHostManager,
    isEditMode: Boolean,
    isSelectionMode: Boolean,
    selectedItemIds: Set<Long>,
    activeEditingWidgetId: Long?,
    hiddenMorphComponentKeysProvider: () -> Set<String> = { emptySet() },
    activeMorphFolderId: Long? = null,
    folderOpenProgressProvider: () -> Float = { 0f },
    onSetEditMode: (Boolean) -> Unit,
    onToggleSelectionMode: () -> Unit,
    onToggleSelectItem: (Long) -> Unit,
    onClearSelection: () -> Unit,
    onCreateFolderFromSelected: () -> Unit,
    onRemoveSelected: () -> Unit,
    onSetActiveEditingWidget: (Long?) -> Unit,
    onRegisterIconBounds: (String, Rect, Int) -> Unit,
    onRegisterFolderBounds: (Long, Rect) -> Unit = { _, _ -> },
    onLaunchApp: (InstalledApp, Rect?) -> Unit,
    onOpenAppMenu: (InstalledApp) -> Unit,
    onOpenAppInfo: (InstalledApp) -> Unit,
    onMoveOrSwapGridItem: (HomeItemEntity, Int, Int, Int) -> Unit,
    onMoveOrSwapDockItem: (HomeItemEntity, Int) -> Unit,
    onMoveBatchGridItems: (List<Long>, Int, Int, Int) -> Unit,
    onMoveBatchDockItems: (List<Long>, Int) -> Unit,
    onRemoveHomeItem: (HomeItemEntity) -> Unit,
    onResizeWidget: (HomeItemEntity, Int, Int) -> Unit,
    onAddPage: () -> Unit,
    onRemovePage: (Int) -> Unit,
    onSwapPages: (Int, Int) -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenAnimationLab: () -> Unit,
    onOpenCustomizationStudio: () -> Unit,
    onOpenDockStudio: () -> Unit,
    onCreateFolder: () -> Unit,
    onOpenFolder: (HomeItemEntity, Rect?) -> Unit,
    onOpenSettings: () -> Unit,
    onRequestDefaultLauncher: () -> Unit,
    onDismissDefaultBanner: () -> Unit,
    onDoubleTapLock: () -> Unit,
    onSwipeDownNotifications: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit = onOpenDrawer,
    onOpenLiquidGlass: () -> Unit = onOpenCustomizationStudio,
    onDrawerVerticalDrag: (Float) -> Unit,
    onDrawerVerticalDragEnd: (Float) -> Unit,
    unlockRevealProgressProvider: () -> Float = { 1f },
    launchTransitionProgressProvider: () -> Float = { 0f },
    launchOriginRectProvider: () -> Rect? = { null },
    launchRecoilStrength: Float = 0.65f,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val customization = settings.customization
    val iconShape = remember(customization.iconShapeMask, customization.iconCornerRadiusPercent) {
        customization.resolvedIconShape()
    }
    val motionBlurShader = rememberMotionBlurShader()
    val pageCount = settings.pageCount.coerceAtLeast(1)
    val currentRealPage = pagerState.currentPage % pageCount
    val density = LocalDensity.current
    val hostView = LocalView.current
    val touchSlopPx = with(density) { 10.dp.toPx() }

    var dragSession by remember { mutableStateOf<DragSession?>(null) }
    var movingWidgetItem by remember { mutableStateOf<HomeItemEntity?>(null) }

    var rootBoundsInRoot by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var removeDropBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var infoDropBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val pageGridBounds = remember { mutableStateMapOf<Int, androidx.compose.ui.geometry.Rect>() }
    var dockBoundsInRoot by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    val activeGridBounds = pageGridBounds[currentRealPage]
    val iconDp = (50f * settings.iconSizeScale).dp

    // Auto-flip pages when dragging near left/right edge of screen
    val dragPointerX = dragSession?.pointerInRoot?.x
    val dragActive = dragSession?.hasMovedBeyondSlop == true
    LaunchedEffect(dragActive, dragPointerX, currentRealPage, pageCount) {
        val rootB = rootBoundsInRoot
        if (dragActive && dragPointerX != null && rootB != null && pageCount > 1) {
            val edgeMarginPx = with(density) { 28.dp.toPx() }
            if (dragPointerX < rootB.left + edgeMarginPx && currentRealPage > 0) {
                delay(480L)
                pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
            } else if (dragPointerX > rootB.right - edgeMarginPx && currentRealPage < pageCount - 1) {
                delay(480L)
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
            }
        }
    }

    fun startDragForItem(item: HomeItemEntity, rootPos: Offset) {
        hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        val batch = if (isSelectionMode && item.id in selectedItemIds && selectedItemIds.size > 1) {
            (uiState.homeItems + uiState.dockItems)
                .filter { it.id in selectedItemIds && it.spanX == 1 && it.spanY == 1 }
                .sortedWith(
                    compareBy<HomeItemEntity>(
                        { it.id != item.id },
                        { it.isDock },
                        { it.page },
                        { it.row },
                        { it.col },
                        { it.dockIndex }
                    )
                )
        } else {
            listOf(item)
        }
        dragSession = DragSession(
            item = item,
            batchItems = batch.ifEmpty { listOf(item) },
            pointerInRoot = rootPos,
            startPointerInRoot = rootPos,
            hasMovedBeyondSlop = false
        )
    }

    // Critically damped spring scale for Edit Mode (0.88f <-> 1.0f)
    val scaledEditStiffness = (settings.animationSpeed.stiffness * settings.customization.transitionSpeedScale.coerceIn(0.25f, 2.50f))
        .coerceIn(130f, 1450f)
    val pageScale by animateFloatAsState(
        targetValue = if (isEditMode) 0.88f else 1f,
        animationSpec = spring(
            stiffness = scaledEditStiffness,
            dampingRatio = settings.animationSpeed.dampingRatio
        ),
        label = "editModePageScale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { rootBoundsInRoot = it.boundsInRoot() }
            .then(
                if (isEditMode && !isSelectionMode) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        onSetEditMode(false)
                        onSetActiveEditingWidget(null)
                    }
                } else {
                    Modifier
                }
            )
            .pointerInput(isEditMode, movingWidgetItem, settings.swipeDownForNotifications) {
                if (!isEditMode && movingWidgetItem == null) {
                    var totalDy = 0f
                    var triggeredNotifShade = false
                    detectVerticalDragGestures(
                        onDragStart = {
                            totalDy = 0f
                            triggeredNotifShade = false
                        },
                        onDragEnd = {
                            if (!triggeredNotifShade) {
                                onDrawerVerticalDragEnd(totalDy)
                            }
                            totalDy = 0f
                            triggeredNotifShade = false
                        },
                        onDragCancel = {
                            if (!triggeredNotifShade) {
                                onDrawerVerticalDragEnd(0f)
                            }
                            totalDy = 0f
                            triggeredNotifShade = false
                        },
                        onVerticalDrag = { _, dragAmount ->
                            totalDy += dragAmount
                            if (totalDy < 0f) {
                                onDrawerVerticalDrag(dragAmount)
                            } else if (settings.swipeDownForNotifications && totalDy > 95f && !triggeredNotifShade) {
                                triggeredNotifShade = true
                                onSwipeDownNotifications()
                            }
                        }
                    )
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(
                    horizontal = customization.homeScreenPaddingHorizontalDp.dp,
                    vertical = customization.homeScreenPaddingVerticalDp.dp
                )
        ) {
            // Top Header Area: Drag Drop Zones / Moving Banner / Edit Mode Header / Default Prompt
            val currentDrag = dragSession
            if (currentDrag != null && currentDrag.hasMovedBeyondSlop) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val overRemove = removeDropBounds?.contains(currentDrag.pointerInRoot) == true
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .onGloballyPositioned { removeDropBounds = it.boundsInRoot() },
                        shape = RoundedCornerShape(16.dp),
                        color = if (overRemove) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        tonalElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.drop_to_remove),
                                tint = if (overRemove) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.drop_to_remove),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (overRemove) MaterialTheme.colorScheme.onErrorContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (currentDrag.item.itemType == HomeItemType.APP && currentDrag.batchItems.size == 1) {
                        val overInfo = infoDropBounds?.contains(currentDrag.pointerInRoot) == true
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .onGloballyPositioned { infoDropBounds = it.boundsInRoot() },
                            shape = RoundedCornerShape(16.dp),
                            color = if (overInfo) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            tonalElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = stringResource(R.string.drop_to_app_info),
                                    tint = if (overInfo) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.drop_to_app_info),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (overInfo) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else if (isSelectionMode) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("selection_mode_banner"),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    tonalElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${selectedItemIds.size} selected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("selection_count_text")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (selectedItemIds.size >= 2) {
                                    TextButton(
                                        onClick = onCreateFolderFromSelected,
                                        modifier = Modifier.testTag("selection_create_folder_button")
                                    ) {
                                        Text("Folder")
                                    }
                                }
                                if (selectedItemIds.isNotEmpty()) {
                                    TextButton(
                                        onClick = onRemoveSelected,
                                        modifier = Modifier.testTag("selection_remove_button")
                                    ) {
                                        Text("Remove")
                                    }
                                    TextButton(
                                        onClick = onClearSelection,
                                        modifier = Modifier.testTag("selection_clear_button")
                                    ) {
                                        Text("Clear")
                                    }
                                }
                                FilledTonalButton(
                                    onClick = onToggleSelectionMode,
                                    modifier = Modifier.testTag("selection_done_button")
                                ) {
                                    Text("Done")
                                }
                            }
                        }
                        Text(
                            text = if (selectedItemIds.isEmpty()) {
                                "Tap apps on Home or Dock to select them, then drag any one to reposition all together"
                            } else {
                                "Long-press & drag any selected app to move all ${selectedItemIds.size} to Home or Dock"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (movingWidgetItem != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                    tonalElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.tap_cell_to_place),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        TextButton(onClick = { movingWidgetItem = null }) {
                            Text(stringResource(R.string.cancel_action))
                        }
                    }
                }
            } else if (isEditMode || activeEditingWidgetId != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassSurface(
                            liquidGlass = customization.liquidGlass,
                            shape = CircleShape,
                            baseTintColor = Color(0xFF162230),
                            fallbackAlphaOverride = 0.30f,
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Text(
                                text = if (activeEditingWidgetId != null) stringResource(R.string.resize_widget)
                                else "Page ${currentRealPage + 1}/${settings.pageCount}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }

                        if (isEditMode && settings.pageCount < 6) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onAddPage)
                                    .testTag("edit_add_page_button")
                            ) {
                                LiquidGlassSurface(
                                    liquidGlass = customization.liquidGlass,
                                    shape = CircleShape,
                                    baseTintColor = Color(0xFF162230),
                                    fallbackAlphaOverride = 0.28f,
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.NoteAdd,
                                            contentDescription = stringResource(R.string.add_page),
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Page",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        if (isEditMode) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onToggleSelectionMode)
                                    .testTag("edit_bar_select")
                            ) {
                                LiquidGlassSurface(
                                    liquidGlass = customization.liquidGlass,
                                    shape = CircleShape,
                                    baseTintColor = if (isSelectionMode) Color(0xFF2B6EC7) else Color(0xFF162230),
                                    fallbackAlphaOverride = if (isSelectionMode) 0.55f else 0.28f,
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircleOutline,
                                            contentDescription = "Select multiple apps",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isSelectionMode) "Selecting" else "Select",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onCreateFolder)
                                    .testTag("edit_bar_folder")
                            ) {
                                LiquidGlassSurface(
                                    liquidGlass = customization.liquidGlass,
                                    shape = CircleShape,
                                    baseTintColor = Color(0xFF162230),
                                    fallbackAlphaOverride = 0.28f,
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CreateNewFolder,
                                            contentDescription = "New Folder",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Folder",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenAnimationLab)
                                    .testTag("pillar_developer")
                            ) {
                                LiquidGlassSurface(
                                    liquidGlass = customization.liquidGlass,
                                    shape = CircleShape,
                                    baseTintColor = Color(0xFF162230),
                                    fallbackAlphaOverride = 0.28f,
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Speed,
                                            contentDescription = "Developer Animation Lab",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Motion",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable {
                                onSetEditMode(false)
                                onSetActiveEditingWidget(null)
                            }
                            .testTag("done_edit_button")
                    ) {
                        LiquidGlassSurface(
                            liquidGlass = customization.liquidGlass,
                            shape = CircleShape,
                            baseTintColor = Color(0xFF4AA8FF),
                            fallbackAlphaOverride = 0.34f,
                            modifier = Modifier
                                .height(38.dp)
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.45f),
                                    shape = CircleShape
                                )
                        ) {
                            Text(
                                text = stringResource(R.string.done_editing),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.30f),
                                        offset = Offset(0f, 1f),
                                        blurRadius = 3f
                                    )
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }
                }
            } else if (!uiState.isDefaultLauncher && !settings.defaultPromptDismissed) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    tonalElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.default_launcher_banner_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onRequestDefaultLauncher,
                            modifier = Modifier.testTag("set_default_banner_button")
                        ) {
                            Text(stringResource(R.string.default_launcher_banner_cta))
                        }
                        IconButton(
                            onClick = onDismissDefaultBanner,
                            modifier = Modifier.testTag("dismiss_default_banner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.dismiss_banner_cd),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Home Pages Pager (Scales to 0.88f inside rounded frosted card framing in Edit Mode)
            HorizontalPager(
                state = pagerState,
                contentPadding = if (isEditMode) PaddingValues(horizontal = 24.dp) else PaddingValues(0.dp),
                pageSpacing = if (isEditMode) 12.dp else 0.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .offset(y = customization.homeGridVerticalOffsetDp.dp)
            ) { pageIndex ->
                val realPageIndex = pageIndex % pageCount
                val pageItems = remember(uiState.homeItems, realPageIndex) {
                    uiState.homeItems.filter { it.page == realPageIndex }
                }
                val pageEmpty = pageItems.isEmpty()

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val pageOffset = (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                            when (customization.homePageTransition) {
                                HomePageTransition.STANDARD -> {
                                    scaleX = pageScale
                                    scaleY = pageScale
                                }
                                HomePageTransition.DEPTH_SCALE -> {
                                    val depth = (1f - (abs(pageOffset) * 0.12f)).coerceIn(0.84f, 1f)
                                    scaleX = pageScale * depth
                                    scaleY = pageScale * depth
                                    alpha = (1f - abs(pageOffset) * 0.25f).coerceIn(0.55f, 1f)
                                }
                                HomePageTransition.TILT_CAROUSEL -> {
                                    scaleX = pageScale
                                    scaleY = pageScale
                                    rotationY = (pageOffset * -12f).coerceIn(-18f, 18f)
                                    cameraDistance = 12f * density.density
                                }
                                HomePageTransition.CROSSFADE -> {
                                    scaleX = pageScale
                                    scaleY = pageScale
                                    alpha = (1f - abs(pageOffset) * 0.72f).coerceIn(0f, 1f)
                                }
                            }
                        }
                        .then(
                            if (isEditMode) {
                                Modifier
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.28f),
                                        shape = RoundedCornerShape(28.dp)
                                    )
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Edit Mode page reorder & remove toolbar inside the scaled page card
                        AnimatedVisibility(visible = isEditMode && settings.pageCount > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onSwapPages(realPageIndex, realPageIndex - 1) },
                                    enabled = realPageIndex > 0,
                                    modifier = Modifier.testTag("move_page_left_$realPageIndex")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                        contentDescription = stringResource(R.string.move_page_left_cd),
                                        tint = Color.White.copy(alpha = if (realPageIndex > 0) 0.92f else 0.3f)
                                    )
                                }

                                if (pageEmpty) {
                                    TextButton(
                                        onClick = { onRemovePage(realPageIndex) },
                                        modifier = Modifier.testTag("remove_page_$realPageIndex")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.remove_empty_page),
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Page ${realPageIndex + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }

                                IconButton(
                                    onClick = { onSwapPages(realPageIndex, realPageIndex + 1) },
                                    enabled = realPageIndex < settings.pageCount - 1,
                                    modifier = Modifier.testTag("move_page_right_$realPageIndex")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                        contentDescription = stringResource(R.string.move_page_right_cd),
                                        tint = Color.White.copy(
                                            alpha = if (realPageIndex < settings.pageCount - 1) 0.92f else 0.3f
                                        )
                                    )
                                }
                            }
                        }

                        if (realPageIndex == 0 && settings.showAtAGlance) {
                            val headerDensityPx = density.density
                            AtAGlanceHeader(
                                modifier = Modifier.graphicsLayer {
                                    val p = unlockRevealProgressProvider().coerceIn(0f, 1f)
                                    val style = customization.homeUnlockAnimation
                                    if (p < 0.998f && style != HomeUnlockAnimationStyle.NONE) {
                                        val ease = 1f - (1f - p) * (1f - p) * (1f - p)
                                        val dy = -26f * headerDensityPx * (1f - ease)
                                        translationY = dy
                                        scaleX = lerp(0.90f, 1f, ease)
                                        scaleY = lerp(0.90f, 1f, ease)
                                        alpha = (p * 1.6f).coerceIn(0f, 1f)
                                        if (customization.homeUnlockMotionBlur) {
                                            val velBlur = sin(p * PI).toFloat() * (1f - ease) * 14f
                                            renderEffect = MotionBlurHelper.buildComposeMotionBlur(
                                                motionBlurShader,
                                                0f,
                                                velBlur
                                            )
                                        }
                                    } else {
                                        renderEffect = null
                                    }
                                }
                            )
                        }

                        val isFocusedSettledPage = pageIndex == pagerState.currentPage &&
                            abs(pagerState.currentPageOffsetFraction) < 0.02f

                        HomePageGrid(
                            pageIndex = realPageIndex,
                            isFocusedSettledPage = isFocusedSettledPage,
                            cols = settings.homeColumns,
                            rows = settings.homeRows,
                            pageCount = settings.pageCount,
                            showLabels = settings.showHomeLabels,
                            iconDp = iconDp,
                            customization = customization,
                            iconShape = iconShape,
                            motionBlurShader = motionBlurShader,
                            items = pageItems,
                            allHomeItems = uiState.homeItems,
                            uiState = uiState,
                            appsRepository = appsRepository,
                            widgetHostManager = widgetHostManager,
                            isEditMode = isEditMode,
                            isSelectionMode = isSelectionMode,
                            selectedItemIds = selectedItemIds,
                            activeEditingWidgetId = activeEditingWidgetId,
                            hiddenMorphComponentKeysProvider = hiddenMorphComponentKeysProvider,
                            activeMorphFolderId = activeMorphFolderId,
                            folderOpenProgressProvider = folderOpenProgressProvider,
                            isMovingWidget = movingWidgetItem != null,
                            dragSession = dragSession,
                            unlockRevealProgressProvider = unlockRevealProgressProvider,
                            launchTransitionProgressProvider = launchTransitionProgressProvider,
                            launchOriginRectProvider = launchOriginRectProvider,
                            launchRecoilStrength = launchRecoilStrength,
                            onGridBoundsChanged = { pIdx, bounds ->
                                pageGridBounds[pIdx] = bounds
                            },
                            onEmptyTap = { col, row ->
                                val moving = movingWidgetItem
                                if (moving != null) {
                                    onMoveOrSwapGridItem(moving, realPageIndex, col, row)
                                    movingWidgetItem = null
                                    onSetActiveEditingWidget(null)
                                } else if (activeEditingWidgetId != null) {
                                    onSetActiveEditingWidget(null)
                                } else if (isEditMode && !isSelectionMode) {
                                    onSetEditMode(false)
                                }
                            },
                            onEmptyDoubleTap = {
                                if (!isEditMode && settings.doubleTapToLock) {
                                    onDoubleTapLock()
                                }
                            },
                            onEmptyLongPress = {
                                hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                onSetActiveEditingWidget(null)
                                onSetEditMode(!isEditMode)
                            },
                            onRegisterIconBounds = onRegisterIconBounds,
                            onRegisterFolderBounds = onRegisterFolderBounds,
                            onLaunchApp = onLaunchApp,
                            onToggleSelectItem = onToggleSelectItem,
                            onOpenAppMenu = onOpenAppMenu,
                            onOpenFolder = onOpenFolder,
                            onSetActiveEditingWidget = onSetActiveEditingWidget,
                            onBeginMoveWidget = { widget ->
                                movingWidgetItem = widget
                                onSetActiveEditingWidget(null)
                            },
                            onResizeWidget = onResizeWidget,
                            onRemoveItem = onRemoveHomeItem,
                            onStartDrag = { item, rootPos ->
                                startDragForItem(item, rootPos)
                            },
                            onUpdateDrag = { delta ->
                                dragSession = dragSession?.let { cur ->
                                    val nextPos = cur.pointerInRoot + delta
                                    val moved = cur.hasMovedBeyondSlop ||
                                        (nextPos - cur.startPointerInRoot).getDistance() > touchSlopPx
                                    cur.copy(pointerInRoot = nextPos, hasMovedBeyondSlop = moved)
                                }
                            },
                            onEndDrag = {
                                val finished = dragSession
                                dragSession = null
                                if (finished != null) {
                                    handleDragRelease(
                                        finished = finished,
                                        currentPage = currentRealPage,
                                        cols = settings.homeColumns,
                                        rows = settings.homeRows,
                                        dockSlots = settings.dockSlots,
                                        isSelectionMode = isSelectionMode,
                                        gridBounds = activeGridBounds,
                                        dockBounds = dockBoundsInRoot,
                                        removeBounds = removeDropBounds,
                                        infoBounds = infoDropBounds,
                                        appsRepository = appsRepository,
                                        onToggleSelectItem = onToggleSelectItem,
                                        onOpenAppMenu = onOpenAppMenu,
                                        onOpenAppInfo = onOpenAppInfo,
                                        onMoveOrSwapGridItem = onMoveOrSwapGridItem,
                                        onMoveOrSwapDockItem = onMoveOrSwapDockItem,
                                        onMoveBatchGridItems = onMoveBatchGridItems,
                                        onMoveBatchDockItems = onMoveBatchDockItems,
                                        onRemoveHomeItem = onRemoveHomeItem
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(
                                    start = customization.homeGridPaddingHorizontalDp.dp,
                                    end = customization.homeGridPaddingHorizontalDp.dp,
                                    top = customization.homeGridPaddingVerticalDp.dp,
                                    bottom = (customization.homeGridPaddingVerticalDp + 12f).dp
                                )
                        )
                    }
                }
            }

            // Page indicator dots + Liquid Glass Search & 3D Cube pill bar above Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (settings.pageCount > 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        repeat(settings.pageCount) { idx ->
                            val selected = currentRealPage == idx
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 7.dp else 5.5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) Color.White
                                        else Color.White.copy(alpha = 0.45f)
                                    )
                            )
                        }
                    }
                }
                if (!isEditMode) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-14).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Frosted Liquid Glass Search Pill (compact visual pill with full 48dp touch target)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onOpenSearch)
                                .testTag("open_drawer_pill")
                        ) {
                            LiquidGlassSurface(
                                liquidGlass = customization.liquidGlass,
                                shape = CircleShape,
                                baseTintColor = Color(0xFFF6FAFF),
                                modifier = Modifier
                                    .height(28.dp)
                                    .border(
                                        width = 0.75.dp,
                                        color = Color.White.copy(alpha = 0.42f),
                                        shape = CircleShape
                                    )
                                    .testTag("home_search_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = stringResource(R.string.open_drawer_cd),
                                        tint = Color.White.copy(alpha = 0.96f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Search",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            letterSpacing = 0.1.sp,
                                            shadow = Shadow(
                                                color = Color.Black.copy(alpha = 0.28f),
                                                offset = Offset(0f, 1f),
                                                blurRadius = 3f
                                            )
                                        ),
                                        color = Color.White.copy(alpha = 0.96f)
                                    )
                                }
                            }
                        }

                        // Paired Frosted Liquid Glass 3D Cube Circle Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onOpenLiquidGlass)
                                .semantics { contentDescription = "Liquid Glass customization" }
                                .testTag("home_liquid_glass_cube_button")
                        ) {
                            LiquidGlassSurface(
                                liquidGlass = customization.liquidGlass,
                                shape = CircleShape,
                                baseTintColor = Color(0xFFF6FAFF),
                                modifier = Modifier
                                    .size(28.dp)
                                    .border(
                                        width = 0.75.dp,
                                        color = Color.White.copy(alpha = 0.42f),
                                        shape = CircleShape
                                    )
                            ) {
                                Canvas(modifier = Modifier.size(15.dp)) {
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val ringR = size.minDimension * 0.46f
                                    val cubeR = size.minDimension * 0.32f
                                    val dx = cubeR * 0.866f
                                    val dy = cubeR * 0.5f

                                    // Outer delicate circle ring
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.90f),
                                        radius = ringR,
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 1.1.dp.toPx())
                                    )

                                    // Isometric hexagon cube outline
                                    val hexPath = Path().apply {
                                        moveTo(cx, cy - cubeR)
                                        lineTo(cx + dx, cy - dy)
                                        lineTo(cx + dx, cy + dy)
                                        lineTo(cx, cy + cubeR)
                                        lineTo(cx - dx, cy + dy)
                                        lineTo(cx - dx, cy - dy)
                                        close()
                                    }
                                    val edgeStroke = Stroke(
                                        width = 1.1.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                    drawPath(
                                        path = hexPath,
                                        color = Color.White.copy(alpha = 0.96f),
                                        style = edgeStroke
                                    )

                                    // Inner Y-axis cube seams
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.96f),
                                        start = Offset(cx, cy),
                                        end = Offset(cx - dx, cy - dy),
                                        strokeWidth = 1.05.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.96f),
                                        start = Offset(cx, cy),
                                        end = Offset(cx + dx, cy - dy),
                                        strokeWidth = 1.05.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.96f),
                                        start = Offset(cx, cy),
                                        end = Offset(cx, cy + cubeR),
                                        strokeWidth = 1.05.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val showEditBottomBar = isEditMode && !(dragSession?.hasMovedBeyondSlop == true)
            if (showEditBottomBar) {
                EditModeBottomBar(
                    liquidGlass = customization.liquidGlass,
                    onOpenWallpapers = onOpenWallpapers,
                    onOpenCustomizationStudio = onOpenCustomizationStudio,
                    onOpenWidgets = onOpenWidgetPicker,
                    onOpenSettings = onOpenSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = customization.dockPaddingHorizontalDp.dp,
                            vertical = (customization.dockPaddingVerticalDp * 0.45f).coerceAtLeast(4f).dp
                        )
                        .offset(y = customization.dockVerticalOffsetDp.dp)
                )
            } else if (customization.dockStyle == DockStyle.HIDDEN) {
                Spacer(modifier = Modifier.height(10.dp))
            } else {
                DockBar(
                    dockSlots = settings.dockSlots,
                    dockItems = uiState.dockItems,
                    allApps = uiState.allApps,
                    showLabels = settings.showDockLabels,
                    iconDp = iconDp,
                    iconLabelSizeSp = customization.iconLabelSizeSp,
                    iconShape = iconShape,
                    dockStyle = customization.dockStyle,
                    dockCornerDp = customization.dockCornerDp,
                    dockOpacity = customization.dockOpacity,
                    dockPaddingHorizontalDp = customization.dockPaddingHorizontalDp,
                    dockPaddingVerticalDp = customization.dockPaddingVerticalDp,
                    appBackgroundEnabled = customization.appBackgroundEnabled,
                    appBackgroundOpacity = customization.appBackgroundOpacity,
                    liquidGlass = customization.liquidGlass,
                    iconVersion = uiState.iconVersion,
                    isEditMode = isEditMode,
                    isSelectionMode = isSelectionMode,
                    selectedItemIds = selectedItemIds,
                    hiddenMorphComponentKeysProvider = hiddenMorphComponentKeysProvider,
                    appsRepository = appsRepository,
                    dragSession = dragSession,
                    dockBoundsInRoot = dockBoundsInRoot,
                    unlockRevealProgressProvider = unlockRevealProgressProvider,
                    unlockStyle = customization.homeUnlockAnimation,
                    unlockMotionBlur = customization.homeUnlockMotionBlur,
                    launchTransitionProgressProvider = launchTransitionProgressProvider,
                    launchOriginRectProvider = launchOriginRectProvider,
                    launchRecoilStrength = launchRecoilStrength,
                    motionBlurShader = motionBlurShader,
                    onDockPositioned = { dockBoundsInRoot = it.boundsInRoot() },
                    onRegisterIconBounds = onRegisterIconBounds,
                    onLaunchApp = onLaunchApp,
                    onToggleSelectItem = onToggleSelectItem,
                    onOpenAppMenu = onOpenAppMenu,
                    onStartDrag = { item, rootPos ->
                        startDragForItem(item, rootPos)
                    },
                    onUpdateDrag = { delta ->
                        dragSession = dragSession?.let { cur ->
                            val nextPos = cur.pointerInRoot + delta
                            val moved = cur.hasMovedBeyondSlop ||
                                (nextPos - cur.startPointerInRoot).getDistance() > touchSlopPx
                            cur.copy(pointerInRoot = nextPos, hasMovedBeyondSlop = moved)
                        }
                    },
                    onEndDrag = {
                        val finished = dragSession
                        dragSession = null
                        if (finished != null) {
                            handleDragRelease(
                                finished = finished,
                                currentPage = currentRealPage,
                                cols = settings.homeColumns,
                                rows = settings.homeRows,
                                dockSlots = settings.dockSlots,
                                isSelectionMode = isSelectionMode,
                                gridBounds = activeGridBounds,
                                dockBounds = dockBoundsInRoot,
                                removeBounds = removeDropBounds,
                                infoBounds = infoDropBounds,
                                appsRepository = appsRepository,
                                onToggleSelectItem = onToggleSelectItem,
                                onOpenAppMenu = onOpenAppMenu,
                                onOpenAppInfo = onOpenAppInfo,
                                onMoveOrSwapGridItem = onMoveOrSwapGridItem,
                                onMoveOrSwapDockItem = onMoveOrSwapDockItem,
                                onMoveBatchGridItems = onMoveBatchGridItems,
                                onMoveBatchDockItems = onMoveBatchDockItems,
                                onRemoveHomeItem = onRemoveHomeItem
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(2f)
                        .padding(
                            horizontal = customization.dockPaddingHorizontalDp.dp,
                            vertical = (customization.dockPaddingVerticalDp * 0.45f).coerceAtLeast(2f).dp
                        )
                        .offset(y = customization.dockVerticalOffsetDp.dp)
                )
            }
        }

        // Floating dragged icon / multi-select batch ghost
        val activeDrag = dragSession
        if (activeDrag != null && activeDrag.hasMovedBeyondSlop) {
            val batch = activeDrag.batchItems
            val previewIcons = batch.take(3).mapNotNull { batchItem ->
                appsRepository.resolveApp(
                    batchItem.packageName,
                    batchItem.activityName,
                    batchItem.userSerialNumber
                )?.let { appsRepository.getIcon(it) }
            }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (activeDrag.pointerInRoot.x - 36.dp.toPx()).roundToInt(),
                            (activeDrag.pointerInRoot.y - 40.dp.toPx()).roundToInt()
                        )
                    }
                    .size(72.dp),
                contentAlignment = Alignment.Center
            ) {
                previewIcons.asReversed().forEachIndexed { revIdx, bmp ->
                    val stackIdx = previewIcons.lastIndex - revIdx
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        modifier = Modifier
                            .offset(x = (stackIdx * 6).dp, y = (-stackIdx * 4).dp)
                            .size(54.dp)
                            .then(if (iconShape != null) Modifier.clip(iconShape) else Modifier)
                    )
                }
                if (batch.size > 1) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        tonalElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = batch.size.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditModeBottomBar(
    liquidGlass: com.example.ui.customization.LiquidGlassConfig,
    onOpenWallpapers: () -> Unit,
    onOpenCustomizationStudio: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        liquidGlass = liquidGlass,
        shape = RoundedCornerShape(28.dp),
        baseTintColor = Color(0xFFF6FAFF),
        modifier = modifier
            .height(64.dp)
            .border(
                width = 0.9.dp,
                color = Color.White.copy(alpha = 0.36f),
                shape = RoundedCornerShape(28.dp)
            )
            .testTag("home_edit_glass_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. Wallpaper Carousel Icon
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenWallpapers)
                    .semantics {
                        contentDescription = "Wallpapers"
                    }
                    .testTag("pillar_wallpaper")
            ) {
                Canvas(modifier = Modifier.size(28.dp)) {
                    val w = size.width
                    val h = size.height
                    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    // Main rounded frame
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(w * 0.16f, h * 0.14f),
                        size = androidx.compose.ui.geometry.Size(w * 0.68f, h * 0.72f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                        style = stroke
                    )
                    // Side carousel wings
                    drawLine(
                        color = Color.White.copy(alpha = 0.78f),
                        start = Offset(w * 0.06f, h * 0.26f),
                        end = Offset(w * 0.06f, h * 0.74f),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.78f),
                        start = Offset(w * 0.94f, h * 0.26f),
                        end = Offset(w * 0.94f, h * 0.74f),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    // Mountain wave inside frame
                    val mountain = Path().apply {
                        moveTo(w * 0.22f, h * 0.70f)
                        lineTo(w * 0.42f, h * 0.48f)
                        lineTo(w * 0.56f, h * 0.60f)
                        lineTo(w * 0.72f, h * 0.44f)
                        lineTo(w * 0.78f, h * 0.70f)
                    }
                    drawPath(mountain, color = Color.White.copy(alpha = 0.90f), style = stroke)
                }
            }

            // 2. Overlapping Theme Rings / Customization Studio
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenCustomizationStudio)
                    .semantics {
                        contentDescription = "Customization Studio"
                    }
                    .testTag("edit_bar_studio")
            ) {
                Canvas(modifier = Modifier.size(28.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.25f
                    val stroke = Stroke(width = 2.dp.toPx())
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = r,
                        center = Offset(cx - r * 0.58f, cy + r * 0.35f),
                        style = stroke
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.90f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = stroke
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.95f),
                        radius = r,
                        center = Offset(cx + r * 0.58f, cy - r * 0.35f),
                        style = stroke
                    )
                }
            }

            // 3. Widgets Dashed Box + Cursor Icon
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenWidgets)
                    .semantics {
                        contentDescription = "Widgets"
                    }
                    .testTag("pillar_widgets")
            ) {
                Canvas(modifier = Modifier.size(28.dp)) {
                    val w = size.width
                    val h = size.height
                    val dash = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                        floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                        0f
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.88f),
                        topLeft = Offset(w * 0.14f, h * 0.14f),
                        size = androidx.compose.ui.geometry.Size(w * 0.66f, h * 0.66f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                        style = Stroke(width = 1.9.dp.toPx(), pathEffect = dash)
                    )
                    // Pointer cursor arrow at bottom-right
                    val cursor = Path().apply {
                        moveTo(w * 0.44f, h * 0.44f)
                        lineTo(w * 0.88f, h * 0.60f)
                        lineTo(w * 0.68f, h * 0.68f)
                        lineTo(w * 0.60f, h * 0.88f)
                        close()
                    }
                    drawPath(
                        path = cursor,
                        color = Color.White.copy(alpha = 0.96f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // 4. Settings Hexagon Nut Icon
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenSettings)
                    .semantics {
                        contentDescription = "Home Settings"
                    }
                    .testTag("pillar_settings")
            ) {
                Canvas(modifier = Modifier.size(28.dp)) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.40f
                    val hex = Path().apply {
                        for (i in 0 until 6) {
                            val angle = Math.toRadians((i * 60 - 90).toDouble())
                            val x = cx + (r * kotlin.math.cos(angle)).toFloat()
                            val y = cy + (r * kotlin.math.sin(angle)).toFloat()
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    drawPath(
                        path = hex,
                        color = Color.White.copy(alpha = 0.94f),
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.94f),
                        radius = r * 0.36f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun HomePageGrid(
    pageIndex: Int,
    isFocusedSettledPage: Boolean,
    cols: Int,
    rows: Int,
    pageCount: Int,
    showLabels: Boolean,
    iconDp: androidx.compose.ui.unit.Dp,
    customization: CustomizationConfig,
    iconShape: Shape?,
    motionBlurShader: RuntimeShader?,
    items: List<HomeItemEntity>,
    allHomeItems: List<HomeItemEntity>,
    uiState: LauncherUiState,
    appsRepository: SystemAppsRepository,
    widgetHostManager: LauncherWidgetHostManager,
    isEditMode: Boolean,
    isSelectionMode: Boolean,
    selectedItemIds: Set<Long>,
    activeEditingWidgetId: Long?,
    hiddenMorphComponentKeysProvider: () -> Set<String>,
    activeMorphFolderId: Long?,
    folderOpenProgressProvider: () -> Float,
    isMovingWidget: Boolean,
    dragSession: DragSession?,
    unlockRevealProgressProvider: () -> Float,
    launchTransitionProgressProvider: () -> Float,
    launchOriginRectProvider: () -> Rect?,
    launchRecoilStrength: Float,
    onGridBoundsChanged: (Int, androidx.compose.ui.geometry.Rect) -> Unit,
    onEmptyTap: (Int, Int) -> Unit,
    onEmptyDoubleTap: () -> Unit,
    onEmptyLongPress: () -> Unit,
    onRegisterIconBounds: (String, Rect, Int) -> Unit,
    onRegisterFolderBounds: (Long, Rect) -> Unit,
    onLaunchApp: (InstalledApp, Rect?) -> Unit,
    onToggleSelectItem: (Long) -> Unit,
    onOpenAppMenu: (InstalledApp) -> Unit,
    onOpenFolder: (HomeItemEntity, Rect?) -> Unit,
    onSetActiveEditingWidget: (Long?) -> Unit,
    onBeginMoveWidget: (HomeItemEntity) -> Unit,
    onResizeWidget: (HomeItemEntity, Int, Int) -> Unit,
    onRemoveItem: (HomeItemEntity) -> Unit,
    onStartDrag: (HomeItemEntity, Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val densityPx = density.density
    val guideShape = remember { RoundedCornerShape(12.dp) }
    val dropHighlightShape = remember { RoundedCornerShape(16.dp) }
    val widgetShape = remember(customization.widgetCornerDp) { RoundedCornerShape(customization.widgetCornerDp.dp) }
    val iconShapePercent = remember(customization.iconShapeMask, customization.iconCornerRadiusPercent) {
        customization.resolvedIconCornerPercent()
    }

    var localBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .onGloballyPositioned {
                val b = it.boundsInRoot()
                if (b != localBounds) {
                    localBounds = b
                    onGridBoundsChanged(pageIndex, b)
                }
            }
            .pointerInput(pageIndex, cols, rows, isMovingWidget, isEditMode, isSelectionMode, activeEditingWidgetId) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val c = floor((tapOffset.x / w) * cols).toInt().coerceIn(0, cols - 1)
                        val r = floor((tapOffset.y / h) * rows).toInt().coerceIn(0, rows - 1)
                        onEmptyTap(c, r)
                    },
                    onDoubleTap = { onEmptyDoubleTap() },
                    onLongPress = { onEmptyLongPress() }
                )
            }
    ) {
        val cellWidthDp = maxWidth / cols
        val cellHeightDp = maxHeight / rows
        val cellWidthPx = with(density) { cellWidthDp.toPx() }
        val cellHeightPx = with(density) { cellHeightDp.toPx() }
        val maxCellIconDp = (cellHeightDp - if (showLabels) 16.dp else 6.dp).coerceAtLeast(30.dp)
        val effectiveIconDp = minOf(iconDp, maxCellIconDp)

        val showGridGuides = isEditMode || isMovingWidget || (dragSession?.hasMovedBeyondSlop == true)
        AnimatedVisibility(
            visible = showGridGuides,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0 until cols) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .padding(3.dp)
                                    .border(
                                        width = 1.dp,
                                        color = Color.White.copy(alpha = 0.22f),
                                        shape = guideShape
                                    )
                            )
                        }
                    }
                }
            }
        }

        if (dragSession != null && dragSession.hasMovedBeyondSlop && localBounds != null) {
            val lb = localBounds!!
            if (lb.contains(dragSession.pointerInRoot)) {
                val relX = dragSession.pointerInRoot.x - lb.left
                val relY = dragSession.pointerInRoot.y - lb.top
                val targetCol = floor(relX / cellWidthPx).toInt()
                    .coerceIn(0, (cols - dragSession.item.spanX).coerceAtLeast(0))
                val targetRow = floor(relY / cellHeightPx).toInt()
                    .coerceIn(0, (rows - dragSession.item.spanY).coerceAtLeast(0))

                if (dragSession.batchItems.size > 1) {
                    val movingIds = dragSession.batchItems.map { it.id }.toSet()
                    val previewSlots = GridPlacementHelper.previewBatchTargetSlots(
                        count = dragSession.batchItems.size,
                        targetPage = pageIndex,
                        targetCol = targetCol,
                        targetRow = targetRow,
                        cols = cols,
                        rows = rows,
                        pageCount = pageCount,
                        allHomeItems = allHomeItems,
                        movingIds = movingIds
                    ).filter { it.page == pageIndex }
                    previewSlots.forEach { slot ->
                        Box(
                            modifier = Modifier
                                .offset(x = cellWidthDp * slot.col, y = cellHeightDp * slot.row)
                                .size(width = cellWidthDp, height = cellHeightDp)
                                .padding(4.dp)
                                .background(
                                    Color.White.copy(alpha = 0.22f),
                                    dropHighlightShape
                                )
                                .border(
                                    1.5.dp,
                                    Color.White.copy(alpha = 0.72f),
                                    dropHighlightShape
                                )
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .offset(x = cellWidthDp * targetCol, y = cellHeightDp * targetRow)
                            .size(
                                width = cellWidthDp * dragSession.item.spanX,
                                height = cellHeightDp * dragSession.item.spanY
                            )
                            .padding(4.dp)
                            .background(
                                Color.White.copy(alpha = 0.20f),
                                dropHighlightShape
                            )
                            .border(
                                1.5.dp,
                                Color.White.copy(alpha = 0.65f),
                                dropHighlightShape
                            )
                    )
                }
            }
        }

        val currentStartDrag by rememberUpdatedState(onStartDrag)
        val currentUpdateDrag by rememberUpdatedState(onUpdateDrag)
        val currentEndDrag by rememberUpdatedState(onEndDrag)

        items.forEach { item ->
            key(item.id) {
                val isHiddenByDrag = dragSession?.hasMovedBeyondSlop == true &&
                    dragSession.batchItems.any { it.id == item.id }
                val isSelected = isSelectionMode && item.id in selectedItemIds
                val latestItem by rememberUpdatedState(item)

                // Precompute normalized grid geometry for unlock & launch recoil (zero runtime allocations)
                val normCol = item.col - (cols - 1) * 0.5f
                val normRow = item.row - (rows - 1) * 0.5f
                val maxCenterDist = hypot(cols * 0.5f, rows * 0.5f).coerceAtLeast(0.5f)
                val centerNorm = (hypot(normCol, normRow) / maxCenterDist).coerceIn(0f, 1f)
                val rowNorm = (item.row.toFloat() / rows.coerceAtLeast(1)).coerceIn(0f, 1f)

                if (item.itemType == HomeItemType.APP) {
                    val resolvedApp = remember(item.packageName, item.activityName, item.userSerialNumber, uiState.allApps) {
                        appsRepository.resolveApp(item.packageName, item.activityName, item.userSerialNumber)
                    }
                    if (resolvedApp != null) {
                        val iconBmp = remember(resolvedApp.componentKey, uiState.iconVersion) {
                            appsRepository.getIcon(resolvedApp)
                        }
                        val iconBg = remember(
                            resolvedApp.componentKey,
                            uiState.iconVersion,
                            customization.appBackgroundEnabled,
                            item.spanX,
                            item.spanY
                        ) {
                            if (customization.appBackgroundEnabled || item.spanX > 1 || item.spanY > 1) {
                                appsRepository.getIconBackground(resolvedApp)
                            } else {
                                null
                            }
                        }
                        var itemCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                        val tileCenterHolder = remember { OffsetRef() }

                        // Never unmount the Box owning pointerInput while dragging, or Compose cancels the gesture!
                        Box(
                            modifier = Modifier
                                .offset(x = cellWidthDp * item.col, y = cellHeightDp * item.row)
                                .size(
                                    width = cellWidthDp * item.spanX,
                                    height = cellHeightDp * item.spanY
                                )
                                .onGloballyPositioned { itemCoords = it }
                                .graphicsLayer { alpha = if (isHiddenByDrag) 0.16f else 1f }
                                .pointerInput(item.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { localOffset ->
                                            val rootPos = itemCoords?.localToRoot(localOffset) ?: localOffset
                                            currentStartDrag(latestItem, rootPos)
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            currentUpdateDrag(dragAmount)
                                        },
                                        onDragEnd = { currentEndDrag() },
                                        onDragCancel = { currentEndDrag() }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            AppIconTile(
                                label = resolvedApp.label,
                                iconBitmap = iconBmp,
                                showLabel = showLabels,
                                onWallpaper = true,
                                iconSize = effectiveIconDp,
                                labelSizeSp = customization.iconLabelSizeSp,
                                iconShape = iconShape,
                                iconShapePercent = iconShapePercent,
                                iconBackground = iconBg,
                                appBackgroundEnabled = customization.appBackgroundEnabled,
                                appBackgroundOpacity = customization.appBackgroundOpacity,
                                spanX = item.spanX,
                                spanY = item.spanY,
                                cellWidth = cellWidthDp,
                                cellHeight = cellHeightDp,
                                testTag = "home_app_${resolvedApp.packageName}",
                                onBoundsChanged = { bounds ->
                                    tileCenterHolder.offset = Offset(bounds.exactCenterX(), bounds.exactCenterY())
                                    val minExpectedW = effectiveIconDp.value * densityPx * 0.85f
                                    val isResting = isFocusedSettledPage &&
                                        !isEditMode &&
                                        launchTransitionProgressProvider() < 0.01f &&
                                        unlockRevealProgressProvider() > 0.99f &&
                                        bounds.width() >= minExpectedW
                                    if (isResting) {
                                        onRegisterIconBounds(resolvedApp.componentKey, bounds, pageIndex)
                                    }
                                },
                                onClick = { bounds ->
                                    when {
                                        isSelectionMode -> onToggleSelectItem(item.id)
                                        isEditMode -> onOpenAppMenu(resolvedApp)
                                        else -> onLaunchApp(resolvedApp, bounds)
                                    }
                                },
                                onLongClick = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(unbounded = true)
                                    .graphicsLayer {
                                    val isHiddenMorph = resolvedApp.componentKey in hiddenMorphComponentKeysProvider()
                                    var netAlpha = if (isHiddenMorph) 0f else 1f
                                    var netTx = 0f
                                    var netTy = 0f
                                    var netScale = if (isSelected) 0.92f else 1f
                                    var blurVecX = 0f
                                    var blurVecY = 0f

                                    val unlockP = unlockRevealProgressProvider().coerceIn(0f, 1f)
                                    val uStyle = customization.homeUnlockAnimation
                                    if (unlockP < 0.998f && uStyle != HomeUnlockAnimationStyle.NONE) {
                                        val delay = when (uStyle) {
                                            HomeUnlockAnimationStyle.WATERFALL_CASCADE ->
                                                rowNorm * 0.28f + abs(normCol) * 0.025f
                                            HomeUnlockAnimationStyle.FLY_ZOOM ->
                                                ((1f - centerNorm) * 0.24f).coerceIn(0f, 0.28f)
                                            HomeUnlockAnimationStyle.RADIAL_BURST ->
                                                centerNorm * 0.28f
                                            HomeUnlockAnimationStyle.NONE -> 0f
                                        }
                                        val localT = ((unlockP - delay) / (1f - delay).coerceAtLeast(0.2f)).coerceIn(0f, 1f)
                                        val inv = 1f - localT
                                        val ease = 1f - inv * inv * inv
                                        val remain = 1f - ease
                                        when (uStyle) {
                                            HomeUnlockAnimationStyle.WATERFALL_CASCADE -> {
                                                netTy += (46f + normRow * 10f) * densityPx * remain
                                                netScale *= lerp(0.78f, 1f, ease)
                                            }
                                            HomeUnlockAnimationStyle.FLY_ZOOM -> {
                                                netTx += normCol * 38f * densityPx * remain
                                                netTy += (normRow * 32f + 22f) * densityPx * remain
                                                netScale *= lerp(0.58f, 1f, ease)
                                            }
                                            HomeUnlockAnimationStyle.RADIAL_BURST -> {
                                                netTx += -normCol * 26f * densityPx * remain
                                                netTy += (-normRow * 24f + 16f) * densityPx * remain
                                                netScale *= lerp(0.68f, 1f, ease)
                                            }
                                            HomeUnlockAnimationStyle.NONE -> Unit
                                        }
                                        netAlpha *= (localT * 1.45f).coerceIn(0f, 1f)
                                        if (customization.homeUnlockMotionBlur && localT in 0.04f..0.92f) {
                                            val velEnv = sin(localT * PI).toFloat() * (1f - localT * 0.3f)
                                            blurVecX = (netTx / (remain.coerceAtLeast(0.15f))) * 0.16f * velEnv
                                            blurVecY = (netTy / (remain.coerceAtLeast(0.15f))) * 0.16f * velEnv
                                        }
                                    }

                                    // Neighboring icon recoil while another app opens/closes
                                    val launchP = launchTransitionProgressProvider().coerceIn(0f, 1f)
                                    val lRect = launchOriginRectProvider()
                                    val tCenter = tileCenterHolder.offset
                                    if (!isHiddenMorph && launchP > 0.005f && lRect != null && tCenter != null && launchRecoilStrength > 0.01f) {
                                        val dx = tCenter.x - lRect.exactCenterX()
                                        val dy = tCenter.y - lRect.exactCenterY()
                                        val dist = hypot(dx, dy).coerceAtLeast(1f)
                                        val maxRange = 460f * densityPx
                                        val prox = (1f - dist / maxRange).coerceIn(0f, 1f)
                                        if (prox > 0.01f) {
                                            val wave = sin(launchP * PI).toFloat() * launchRecoilStrength * prox
                                            val push = 11f * densityPx * wave
                                            netTx += (dx / dist) * push
                                            netTy += (dy / dist) * push
                                            netScale *= (1f - 0.055f * wave)
                                        }
                                    }

                                    alpha = netAlpha
                                    translationX = netTx
                                    translationY = netTy
                                    scaleX = netScale
                                    scaleY = netScale
                                    renderEffect = if (abs(blurVecX) > 1.1f || abs(blurVecY) > 1.1f) {
                                        MotionBlurHelper.buildComposeMotionBlur(motionBlurShader, blurVecX, blurVecY, 16f)
                                    } else {
                                        null
                                    }
                                }
                            )

                            if (isSelectionMode) {
                                SelectionBadge(
                                    selected = isSelected,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                )
                            } else if (isEditMode) {
                                Surface(
                                    onClick = { onRemoveItem(item) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.remove_from_home),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                AppResizeHandle(
                                    item = item,
                                    cellWidthPx = cellWidthDp.value * densityPx,
                                    cellHeightPx = cellHeightDp.value * densityPx,
                                    onResize = { targetItem, dX, dY -> onResizeWidget(targetItem, dX, dY) },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                )
                            }
                        }
                    }
                } else if (item.itemType == HomeItemType.FOLDER) {
                    var folderCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    Box(
                        modifier = Modifier
                            .offset(x = cellWidthDp * item.col, y = cellHeightDp * item.row)
                            .size(width = cellWidthDp, height = cellHeightDp)
                            .onGloballyPositioned { folderCoords = it }
                            .graphicsLayer {
                                var netAlpha = if (isHiddenByDrag) 0.16f else 1f
                                var netTx = 0f
                                var netTy = 0f
                                var netScale = 1f
                                val unlockP = unlockRevealProgressProvider().coerceIn(0f, 1f)
                                val uStyle = customization.homeUnlockAnimation
                                if (unlockP < 0.998f && uStyle != HomeUnlockAnimationStyle.NONE) {
                                    val delay = when (uStyle) {
                                        HomeUnlockAnimationStyle.WATERFALL_CASCADE -> rowNorm * 0.28f + abs(normCol) * 0.025f
                                        HomeUnlockAnimationStyle.FLY_ZOOM -> ((1f - centerNorm) * 0.24f).coerceIn(0f, 0.28f)
                                        HomeUnlockAnimationStyle.RADIAL_BURST -> centerNorm * 0.28f
                                        HomeUnlockAnimationStyle.NONE -> 0f
                                    }
                                    val localT = ((unlockP - delay) / (1f - delay).coerceAtLeast(0.2f)).coerceIn(0f, 1f)
                                    val inv = 1f - localT
                                    val ease = 1f - inv * inv * inv
                                    val remain = 1f - ease
                                    when (uStyle) {
                                        HomeUnlockAnimationStyle.WATERFALL_CASCADE -> {
                                            netTy = (46f + normRow * 10f) * densityPx * remain
                                            netScale = lerp(0.78f, 1f, ease)
                                        }
                                        HomeUnlockAnimationStyle.FLY_ZOOM -> {
                                            netTx = normCol * 38f * densityPx * remain
                                            netTy = (normRow * 32f + 22f) * densityPx * remain
                                            netScale = lerp(0.58f, 1f, ease)
                                        }
                                        HomeUnlockAnimationStyle.RADIAL_BURST -> {
                                            netTx = -normCol * 26f * densityPx * remain
                                            netTy = (-normRow * 24f + 16f) * densityPx * remain
                                            netScale = lerp(0.68f, 1f, ease)
                                        }
                                        HomeUnlockAnimationStyle.NONE -> Unit
                                    }
                                    netAlpha *= (localT * 1.45f).coerceIn(0f, 1f)
                                }
                                alpha = netAlpha
                                translationX = netTx
                                translationY = netTy
                                scaleX = netScale
                                scaleY = netScale
                            }
                            .pointerInput(item.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { localOffset ->
                                        val rootPos = folderCoords?.localToRoot(localOffset) ?: localOffset
                                        currentStartDrag(latestItem, rootPos)
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        currentUpdateDrag(dragAmount)
                                    },
                                    onDragEnd = { currentEndDrag() },
                                    onDragCancel = { currentEndDrag() }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        FolderTile(
                            folderItem = item,
                            allApps = uiState.allApps,
                            iconVersion = uiState.iconVersion,
                            appsRepository = appsRepository,
                            customization = customization,
                            showLabel = showLabels,
                            iconSize = effectiveIconDp,
                            morphHideProgressProvider = {
                                if (activeMorphFolderId == item.id) folderOpenProgressProvider() else 0f
                            },
                            onBoundsChanged = { rect ->
                                onRegisterFolderBounds(item.id, rect)
                            },
                            onClick = { bounds ->
                                if (isSelectionMode) onToggleSelectItem(item.id)
                                else onOpenFolder(item, bounds)
                            },
                            onLongClick = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .wrapContentHeight(unbounded = true)
                        )

                        if (isSelectionMode) {
                            SelectionBadge(
                                selected = isSelected,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                            )
                        } else if (isEditMode) {
                            Surface(
                                onClick = { onRemoveItem(item) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.remove_from_home),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                } else if (item.itemType == HomeItemType.WIDGET && item.appWidgetId != -1) {
                    val providerInfo = remember(item.appWidgetId) {
                        widgetHostManager.getAppWidgetInfo(item.appWidgetId)
                    }
                    val widgetWidthDp = (cellWidthDp * item.spanX).value.roundToInt().coerceAtLeast(60)
                    val widgetHeightDp = (cellHeightDp * item.spanY).value.roundToInt().coerceAtLeast(60)
                    val isEditingThis = activeEditingWidgetId == item.id

                    Box(
                        modifier = Modifier
                            .offset(x = cellWidthDp * item.col, y = cellHeightDp * item.row)
                            .size(
                                width = cellWidthDp * item.spanX,
                                height = cellHeightDp * item.spanY
                            )
                            .graphicsLayer {
                                val unlockP = unlockRevealProgressProvider().coerceIn(0f, 1f)
                                val uStyle = customization.homeUnlockAnimation
                                if (unlockP < 0.998f && uStyle != HomeUnlockAnimationStyle.NONE) {
                                    val delay = rowNorm * 0.22f
                                    val localT = ((unlockP - delay) / (1f - delay).coerceAtLeast(0.2f)).coerceIn(0f, 1f)
                                    val ease = 1f - (1f - localT) * (1f - localT) * (1f - localT)
                                    translationY = 34f * densityPx * (1f - ease)
                                    val s = lerp(0.86f, 1f, ease)
                                    scaleX = s
                                    scaleY = s
                                    alpha = (localT * 1.4f).coerceIn(0f, 1f)
                                }
                            }
                            .padding(4.dp)
                            .then(
                                if (customization.widgetBackdropAlpha > 0.01f) {
                                    Modifier.background(
                                        MaterialTheme.colorScheme.surface.copy(alpha = customization.widgetBackdropAlpha),
                                        widgetShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (isEditingThis || isEditMode) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = widgetShape
                                    )
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        if (providerInfo != null) {
                            AndroidView(
                                factory = { ctx ->
                                    FrameLayout(ctx).apply {
                                        val hostView = widgetHostManager.getOrCreateHostView(
                                            context = context,
                                            appWidgetId = item.appWidgetId,
                                            providerInfo = providerInfo,
                                            widthDp = widgetWidthDp,
                                            heightDp = widgetHeightDp,
                                            onLongPress = { onSetActiveEditingWidget(item.id) }
                                        )
                                        (hostView.parent as? ViewGroup)?.removeView(hostView)
                                        addView(
                                            hostView,
                                            FrameLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            )
                                        )
                                    }
                                },
                                update = { container ->
                                    val hostView = widgetHostManager.getOrCreateHostView(
                                        context = context,
                                        appWidgetId = item.appWidgetId,
                                        providerInfo = providerInfo,
                                        widthDp = widgetWidthDp,
                                        heightDp = widgetHeightDp,
                                        onLongPress = { onSetActiveEditingWidget(item.id) }
                                    )
                                    if (hostView.parent !== container) {
                                        (hostView.parent as? ViewGroup)?.removeView(hostView)
                                        container.removeAllViews()
                                        container.addView(
                                            hostView,
                                            FrameLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(widgetShape)
                            )
                        } else {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                shape = widgetShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = item.label.ifBlank { "Widget" },
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }

                        if (isEditingThis || isEditMode) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                tonalElevation = 6.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    IconButton(
                                        onClick = { onResizeWidget(item, -1, 0) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Outlined.Remove, contentDescription = "Shrink width", modifier = Modifier.size(16.dp))
                                    }
                                    Text("W${item.spanX}", style = MaterialTheme.typography.labelSmall)
                                    IconButton(
                                        onClick = { onResizeWidget(item, 1, 0) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = "Expand width", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onResizeWidget(item, 0, -1) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Outlined.Remove, contentDescription = "Shrink height", modifier = Modifier.size(16.dp))
                                    }
                                    Text("H${item.spanY}", style = MaterialTheme.typography.labelSmall)
                                    IconButton(
                                        onClick = { onResizeWidget(item, 0, 1) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = "Expand height", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onBeginMoveWidget(item) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Outlined.OpenWith, contentDescription = stringResource(R.string.move_item), modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onRemoveItem(item) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.remove_from_home), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionBadge(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f),
        modifier = modifier
            .size(22.dp)
            .border(1.5.dp, Color.White, CircleShape)
    ) {
        if (selected) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun DockBar(
    dockSlots: Int,
    dockItems: List<HomeItemEntity>,
    allApps: List<InstalledApp>,
    showLabels: Boolean,
    iconDp: androidx.compose.ui.unit.Dp,
    iconLabelSizeSp: Float,
    iconShape: Shape?,
    dockStyle: DockStyle,
    dockCornerDp: Float,
    dockOpacity: Float,
    dockPaddingHorizontalDp: Float,
    dockPaddingVerticalDp: Float,
    appBackgroundEnabled: Boolean,
    appBackgroundOpacity: Float,
    liquidGlass: com.example.ui.customization.LiquidGlassConfig,
    iconVersion: Int,
    isEditMode: Boolean,
    isSelectionMode: Boolean,
    selectedItemIds: Set<Long>,
    hiddenMorphComponentKeysProvider: () -> Set<String>,
    appsRepository: SystemAppsRepository,
    dragSession: DragSession?,
    dockBoundsInRoot: androidx.compose.ui.geometry.Rect?,
    unlockRevealProgressProvider: () -> Float,
    unlockStyle: HomeUnlockAnimationStyle,
    unlockMotionBlur: Boolean,
    launchTransitionProgressProvider: () -> Float,
    launchOriginRectProvider: () -> Rect?,
    launchRecoilStrength: Float,
    motionBlurShader: RuntimeShader?,
    onDockPositioned: (LayoutCoordinates) -> Unit,
    onRegisterIconBounds: (String, Rect, Int) -> Unit,
    onLaunchApp: (InstalledApp, Rect?) -> Unit,
    onToggleSelectItem: (Long) -> Unit,
    onOpenAppMenu: (InstalledApp) -> Unit,
    onStartDrag: (HomeItemEntity, Offset) -> Unit,
    onUpdateDrag: (Offset) -> Unit,
    onEndDrag: () -> Unit,
    modifier: Modifier = Modifier
) {
    val densityPx = LocalDensity.current.density
    val dockShape = remember(dockCornerDp) { RoundedCornerShape(dockCornerDp.dp) }
    val dockTintColor = when (dockStyle) {
        DockStyle.FROSTED_PILL -> Color(0xFFF6FAFF)
        DockStyle.FLOATING_CAPSULE -> MaterialTheme.colorScheme.surface
        DockStyle.SOLID_SURFACE -> MaterialTheme.colorScheme.surfaceVariant
        DockStyle.TRANSPARENT -> Color.Transparent
        DockStyle.HIDDEN -> Color.Transparent
    }
    val dockBorderModifier = if (dockStyle == DockStyle.FLOATING_CAPSULE) {
        Modifier.border(1.dp, Color.White.copy(alpha = 0.22f), dockShape)
    } else {
        Modifier
    }

    val currentStartDrag by rememberUpdatedState(onStartDrag)
    val currentUpdateDrag by rememberUpdatedState(onUpdateDrag)
    val currentEndDrag by rememberUpdatedState(onEndDrag)

    val dockMotionModifier = modifier
        .graphicsLayer {
            val p = unlockRevealProgressProvider().coerceIn(0f, 1f)
            if (p < 0.998f && unlockStyle != HomeUnlockAnimationStyle.NONE) {
                val localT = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                val inv = 1f - localT
                val ease = 1f - inv * inv * inv
                val rise = 58f * densityPx * (1f - ease)
                translationY = rise
                val s = lerp(0.84f, 1f, ease)
                scaleX = s
                scaleY = s
                alpha = (localT * 1.45f).coerceIn(0f, 1f)
                if (unlockMotionBlur && localT in 0.04f..0.90f) {
                    val velEnv = sin(localT * PI).toFloat() * (1f - localT * 0.3f)
                    renderEffect = MotionBlurHelper.buildComposeMotionBlur(
                        motionBlurShader,
                        0f,
                        16f * velEnv,
                        16f
                    )
                } else {
                    renderEffect = null
                }
            } else {
                renderEffect = null
            }
        }
        .then(dockBorderModifier)

    val dockContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned(onDockPositioned)
                .padding(
                    horizontal = (dockPaddingHorizontalDp * 0.35f).coerceIn(4f, 20f).dp,
                    vertical = dockPaddingVerticalDp.dp
                ),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val byIndex = remember(dockItems) { dockItems.associateBy { it.dockIndex } }
            val hoverSlot = if (dragSession != null &&
                dragSession.hasMovedBeyondSlop &&
                dockBoundsInRoot != null &&
                dockBoundsInRoot.contains(dragSession.pointerInRoot)
            ) {
                floor(((dragSession.pointerInRoot.x - dockBoundsInRoot.left) / dockBoundsInRoot.width.coerceAtLeast(1f)) * dockSlots)
                    .toInt().coerceIn(0, dockSlots - 1)
            } else {
                -1
            }

            val hoverSlotSet = remember(hoverSlot, dragSession, dockSlots) {
                if (hoverSlot < 0 || dragSession == null) emptySet()
                else {
                    val count = minOf(dragSession.batchItems.count { it.itemType == HomeItemType.APP }, dockSlots)
                    List(count.coerceAtLeast(1)) { idx -> (hoverSlot + idx) % dockSlots }.toSet()
                }
            }

            for (slot in 0 until dockSlots) {
                val item = byIndex[slot]
                val isHoverTarget = slot in hoverSlotSet

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = if (showLabels) (52f + iconLabelSizeSp.coerceIn(8f, 18f) * 1.4f).dp else 46.dp)
                        .then(
                            if (isHoverTarget) {
                                Modifier
                                    .background(
                                        Color.White.copy(alpha = 0.24f),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .border(
                                        1.5.dp,
                                        Color.White.copy(alpha = 0.65f),
                                        RoundedCornerShape(16.dp)
                                    )
                            } else if (isEditMode && item == null) {
                                Modifier
                                    .padding(3.dp)
                                    .border(
                                        1.dp,
                                        Color.White.copy(alpha = 0.20f),
                                        RoundedCornerShape(14.dp)
                                    )
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (item != null) {
                        val isHiddenByDrag = dragSession?.hasMovedBeyondSlop == true &&
                            dragSession.batchItems.any { it.id == item.id }
                        val isSelected = isSelectionMode && item.id in selectedItemIds
                        val latestItem by rememberUpdatedState(item)
                        val app = remember(item.packageName, item.activityName, item.userSerialNumber, allApps) {
                            appsRepository.resolveApp(item.packageName, item.activityName, item.userSerialNumber)
                        }
                        if (app != null) {
                            val iconBmp = remember(app.componentKey, iconVersion) { appsRepository.getIcon(app) }
                            var dockCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                            val dockCenterHolder = remember { OffsetRef() }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .onGloballyPositioned { dockCoords = it }
                                    .graphicsLayer { alpha = if (isHiddenByDrag) 0.16f else 1f }
                                    .pointerInput(item.id) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { localOffset ->
                                                val rootPos = dockCoords?.localToRoot(localOffset) ?: localOffset
                                                currentStartDrag(latestItem, rootPos)
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                currentUpdateDrag(dragAmount)
                                            },
                                            onDragEnd = { currentEndDrag() },
                                            onDragCancel = { currentEndDrag() }
                                        )
                                    }
                            ) {
                                val dockIconBg = remember(app.componentKey, iconVersion, appBackgroundEnabled) {
                                    if (appBackgroundEnabled) appsRepository.getIconBackground(app) else null
                                }
                                AppIconTile(
                                    label = app.label,
                                    iconBitmap = iconBmp,
                                    showLabel = showLabels,
                                    onWallpaper = true,
                                    iconSize = iconDp,
                                    labelSizeSp = iconLabelSizeSp,
                                    iconShape = iconShape,
                                    iconBackground = dockIconBg,
                                    appBackgroundEnabled = appBackgroundEnabled,
                                    appBackgroundOpacity = appBackgroundOpacity,
                                    testTag = "dock_app_${app.packageName}",
                                    onBoundsChanged = { bounds ->
                                        dockCenterHolder.offset = Offset(bounds.exactCenterX(), bounds.exactCenterY())
                                        val minExpectedW = iconDp.value * densityPx * 0.85f
                                        val isResting = !isEditMode &&
                                            launchTransitionProgressProvider() < 0.01f &&
                                            unlockRevealProgressProvider() > 0.99f &&
                                            bounds.width() >= minExpectedW
                                        if (isResting) {
                                            onRegisterIconBounds(app.componentKey, bounds, -1)
                                        }
                                    },
                                    onClick = { bounds ->
                                        when {
                                            isSelectionMode -> onToggleSelectItem(item.id)
                                            isEditMode -> onOpenAppMenu(app)
                                            else -> onLaunchApp(app, bounds)
                                        }
                                    },
                                    onLongClick = null,
                                    modifier = Modifier.graphicsLayer {
                                        val isHiddenMorph = app.componentKey in hiddenMorphComponentKeysProvider()
                                        alpha = if (isHiddenMorph) 0f else 1f
                                        var sc = if (isSelected) 0.92f else 1f
                                        var tx = 0f
                                        val launchP = launchTransitionProgressProvider().coerceIn(0f, 1f)
                                        val lRect = launchOriginRectProvider()
                                        val dCenter = dockCenterHolder.offset
                                        if (!isHiddenMorph && launchP > 0.005f && lRect != null && dCenter != null && launchRecoilStrength > 0.01f) {
                                            val dx = dCenter.x - lRect.exactCenterX()
                                            val dy = dCenter.y - lRect.exactCenterY()
                                            val dist = hypot(dx, dy).coerceAtLeast(1f)
                                            val prox = (1f - dist / (360f * densityPx)).coerceIn(0f, 1f)
                                            if (prox > 0.01f) {
                                                val wave = sin(launchP * PI).toFloat() * launchRecoilStrength * prox
                                                tx = (dx / dist) * 10f * densityPx * wave
                                                sc *= (1f - 0.05f * wave)
                                            }
                                        }
                                        translationX = tx
                                        scaleX = sc
                                        scaleY = sc
                                    }
                                )

                                if (isSelectionMode) {
                                    SelectionBadge(
                                        selected = isSelected,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (dockStyle == DockStyle.TRANSPARENT) {
        Box(modifier = dockMotionModifier.clip(dockShape)) {
            dockContent()
        }
    } else {
        LiquidGlassSurface(
            liquidGlass = liquidGlass,
            shape = dockShape,
            baseTintColor = dockTintColor,
            modifier = dockMotionModifier
        ) {
            dockContent()
        }
    }
}

private fun handleDragRelease(
    finished: DragSession,
    currentPage: Int,
    cols: Int,
    rows: Int,
    dockSlots: Int,
    isSelectionMode: Boolean,
    gridBounds: androidx.compose.ui.geometry.Rect?,
    dockBounds: androidx.compose.ui.geometry.Rect?,
    removeBounds: androidx.compose.ui.geometry.Rect?,
    infoBounds: androidx.compose.ui.geometry.Rect?,
    appsRepository: SystemAppsRepository,
    onToggleSelectItem: (Long) -> Unit,
    onOpenAppMenu: (InstalledApp) -> Unit,
    onOpenAppInfo: (InstalledApp) -> Unit,
    onMoveOrSwapGridItem: (HomeItemEntity, Int, Int, Int) -> Unit,
    onMoveOrSwapDockItem: (HomeItemEntity, Int) -> Unit,
    onMoveBatchGridItems: (List<Long>, Int, Int, Int) -> Unit,
    onMoveBatchDockItems: (List<Long>, Int) -> Unit,
    onRemoveHomeItem: (HomeItemEntity) -> Unit
) {
    val resolvedApp = if (finished.item.itemType == HomeItemType.APP) {
        appsRepository.resolveApp(
            finished.item.packageName,
            finished.item.activityName,
            finished.item.userSerialNumber
        )
    } else null

    if (!finished.hasMovedBeyondSlop) {
        if (isSelectionMode) {
            onToggleSelectItem(finished.item.id)
        } else if (resolvedApp != null) {
            onOpenAppMenu(resolvedApp)
        }
        return
    }

    val pt = finished.pointerInRoot
    val isBatch = finished.batchItems.size > 1

    if (removeBounds?.contains(pt) == true) {
        finished.batchItems.forEach { onRemoveHomeItem(it) }
        return
    }
    if (!isBatch && infoBounds?.contains(pt) == true && resolvedApp != null) {
        onOpenAppInfo(resolvedApp)
        return
    }
    if (dockBounds?.contains(pt) == true) {
        val relX = (pt.x - dockBounds.left) / dockBounds.width.coerceAtLeast(1f)
        val slot = floor(relX * dockSlots).toInt().coerceIn(0, dockSlots - 1)
        if (isBatch) {
            onMoveBatchDockItems(finished.batchItems.map { it.id }, slot)
        } else if (finished.item.itemType == HomeItemType.APP) {
            onMoveOrSwapDockItem(finished.item, slot)
        }
        return
    }
    if (gridBounds?.contains(pt) == true) {
        val relX = (pt.x - gridBounds.left) / gridBounds.width.coerceAtLeast(1f)
        val relY = (pt.y - gridBounds.top) / gridBounds.height.coerceAtLeast(1f)
        val targetCol = floor(relX * cols).toInt()
            .coerceIn(0, (cols - finished.item.spanX).coerceAtLeast(0))
        val targetRow = floor(relY * rows).toInt()
            .coerceIn(0, (rows - finished.item.spanY).coerceAtLeast(0))
        if (isBatch) {
            onMoveBatchGridItems(finished.batchItems.map { it.id }, currentPage, targetCol, targetRow)
        } else {
            onMoveOrSwapGridItem(finished.item, currentPage, targetCol, targetRow)
        }
    }
}

@Composable
private fun AppResizeHandle(
    item: HomeItemEntity,
    cellWidthPx: Float,
    cellHeightPx: Float,
    onResize: (HomeItemEntity, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var accumX by remember(item.id) { mutableFloatStateOf(0f) }
    var accumY by remember(item.id) { mutableFloatStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.94f),
        tonalElevation = 6.dp,
        modifier = modifier
            .size(30.dp)
            .pointerInput(item.id) {
                detectDragGestures(
                    onDragStart = {
                        accumX = 0f
                        accumY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        accumX += dragAmount.x
                        accumY += dragAmount.y
                        val cellW = cellWidthPx.coerceAtLeast(40f)
                        val cellH = cellHeightPx.coerceAtLeast(40f)

                        var dX = 0
                        var dY = 0
                        if (accumX > cellW * 0.70f) {
                            dX = 1
                            accumX = 0f
                        } else if (accumX < -cellW * 0.70f) {
                            dX = -1
                            accumX = 0f
                        }
                        if (accumY > cellH * 0.70f) {
                            dY = 1
                            accumY = 0f
                        } else if (accumY < -cellH * 0.70f) {
                            dY = -1
                            accumY = 0f
                        }
                        if (dX != 0 || dY != 0) {
                            onResize(item, dX, dY)
                        }
                    }
                )
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.OpenWith,
                contentDescription = "Resize app handle",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private class OffsetRef(var offset: Offset? = null)
