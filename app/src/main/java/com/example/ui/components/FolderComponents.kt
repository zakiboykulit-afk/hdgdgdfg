package com.example.ui.components

import android.graphics.Rect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.data.db.FolderChildrenCodec
import com.example.data.db.HomeItemEntity
import com.example.data.system.IconPackShapeResult
import com.example.data.system.InstalledApp
import com.example.data.system.SystemAppsRepository
import com.example.ui.customization.CustomizationConfig
import com.example.ui.customization.FolderCoverStyle
import com.example.ui.customization.FolderOpenStyle
import com.example.ui.i18n.LocalAppStrings
import kotlin.math.roundToInt

private class FolderBoundsRef(var rect: Rect? = null)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderTile(
    folderItem: HomeItemEntity,
    allApps: List<InstalledApp>,
    iconVersion: Int,
    appsRepository: SystemAppsRepository,
    customization: CustomizationConfig,
    detectedPackShape: IconPackShapeResult? = null,
    showLabel: Boolean,
    iconSize: Dp,
    morphHideProgressProvider: () -> Float = { 0f },
    onBoundsChanged: ((Rect) -> Unit)? = null,
    onClick: (Rect?) -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val appStrings = LocalAppStrings.current
    val resolvedFolderLabel = if (folderItem.label.isBlank() || folderItem.label == "Folder") {
        appStrings.defaultFolderName
    } else {
        folderItem.label
    }
    val childrenRefs = remember(folderItem.folderChildrenJson) {
        FolderChildrenCodec.decode(folderItem.folderChildrenJson)
    }
    val childApps = remember(childrenRefs, allApps) {
        childrenRefs.mapNotNull { ref ->
            appsRepository.resolveApp(ref.packageName, ref.activityName, ref.userSerialNumber)
        }
    }
    val previewApps = childApps.take(4)
    val coverCorner = (customization.folderCornerDp * 0.65f).coerceIn(10f, 24f).dp
    val iconShape = remember(customization.iconShapeMask, customization.iconCornerRadiusPercent, detectedPackShape) {
        customization.resolvedIconShape(detectedPackShape)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(stiffness = 850f, dampingRatio = 0.72f),
        label = "folderPressScale"
    )
    val boundsHolder = remember { FolderBoundsRef() }

    val coverBoundsModifier = Modifier.onGloballyPositioned { coords ->
        val hideP = morphHideProgressProvider()
        val isPressScaled = isPressed || pressScale < 0.985f || hideP > 0.02f
        if (boundsHolder.rect != null && isPressScaled) return@onGloballyPositioned
        val b = coords.boundsInWindow()
        val left = b.left.roundToInt()
        val top = b.top.roundToInt()
        val right = b.right.roundToInt()
        val bottom = b.bottom.roundToInt()
        val prev = boundsHolder.rect
        if (prev == null || prev.left != left || prev.top != top || prev.right != right || prev.bottom != bottom) {
            val rect = Rect(left, top, right, bottom)
            boundsHolder.rect = rect
            if (rect.width() > 0 && rect.height() > 0) {
                onBoundsChanged?.invoke(rect)
            }
        }
    }

    Column(
        modifier = modifier
            .testTag("folder_tile_${folderItem.id}")
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false),
                onClick = { onClick(boundsHolder.rect) },
                onLongClick = onLongClick
            )
            .graphicsLayer {
                val hideP = morphHideProgressProvider().coerceIn(0f, 1f)
                val morphPopScale = lerp(1f, 1.14f, (hideP * 2.4f).coerceIn(0f, 1f))
                val totalScale = pressScale * morphPopScale
                scaleX = totalScale
                scaleY = totalScale
                alpha = (1f - hideP * 3.0f).coerceIn(0f, 1f)
            }
            .padding(
                start = 4.dp,
                end = 4.dp,
                top = 2.dp,
                bottom = if (showLabel) 6.dp else 4.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (customization.folderCoverStyle) {
            FolderCoverStyle.MINI_GRID -> {
                LiquidGlassSurface(
                    liquidGlass = customization.liquidGlass,
                    shape = RoundedCornerShape(coverCorner),
                    baseTintColor = Color.White,
                    modifier = Modifier
                        .size(iconSize)
                        .then(coverBoundsModifier)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    if (previewApps.isEmpty()) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = folderItem.label,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier
                                .size(20.dp)
                                .align(Alignment.Center)
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (r in 0..1) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    for (c in 0..1) {
                                        val idx = r * 2 + c
                                        val app = previewApps.getOrNull(idx)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (app != null) {
                                                val bmp = remember(app.componentKey, iconVersion) {
                                                    appsRepository.getIcon(app)
                                                }
                                                if (bmp != null) {
                                                    Image(
                                                        bitmap = bmp,
                                                        contentDescription = null,
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .then(
                                                                if (iconShape != null) Modifier.clip(iconShape)
                                                                else Modifier
                                                            ),
                                                        contentScale = ContentScale.Fit
                                                    )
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
            }

            FolderCoverStyle.STACKED -> {
                LiquidGlassSurface(
                    liquidGlass = customization.liquidGlass,
                    shape = RoundedCornerShape(coverCorner),
                    baseTintColor = Color.White,
                    modifier = Modifier
                        .size(iconSize)
                        .then(coverBoundsModifier)
                ) {
                    val backApp = previewApps.getOrNull(1)
                    val frontApp = previewApps.getOrNull(0)
                    if (backApp != null) {
                        val bmp = remember(backApp.componentKey, iconVersion) { appsRepository.getIcon(backApp) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(iconSize * 0.52f)
                                    .offset(x = 7.dp, y = (-5).dp)
                                    .then(if (iconShape != null) Modifier.clip(iconShape) else Modifier),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                    if (frontApp != null) {
                        val bmp = remember(frontApp.componentKey, iconVersion) { appsRepository.getIcon(frontApp) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(iconSize * 0.58f)
                                    .offset(x = (-5).dp, y = 4.dp)
                                    .then(if (iconShape != null) Modifier.clip(iconShape) else Modifier),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                    if (previewApps.isEmpty()) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = folderItem.label,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            FolderCoverStyle.PILL_RING -> {
                LiquidGlassSurface(
                    liquidGlass = customization.liquidGlass,
                    shape = CircleShape,
                    baseTintColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .size(iconSize)
                        .then(coverBoundsModifier)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f), CircleShape)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val topApp = previewApps.firstOrNull()
                    if (topApp != null) {
                        val bmp = remember(topApp.componentKey, iconVersion) { appsRepository.getIcon(topApp) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(iconSize * 0.62f)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Fit
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = folderItem.label,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (childApps.size > 1) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = childApps.size.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                }
            }
        }

        if (showLabel) {
            val labelSizeSp = customization.iconLabelSizeSp.coerceIn(8f, 18f)
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = resolvedFolderLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = labelSizeSp.sp,
                    lineHeight = (labelSizeSp * 1.28f).sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.78f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 1.dp)
            )
        }
    }
}

@Composable
fun FolderViewerModal(
    folderItem: HomeItemEntity,
    allApps: List<InstalledApp>,
    iconVersion: Int,
    appsRepository: SystemAppsRepository,
    customization: CustomizationConfig,
    detectedPackShape: IconPackShapeResult? = null,
    isOpen: Boolean = true,
    progressProvider: () -> Float = { 1f },
    originBounds: Rect? = null,
    onLaunchApp: (InstalledApp, Rect?) -> Unit,
    onAddAppToFolder: (Long, InstalledApp) -> Unit,
    onRemoveAppFromFolder: (Long, String) -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val densityPx = LocalDensity.current.density
    val resolvedShape = remember(customization.iconShapeMask, customization.iconCornerRadiusPercent, detectedPackShape) {
        customization.resolvedIconShape(detectedPackShape)
    }
    val resolvedShapePercent = remember(customization.iconShapeMask, customization.iconCornerRadiusPercent, detectedPackShape) {
        customization.resolvedIconCornerPercent(detectedPackShape)
    }
    val childrenRefs = remember(folderItem.folderChildrenJson) {
        FolderChildrenCodec.decode(folderItem.folderChildrenJson)
    }
    val childApps = remember(childrenRefs, allApps) {
        childrenRefs.mapNotNull { ref ->
            appsRepository.resolveApp(ref.packageName, ref.activityName, ref.userSerialNumber)
        }
    }
    val previewApps = remember(childApps) { childApps.take(4) }
    val childKeys = remember(childApps) { childApps.map { it.componentKey }.toSet() }
    val availableToAdd = remember(allApps, childKeys) {
        allApps.filter { it.componentKey !in childKeys }
    }

    val appStrings = LocalAppStrings.current
    val resolvedFolderTitle = if (folderItem.label.isBlank() || folderItem.label == "Folder") {
        appStrings.defaultFolderName
    } else {
        folderItem.label
    }
    var isEditingTitle by remember(folderItem.id) { mutableStateOf(false) }
    var draftTitle by remember(folderItem.id, folderItem.label, resolvedFolderTitle) { mutableStateOf(resolvedFolderTitle) }
    var isPickingApps by remember(folderItem.id) { mutableStateOf(childApps.isEmpty()) }

    @Composable
    fun FolderCoverMorphPreview(modifier: Modifier = Modifier) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(22.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                for (r in 0..1) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (c in 0..1) {
                            val app = previewApps.getOrNull(r * 2 + c)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (app != null) {
                                    val bmp = remember(app.componentKey, iconVersion) {
                                        appsRepository.getIcon(app)
                                    }
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .fillMaxSize(0.84f)
                                                .then(
                                                    if (resolvedShape != null) Modifier.clip(resolvedShape)
                                                    else Modifier
                                                ),
                                            contentScale = ContentScale.Fit
                                        )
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
    fun FolderContent(applyStaggerReveal: Boolean = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Editable Title + Add Apps + Delete Folder
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        if (applyStaggerReveal) {
                            val t = ((progressProvider().coerceIn(0f, 1f) - 0.08f) / 0.62f).coerceIn(0f, 1f)
                            val inv = 1f - t
                            val ease = 1f - inv * inv * inv
                            alpha = t
                            translationY = (1f - ease) * -10f * densityPx
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isEditingTitle) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = draftTitle,
                            onValueChange = { draftTitle = it.take(24) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("folder_title_input")
                        )
                        IconButton(
                            onClick = {
                                onRenameFolder(folderItem.id, draftTitle)
                                isEditingTitle = false
                            },
                            modifier = Modifier.testTag("folder_save_title")
                        ) {
                            Icon(Icons.Outlined.Done, contentDescription = "Save folder name")
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = isOpen) { isEditingTitle = true }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = resolvedFolderTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Rename folder",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        enabled = isOpen,
                        onClick = { isPickingApps = !isPickingApps },
                        modifier = Modifier.testTag("folder_toggle_add_apps")
                    ) {
                        Icon(
                            imageVector = if (isPickingApps) Icons.Outlined.Done else Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isPickingApps) "Done" else "Add")
                    }
                    IconButton(
                        enabled = isOpen,
                        onClick = { onDeleteFolder(folderItem.id) },
                        modifier = Modifier.testTag("folder_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove folder",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (isPickingApps) {
                Text(
                    text = "Tap apps below to add to ${folderItem.label.ifBlank { "Folder" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 320.dp),
                    contentPadding = PaddingValues(4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(availableToAdd, key = { _, app -> app.componentKey }) { idx, app ->
                        val bmp = remember(app.componentKey, iconVersion) { appsRepository.getIcon(app) }
                        val bgStyle = remember(app.componentKey, iconVersion, customization.appBackgroundEnabled) {
                            if (customization.appBackgroundEnabled) appsRepository.getIconBackground(app) else null
                        }
                        AppIconTile(
                            label = app.label,
                            iconBitmap = bmp,
                            showLabel = true,
                            onWallpaper = false,
                            iconSize = 44.dp,
                            labelSizeSp = customization.iconLabelSizeSp,
                            iconShape = resolvedShape,
                            iconShapePercent = resolvedShapePercent,
                            iconBackground = bgStyle,
                            appBackgroundEnabled = customization.appBackgroundEnabled,
                            appBackgroundOpacity = customization.appBackgroundOpacity,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    if (applyStaggerReveal) {
                                        val delay = (idx.coerceAtMost(11) * 0.018f)
                                        val itemP = ((progressProvider().coerceIn(0f, 1f) - 0.14f - delay) / 0.65f).coerceIn(0f, 1f)
                                        val inv = 1f - itemP
                                        val ease = 1f - inv * inv * inv
                                        alpha = itemP
                                        val s = lerp(0.80f, 1f, ease)
                                        scaleX = s
                                        scaleY = s
                                        translationY = (1f - ease) * 12f * densityPx
                                    }
                                },
                            onClick = { if (isOpen) onAddAppToFolder(folderItem.id, app) }
                        )
                    }
                }
            } else if (childApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Folder is empty. Tap Add above to pin apps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(customization.folderGridCols.coerceIn(2, 4)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 340.dp),
                    contentPadding = PaddingValues(4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(childApps, key = { _, app -> app.componentKey }) { idx, app ->
                        val bmp = remember(app.componentKey, iconVersion) { appsRepository.getIcon(app) }
                        val bgStyle = remember(app.componentKey, iconVersion, customization.appBackgroundEnabled) {
                            if (customization.appBackgroundEnabled) appsRepository.getIconBackground(app) else null
                        }
                        Box(
                            modifier = Modifier.graphicsLayer {
                                if (applyStaggerReveal) {
                                    val delay = (idx.coerceAtMost(11) * 0.022f)
                                    val itemP = ((progressProvider().coerceIn(0f, 1f) - 0.14f - delay) / 0.64f).coerceIn(0f, 1f)
                                    val inv = 1f - itemP
                                    val ease = 1f - inv * inv * inv
                                    alpha = itemP
                                    val s = lerp(0.76f, 1f, ease)
                                    scaleX = s
                                    scaleY = s
                                    translationY = (1f - ease) * 16f * densityPx
                                }
                            }
                        ) {
                            AppIconTile(
                                label = app.label,
                                iconBitmap = bmp,
                                showLabel = true,
                                onWallpaper = false,
                                iconSize = 48.dp,
                                labelSizeSp = customization.iconLabelSizeSp,
                                iconShape = resolvedShape,
                                iconShapePercent = resolvedShapePercent,
                                iconBackground = bgStyle,
                                appBackgroundEnabled = customization.appBackgroundEnabled,
                                appBackgroundOpacity = customization.appBackgroundOpacity,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "folder_app_${app.packageName}",
                                onClick = { bounds ->
                                    if (isOpen) {
                                        onLaunchApp(app, bounds)
                                    }
                                },
                                onLongClick = {
                                    if (isOpen) {
                                        onRemoveAppFromFolder(folderItem.id, app.componentKey)
                                    }
                                }
                            )
                            Surface(
                                onClick = { if (isOpen) onRemoveAppFromFolder(folderItem.id, app.componentKey) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove from folder",
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val resolvedGlass = remember(customization.liquidGlass) {
        customization.liquidGlass.resolveEffective()
    }
    val modalFillAlpha = lerp(0.94f, 0.48f, resolvedGlass.transparency)

    if (customization.folderOpenStyle == FolderOpenStyle.EXPANDED_SHEET) {
        var sheetHeightPx by remember { mutableFloatStateOf(0f) }
        var dragDismissOffset by remember { mutableFloatStateOf(0f) }
        val sheetShape: Shape = remember { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = progressProvider().coerceIn(0f, 1f)
                    }
                    .background(Color.Black.copy(alpha = 0.46f))
                    .clickable(
                        enabled = isOpen,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )

            LiquidGlassSurface(
                liquidGlass = customization.liquidGlass,
                shape = sheetShape,
                baseTintColor = MaterialTheme.colorScheme.surface,
                fallbackAlphaOverride = modalFillAlpha,
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                    .graphicsLayer {
                        val rawP = progressProvider()
                        val clamped = rawP.coerceIn(0f, 1f)
                        val hiddenY = if (sheetHeightPx > 1f) sheetHeightPx else 420f * densityPx
                        translationY = (1f - rawP) * hiddenY + dragDismissOffset.coerceAtLeast(0f)
                        val s = lerp(0.92f, 1f, clamped)
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        alpha = (clamped * 2.5f).coerceIn(0f, 1f)
                    }
                    .pointerInput(isOpen) {
                        if (isOpen) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dragDismissOffset > 72f * densityPx) {
                                        onDismiss()
                                    }
                                    dragDismissOffset = 0f
                                },
                                onDragCancel = { dragDismissOffset = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    dragDismissOffset = (dragDismissOffset + dragAmount).coerceAtLeast(0f)
                                }
                            )
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("folder_bottom_sheet")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                        )
                    }
                    FolderContent(applyStaggerReveal = true)
                }
            }
        }
    } else {
        var containerBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
        var restCardBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
        val cardShape: Shape = remember(customization.folderCornerDp) {
            RoundedCornerShape(customization.folderCornerDp.dp)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { containerBounds = it.boundsInWindow() },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = progressProvider().coerceIn(0f, 1f)
                    }
                    .background(Color.Black.copy(alpha = 0.46f))
                    .clickable(
                        enabled = isOpen,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )

            // Outer static wrapper measures resting card bounds without graphicsLayer distortion
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .onGloballyPositioned { restCardBounds = it.boundsInWindow() },
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassSurface(
                    liquidGlass = customization.liquidGlass,
                    shape = cardShape,
                    baseTintColor = MaterialTheme.colorScheme.surface,
                    fallbackAlphaOverride = modalFillAlpha,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val rawP = progressProvider()
                            val clamped = rawP.coerceIn(0f, 1f)
                            val motionP = rawP.coerceIn(0f, 1.08f)

                            val targetRect = restCardBounds
                            val endCx = targetRect?.center?.x ?: containerBounds?.center?.x ?: 0f
                            val endCy = targetRect?.center?.y ?: containerBounds?.center?.y ?: 0f
                            val endW = targetRect?.width?.coerceAtLeast(1f)
                                ?: ((containerBounds?.width ?: (360f * densityPx)) * 0.88f)
                            val endH = targetRect?.height?.coerceAtLeast(1f)
                                ?: (320f * densityPx)

                            if (originBounds != null && originBounds.width() > 0 && originBounds.height() > 0) {
                                val startCx = originBounds.exactCenterX()
                                val startCy = originBounds.exactCenterY()
                                val startSx = (originBounds.width().toFloat() / endW).coerceIn(0.10f, 0.90f)
                                val startSy = (originBounds.height().toFloat() / endH).coerceIn(0.10f, 0.90f)
                                val sx = lerp(startSx, 1f, motionP).coerceAtLeast(0.05f)
                                val sy = lerp(startSy, 1f, motionP).coerceAtLeast(0.05f)
                                transformOrigin = TransformOrigin.Center
                                translationX = (startCx - endCx) * (1f - motionP)
                                translationY = (startCy - endCy) * (1f - motionP)
                                scaleX = sx
                                scaleY = sy
                                alpha = (clamped * 3.4f).coerceIn(0f, 1f)
                            } else {
                                val s = lerp(0.82f, 1f, motionP).coerceAtLeast(0.05f)
                                transformOrigin = TransformOrigin.Center
                                translationY = (1f - motionP) * 28f * densityPx
                                scaleX = s
                                scaleY = s
                                alpha = (clamped * 2.6f).coerceIn(0f, 1f)
                            }
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("folder_popup_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Inner folder contents cross-fade & gently bloom inside the expanding card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val clamped = progressProvider().coerceIn(0f, 1f)
                                    val contentP = ((clamped - 0.10f) / 0.62f).coerceIn(0f, 1f)
                                    val inv = 1f - contentP
                                    val ease = 1f - inv * inv * inv
                                    alpha = contentP
                                    val innerScale = lerp(0.88f, 1f, ease)
                                    scaleX = innerScale
                                    scaleY = innerScale
                                }
                        ) {
                            FolderContent(applyStaggerReveal = true)
                        }

                        // Mini 2x2 cover cross-fade layer during the early origin morph phase
                        if (previewApps.isNotEmpty() && originBounds != null) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .graphicsLayer {
                                        val clamped = progressProvider().coerceIn(0f, 1f)
                                        alpha = (1f - clamped * 3.1f).coerceIn(0f, 1f)
                                    }
                            ) {
                                FolderCoverMorphPreview()
                            }
                        }
                    }
                }
            }
        }
    }
}
