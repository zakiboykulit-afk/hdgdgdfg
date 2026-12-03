package com.example.ui

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.FolderAppRef
import com.example.data.db.FolderChildrenCodec
import com.example.data.db.GridPlacementHelper
import com.example.data.db.HomeItemEntity
import com.example.data.db.HomeItemType
import com.example.data.db.LauncherDatabase
import com.example.data.prefs.AnimationSpeed
import com.example.data.prefs.LauncherPreferences
import com.example.data.prefs.LauncherSettings
import com.example.ui.customization.CustomizationConfig
import com.example.ui.customization.ThemeSuitePreset
import com.example.ui.transition.AnimationConfig
import com.example.ui.transition.AppScreenshotCache
import com.example.ui.transition.CachedTransitionScreenshot
import com.example.data.system.AppShortcutItem
import com.example.data.system.CustomAppIconEntry
import com.example.data.system.CustomIconPackProfile
import com.example.data.system.CustomIconPackSelection
import com.example.data.system.CustomPackStyle
import com.example.data.system.IconCache
import com.example.data.system.InstalledApp
import com.example.data.system.InstalledIconPack
import com.example.data.system.LauncherWidgetHostManager
import com.example.data.system.SystemAppsRepository
import com.example.data.system.WidgetProviderItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class LauncherUiState(
    val settings: LauncherSettings = LauncherSettings(),
    val allApps: List<InstalledApp> = emptyList(),
    val visibleDrawerApps: List<InstalledApp> = emptyList(),
    val recentApps: List<InstalledApp> = emptyList(),
    val hiddenApps: List<InstalledApp> = emptyList(),
    val homeItems: List<HomeItemEntity> = emptyList(),
    val dockItems: List<HomeItemEntity> = emptyList(),
    val installedWidgets: List<WidgetProviderItem> = emptyList(),
    val installedIconPacks: List<InstalledIconPack> = emptyList(),
    val customIconPacks: List<CustomIconPackProfile> = emptyList(),
    val detectedIconPackShape: com.example.data.system.IconPackShapeResult? = null,
    val isDefaultLauncher: Boolean = false,
    val iconVersion: Int = 0
)

sealed interface LauncherEvent {
    data class RequestBindWidget(val intent: Intent, val appWidgetId: Int) : LauncherEvent
    data class RequestConfigureWidget(val appWidgetId: Int) : LauncherEvent
    data class ShowMessage(val message: String) : LauncherEvent
}

