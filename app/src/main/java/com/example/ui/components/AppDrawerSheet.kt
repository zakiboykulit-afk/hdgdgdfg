package com.example.ui.components

import android.graphics.Rect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.example.R
import com.example.data.system.InstalledApp
import com.example.data.system.SystemAppsRepository
import com.example.ui.LauncherUiState
import com.example.ui.customization.DrawerStyle
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun AppDrawerSheet(
    uiState: LauncherUiState,
    searchQuery: String,
    isDrawerFullyOpen: Boolean,
    searchFocusTrigger: Int = 0,
    appsRepository: SystemAppsRepository,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (InstalledApp, Rect?) -> Unit,
    onOpenAppMenu: (InstalledApp) -> Unit,
    onOpenSettings: () -> Unit,
    onCloseDrawer: () -> Unit,
    onPinMultipleToHome: ((List<InstalledApp>) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }
    var isSelectMode by remember { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf(emptySet<String>()) }

    fun toggleAppSelection(componentKey: String) {
        selectedKeys = if (componentKey in selectedKeys) {
            selectedKeys - componentKey
        } else {
            selectedKeys + componentKey
        }
    }

    LaunchedEffect(isDrawerFullyOpen, searchFocusTrigger) {
        if (isDrawerFullyOpen && (settings.autoFocusDrawerSearch || searchFocusTrigger > 0)) {
            try {
                searchFocusRequester.requestFocus()
            } catch (_: Throwable) {
            }
        } else if (!isDrawerFullyOpen) {
            focusManager.clearFocus()
            isSelectMode = false
            selectedKeys = emptySet()
        }
    }

    val filteredApps by remember(uiState.visibleDrawerApps, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim()
            if (q.isEmpty()) {
                uiState.visibleDrawerApps
            } else {
                uiState.visibleDrawerApps.filter { app ->
                    app.label.contains(q, ignoreCase = true) ||
                        app.packageName.contains(q, ignoreCase = true)
                }
            }
        }
    }

    val showRecents = settings.showRecentAppsInDrawer &&
        searchQuery.isBlank() &&
        uiState.recentApps.isNotEmpty()

    val sectionFirstIndex by remember(filteredApps, showRecents) {
        derivedStateOf {
            val offset = if (showRecents) 2 else 0 // Recent header + recent row
            val map = LinkedHashMap<Char, Int>()
            filteredApps.forEachIndexed { idx, app ->
                if (!map.containsKey(app.sectionChar)) {
                    map[app.sectionChar] = idx + offset
                }
            }
            map
        }
    }
    val sections = remember(sectionFirstIndex) { sectionFirstIndex.keys.toList() }

    val iconDp = (48f * settings.iconSizeScale).dp
    val customization = settings.customization
    val detectedPackShape = uiState.detectedIconPackShape
    val iconShape = remember(customization.iconShapeMask, customization.iconCornerRadiusPercent, detectedPackShape) {
        customization.resolvedIconShape(detectedPackShape)
    }
    val iconShapePercent = remember(customization.iconShapeMask, customization.iconCornerRadiusPercent, detectedPackShape) {
        customization.resolvedIconCornerPercent(detectedPackShape)
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = customization.drawerOpacity.coerceIn(0.60f, 1.0f)),
        shape = RoundedCornerShape(customization.screenCornerDp.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Top handle + close button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var totalDy = 0f
                        detectVerticalDragGestures(
                            onDragStart = { totalDy = 0f },
                            onVerticalDrag = { _, dragAmount -> totalDy += dragAmount },
                            onDragEnd = {
                                if (totalDy > 60f) onCloseDrawer()
                            }
                        )
                    }
                    .padding(top = 8.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier
                        .size(48.dp, 28.dp)
                        .testTag("close_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.close_drawer_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Search bar + Settings gear
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_apps_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        filteredApps.firstOrNull()?.let { top ->
                                            focusManager.clearFocus()
                                            onLaunchApp(top, null)
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester)
                                    .testTag("drawer_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("clear_drawer_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.clear_search_cd),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (onPinMultipleToHome != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelectMode) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (isSelectMode) {
                                    isSelectMode = false
                                    selectedKeys = emptySet()
                                } else {
                                    focusManager.clearFocus()
                                    isSelectMode = true
                                }
                            }
                            .testTag("drawer_select_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircleOutline,
                                contentDescription = "Select apps",
                                tint = if (isSelectMode) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isSelectMode) "Done" else "Select",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelectMode) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("drawer_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = stringResource(R.string.home_settings),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Responsive App Grid + Right-Edge A-Z Fast Scroller
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val gridCols = when {
                    maxWidth >= 840.dp -> max(settings.drawerColumns + 2, 7)
                    maxWidth >= 600.dp -> max(settings.drawerColumns + 1, 5)
                    else -> settings.drawerColumns
                }
                val responsiveCols = if (customization.drawerStyle == DrawerStyle.LIST) 1 else gridCols

                var activeScrubLetter by remember { mutableStateOf<Char?>(null) }
                var scrubYFraction by remember { mutableStateOf(0f) }

                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (filteredApps.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.no_apps_found),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(responsiveCols),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = if (sections.size > 3) 4.dp else 12.dp,
                                    top = 8.dp,
                                    bottom = 24.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("app_drawer_grid")
                            ) {
                                if (showRecents) {
                                    item(
                                        key = "recents_header",
                                        span = { GridItemSpan(responsiveCols) }
                                    ) {
                                        Text(
                                            text = "Recent",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }

                                    item(
                                        key = "recents_row",
                                        span = { GridItemSpan(responsiveCols) }
                                    ) {
                                        Column {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceEvenly
                                            ) {
                                                uiState.recentApps.take(responsiveCols).forEach { recentApp ->
                                                    val iconBmp = remember(recentApp.componentKey, uiState.iconVersion) {
                                                        appsRepository.getIcon(recentApp)
                                                    }
                                                    val recentIconBg = remember(recentApp.componentKey, uiState.iconVersion, customization.appBackgroundEnabled) {
                                                        if (customization.appBackgroundEnabled) appsRepository.getIconBackground(recentApp) else null
                                                    }
                                                    val isRecentSelected = recentApp.componentKey in selectedKeys
                                                    Box(modifier = Modifier.weight(1f)) {
                                                        AppIconTile(
                                                            label = recentApp.label,
                                                            iconBitmap = iconBmp,
                                                            showLabel = settings.showDrawerLabels,
                                                            onWallpaper = false,
                                                            iconSize = iconDp,
                                                            labelSizeSp = customization.iconLabelSizeSp,
                                                            iconShape = iconShape,
                                                            iconShapePercent = iconShapePercent,
                                                            iconBackground = recentIconBg,
                                                            appBackgroundEnabled = customization.appBackgroundEnabled,
                                                            appBackgroundOpacity = customization.appBackgroundOpacity,
                                                            testTag = "recent_app_${recentApp.packageName}",
                                                            onClick = { bounds ->
                                                                focusManager.clearFocus()
                                                                if (isSelectMode) {
                                                                    toggleAppSelection(recentApp.componentKey)
                                                                } else {
                                                                    onLaunchApp(recentApp, bounds)
                                                                }
                                                            },
                                                            onLongClick = {
                                                                if (onPinMultipleToHome != null && isSelectMode) {
                                                                    toggleAppSelection(recentApp.componentKey)
                                                                } else {
                                                                    onOpenAppMenu(recentApp)
                                                                }
                                                            },
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                        if (isSelectMode) {
                                                            DrawerSelectionBadge(
                                                                selected = isRecentSelected,
                                                                modifier = Modifier
                                                                    .align(Alignment.TopEnd)
                                                                    .padding(top = 2.dp, end = 6.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                val missing = (responsiveCols - uiState.recentApps.size).coerceAtLeast(0)
                                                repeat(missing) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                items(
                                    items = filteredApps,
                                    key = { it.componentKey },
                                    contentType = { if (customization.drawerStyle == DrawerStyle.LIST) "drawer_row" else "drawer_app" }
                                ) { app ->
                                    val iconBmp = remember(app.componentKey, uiState.iconVersion) {
                                        appsRepository.getIcon(app)
                                    }
                                    val iconBg = remember(app.componentKey, uiState.iconVersion, customization.appBackgroundEnabled) {
                                        if (customization.appBackgroundEnabled) appsRepository.getIconBackground(app) else null
                                    }
                                    val isSelected = app.componentKey in selectedKeys
                                    if (customization.drawerStyle == DrawerStyle.LIST) {
                                        var rowIconBounds by remember { mutableStateOf<Rect?>(null) }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    if (isSelectMode && isSelected) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                                                    }
                                                )
                                                .clickable {
                                                    focusManager.clearFocus()
                                                    if (isSelectMode) {
                                                        toggleAppSelection(app.componentKey)
                                                    } else {
                                                        onLaunchApp(app, rowIconBounds)
                                                    }
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                                .testTag("drawer_app_${app.packageName}"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AppIconTile(
                                                label = app.label,
                                                iconBitmap = iconBmp,
                                                showLabel = false,
                                                onWallpaper = false,
                                                iconSize = 42.dp,
                                                iconShape = iconShape,
                                                iconShapePercent = iconShapePercent,
                                                iconBackground = iconBg,
                                                appBackgroundEnabled = customization.appBackgroundEnabled,
                                                appBackgroundOpacity = customization.appBackgroundOpacity,
                                                onBoundsChanged = { rowIconBounds = it },
                                                onClick = { bounds ->
                                                    focusManager.clearFocus()
                                                    if (isSelectMode) {
                                                        toggleAppSelection(app.componentKey)
                                                    } else {
                                                        onLaunchApp(app, bounds ?: rowIconBounds)
                                                    }
                                                },
                                                onLongClick = { onOpenAppMenu(app) }
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                val listLabelSp = (16f + (customization.iconLabelSizeSp - 11.5f) * 0.85f).coerceIn(11f, 22f)
                                                Text(
                                                    text = app.label,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        fontSize = listLabelSp.sp,
                                                        lineHeight = (listLabelSp * 1.24f).sp
                                                    ),
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = app.packageName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (isSelectMode) {
                                                DrawerSelectionBadge(selected = isSelected)
                                            } else {
                                                IconButton(onClick = { onOpenAppMenu(app) }) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Tune,
                                                        contentDescription = "App actions",
                                                        modifier = Modifier.size(18.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            AppIconTile(
                                                label = app.label,
                                                iconBitmap = iconBmp,
                                                showLabel = settings.showDrawerLabels,
                                                onWallpaper = false,
                                                iconSize = iconDp,
                                                labelSizeSp = customization.iconLabelSizeSp,
                                                iconShape = iconShape,
                                                iconShapePercent = iconShapePercent,
                                                iconBackground = iconBg,
                                                appBackgroundEnabled = customization.appBackgroundEnabled,
                                                appBackgroundOpacity = customization.appBackgroundOpacity,
                                                modifier = Modifier.fillMaxWidth(),
                                                testTag = "drawer_app_${app.packageName}",
                                                onClick = { bounds ->
                                                    focusManager.clearFocus()
                                                    if (isSelectMode) {
                                                        toggleAppSelection(app.componentKey)
                                                    } else {
                                                        onLaunchApp(app, bounds)
                                                    }
                                                },
                                                onLongClick = {
                                                    if (onPinMultipleToHome != null && isSelectMode) {
                                                        toggleAppSelection(app.componentKey)
                                                    } else {
                                                        onOpenAppMenu(app)
                                                    }
                                                }
                                            )
                                            if (isSelectMode) {
                                                DrawerSelectionBadge(
                                                    selected = isSelected,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(top = 2.dp, end = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Floating A-Z letter indicator pill while scrubbing
                        androidx.compose.animation.AnimatedVisibility(
                            visible = activeScrubLetter != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 18.dp)
                                .offset {
                                    IntOffset(
                                        x = 0,
                                        y = ((scrubYFraction * 360f).roundToInt()).coerceAtLeast(24)
                                    )
                                }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                tonalElevation = 4.dp,
                                modifier = Modifier.size(52.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = activeScrubLetter?.toString() ?: "",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // A-Z Fast Scroller Rail
                    if (sections.size > 3 && searchQuery.isBlank()) {
                        AlphabetIndexRail(
                            sections = sections,
                            onSelectSection = { char, yFrac ->
                                activeScrubLetter = char
                                scrubYFraction = yFrac
                                sectionFirstIndex[char]?.let { targetIdx ->
                                    scope.launch { gridState.scrollToItem(targetIdx) }
                                }
                            },
                            onRelease = { activeScrubLetter = null }
                        )
                    }
                }
            }
            // Multi-select bottom bar for pinning selected apps directly to Home & repositioning
            AnimatedVisibility(
                visible = isSelectMode && onPinMultipleToHome != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("drawer_multi_select_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${selectedKeys.size} selected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Adds to Home ready to drag & reposition",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (selectedKeys.isNotEmpty()) {
                                TextButton(
                                    onClick = { selectedKeys = emptySet() },
                                    modifier = Modifier.testTag("drawer_clear_selection")
                                ) {
                                    Text("Clear")
                                }
                            }
                            Button(
                                enabled = selectedKeys.isNotEmpty(),
                                onClick = {
                                    val chosenApps = uiState.visibleDrawerApps.filter {
                                        it.componentKey in selectedKeys
                                    }
                                    if (chosenApps.isNotEmpty()) {
                                        onPinMultipleToHome?.invoke(chosenApps)
                                        isSelectMode = false
                                        selectedKeys = emptySet()
                                        onCloseDrawer()
                                    }
                                },
                                modifier = Modifier.testTag("drawer_add_selected_to_home")
                            ) {
                                Text("Add ${selectedKeys.size} to Home")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSelectionBadge(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                }
            )
            .border(
                width = 1.5.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun AlphabetIndexRail(
    sections: List<Char>,
    onSelectSection: (Char, Float) -> Unit,
    onRelease: () -> Unit
) {
    var railHeightPx by remember { mutableIntStateOf(1) }

    Column(
        modifier = Modifier
            .width(26.dp)
            .fillMaxHeight()
            .padding(vertical = 12.dp)
            .onSizeChanged { railHeightPx = max(1, it.height) }
            .pointerInput(sections) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val frac = (offset.y / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
                        val idx = (frac * sections.size).toInt().coerceIn(0, sections.lastIndex)
                        onSelectSection(sections[idx], frac)
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.y / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
                        val idx = (frac * sections.size).toInt().coerceIn(0, sections.lastIndex)
                        onSelectSection(sections[idx], frac)
                    },
                    onDragEnd = { onRelease() },
                    onDragCancel = { onRelease() }
                )
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        sections.forEach { letter ->
            Text(
                text = letter.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}
