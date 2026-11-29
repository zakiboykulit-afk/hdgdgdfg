package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dock
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.system.AppShortcutItem
import com.example.data.system.InstalledApp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionSheet(
    app: InstalledApp,
    iconBitmap: ImageBitmap?,
    shortcuts: List<AppShortcutItem>,
    transitionScreenshotPath: String? = null,
    onLaunchShortcut: (AppShortcutItem) -> Unit,
    onCustomizeAppIcon: (() -> Unit)? = null,
    onPickTransitionScreenshot: () -> Unit = {},
    onClearTransitionScreenshot: () -> Unit = {},
    onPinToHome: () -> Unit,
    onPinToDock: () -> Unit,
    onCreateFolderWithApp: () -> Unit,
    onSelectMultiple: (() -> Unit)? = null,
    onOpenAppInfo: () -> Unit,
    onHideApp: () -> Unit,
    onUninstallApp: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app.label,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (shortcuts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        shortcuts.forEachIndexed { idx, shortcut ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onLaunchShortcut(shortcut) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (shortcut.icon != null) {
                                    Image(
                                        bitmap = shortcut.icon,
                                        contentDescription = shortcut.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                }
                                Text(
                                    text = shortcut.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (idx < shortcuts.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val hasScreenshot = !transitionScreenshotPath.isNullOrBlank()
            val previewBmp = rememberDecodedPhotoBitmap(transitionScreenshotPath.orEmpty())
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (hasScreenshot) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                border = if (hasScreenshot) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onPickTransitionScreenshot() }
                    .testTag("action_pick_app_screenshot")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (previewBmp != null) {
                        Image(
                            bitmap = previewBmp,
                            contentDescription = stringResource(R.string.transition_screenshot_title),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 34.dp, height = 46.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AddPhotoAlternate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.transition_screenshot_title),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                if (hasScreenshot) R.string.transition_screenshot_subtitle_set
                                else R.string.transition_screenshot_subtitle_empty
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasScreenshot) {
                        IconButton(
                            onClick = onClearTransitionScreenshot,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("action_clear_app_screenshot")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.clear_transition_screenshot),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (onCustomizeAppIcon != null) {
                SheetActionRow(
                    icon = Icons.Outlined.Palette,
                    label = "Customize App Icon",
                    testTag = "action_customize_app_icon",
                    onClick = {
                        onDismiss()
                        onCustomizeAppIcon()
                    }
                )
            }

            SheetActionRow(
                icon = Icons.Outlined.AddToHomeScreen,
                label = stringResource(R.string.pin_to_home),
                testTag = "action_pin_home",
                onClick = {
                    onPinToHome()
                    onDismiss()
                }
            )
            SheetActionRow(
                icon = Icons.Outlined.Dock,
                label = stringResource(R.string.pin_to_dock),
                testTag = "action_pin_dock",
                onClick = {
                    onPinToDock()
                    onDismiss()
                }
            )
            SheetActionRow(
                icon = Icons.Outlined.CreateNewFolder,
                label = "Create Folder on Home",
                testTag = "action_create_folder",
                onClick = {
                    onCreateFolderWithApp()
                    onDismiss()
                }
            )
            if (onSelectMultiple != null) {
                SheetActionRow(
                    icon = Icons.Outlined.CheckCircleOutline,
                    label = "Select Multiple Apps",
                    testTag = "action_select_multiple",
                    onClick = {
                        onSelectMultiple()
                        onDismiss()
                    }
                )
            }
            SheetActionRow(
                icon = Icons.Outlined.Info,
                label = stringResource(R.string.app_info),
                testTag = "action_app_info",
                onClick = {
                    onOpenAppInfo()
                    onDismiss()
                }
            )
            SheetActionRow(
                icon = Icons.Outlined.VisibilityOff,
                label = stringResource(R.string.hide_app),
                testTag = "action_hide_app",
                onClick = {
                    onHideApp()
                    onDismiss()
                }
            )
            if (!app.isSystemApp) {
                SheetActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = stringResource(R.string.uninstall_app),
                    isDestructive = true,
                    testTag = "action_uninstall_app",
                    onClick = {
                        onUninstallApp()
                        onDismiss()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContextMenuSheet(
    currentPage: Int,
    pageCount: Int,
    currentPageIsEmpty: Boolean,
    isDefaultLauncher: Boolean,
    onAddWidget: () -> Unit,
    onNewFolder: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenLockAod: () -> Unit,
    onCustomizeLockScreen: () -> Unit = {},
    onEditLayout: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onAddPage: () -> Unit,
    onRemoveCurrentPage: () -> Unit,
    onOpenSettings: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            SheetActionRow(
                icon = Icons.Outlined.Palette,
                label = "Customization Studio",
                testTag = "home_menu_studio",
                onClick = {
                    onDismiss()
                    onOpenStudio()
                }
            )
            SheetActionRow(
                icon = Icons.Outlined.Tune,
                label = "Customize Lock Screen",
                testTag = "home_menu_customize_lock",
                onClick = {
                    onDismiss()
                    onCustomizeLockScreen()
                }
            )
            SheetActionRow(
                icon = Icons.Outlined.NightsStay,
                label = "Lock & AOD Mode",
                testTag = "home_menu_lock_aod",
                onClick = {
                    onDismiss()
                    onOpenLockAod()
                }
            )
            SheetActionRow(
                icon = Icons.Outlined.Widgets,
                label = stringResource(R.string.add_widget),
                testTag = "home_menu_widgets",
                onClick = {
                    onDismiss()
                    onAddWidget()
                }
            )
            SheetActionRow(
                icon = Icons.Outlined.CreateNewFolder,
                label = "New Folder",
                testTag = "home_menu_new_folder",
                onClick = {
                    onDismiss()
                    onNewFolder()
                }
            )
            SheetActionRow(
                icon = Icons.Outlined.Wallpaper,
                label = stringResource(R.string.change_wallpaper),
                testTag = "home_menu_wallpaper",
                onClick = {
                    onDismiss()
                    onOpenWallpaperPicker()
                }
            )
            SheetActionRow(
                icon = Icons.Outlined.GridView,
                label = stringResource(R.string.edit_layout),
                testTag = "home_menu_edit_layout",
                onClick = {
                    onDismiss()
                    onEditLayout()
                }
            )
            if (pageCount < 6) {
                SheetActionRow(
                    icon = Icons.Outlined.NoteAdd,
                    label = stringResource(R.string.add_page),
                    testTag = "home_menu_add_page",
                    onClick = {
                        onDismiss()
                        onAddPage()
                    }
                )
            }
            if (pageCount > 1 && currentPageIsEmpty) {
                SheetActionRow(
                    icon = Icons.Outlined.RemoveCircleOutline,
                    label = "${stringResource(R.string.remove_empty_page)} ${currentPage + 1}",
                    testTag = "home_menu_remove_page",
                    onClick = {
                        onDismiss()
                        onRemoveCurrentPage()
                    }
                )
            }
            SheetActionRow(
                icon = Icons.Outlined.Tune,
                label = stringResource(R.string.home_settings),
                testTag = "home_menu_settings",
                onClick = {
                    onDismiss()
                    onOpenSettings()
                }
            )
            if (!isDefaultLauncher) {
                SheetActionRow(
                    icon = Icons.Outlined.Home,
                    label = stringResource(R.string.set_default_launcher),
                    testTag = "home_menu_set_default",
                    onClick = {
                        onDismiss()
                        onSetDefaultLauncher()
                    }
                )
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    testTag: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}