data class PendingWidgetAdd(
    val appWidgetId: Int,
    val provider: WidgetProviderItem,
    val targetPage: Int
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val iconCache = IconCache(application)
    val appsRepository = SystemAppsRepository(application, iconCache)
    val widgetHostManager = LauncherWidgetHostManager(application)
    private val homeDao = LauncherDatabase.getInstance(application).homeItemDao()
    private val preferences = LauncherPreferences(application)
    private val screenshotCache = AppScreenshotCache()

    private val _installedWidgets = MutableStateFlow<List<WidgetProviderItem>>(emptyList())
    private val _customIconPacks = MutableStateFlow(appsRepository.customIconPackStore.loadPacks())
    private val _isDefaultLauncher = MutableStateFlow(appsRepository.isDefaultLauncher())
    private val _drawerSearchQuery = MutableStateFlow("")
    val drawerSearchQuery: StateFlow<String> = _drawerSearchQuery.asStateFlow()

    private val _selectedAppMenu = MutableStateFlow<InstalledApp?>(null)
    val selectedAppMenu: StateFlow<InstalledApp?> = _selectedAppMenu.asStateFlow()

    private val _selectedAppShortcuts = MutableStateFlow<List<AppShortcutItem>>(emptyList())
    val selectedAppShortcuts: StateFlow<List<AppShortcutItem>> = _selectedAppShortcuts.asStateFlow()

    private val _activeEditingWidgetId = MutableStateFlow<Long?>(null)
    val activeEditingWidgetId: StateFlow<Long?> = _activeEditingWidgetId.asStateFlow()

    private val _isEditMode = MutableStateFlow(false)
    val isEditMode: StateFlow<Boolean> = _isEditMode.asStateFlow()

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _selectedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedItemIds: StateFlow<Set<Long>> = _selectedItemIds.asStateFlow()

    private val _activeOpenFolderId = MutableStateFlow<Long?>(null)
    val activeOpenFolderId: StateFlow<Long?> = _activeOpenFolderId.asStateFlow()

    private val _events = MutableSharedFlow<LauncherEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<LauncherEvent> = _events.asSharedFlow()

    private var pendingWidgetAdd: PendingWidgetAdd? = null

    private data class CoreSnapshot(
        val settings: LauncherSettings,
        val apps: List<InstalledApp>,
        val items: List<HomeItemEntity>,
        val widgets: List<WidgetProviderItem>,
        val isDefault: Boolean
    )

    private data class PackSyncTuple(
        val iconVersion: Int,
        val iconPacks: List<InstalledIconPack>,
        val customPacks: List<CustomIconPackProfile>,
        val detectedShape: com.example.data.system.IconPackShapeResult?
    )

    val uiState: StateFlow<LauncherUiState> = combine(
        preferences.settings,
        appsRepository.installedApps,
        homeDao.observeAll(),
        _installedWidgets,
        _isDefaultLauncher
    ) { settings, apps, items, widgets, isDefault ->
        CoreSnapshot(settings, apps, items, widgets, isDefault)
    }.combine(
        combine(
            appsRepository.iconVersion,
            appsRepository.installedIconPacks,
            _customIconPacks,
            appsRepository.detectedIconPackShape
        ) { ver, packs, customPacks, detectedShape ->
            PackSyncTuple(ver, packs, customPacks, detectedShape)
        }
    ) { snapshot, packTuple ->
        val settings = snapshot.settings
        val apps = snapshot.apps
        val hiddenSet = settings.hiddenPackages

        val visibleDrawer = apps.filter { it.packageName !in hiddenSet }
        val hiddenList = apps.filter { it.packageName in hiddenSet }

        val appByComponent = apps.associateBy { it.componentKey }
        val recent = settings.recentComponents.mapNotNull { key ->
            appByComponent[key]?.takeIf { it.packageName !in hiddenSet }
        }.take(5)

        val gridItems = snapshot.items.filter { !it.isDock }
        val dock = snapshot.items.filter { it.isDock }.sortedBy { it.dockIndex }

        LauncherUiState(
            settings = settings,
            allApps = apps,
            visibleDrawerApps = visibleDrawer,
            recentApps = recent,
            hiddenApps = hiddenList,
            homeItems = gridItems,
            dockItems = dock,
            installedWidgets = snapshot.widgets,
            installedIconPacks = packTuple.iconPacks,
            customIconPacks = packTuple.customPacks,
            detectedIconPackShape = packTuple.detectedShape,
            isDefaultLauncher = snapshot.isDefault,
            iconVersion = packTuple.iconVersion
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LauncherUiState()
    )

    init {
        viewModelScope.launch {
            preferences.settings
                .map { it.customization.selectedIconPackPackage }
                .distinctUntilChanged()
                .collect { pkg ->
                    appsRepository.setActiveIconPack(pkg)
                }
        }

        viewModelScope.launch {
            preferences.settings
                .map { it.customization.appLanguage }
                .distinctUntilChanged()
                .collect { lang ->
                    appsRepository.setAppLanguage(lang)
                }
        }

        viewModelScope.launch(Dispatchers.IO) {
            preferences.settings
                .map { it.appTransitionScreenshots }
                .distinctUntilChanged()
                .collect { map ->
                    screenshotCache.syncWithMap(map)
                }
        }

        viewModelScope.launch {
            appsRepository.removedPackages.collect { removedPkg ->
                val items = homeDao.getAllOnce()
                items.filter { it.widgetProviderPackage == removedPkg && it.appWidgetId != -1 }
                    .forEach { widgetHostManager.deleteAppWidgetId(it.appWidgetId) }
                homeDao.deleteByPackage(removedPkg)
                if (removedPkg == uiState.value.settings.customization.selectedIconPackPackage) {
                    val cur = uiState.value.settings.customization
                    preferences.updateCustomizationConfig(cur.copy(selectedIconPackPackage = ""))
                }
            }
        }

        viewModelScope.launch {
            // Seed initial dock & page 0 with real installed system apps on very first launch
            val apps = appsRepository.installedApps.first { it.isNotEmpty() }
            val currentSettings = preferences.settings.first()
            if (!currentSettings.initialSeedCompleted) {
                val existing = homeDao.getAllOnce()
                if (existing.isEmpty()) {
                    seedDefaultLayout(apps, currentSettings)
                }
                preferences.markInitialSeedCompleted()
            }
        }
    }

    private suspend fun seedDefaultLayout(apps: List<InstalledApp>, settings: LauncherSettings) {
        val pm = getApplication<Application>().packageManager
        val appByPkg = apps.associateBy { it.packageName }

        fun findByIntent(intent: Intent): InstalledApp? {
            val resolved = pm.resolveActivity(intent, 0)?.activityInfo?.packageName ?: return null
            return appByPkg[resolved]
        }

        val dialerApp = findByIntent(Intent(Intent.ACTION_DIAL))
            ?: apps.firstOrNull { it.packageName.contains("dialer") || it.packageName.contains("phone") }
        val smsApp = findByIntent(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")))
            ?: apps.firstOrNull { it.packageName.contains("messaging") || it.packageName.contains("mms") }
        val browserApp = findByIntent(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")))
            ?: apps.firstOrNull { it.packageName.contains("chrome") || it.packageName.contains("browser") }
        val cameraApp = findByIntent(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
            ?: apps.firstOrNull { it.packageName.contains("camera") }
        val settingsApp = findByIntent(Intent(Settings.ACTION_SETTINGS))
            ?: apps.firstOrNull { it.packageName == "com.android.settings" }

        val dockCandidates = listOfNotNull(dialerApp, smsApp, browserApp, cameraApp, settingsApp)
            .distinctBy { it.componentKey }
            .take(settings.dockSlots)

        val toInsert = mutableListOf<HomeItemEntity>()
        dockCandidates.forEachIndexed { idx, app ->
            toInsert.add(
                HomeItemEntity(
                    itemType = HomeItemType.APP,
                    page = -1,
                    col = idx,
                    row = 0,
                    isDock = true,
                    dockIndex = idx,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    userSerialNumber = app.userSerialNumber,
                    label = app.label
                )
            )
        }

        // Add up to 4 helpful starter apps onto the bottom row of Page 0
        val dockKeys = dockCandidates.map { it.componentKey }.toSet()
        val starterKeywords = listOf("clock", "deskclock", "calendar", "photos", "gallery", "vending", "calculator", "files")
        val starterApps = starterKeywords.mapNotNull { kw ->
            apps.firstOrNull { app ->
                app.componentKey !in dockKeys &&
                    (app.packageName.contains(kw, ignoreCase = true) || app.label.contains(kw, ignoreCase = true))
            }
        }.distinctBy { it.componentKey }.take(settings.homeColumns.coerceAtMost(4))

        val bottomRow = (settings.homeRows - 1).coerceAtLeast(0)
        starterApps.forEachIndexed { colIdx, app ->
            toInsert.add(
                HomeItemEntity(
                    itemType = HomeItemType.APP,
                    page = 0,
                    col = colIdx,
                    row = bottomRow,
                    isDock = false,
                    dockIndex = -1,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    userSerialNumber = app.userSerialNumber,
                    label = app.label
                )
            )
        }

        if (toInsert.isNotEmpty()) {
            homeDao.insertAll(toInsert)
        }
    }

    fun refreshDefaultLauncherStatus() {
        _isDefaultLauncher.value = appsRepository.isDefaultLauncher()
    }

    fun refreshWidgets() {
        viewModelScope.launch {
            val s = uiState.value.settings
            _installedWidgets.value = appsRepository.getInstalledWidgets(s.homeColumns, s.homeRows)
        }
    }

    fun updateDrawerSearchQuery(query: String) {
        _drawerSearchQuery.value = query
    }

    fun launchApp(app: InstalledApp, sourceBounds: Rect? = null, optionsBundle: Bundle? = null): Boolean {
        return if (appsRepository.launchApp(app, sourceBounds, optionsBundle)) {
            viewModelScope.launch {
                preferences.recordAppLaunch(app.componentKey)
            }
            true
        } else {
            _events.tryEmit(LauncherEvent.ShowMessage("Unable to launch ${app.label}"))
            false
        }
    }

    fun openAppMenu(app: InstalledApp) {
        _selectedAppMenu.value = app
        _selectedAppShortcuts.value = emptyList()
        viewModelScope.launch {
            _selectedAppShortcuts.value = appsRepository.getAppShortcuts(app)
        }
    }

    fun dismissAppMenu() {
        _selectedAppMenu.value = null
        _selectedAppShortcuts.value = emptyList()
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        dismissAppMenu()
        appsRepository.launchShortcut(shortcut)
    }

    fun setEditMode(enabled: Boolean) {
        _isEditMode.value = enabled
        if (!enabled) {
            _activeEditingWidgetId.value = null
            _isSelectionMode.value = false
            _selectedItemIds.value = emptySet()
        }
    }

    fun setSelectionMode(enabled: Boolean) {
        _isSelectionMode.value = enabled
        if (enabled) {
            _isEditMode.value = true
            _activeEditingWidgetId.value = null
        } else {
            _selectedItemIds.value = emptySet()
        }
    }

    fun toggleSelectionMode() {
        setSelectionMode(!_isSelectionMode.value)
    }

    fun toggleItemSelection(itemId: Long) {
        val cur = _selectedItemIds.value
        _selectedItemIds.value = if (itemId in cur) cur - itemId else cur + itemId
    }

    fun selectAppForMultiMove(app: InstalledApp) {
        val state = uiState.value
        val match = state.homeItems.firstOrNull {
            it.itemType == HomeItemType.APP &&
                it.packageName == app.packageName &&
                it.activityName == app.activityName &&
                it.userSerialNumber == app.userSerialNumber
        } ?: state.dockItems.firstOrNull {
            it.itemType == HomeItemType.APP &&
                it.packageName == app.packageName &&
                it.activityName == app.activityName &&
                it.userSerialNumber == app.userSerialNumber
        }
        _isEditMode.value = true
        _isSelectionMode.value = true
        if (match != null) {
            _selectedItemIds.value = _selectedItemIds.value + match.id
        }
    }

    fun clearSelection() {
        _selectedItemIds.value = emptySet()
    }

    fun setActiveEditingWidget(itemId: Long?) {
        _activeEditingWidgetId.value = itemId
    }

    fun pinAppToHome(app: InstalledApp, preferredPage: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val settings = state.settings
            val allGridItems = state.homeItems
            val slot = GridPlacementHelper.findFirstAvailableCell(
                preferredPage = preferredPage,
                pageCount = settings.pageCount,
                spanX = 1,
                spanY = 1,
                cols = settings.homeColumns,
                rows = settings.homeRows,
                items = allGridItems
            )
            val targetPage: Int
            val targetCol: Int
            val targetRow: Int
            if (slot != null) {
                targetPage = slot.page
                targetCol = slot.col
                targetRow = slot.row
            } else {
                // Automatically create a new page when existing pages are full
                val newPageIndex = settings.pageCount
                if (newPageIndex >= 6) {
                    _events.tryEmit(LauncherEvent.ShowMessage("Home grid is full"))
                    return@launch
                }
                preferences.updatePageCount(newPageIndex + 1)
                targetPage = newPageIndex
                targetCol = 0
                targetRow = 0
            }

            homeDao.insert(
                HomeItemEntity(
                    itemType = HomeItemType.APP,
                    page = targetPage,
                    col = targetCol,
                    row = targetRow,
                    spanX = 1,
                    spanY = 1,
                    isDock = false,
                    dockIndex = -1,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    userSerialNumber = app.userSerialNumber,
                    label = app.label
                )
            )
            _events.tryEmit(LauncherEvent.ShowMessage("${app.label} pinned to page ${targetPage + 1}"))
        }
    }

    fun pinAppToDock(app: InstalledApp) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val freeSlot = GridPlacementHelper.findFirstAvailableDockSlot(
                dockSlots = state.settings.dockSlots,
                items = state.dockItems
            )
            if (freeSlot == null) {
                _events.tryEmit(LauncherEvent.ShowMessage("Dock is full. Drag an item off or increase dock slots in settings."))
                return@launch
            }
            homeDao.insert(
                HomeItemEntity(
                    itemType = HomeItemType.APP,
                    page = -1,
                    col = freeSlot,
                    row = 0,
                    isDock = true,
                    dockIndex = freeSlot,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    userSerialNumber = app.userSerialNumber,
                    label = app.label
                )
            )
            _events.tryEmit(LauncherEvent.ShowMessage("${app.label} added to Dock"))
        }
    }

    fun moveOrSwapGridItem(
        draggedItem: HomeItemEntity,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val settings = state.settings
            val gridItems = state.homeItems

            if (targetCol !in 0..(settings.homeColumns - draggedItem.spanX) ||
                targetRow !in 0..(settings.homeRows - draggedItem.spanY)
            ) {
                return@launch
            }

            val blockers = GridPlacementHelper.findBlockingItems(
                page = targetPage,
                col = targetCol,
                row = targetRow,
                spanX = draggedItem.spanX,
                spanY = draggedItem.spanY,
                items = gridItems,
                ignoreId = draggedItem.id
            )

            if (blockers.isEmpty()) {
                homeDao.update(
                    draggedItem.copy(
                        isDock = false,
                        dockIndex = -1,
                        page = targetPage,
                        col = targetCol,
                        row = targetRow
                    )
                )
            } else if (blockers.size == 1 &&
                draggedItem.itemType == HomeItemType.APP &&
                blockers.first().itemType == HomeItemType.FOLDER
            ) {
                // Dragging an app directly onto a folder adds it into that folder
                val folder = blockers.first()
                val existingRefs = FolderChildrenCodec.decode(folder.folderChildrenJson).toMutableList()
                val draggedKey = "${draggedItem.packageName}/${draggedItem.activityName}#${draggedItem.userSerialNumber}"
                if (existingRefs.none { it.componentKey == draggedKey }) {
                    existingRefs.add(
                        FolderAppRef(
                            packageName = draggedItem.packageName,
                            activityName = draggedItem.activityName,
                            userSerialNumber = draggedItem.userSerialNumber,
                            label = draggedItem.label
                        )
                    )
                    homeDao.update(folder.copy(folderChildrenJson = FolderChildrenCodec.encode(existingRefs)))
                    homeDao.deleteById(draggedItem.id)
                }
            } else if (blockers.size == 1 &&
                draggedItem.spanX == 1 &&
                draggedItem.spanY == 1 &&
                blockers.first().spanX == 1 &&
                blockers.first().spanY == 1
            ) {
                // Swap 1x1 items seamlessly
                val target = blockers.first()
                if (draggedItem.isDock) {
                    homeDao.updateAll(
                        listOf(
                            draggedItem.copy(
                                isDock = false,
                                dockIndex = -1,
                                page = targetPage,
                                col = targetCol,
                                row = targetRow
                            ),
                            target.copy(
                                isDock = true,
                                dockIndex = draggedItem.dockIndex,
                                page = -1,
                                col = draggedItem.dockIndex,
                                row = 0
                            )
                        )
                    )
                } else {
                    homeDao.updateAll(
                        listOf(
                            draggedItem.copy(page = targetPage, col = targetCol, row = targetRow),
                            target.copy(page = draggedItem.page, col = draggedItem.col, row = draggedItem.row)
                        )
                    )
                }
            }
        }
    }

    fun pinAppsToHome(apps: List<InstalledApp>, preferredPage: Int, enterSelectionAfter: Boolean = false) {
        if (apps.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val settings = state.settings
            var workingItems = state.homeItems.toMutableList()
            var currentPageCount = settings.pageCount
            val insertedIds = mutableListOf<Long>()

            for (app in apps) {
                val slot = GridPlacementHelper.findFirstAvailableCell(
                    preferredPage = preferredPage,
                    pageCount = currentPageCount,
                    spanX = 1,
                    spanY = 1,
                    cols = settings.homeColumns,
                    rows = settings.homeRows,
                    items = workingItems
                )
                val targetPage: Int
                val targetCol: Int
                val targetRow: Int
                if (slot != null) {
                    targetPage = slot.page
                    targetCol = slot.col
                    targetRow = slot.row
                } else if (currentPageCount < 6) {
                    targetPage = currentPageCount
                    targetCol = 0
                    targetRow = 0
                    currentPageCount += 1
                    preferences.updatePageCount(currentPageCount)
                } else {
                    break
                }

                val entity = HomeItemEntity(
                    itemType = HomeItemType.APP,
                    page = targetPage,
                    col = targetCol,
                    row = targetRow,
                    spanX = 1,
                    spanY = 1,
                    isDock = false,
                    dockIndex = -1,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    userSerialNumber = app.userSerialNumber,
                    label = app.label
                )
                val newId = homeDao.insert(entity)
                insertedIds.add(newId)
                workingItems.add(entity.copy(id = newId))
            }

            if (enterSelectionAfter && insertedIds.isNotEmpty()) {
                _isEditMode.value = true
                _isSelectionMode.value = true
                _selectedItemIds.value = insertedIds.toSet()
            }
            if (insertedIds.isNotEmpty()) {
                _events.tryEmit(LauncherEvent.ShowMessage("Added ${insertedIds.size} apps to Home"))
            }
        }
    }

    fun moveBatchGridItems(
        draggedIds: List<Long>,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int
    ) {
        if (draggedIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val settings = state.settings
            val allById = (state.homeItems + state.dockItems).associateBy { it.id }
            val movingItems = draggedIds.mapNotNull { allById[it] }
                .filter { it.spanX == 1 && it.spanY == 1 }
            if (movingItems.isEmpty()) return@launch

            val plan = GridPlacementHelper.computeBatchHomeReposition(
                movingItems = movingItems,
                allHomeItems = state.homeItems,
                targetPage = targetPage,
                targetCol = targetCol,
                targetRow = targetRow,
                cols = settings.homeColumns,
                rows = settings.homeRows,
                pageCount = settings.pageCount
            )

            if (plan.requiredPageCount > settings.pageCount) {
                preferences.updatePageCount(plan.requiredPageCount)
            }
            if (plan.updatedItems.isNotEmpty()) {
                homeDao.updateAll(plan.updatedItems)
                _selectedItemIds.value = emptySet()
                _isSelectionMode.value = false
                _events.tryEmit(LauncherEvent.ShowMessage("Repositioned ${movingItems.size} items"))
            }
        }
    }

    fun moveBatchDockItems(
        draggedIds: List<Long>,
        targetDockSlot: Int,
        fallbackPage: Int
    ) {
        if (draggedIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val settings = state.settings
            val dockSlots = settings.dockSlots.coerceIn(1, 6)
            val allById = (state.homeItems + state.dockItems).associateBy { it.id }
            val movingApps = draggedIds.mapNotNull { allById[it] }
                .filter { it.itemType == HomeItemType.APP && it.spanX == 1 && it.spanY == 1 }
            if (movingApps.isEmpty()) return@launch

            val dockCap = minOf(movingApps.size, dockSlots)
            val toDock = movingApps.take(dockCap)
            val overflowToHome = movingApps.drop(dockCap)
            val movingIds = movingApps.map { it.id }.toSet()

            val targetSlots = List(dockCap) { idx ->
                (targetDockSlot.coerceIn(0, dockSlots - 1) + idx) % dockSlots
            }

            val updated = mutableListOf<HomeItemEntity>()
            toDock.forEachIndexed { idx, item ->
                val slot = targetSlots[idx]
                updated.add(
                    item.copy(
                        isDock = true,
                        dockIndex = slot,
                        page = -1,
                        col = slot,
                        row = 0
                    )
                )
            }

            // Displace existing non-moving dock items sitting in targetSlots onto vacated home cells
            val targetSlotSet = targetSlots.toSet()
            val displacedDock = state.dockItems.filter {
                it.id !in movingIds && it.dockIndex in targetSlotSet
            }
            var workingHome = state.homeItems.filter { it.id !in movingIds }.toMutableList()
            var pageCount = settings.pageCount

            val vacatedHomeSlots = movingApps.filter { !it.isDock }
                .map { GridPlacementHelper.GridSlot(it.page, it.col, it.row) }
                .toMutableList()

            displacedDock.forEach { dockItem ->
                val vacated = vacatedHomeSlots.removeFirstOrNull()
                val slot = vacated ?: GridPlacementHelper.findFirstAvailableCell(
                    preferredPage = fallbackPage,
                    pageCount = pageCount,
                    spanX = 1,
                    spanY = 1,
                    cols = settings.homeColumns,
                    rows = settings.homeRows,
                    items = workingHome
                )
                if (slot != null) {
                    val moved = dockItem.copy(
                        isDock = false,
                        dockIndex = -1,
                        page = slot.page,
                        col = slot.col,
                        row = slot.row
                    )
                    updated.add(moved)
                    workingHome.add(moved)
                } else if (pageCount < 6) {
                    val newP = pageCount
                    pageCount += 1
                    preferences.updatePageCount(pageCount)
                    val moved = dockItem.copy(
                        isDock = false,
                        dockIndex = -1,
                        page = newP,
                        col = 0,
                        row = 0
                    )
                    updated.add(moved)
                    workingHome.add(moved)
                }
            }

            if (overflowToHome.isNotEmpty()) {
                val plan = GridPlacementHelper.computeBatchHomeReposition(
                    movingItems = overflowToHome,
                    allHomeItems = workingHome,
                    targetPage = fallbackPage,
                    targetCol = 0,
                    targetRow = 0,
                    cols = settings.homeColumns,
                    rows = settings.homeRows,
                    pageCount = pageCount
                )
                if (plan.requiredPageCount > pageCount) {
                    preferences.updatePageCount(plan.requiredPageCount)
                }
                updated.addAll(plan.updatedItems)
            }

            if (updated.isNotEmpty()) {
                homeDao.updateAll(updated)
                _selectedItemIds.value = emptySet()
                _isSelectionMode.value = false
                _events.tryEmit(LauncherEvent.ShowMessage("Moved ${toDock.size} to Dock"))
            }
        }
    }

    fun removeSelectedItems() {
        val ids = _selectedItemIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            ids.forEach { homeDao.deleteById(it) }
            _selectedItemIds.value = emptySet()
            _isSelectionMode.value = false
        }
    }

    fun createFolderFromSelectedItems(preferredPage: Int) {
        val ids = _selectedItemIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val selectedApps = (state.homeItems + state.dockItems)
                .filter { it.id in ids && it.itemType == HomeItemType.APP }
            if (selectedApps.isEmpty()) return@launch

            val anchor = selectedApps.firstOrNull { !it.isDock }
            val targetPage = anchor?.page ?: preferredPage
            val targetCol: Int
            val targetRow: Int
            if (anchor != null) {
                targetCol = anchor.col
                targetRow = anchor.row
            } else {
                val slot = GridPlacementHelper.findFirstAvailableCell(
                    preferredPage = preferredPage,
                    pageCount = state.settings.pageCount,
                    spanX = 1,
                    spanY = 1,
                    cols = state.settings.homeColumns,
                    rows = state.settings.homeRows,
                    items = state.homeItems
                ) ?: return@launch
                targetCol = slot.col
                targetRow = slot.row
            }

            val refs = selectedApps.map {
                FolderAppRef(
                    packageName = it.packageName,
                    activityName = it.activityName,
                    userSerialNumber = it.userSerialNumber,
                    label = it.label
                )
            }
            val newId = homeDao.insert(
                HomeItemEntity(
                    itemType = HomeItemType.FOLDER,
                    page = targetPage,
                    col = targetCol,
                    row = targetRow,
                    label = "Folder",
                    folderChildrenJson = FolderChildrenCodec.encode(refs)
                )
            )
            selectedApps.forEach { homeDao.deleteById(it.id) }
            _selectedItemIds.value = emptySet()
            _isSelectionMode.value = false
            _activeOpenFolderId.value = newId
        }
    }

    fun openFolder(folderId: Long) {
        _activeOpenFolderId.value = folderId
    }

    fun closeFolder() {
        _activeOpenFolderId.value = null
    }

    fun createFolderOnHome(preferredPage: Int, folderName: String = "Folder", initialApp: InstalledApp? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val settings = state.settings
            val slot = GridPlacementHelper.findFirstAvailableCell(
                preferredPage = preferredPage,
                pageCount = settings.pageCount,
                spanX = 1,
                spanY = 1,
                cols = settings.homeColumns,
                rows = settings.homeRows,
                items = state.homeItems
            )
            val targetPage: Int
            val targetCol: Int
            val targetRow: Int
            if (slot != null) {
                targetPage = slot.page
                targetCol = slot.col
                targetRow = slot.row
            } else {
                val newPageIndex = settings.pageCount
                if (newPageIndex >= 6) {
                    _events.tryEmit(LauncherEvent.ShowMessage("Home grid is full"))
                    return@launch
                }
                preferences.updatePageCount(newPageIndex + 1)
                targetPage = newPageIndex
                targetCol = 0
                targetRow = 0
            }

            val seedChildren = if (initialApp != null) {
                listOf(
                    FolderAppRef(
                        packageName = initialApp.packageName,
                        activityName = initialApp.activityName,
                        userSerialNumber = initialApp.userSerialNumber,
                        label = initialApp.label
                    )
                )
            } else {
                emptyList()
            }

            val insertedId = homeDao.insert(
                HomeItemEntity(
                    itemType = HomeItemType.FOLDER,
                    page = targetPage,
                    col = targetCol,
                    row = targetRow,
                    label = folderName.ifBlank { "Folder" },
                    folderChildrenJson = FolderChildrenCodec.encode(seedChildren)
                )
            )
            _activeOpenFolderId.value = insertedId
        }
    }

    fun addAppToFolder(folderId: Long, app: InstalledApp) {
        viewModelScope.launch(Dispatchers.IO) {
            val folder = uiState.value.homeItems.firstOrNull {
                it.id == folderId && it.itemType == HomeItemType.FOLDER
            } ?: return@launch
            val children = FolderChildrenCodec.decode(folder.folderChildrenJson).toMutableList()
            if (children.none { it.componentKey == app.componentKey }) {
                children.add(
                    FolderAppRef(
                        packageName = app.packageName,
                        activityName = app.activityName,
                        userSerialNumber = app.userSerialNumber,
                        label = app.label
                    )
                )
                homeDao.update(folder.copy(folderChildrenJson = FolderChildrenCodec.encode(children)))
            }
        }
    }

    fun removeAppFromFolder(folderId: Long, componentKey: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val folder = uiState.value.homeItems.firstOrNull {
                it.id == folderId && it.itemType == HomeItemType.FOLDER
            } ?: return@launch
            val children = FolderChildrenCodec.decode(folder.folderChildrenJson)
                .filterNot { it.componentKey == componentKey }
            homeDao.update(folder.copy(folderChildrenJson = FolderChildrenCodec.encode(children)))
        }
    }

    fun renameFolder(folderId: Long, newName: String) {
        val clean = newName.trim().take(24).ifEmpty { "Folder" }
        viewModelScope.launch(Dispatchers.IO) {
            val folder = uiState.value.homeItems.firstOrNull {
                it.id == folderId && it.itemType == HomeItemType.FOLDER
            } ?: return@launch
            homeDao.update(folder.copy(label = clean))
        }
    }

    fun disbandFolder(folderId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val folder = uiState.value.homeItems.firstOrNull {
                it.id == folderId && it.itemType == HomeItemType.FOLDER
            } ?: return@launch
            if (_activeOpenFolderId.value == folderId) {
                _activeOpenFolderId.value = null
            }
            homeDao.deleteById(folderId)
        }
    }

    fun moveOrSwapDockItem(draggedItem: HomeItemEntity, targetDockIndex: Int) {
        if (draggedItem.itemType != HomeItemType.APP) return
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            if (targetDockIndex !in 0 until state.settings.dockSlots) return@launch
            val existing = state.dockItems.firstOrNull { it.dockIndex == targetDockIndex && it.id != draggedItem.id }
            if (existing == null) {
                homeDao.update(
                    draggedItem.copy(
                        isDock = true,
                        dockIndex = targetDockIndex,
                        page = -1,
                        col = targetDockIndex,
                        row = 0
                    )
                )
            } else {
                if (draggedItem.isDock) {
                    homeDao.updateAll(
                        listOf(
                            draggedItem.copy(dockIndex = targetDockIndex, col = targetDockIndex),
                            existing.copy(dockIndex = draggedItem.dockIndex, col = draggedItem.dockIndex)
                        )
                    )
                } else {
                    homeDao.updateAll(
                        listOf(
                            draggedItem.copy(
                                isDock = true,
                                dockIndex = targetDockIndex,
                                page = -1,
                                col = targetDockIndex,
                                row = 0
                            ),
                            existing.copy(
                                isDock = false,
                                dockIndex = -1,
                                page = draggedItem.page,
                                col = draggedItem.col,
                                row = draggedItem.row
                            )
                        )
                    )
                }
            }
        }
    }

    fun removeHomeItem(item: HomeItemEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (item.itemType == HomeItemType.WIDGET && item.appWidgetId != -1) {
                widgetHostManager.deleteAppWidgetId(item.appWidgetId)
            }
            if (_activeEditingWidgetId.value == item.id) {
                _activeEditingWidgetId.value = null
            }
            homeDao.deleteById(item.id)
        }
    }

    fun resizeWidget(item: HomeItemEntity, deltaX: Int, deltaY: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val cols = state.settings.homeColumns
            val rows = state.settings.homeRows
            val targetSpanX = (item.spanX + deltaX).coerceIn(1, cols)
            val targetSpanY = (item.spanY + deltaY).coerceIn(1, rows)
            if (targetSpanX == item.spanX && targetSpanY == item.spanY) return@launch

            var newCol = item.col
            var newRow = item.row
            if (newCol + targetSpanX > cols) newCol = (cols - targetSpanX).coerceAtLeast(0)
            if (newRow + targetSpanY > rows) newRow = (rows - targetSpanY).coerceAtLeast(0)

            val canFit = GridPlacementHelper.canPlaceAt(
                page = item.page,
                col = newCol,
                row = newRow,
                spanX = targetSpanX,
                spanY = targetSpanY,
                cols = cols,
                rows = rows,
                items = state.homeItems,
                ignoreId = item.id
            )
            if (canFit) {
                homeDao.update(item.copy(col = newCol, row = newRow, spanX = targetSpanX, spanY = targetSpanY))
            } else {
                _events.tryEmit(LauncherEvent.ShowMessage("Not enough empty grid space to resize"))
            }
        }
    }

    fun beginAddWidget(provider: WidgetProviderItem, currentPage: Int) {
        val appWidgetId = try {
            widgetHostManager.allocateAppWidgetId()
        } catch (_: Throwable) {
            _events.tryEmit(LauncherEvent.ShowMessage("Could not allocate widget ID"))
            return
        }

        val pending = PendingWidgetAdd(appWidgetId, provider, currentPage)
        pendingWidgetAdd = pending

        val bound = widgetHostManager.bindAppWidgetIdIfAllowed(
            appWidgetId = appWidgetId,
            profile = provider.providerInfo.profile,
            provider = provider.providerInfo.provider
        )

        if (bound) {
            onWidgetBound(pending)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.providerInfo.provider)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, provider.providerInfo.profile)
            }
            _events.tryEmit(LauncherEvent.RequestBindWidget(bindIntent, appWidgetId))
        }
    }

    fun onWidgetBindResult(granted: Boolean) {
        val pending = pendingWidgetAdd ?: return
        if (granted) {
            onWidgetBound(pending)
        } else {
            widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
            pendingWidgetAdd = null
        }
    }

    private fun onWidgetBound(pending: PendingWidgetAdd) {
        if (pending.provider.supportsConfigure) {
            _events.tryEmit(LauncherEvent.RequestConfigureWidget(pending.appWidgetId))
        } else {
            finalizeWidgetPlacement(pending)
        }
    }

    fun onWidgetConfigureResult(success: Boolean) {
        val pending = pendingWidgetAdd ?: return
        if (success) {
            finalizeWidgetPlacement(pending)
        } else {
            widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
            pendingWidgetAdd = null
        }
    }

    private fun finalizeWidgetPlacement(pending: PendingWidgetAdd) {
        pendingWidgetAdd = null
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            val settings = state.settings
            val spanX = pending.provider.defaultSpanX.coerceIn(1, settings.homeColumns)
            val spanY = pending.provider.defaultSpanY.coerceIn(1, settings.homeRows)

            val slot = GridPlacementHelper.findFirstAvailableCell(
                preferredPage = pending.targetPage,
                pageCount = settings.pageCount,
                spanX = spanX,
                spanY = spanY,
                cols = settings.homeColumns,
                rows = settings.homeRows,
                items = state.homeItems
            )

            val targetPage: Int
            val targetCol: Int
            val targetRow: Int
            if (slot != null) {
                targetPage = slot.page
                targetCol = slot.col
                targetRow = slot.row
            } else {
                val newPageIndex = settings.pageCount
                if (newPageIndex >= 6) {
                    widgetHostManager.deleteAppWidgetId(pending.appWidgetId)
                    _events.tryEmit(LauncherEvent.ShowMessage("No space available for widget"))
                    return@launch
                }
                preferences.updatePageCount(newPageIndex + 1)
                targetPage = newPageIndex
                targetCol = 0
                targetRow = 0
            }

            homeDao.insert(
                HomeItemEntity(
                    itemType = HomeItemType.WIDGET,
                    page = targetPage,
                    col = targetCol,
                    row = targetRow,
                    spanX = spanX,
                    spanY = spanY,
                    isDock = false,
                    dockIndex = -1,
                    packageName = pending.provider.providerInfo.provider.packageName,
                    label = pending.provider.widgetLabel,
                    appWidgetId = pending.appWidgetId,
                    widgetProviderPackage = pending.provider.providerInfo.provider.packageName,
                    widgetProviderClass = pending.provider.providerInfo.provider.className
                )
            )
            _events.tryEmit(LauncherEvent.ShowMessage("${pending.provider.widgetLabel} added"))
        }
    }

    fun updateHomeGridSize(newCols: Int, newRows: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.updateHomeColumns(newCols)
            preferences.updateHomeRows(newRows)
            clampAllItemsToGrid(newCols, newRows, uiState.value.settings.dockSlots)
        }
    }

    fun updateDockSlots(newSlots: Int) {
        val clamped = newSlots.coerceIn(1, 6)
        viewModelScope.launch(Dispatchers.IO) {
            preferences.updateDockSlots(clamped)
            val state = uiState.value
            val sortedDock = state.dockItems.sortedBy { it.dockIndex }
            val needsCompaction = sortedDock.any { it.dockIndex >= clamped } || sortedDock.size > clamped
            if (needsCompaction) {
                val keepInDock = sortedDock.take(clamped)
                val overflowToHome = sortedDock.drop(clamped)
                val updates = mutableListOf<HomeItemEntity>()
                keepInDock.forEachIndexed { idx, item ->
                    if (item.dockIndex != idx || item.col != idx) {
                        updates.add(item.copy(dockIndex = idx, col = idx))
                    }
                }
                var workingHome = state.homeItems.toMutableList()
                var pageCount = state.settings.pageCount
                for (overflowItem in overflowToHome) {
                    val slot = GridPlacementHelper.findFirstAvailableCell(
                        preferredPage = 0,
                        pageCount = pageCount,
                        spanX = 1,
                        spanY = 1,
                        cols = state.settings.homeColumns,
                        rows = state.settings.homeRows,
                        items = workingHome
                    )
                    if (slot != null) {
                        val moved = overflowItem.copy(
                            isDock = false,
                            dockIndex = -1,
                            page = slot.page,
                            col = slot.col,
                            row = slot.row
                        )
                        updates.add(moved)
                        workingHome.add(moved)
                    } else if (pageCount < 6) {
                        val newPage = pageCount
                        pageCount += 1
                        preferences.updatePageCount(pageCount)
                        val moved = overflowItem.copy(
                            isDock = false,
                            dockIndex = -1,
                            page = newPage,
                            col = 0,
                            row = 0
                        )
                        updates.add(moved)
                        workingHome.add(moved)
                    } else {
                        homeDao.deleteById(overflowItem.id)
                    }
                }
                if (updates.isNotEmpty()) {
                    homeDao.updateAll(updates)
                }
                if (overflowToHome.isNotEmpty()) {
                    _events.tryEmit(LauncherEvent.ShowMessage("Moved ${overflowToHome.size} dock apps to Home"))
                }
            }
        }
    }

    private suspend fun clampAllItemsToGrid(cols: Int, rows: Int, dockSlots: Int) {
        val all = homeDao.getAllOnce().filter { !it.isDock }.toMutableList()
        val updated = mutableListOf<HomeItemEntity>()
        for (i in all.indices) {
            val item = all[i]
            val clampedSpanX = item.spanX.coerceIn(1, cols)
            val clampedSpanY = item.spanY.coerceIn(1, rows)
            val clampedCol = item.col.coerceIn(0, cols - clampedSpanX)
            val clampedRow = item.row.coerceIn(0, rows - clampedSpanY)
            if (clampedSpanX != item.spanX || clampedSpanY != item.spanY ||
                clampedCol != item.col || clampedRow != item.row
            ) {
                val fixed = item.copy(
                    col = clampedCol,
                    row = clampedRow,
                    spanX = clampedSpanX,
                    spanY = clampedSpanY
                )
                all[i] = fixed
                updated.add(fixed)
            }
        }
        if (updated.isNotEmpty()) {
            homeDao.updateAll(updated)
        }
    }

    fun addHomePage(): Int {
        val current = uiState.value.settings.pageCount
        if (current >= 6) return current - 1
        val next = current + 1
        viewModelScope.launch { preferences.updatePageCount(next) }
        return next - 1
    }

    fun removePageIfEmpty(page: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val state = uiState.value
            if (state.settings.pageCount <= 1) return@launch
            val itemsOnPage = state.homeItems.filter { it.page == page }
            if (itemsOnPage.isNotEmpty()) {
                _events.tryEmit(LauncherEvent.ShowMessage("Remove items from page ${page + 1} first"))
                return@launch
            }
            val shifted = state.homeItems.filter { it.page > page }.map { it.copy(page = it.page - 1) }
            if (shifted.isNotEmpty()) homeDao.updateAll(shifted)
            preferences.updatePageCount(state.settings.pageCount - 1)
        }
    }

    fun swapPages(pageA: Int, pageB: Int) {
        val count = uiState.value.settings.pageCount
        if (pageA == pageB || pageA !in 0 until count || pageB !in 0 until count) return
        viewModelScope.launch(Dispatchers.IO) {
            val items = homeDao.getAllOnce().filter { !it.isDock }
            val updated = items.mapNotNull { item ->
                when (item.page) {
                    pageA -> item.copy(page = pageB)
                    pageB -> item.copy(page = pageA)
                    else -> null
                }
            }
            if (updated.isNotEmpty()) {
                homeDao.updateAll(updated)
            }
        }
    }

    fun updateDrawerColumns(cols: Int) = viewModelScope.launch { preferences.updateDrawerColumns(cols) }
    fun updateShowHomeLabels(show: Boolean) = viewModelScope.launch { preferences.updateShowHomeLabels(show) }
    fun updateShowDrawerLabels(show: Boolean) = viewModelScope.launch { preferences.updateShowDrawerLabels(show) }
    fun updateShowDockLabels(show: Boolean) = viewModelScope.launch { preferences.updateShowDockLabels(show) }
    fun updateShowAtAGlance(show: Boolean) = viewModelScope.launch { preferences.updateShowAtAGlance(show) }
    fun updateShowRecentInDrawer(show: Boolean) = viewModelScope.launch { preferences.updateShowRecentInDrawer(show) }
    fun updateAutoFocusSearch(auto: Boolean) = viewModelScope.launch { preferences.updateAutoFocusSearch(auto) }
    fun updateWallpaperScrim(alpha: Float) = viewModelScope.launch { preferences.updateWallpaperScrimAlpha(alpha) }
    fun updateIconSizeScale(scale: Float) = viewModelScope.launch { preferences.updateIconSizeScale(scale) }
    fun updateIconLabelSizeSp(sizeSp: Float) = viewModelScope.launch { preferences.updateIconLabelSizeSp(sizeSp) }
    fun updateAnimationSpeed(speed: AnimationSpeed) = viewModelScope.launch { preferences.updateAnimationSpeed(speed) }
    fun updateAnimationConfig(config: AnimationConfig) = viewModelScope.launch { preferences.updateAnimationConfig(config) }
    fun updateCustomizationConfig(config: CustomizationConfig) =
        viewModelScope.launch { preferences.updateCustomizationConfig(config) }
    fun updateTransitionSpeedScale(scale: Float) =
        viewModelScope.launch { preferences.updateTransitionSpeedScale(scale) }

    fun refreshIconPacks() = appsRepository.refreshIconPacksAsync()

    fun selectIconPack(packageName: String) {
        viewModelScope.launch {
            val cur = uiState.value.settings.customization
            val nextMask = if (cur.iconShapeMask == com.example.ui.customization.IconShapeMask.SYSTEM) {
                com.example.ui.customization.IconShapeMask.MATCH_PACK
            } else {
                cur.iconShapeMask
            }
            preferences.updateCustomizationConfig(
                cur.copy(
                    selectedIconPackPackage = packageName,
                    iconShapeMask = nextMask
                )
            )
            appsRepository.setActiveIconPack(packageName, forceReload = true)
            val customId = CustomIconPackSelection.extractPackId(packageName)
            val label = when {
                packageName.isBlank() -> "System Default Icons"
                customId != null -> _customIconPacks.value.firstOrNull { it.id == customId }?.name ?: "Custom Icon Pack"
                else -> uiState.value.installedIconPacks.firstOrNull { it.packageName == packageName }?.label ?: packageName
            }
            _events.tryEmit(LauncherEvent.ShowMessage("Applied $label"))
        }
    }

    fun ensureDefaultCustomPackId(): String {
        val currentCust = uiState.value.settings.customization
        val activeCustomId = CustomIconPackSelection.extractPackId(currentCust.selectedIconPackPackage)
        if (activeCustomId != null && _customIconPacks.value.any { it.id == activeCustomId }) {
            return activeCustomId
        }
        val first = _customIconPacks.value.firstOrNull()
        if (first != null) return first.id
        val created = CustomIconPackProfile(id = "custom_default", name = "My Custom Pack")
        _customIconPacks.value = listOf(created)
        appsRepository.customIconPackStore.savePacks(_customIconPacks.value)
        return created.id
    }

    fun createCustomIconPack(name: String, baseStyle: CustomPackStyle = CustomPackStyle.NONE, activate: Boolean = true): String {
        val cleanName = name.trim().take(28).ifEmpty { "Custom Pack ${_customIconPacks.value.size + 1}" }
        val newId = "custom_${System.currentTimeMillis()}"
        val newPack = CustomIconPackProfile(
            id = newId,
            name = cleanName,
            globalStyle = baseStyle
        )
        val next = _customIconPacks.value + newPack
        _customIconPacks.value = next
        appsRepository.customIconPackStore.savePacks(next)
        if (activate) {
            activateCustomIconPack(newId)
        }
        return newId
    }

    fun activateCustomIconPack(packId: String) {
        val pack = _customIconPacks.value.firstOrNull { it.id == packId } ?: return
        viewModelScope.launch {
            val cur = uiState.value.settings.customization
            val nextMask = if (cur.iconShapeMask == com.example.ui.customization.IconShapeMask.SYSTEM) {
                com.example.ui.customization.IconShapeMask.MATCH_PACK
            } else {
                cur.iconShapeMask
            }
            preferences.updateCustomizationConfig(
                cur.copy(
                    selectedIconPackPackage = CustomIconPackSelection.toSelectionKey(pack.id),
                    iconShapeMask = nextMask
                )
            )
            appsRepository.applyCustomIconPackProfile(pack)
            _events.tryEmit(LauncherEvent.ShowMessage("Activated ${pack.name} (${uiState.value.allApps.size} apps loaded)"))
        }
    }

    fun updateCustomIconPackAppearance(
        packId: String,
        name: String? = null,
        globalStyle: CustomPackStyle? = null,
        accentHex: Long? = null,
        iconInnerScale: Float? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val curPacks = _customIconPacks.value
            var updatedPack: CustomIconPackProfile? = null
            val next = curPacks.map { pack ->
                if (pack.id == packId) {
                    pack.copy(
                        name = name?.trim()?.take(28)?.ifEmpty { pack.name } ?: pack.name,
                        globalStyle = globalStyle ?: pack.globalStyle,
                        accentHex = accentHex ?: pack.accentHex,
                        iconInnerScale = (iconInnerScale ?: pack.iconInnerScale).coerceIn(0.50f, 0.94f)
                    ).also { updatedPack = it }
                } else {
                    pack
                }
            }
            _customIconPacks.value = next
            appsRepository.customIconPackStore.savePacks(next)
            val target = updatedPack ?: return@launch
            val activeSelection = uiState.value.settings.customization.selectedIconPackPackage
            if (activeSelection == CustomIconPackSelection.toSelectionKey(packId)) {
                appsRepository.applyCustomIconPackProfile(target)
            }
        }
    }

    fun deleteCustomIconPack(packId: String) {
        val curPacks = _customIconPacks.value
        if (curPacks.size <= 1) {
            _events.tryEmit(LauncherEvent.ShowMessage("Keep at least one custom icon pack"))
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val next = curPacks.filterNot { it.id == packId }
            _customIconPacks.value = next
            appsRepository.customIconPackStore.savePacks(next)
            appsRepository.customIconPackStore.deletePackDir(packId)
            val curCust = uiState.value.settings.customization
            if (curCust.selectedIconPackPackage == CustomIconPackSelection.toSelectionKey(packId)) {
                val fallback = next.first()
                preferences.updateCustomizationConfig(
                    curCust.copy(selectedIconPackPackage = CustomIconPackSelection.toSelectionKey(fallback.id))
                )
                appsRepository.applyCustomIconPackProfile(fallback)
            }
        }
    }

    fun setCustomAppIconFromUri(packId: String, app: InstalledApp, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = appsRepository.customIconPackStore.savePickedIconFromUri(packId, app.componentKey, uri)
            if (savedPath.isNullOrBlank()) {
                _events.tryEmit(LauncherEvent.ShowMessage("Could not load selected icon image"))
                return@launch
            }
            updateEntryInCustomPack(packId, app) { oldEntry ->
                oldEntry?.imagePath?.let { appsRepository.customIconPackStore.deleteEntryFile(it) }
                CustomAppIconEntry(
                    componentKey = app.componentKey,
                    imagePath = savedPath
                )
            }
            _events.tryEmit(LauncherEvent.ShowMessage("Custom icon set for ${app.label}"))
        }
    }

    fun setCustomAppIconFromPackDrawable(
        packId: String,
        app: InstalledApp,
        externalPackPackage: String,
        drawableName: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            updateEntryInCustomPack(packId, app) { oldEntry ->
                oldEntry?.imagePath?.let { appsRepository.customIconPackStore.deleteEntryFile(it) }
                CustomAppIconEntry(
                    componentKey = app.componentKey,
                    externalPackPackage = externalPackPackage,
                    externalDrawableName = drawableName
                )
            }
            _events.tryEmit(LauncherEvent.ShowMessage("Icon assigned to ${app.label}"))
        }
    }

    fun setCustomAppIconBgTint(packId: String, app: InstalledApp, tintHex: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            updateEntryInCustomPack(packId, app) { oldEntry ->
                oldEntry?.imagePath?.let { appsRepository.customIconPackStore.deleteEntryFile(it) }
                CustomAppIconEntry(
                    componentKey = app.componentKey,
                    customBgHex = tintHex
                )
            }
            _events.tryEmit(LauncherEvent.ShowMessage("Custom tile applied to ${app.label}"))
        }
    }

    fun clearCustomAppIcon(packId: String, app: InstalledApp) {
        viewModelScope.launch(Dispatchers.IO) {
            val curPacks = _customIconPacks.value
            var updatedPack: CustomIconPackProfile? = null
            val next = curPacks.map { pack ->
                if (pack.id == packId) {
                    val existing = pack.entries[app.componentKey]
                    existing?.imagePath?.let { appsRepository.customIconPackStore.deleteEntryFile(it) }
                    val newEntries = pack.entries - app.componentKey
                    pack.copy(entries = newEntries).also { updatedPack = it }
                } else pack
            }
            _customIconPacks.value = next
            appsRepository.customIconPackStore.savePacks(next)
            val target = updatedPack ?: return@launch
            if (uiState.value.settings.customization.selectedIconPackPackage == CustomIconPackSelection.toSelectionKey(packId)) {
                appsRepository.applyCustomIconPackProfile(target)
                appsRepository.reloadAppIcon(app.componentKey)
            }
            _events.tryEmit(LauncherEvent.ShowMessage("Reset icon for ${app.label}"))
        }
    }

    private suspend fun updateEntryInCustomPack(
        packId: String,
        app: InstalledApp,
        builder: (CustomAppIconEntry?) -> CustomAppIconEntry
    ) {
        val curPacks = _customIconPacks.value
        var updatedPack: CustomIconPackProfile? = null
        val next = curPacks.map { pack ->
            if (pack.id == packId) {
                val oldEntry = pack.entries[app.componentKey]
                val newEntry = builder(oldEntry)
                val newEntries = LinkedHashMap(pack.entries).apply {
                    put(app.componentKey, newEntry)
                }
                pack.copy(entries = newEntries).also { updatedPack = it }
            } else {
                pack
            }
        }
        _customIconPacks.value = next
        appsRepository.customIconPackStore.savePacks(next)
        val target = updatedPack ?: return
        val curCust = uiState.value.settings.customization
        val desiredSelection = CustomIconPackSelection.toSelectionKey(packId)
        if (curCust.selectedIconPackPackage != desiredSelection) {
            preferences.updateCustomizationConfig(curCust.copy(selectedIconPackPackage = desiredSelection))
        }
        appsRepository.applyCustomIconPackProfile(target)
        appsRepository.reloadAppIcon(app.componentKey)
    }

    fun detectAndApplyIconPackShape() {
        viewModelScope.launch {
            val cur = uiState.value.settings.customization
            preferences.updateCustomizationConfig(
                cur.copy(iconShapeMask = com.example.ui.customization.IconShapeMask.MATCH_PACK)
            )
            appsRepository.refreshIconPacksAsync()
            appsRepository.setActiveIconPack(cur.selectedIconPackPackage, forceReload = true)
            val detected = uiState.value.detectedIconPackShape
            val summary = if (detected != null) {
                "Detected ${detected.category.displayName} shape (${detected.source}) · Applied to Home Grid"
            } else {
                "Auto-matching active icon pack shape to Home Grid"
            }
            _events.tryEmit(LauncherEvent.ShowMessage(summary))
        }
    }

    fun applyRandomIconPack() {
        val packs = uiState.value.installedIconPacks
        if (packs.isEmpty()) {
            appsRepository.refreshIconPacksAsync()
            // Fall back to cycling a custom styled pack on all actual apps when no third-party APK packs are installed
            val packId = ensureDefaultCustomPackId()
            val nextStyle = CustomPackStyle.entries.filter { it != CustomPackStyle.NONE }.random()
            updateCustomIconPackAppearance(packId = packId, globalStyle = nextStyle)
            activateCustomIconPack(packId)
            return
        }
        val currentPkg = uiState.value.settings.customization.selectedIconPackPackage
        val pool = if (packs.size > 1) packs.filter { it.packageName != currentPkg } else packs
        val chosen = pool.random()
        selectIconPack(chosen.packageName)
    }

    fun applyThemeSuite(suite: ThemeSuitePreset) {
        viewModelScope.launch {
            val current = uiState.value.settings.customization
            preferences.updateCustomizationConfig(
                suite.config.copy(
                    lockCustomPhotoUri = current.lockCustomPhotoUri,
                    selectedIconPackPackage = current.selectedIconPackPackage
                )
            )
        }
    }

    fun updateDoubleTapToLock(enabled: Boolean) = viewModelScope.launch { preferences.updateDoubleTapToLock(enabled) }
    fun updateSwipeDownForNotifications(enabled: Boolean) =
        viewModelScope.launch { preferences.updateSwipeDownForNotifications(enabled) }
    fun hideApp(packageName: String) = viewModelScope.launch { preferences.hidePackage(packageName) }
    fun unhideApp(packageName: String) = viewModelScope.launch { preferences.unhidePackage(packageName) }
    fun dismissDefaultPrompt() = viewModelScope.launch { preferences.dismissDefaultPrompt() }

    fun setAppTransitionScreenshot(app: InstalledApp, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val previousPath = uiState.value.settings.appTransitionScreenshots[app.componentKey]
            val savedPath = screenshotCache.saveFromUri(
                context = getApplication(),
                componentKey = app.componentKey,
                uri = uri,
                previousPath = previousPath
            )
            if (!savedPath.isNullOrBlank()) {
                preferences.setAppTransitionScreenshot(app.componentKey, savedPath)
                _events.tryEmit(LauncherEvent.ShowMessage("Transition screenshot set for ${app.label}"))
            } else {
                _events.tryEmit(LauncherEvent.ShowMessage("Could not load selected image"))
            }
        }
    }

    fun clearAppTransitionScreenshot(app: InstalledApp) {
        viewModelScope.launch(Dispatchers.IO) {
            val existingPath = uiState.value.settings.appTransitionScreenshots[app.componentKey]
            screenshotCache.deleteStoredFile(getApplication(), app.componentKey, existingPath)
            preferences.removeAppTransitionScreenshot(app.componentKey)
            _events.tryEmit(LauncherEvent.ShowMessage("Removed transition screenshot"))
        }
    }

    fun getTransitionScreenshot(app: InstalledApp): CachedTransitionScreenshot? {
        val path = uiState.value.settings.appTransitionScreenshots[app.componentKey]
        return screenshotCache.getOrLoad(app.componentKey, path)
    }

    override fun onCleared() {
        super.onCleared()
        appsRepository.unregister()
        widgetHostManager.stopListening()
    }
}
