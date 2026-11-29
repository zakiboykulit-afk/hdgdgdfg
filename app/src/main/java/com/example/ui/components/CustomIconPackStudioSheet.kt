package com.example.ui.components

import android.net.Uri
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.system.CustomIconPackProfile
import com.example.data.system.CustomIconPackSelection
import com.example.data.system.CustomPackStyle
import com.example.data.system.IconPackManager
import com.example.data.system.InstalledApp
import com.example.data.system.InstalledIconPack
import com.example.data.system.SystemAppsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private enum class AppPackFilter(val label: String) {
    ALL("All Apps"),
    CUSTOMIZED("Customized"),
    USER_APPS("User Apps")
}

private val PACK_ACCENT_SWATCHES = listOf(
    0xFF3E8BFFL,
    0xFF00C2A8L,
    0xFFFF6E6EL,
    0xFFA77BFFL,
    0xFFFFB74DL,
    0xFF282C34L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomIconPackStudioSheet(
    allApps: List<InstalledApp>,
    iconVersion: Int,
    appsRepository: SystemAppsRepository,
    customIconPacks: List<CustomIconPackProfile>,
    installedIconPacks: List<InstalledIconPack>,
    selectedIconPackPackage: String,
    initialTargetApp: InstalledApp? = null,
    onCreatePack: (String) -> Unit,
    onActivatePack: (String) -> Unit,
    onUpdatePackAppearance: (packId: String, globalStyle: CustomPackStyle?, accentHex: Long?, iconInnerScale: Float?) -> Unit,
    onDeletePack: (String) -> Unit,
    onSetAppIconUri: (packId: String, app: InstalledApp, uri: Uri) -> Unit,
    onSetAppIconPackDrawable: (packId: String, app: InstalledApp, extPkg: String, drawableName: String) -> Unit,
    onSetAppIconBgTint: (packId: String, app: InstalledApp, tintHex: Long) -> Unit,
    onClearAppIcon: (packId: String, app: InstalledApp) -> Unit,
    onRefreshApps: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeCustomId = CustomIconPackSelection.extractPackId(selectedIconPackPackage)
    var selectedPackId by remember(customIconPacks, activeCustomId) {
        mutableStateOf(
            activeCustomId?.takeIf { id -> customIconPacks.any { it.id == id } }
                ?: customIconPacks.firstOrNull()?.id
                ?: "custom_default"
        )
    }
    val currentPack = customIconPacks.firstOrNull { it.id == selectedPackId } ?: customIconPacks.firstOrNull()
    val isPackActive = currentPack != null &&
        selectedIconPackPackage == CustomIconPackSelection.toSelectionKey(currentPack.id)

    var searchQuery by remember { mutableStateOf("") }
    var appFilter by remember { mutableStateOf(AppPackFilter.ALL) }
    var showCreatePackDialog by remember { mutableStateOf(false) }
    var newPackName by remember { mutableStateOf("") }
    var targetAppForEdit by remember(initialTargetApp) { mutableStateOf(initialTargetApp) }

    val customizedCount = remember(currentPack, allApps) {
        if (currentPack == null) 0
        else allApps.count { app -> currentPack.findEntry(app.componentKey, app.packageName)?.hasCustomIcon == true }
    }

    val filteredApps = remember(allApps, searchQuery, appFilter, currentPack) {
        val q = searchQuery.trim()
        allApps.filter { app ->
            val matchesFilter = when (appFilter) {
                AppPackFilter.ALL -> true
                AppPackFilter.CUSTOMIZED ->
                    currentPack?.findEntry(app.componentKey, app.packageName)?.hasCustomIcon == true
                AppPackFilter.USER_APPS -> !app.isSystemApp
            }
            val matchesSearch = q.isEmpty() ||
                app.label.contains(q, ignoreCase = true) ||
                app.packageName.contains(q, ignoreCase = true)
            matchesFilter && matchesSearch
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
                .fillMaxHeight(0.92f)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Custom Icon Pack Studio",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${allApps.size} real apps loaded · $customizedCount custom overrides",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefreshApps,
                    modifier = Modifier.testTag("custom_pack_refresh_apps")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Installed Apps")
                }
            }

            // Pack Switcher + New Pack
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                customIconPacks.forEach { pack ->
                    val isEditing = currentPack?.id == pack.id
                    val isApplied = selectedIconPackPackage == CustomIconPackSelection.toSelectionKey(pack.id)
                    FilterChip(
                        selected = isEditing,
                        onClick = { selectedPackId = pack.id },
                        leadingIcon = if (isApplied) {
                            {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Active",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = { Text("${pack.name} (${pack.customizedCount})") },
                        modifier = Modifier.testTag("custom_pack_chip_${pack.id}")
                    )
                }
                FilledTonalButton(
                    onClick = {
                        newPackName = ""
                        showCreatePackDialog = true
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("custom_pack_new_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Pack")
                }
            }

            // Pack Style & Activate Controls
            if (currentPack != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onActivatePack(currentPack.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("custom_pack_activate_button")
                            ) {
                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (isPackActive) "Active on Launcher (${allApps.size} Apps)"
                                    else "Apply Pack to ${allApps.size} Apps"
                                )
                            }
                            if (customIconPacks.size > 1) {
                                IconButton(
                                    onClick = { onDeletePack(currentPack.id) },
                                    modifier = Modifier.testTag("custom_pack_delete_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete Custom Pack",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Global Icon Theme (${currentPack.globalStyle.subtitle})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CustomPackStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = currentPack.globalStyle == style,
                                    onClick = {
                                        onUpdatePackAppearance(currentPack.id, style, null, null)
                                    },
                                    label = { Text(style.displayName) },
                                    modifier = Modifier.testTag("custom_pack_style_${style.name.lowercase()}")
                                )
                            }
                        }

                        if (currentPack.globalStyle != CustomPackStyle.NONE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PACK_ACCENT_SWATCHES.forEach { hex ->
                                    val selected = currentPack.accentHex == hex
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.45f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                onUpdatePackAppearance(currentPack.id, null, hex, null)
                                            }
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Inset ${(currentPack.iconInnerScale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Slider(
                                value = currentPack.iconInnerScale,
                                onValueChange = { scale ->
                                    onUpdatePackAppearance(currentPack.id, null, null, scale)
                                },
                                valueRange = 0.55f..0.92f
                            )
                        }
                    }
                }
            }

            // Search + Real App Filter Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${allApps.size} installed apps...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_pack_app_search")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppPackFilter.entries.forEach { filter ->
                    val label = when (filter) {
                        AppPackFilter.ALL -> "All (${allApps.size})"
                        AppPackFilter.CUSTOMIZED -> "Customized ($customizedCount)"
                        AppPackFilter.USER_APPS -> "Downloaded"
                    }
                    FilterChip(
                        selected = appFilter == filter,
                        onClick = { appFilter = filter },
                        label = { Text(label) }
                    )
                }
            }

            // Actual Installed Apps List
            if (filteredApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (allApps.isEmpty()) "Loading installed apps..." else "No matching apps found",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("custom_pack_apps_list"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredApps, key = { it.componentKey }) { app ->
                        val iconBmp = remember(app.componentKey, iconVersion) {
                            appsRepository.getIcon(app)
                        }
                        val customEntry = currentPack?.findEntry(app.componentKey, app.packageName)
                        val statusBadge = when {
                            customEntry?.imagePath?.isNotBlank() == true -> "Custom Image"
                            customEntry?.externalDrawableName?.isNotBlank() == true -> "Pack Override"
                            customEntry?.customBgHex != null -> "Custom Tile"
                            currentPack != null && currentPack.globalStyle != CustomPackStyle.NONE ->
                                currentPack.globalStyle.displayName
                            else -> "Tap to change icon"
                        }

                        Surface(
                            onClick = { targetAppForEdit = app },
                            shape = RoundedCornerShape(16.dp),
                            color = if (customEntry?.hasCustomIcon == true) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_pack_app_row_${app.packageName}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (iconBmp != null) {
                                    Image(
                                        bitmap = iconBmp,
                                        contentDescription = app.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Apps, contentDescription = null)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${app.packageName} · $statusBadge",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (customEntry?.hasCustomIcon == true) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit ${app.label} icon",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePackDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePackDialog = false },
            title = { Text("Create Custom Icon Pack") },
            text = {
                OutlinedTextField(
                    value = newPackName,
                    onValueChange = { newPackName = it.take(28) },
                    label = { Text("Pack Name") },
                    placeholder = { Text("e.g. Dark Glass Pack") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreatePack(newPackName.ifBlank { "Custom Pack ${customIconPacks.size + 1}" })
                        showCreatePackDialog = false
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePackDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    val editingApp = targetAppForEdit
    if (editingApp != null && currentPack != null) {
        AppSingleIconPickerDialog(
            app = editingApp,
            pack = currentPack,
            iconVersion = iconVersion,
            appsRepository = appsRepository,
            installedIconPacks = installedIconPacks,
            onPickGalleryImage = { uri ->
                onSetAppIconUri(currentPack.id, editingApp, uri)
            },
            onSelectExternalDrawable = { extPkg, drawableName ->
                onSetAppIconPackDrawable(currentPack.id, editingApp, extPkg, drawableName)
                targetAppForEdit = null
            },
            onSelectBgTint = { tintHex ->
                onSetAppIconBgTint(currentPack.id, editingApp, tintHex)
            },
            onClearIcon = {
                onClearAppIcon(currentPack.id, editingApp)
                targetAppForEdit = null
            },
            onDismiss = { targetAppForEdit = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppSingleIconPickerDialog(
    app: InstalledApp,
    pack: CustomIconPackProfile,
    iconVersion: Int,
    appsRepository: SystemAppsRepository,
    installedIconPacks: List<InstalledIconPack>,
    onPickGalleryImage: (Uri) -> Unit,
    onSelectExternalDrawable: (extPkg: String, drawableName: String) -> Unit,
    onSelectBgTint: (Long) -> Unit,
    onClearIcon: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickGalleryImage(uri)
        }
    }

    val existingEntry = pack.findEntry(app.componentKey, app.packageName)
    val currentBmp = remember(app.componentKey, iconVersion) {
        appsRepository.getIcon(app)
    }
    var selectedExtPack by remember(installedIconPacks) {
        mutableStateOf(installedIconPacks.firstOrNull()?.packageName ?: "")
    }
    val drawableNames by produceState(initialValue = emptyList<String>(), selectedExtPack) {
        value = if (selectedExtPack.isBlank()) emptyList()
        else withContext(Dispatchers.IO) {
            IconPackManager.loadPackDrawableNames(context, selectedExtPack, limit = 160)
        }
    }
    var drawableFilter by remember(selectedExtPack) { mutableStateOf("") }
    val filteredDrawables = remember(drawableNames, drawableFilter) {
        val q = drawableFilter.trim()
        if (q.isEmpty()) drawableNames
        else drawableNames.filter { it.contains(q, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (currentBmp != null) {
                    Image(
                        bitmap = currentBmp,
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.componentKey,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (existingEntry?.hasCustomIcon == true) {
                    TextButton(onClick = onClearIcon) {
                        Text("Reset")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pick_gallery_icon_button")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pick Image / PNG from Gallery")
                }
            }

            Text(
                text = "Quick Custom Tile Background",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PACK_ACCENT_SWATCHES.forEach { hex ->
                    val selected = existingEntry?.customBgHex == hex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                            .clickable { onSelectBgTint(hex) }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            if (installedIconPacks.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "No third-party APK icon packs detected on device. Use Gallery PNG picker or Global Icon Theme styles above to theme all ${pack.name} apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    text = "Or Choose Icon From Installed Packs",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    installedIconPacks.forEach { extPack ->
                        FilterChip(
                            selected = selectedExtPack == extPack.packageName,
                            onClick = { selectedExtPack = extPack.packageName },
                            label = { Text(extPack.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = drawableFilter,
                    onValueChange = { drawableFilter = it },
                    placeholder = { Text("Filter pack icons (e.g. camera, phone, chrome)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 58.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 240.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredDrawables.take(120), key = { "${selectedExtPack}_$it" }) { drawableName ->
                        var tileBmp by remember(selectedExtPack, drawableName) {
                            mutableStateOf<ImageBitmap?>(null)
                        }
                        LaunchedEffect(selectedExtPack, drawableName) {
                            tileBmp = withContext(Dispatchers.IO) {
                                IconPackManager.loadSinglePackDrawableImageBitmap(
                                    context = context,
                                    packageName = selectedExtPack,
                                    drawableName = drawableName,
                                    targetPx = 96
                                )
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                                .clickable {
                                    onSelectExternalDrawable(selectedExtPack, drawableName)
                                }
                                .padding(8.dp)
                        ) {
                            val bmp = tileBmp
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = drawableName,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
