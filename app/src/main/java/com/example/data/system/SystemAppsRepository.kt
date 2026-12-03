package com.example.data.system

import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import com.example.ui.customization.AppLanguage
import java.text.Collator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SystemAppsRepository(
    context: Context,
    val iconCache: IconCache
) {
    private val appContext = context.applicationContext
    private val launcherApps = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = appContext.getSystemService(Context.USER_SERVICE) as UserManager
    private val packageManager = appContext.packageManager
    private val appWidgetManager = AppWidgetManager.getInstance(appContext)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledApp>> = _installedApps.asStateFlow()

    private val _installedIconPacks = MutableStateFlow<List<InstalledIconPack>>(emptyList())
    val installedIconPacks: StateFlow<List<InstalledIconPack>> = _installedIconPacks.asStateFlow()

    private val _detectedIconPackShape = MutableStateFlow<IconPackShapeResult?>(null)
    val detectedIconPackShape: StateFlow<IconPackShapeResult?> = _detectedIconPackShape.asStateFlow()

    private val _iconVersion = MutableStateFlow(0)
    val iconVersion: StateFlow<Int> = _iconVersion.asStateFlow()

    private val _removedPackages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val removedPackages: SharedFlow<String> = _removedPackages.asSharedFlow()

    private var activityMap: Map<String, LauncherActivityInfo> = emptyMap()

    @Volatile
    private var activeIconPackPackage: String = ""

    @Volatile
    private var activeIconPack: LoadedIconPack? = null

    val customIconPackStore = CustomIconPackStore(appContext)

    @Volatile
    private var activeCustomPack: CustomIconPackProfile? = null

    @Volatile
    private var activeAppLanguage: AppLanguage = AppLanguage.SYSTEM

    fun setAppLanguage(language: AppLanguage) {
        if (activeAppLanguage == language && _installedApps.value.isNotEmpty()) {
            return
        }
        activeAppLanguage = language
        refreshAppsAsync()
    }

    private fun buildCustomResolver(): ((String, String, android.graphics.drawable.Drawable?, Int) -> android.graphics.Bitmap?)? {
        val customPack = activeCustomPack ?: return null
        return { componentKey, packageName, fallbackOriginal, targetPx ->
            customIconPackStore.resolveIconBitmap(
                pack = customPack,
                componentKey = componentKey,
                packageName = packageName,
                fallbackOriginal = fallbackOriginal,
                targetPx = targetPx
            )
        }
    }

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            iconCache.evictPackage(packageName)
            _removedPackages.tryEmit(packageName)
            refreshAppsAsync()
            refreshIconPacksAsync()
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            refreshAppsAsync()
            refreshIconPacksAsync()
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            iconCache.evictPackage(packageName)
            if (packageName == activeIconPackPackage) {
                setActiveIconPack(packageName, forceReload = true)
            }
            refreshAppsAsync()
            refreshIconPacksAsync()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            refreshAppsAsync()
            refreshIconPacksAsync()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            packageNames.forEach { iconCache.evictPackage(it) }
            refreshAppsAsync()
            refreshIconPacksAsync()
        }
    }

    init {
        try {
            launcherApps.registerCallback(callback)
        } catch (_: Throwable) {
        }
        refreshAppsAsync()
        refreshIconPacksAsync()
    }

    fun unregister() {
        try {
            launcherApps.unregisterCallback(callback)
        } catch (_: Throwable) {
        }
    }

    fun refreshIconPacksAsync() {
        scope.launch {
            _installedIconPacks.value = IconPackManager.discoverInstalledIconPacks(appContext)
        }
    }

    fun setActiveIconPack(packageName: String, forceReload: Boolean = false) {
        if (!forceReload && packageName == activeIconPackPackage && (packageName.isBlank() || activeIconPack != null || activeCustomPack != null)) {
            return
        }
        activeIconPackPackage = packageName
        scope.launch {
            val customPackId = CustomIconPackSelection.extractPackId(packageName)
            val customProfile = if (customPackId != null) {
                customIconPackStore.loadPacks().firstOrNull { it.id == customPackId }
            } else {
                null
            }
            activeCustomPack = customProfile
            val loaded = if (packageName.isBlank() || customProfile != null) {
                null
            } else {
                IconPackManager.loadIconPack(appContext, packageName)
            }
            activeIconPack = loaded
            _detectedIconPackShape.value = when {
                customProfile != null -> IconPackShapeResult(
                    category = DetectedShapeCategory.SQUIRCLE,
                    estimatedCornerPercent = 28,
                    confidence = 0.94f,
                    source = customProfile.name,
                    sampleCount = _installedApps.value.size
                )
                else -> loaded?.detectedShape ?: detectSystemIconShape(activityMap)
            }
            iconCache.evictAll()
            val appsSnapshot = _installedApps.value
            val activitiesSnapshot = activityMap
            val customResolver = buildCustomResolver()
            for (app in appsSnapshot) {
                activitiesSnapshot[app.componentKey]?.let { info ->
                    iconCache.loadAndCacheIcon(info, app.componentKey, loaded, customResolver)
                }
            }
            _iconVersion.value = _iconVersion.value + 1
        }
    }

    fun applyCustomIconPackProfile(profile: CustomIconPackProfile?) {
        activeCustomPack = profile
        if (profile != null) {
            activeIconPack = null
            activeIconPackPackage = CustomIconPackSelection.toSelectionKey(profile.id)
        }
        scope.launch {
            _detectedIconPackShape.value = if (profile != null) {
                IconPackShapeResult(
                    category = DetectedShapeCategory.SQUIRCLE,
                    estimatedCornerPercent = 28,
                    confidence = 0.94f,
                    source = profile.name,
                    sampleCount = _installedApps.value.size
                )
            } else {
                activeIconPack?.detectedShape ?: detectSystemIconShape(activityMap)
            }
            iconCache.evictAll()
            val customResolver = buildCustomResolver()
            val currentPack = activeIconPack
            val appsSnapshot = _installedApps.value
            val activitiesSnapshot = activityMap
            for (app in appsSnapshot) {
                activitiesSnapshot[app.componentKey]?.let { info ->
                    iconCache.loadAndCacheIcon(info, app.componentKey, currentPack, customResolver)
                }
            }
            _iconVersion.value = _iconVersion.value + 1
        }
    }

    fun reloadAppIcon(componentKey: String) {
        iconCache.evictComponent(componentKey)
        activityMap[componentKey]?.let { info ->
            iconCache.loadAndCacheIcon(info, componentKey, activeIconPack, buildCustomResolver())
        }
        _iconVersion.value = _iconVersion.value + 1
    }

    fun refreshAppsAsync() {
        scope.launch {
            loadAppsInternal()
        }
    }

    private fun loadAppsInternal() {
        val profiles = try {
            userManager.userProfiles
        } catch (_: Throwable) {
            listOf(android.os.Process.myUserHandle())
        }

        val list = mutableListOf<InstalledApp>()
        val newActivityMap = HashMap<String, LauncherActivityInfo>(128)
        val selfPkg = appContext.packageName

        val targetLanguage = activeAppLanguage
        val targetLocale = targetLanguage.toLocale()
        val collator = try {
            Collator.getInstance(targetLocale).apply {
                strength = Collator.PRIMARY
            }
        } catch (_: Throwable) {
            null
        }

        for (profile in profiles) {
            val serial = userManager.getSerialNumberForUser(profile)
            val activities = try {
                launcherApps.getActivityList(null, profile)
            } catch (_: Throwable) {
                emptyList()
            }
            for (info in activities) {
                val component = info.componentName
                if (component.packageName == selfPkg) continue
                val label = AppLabelLocalizer.resolveLabel(
                    appContext = appContext,
                    packageManager = packageManager,
                    info = info,
                    appLanguage = targetLanguage
                )
                val isSystem = (info.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val sectionChar = AppLabelLocalizer.sectionCharFor(label)

                val app = InstalledApp(
                    packageName = component.packageName,
                    activityName = component.className,
                    label = label,
                    userHandle = profile,
                    userSerialNumber = serial,
                    isSystemApp = isSystem,
                    sectionChar = sectionChar
                )
                list.add(app)
                newActivityMap[app.componentKey] = info
            }
        }

        val sorted = if (collator != null) {
            list.sortedWith { a, b ->
                val cmp = collator.compare(a.label, b.label)
                if (cmp != 0) cmp else String.CASE_INSENSITIVE_ORDER.compare(a.label, b.label)
            }
        } else {
            list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        }
        activityMap = newActivityMap
        _installedApps.value = sorted

        val currentPack = activeIconPack
        val customResolver = buildCustomResolver()
        _detectedIconPackShape.value = when {
            activeCustomPack != null -> IconPackShapeResult(
                category = DetectedShapeCategory.SQUIRCLE,
                estimatedCornerPercent = 28,
                confidence = 0.94f,
                source = activeCustomPack?.name ?: "Custom Pack",
                sampleCount = sorted.size
            )
            else -> currentPack?.detectedShape ?: detectSystemIconShape(newActivityMap)
        }
        // Preload native / icon-pack icons into LruCache on background thread for zero-jank rendering
        for (app in sorted) {
            newActivityMap[app.componentKey]?.let { activityInfo ->
                iconCache.loadAndCacheIcon(activityInfo, app.componentKey, currentPack, customResolver)
            }
        }
        _iconVersion.value = _iconVersion.value + 1
    }

    private fun detectSystemIconShape(activities: Map<String, LauncherActivityInfo>): IconPackShapeResult {
        if (activities.isEmpty()) {
            return IconPackShapeResult(
                category = DetectedShapeCategory.ROUNDED_SQUARE,
                estimatedCornerPercent = 24,
                confidence = 0f,
                source = "Default",
                sampleCount = 0
            )
        }
        val densityDpi = appContext.resources.displayMetrics.densityDpi
        val drawables = activities.values.take(10).mapNotNull { info ->
            try {
                info.getBadgedIcon(densityDpi)
            } catch (_: Throwable) {
                null
            }
        }
        return IconPackShapeDetector.detectFromDrawables(drawables, sourceLabel = "System icons")
    }

    fun getActivityInfo(componentKey: String): LauncherActivityInfo? = activityMap[componentKey]

    fun getIcon(app: InstalledApp): androidx.compose.ui.graphics.ImageBitmap? {
        iconCache.getCachedIcon(app.componentKey)?.let { return it }
        val info = activityMap[app.componentKey] ?: return null
        return iconCache.loadAndCacheIcon(info, app.componentKey, activeIconPack, buildCustomResolver())
    }

    fun getAndroidIconBitmap(app: InstalledApp): android.graphics.Bitmap? {
        iconCache.getCachedAndroidBitmap(app.componentKey)?.let { return it }
        getIcon(app)
        return iconCache.getCachedAndroidBitmap(app.componentKey)
    }

    fun getIconAccentArgb(app: InstalledApp, fallbackArgb: Int): Int {
        if (iconCache.getCachedAndroidBitmap(app.componentKey) == null) {
            getIcon(app)
        }
        return iconCache.getOrExtractAccentColor(app.componentKey, fallbackArgb)
    }

    fun getIconBackground(
        app: InstalledApp,
        fallbackArgb: Int = IconBackgroundExtractor.DEFAULT_FALLBACK_ARGB
    ): IconBackgroundStyle {
        iconCache.getCachedIconBackground(app.componentKey)?.let { return it }
        getIcon(app)
        return iconCache.getOrExtractIconBackground(app.componentKey, fallbackArgb)
    }

    fun resolveApp(packageName: String, activityName: String, userSerial: Long): InstalledApp? {
        val exact = _installedApps.value.firstOrNull {
            it.packageName == packageName &&
                (activityName.isEmpty() || it.activityName == activityName) &&
                it.userSerialNumber == userSerial
        }
        return exact ?: _installedApps.value.firstOrNull { it.packageName == packageName }
    }

    fun launchApp(app: InstalledApp, sourceBounds: Rect? = null, optionsBundle: android.os.Bundle? = null): Boolean {
        return try {
            launcherApps.startMainActivity(app.componentName, app.userHandle, sourceBounds, optionsBundle)
            true
        } catch (_: Throwable) {
            try {
                val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (launchIntent != null) {
                    appContext.startActivity(launchIntent, optionsBundle)
                    true
                } else {
                    false
                }
            } catch (_: Throwable) {
                false
            }
        }
    }

    suspend fun getAppShortcuts(app: InstalledApp): List<AppShortcutItem> = withContext(Dispatchers.Default) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext emptyList()
        if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()

        return@withContext try {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(app.packageName)
                setActivity(app.componentName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            val shortcuts = launcherApps.getShortcuts(query, app.userHandle).orEmpty()
            shortcuts
                .filter { it.isEnabled }
                .sortedBy { it.rank }
                .take(4)
                .map { info ->
                    val drawable = try {
                        launcherApps.getShortcutIconDrawable(
                            info,
                            appContext.resources.displayMetrics.densityDpi
                        )
                    } catch (_: Throwable) {
                        null
                    }
                    val iconBmp = drawable?.let { iconCache.drawableToImageBitmap(it, 72) }
                    AppShortcutItem(
                        id = info.id,
                        packageName = info.`package`,
                        label = (info.shortLabel ?: info.longLabel ?: info.id).toString(),
                        userHandle = info.userHandle,
                        icon = iconBmp
                    )
                }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        try {
            launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, shortcut.userHandle)
        } catch (_: Throwable) {
        }
    }

    fun openAppInfo(app: InstalledApp) {
        try {
            launcherApps.startAppDetailsActivity(app.componentName, app.userHandle, null, null)
        } catch (_: Throwable) {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", app.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        }
    }

    fun uninstallApp(app: InstalledApp) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", app.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    suspend fun getInstalledWidgets(gridCols: Int, gridRows: Int): List<WidgetProviderItem> =
        withContext(Dispatchers.Default) {
            val profiles = try {
                userManager.userProfiles
            } catch (_: Throwable) {
                listOf(android.os.Process.myUserHandle())
            }
            val providers = mutableListOf<AppWidgetProviderInfo>()
            for (profile in profiles) {
                try {
                    providers.addAll(appWidgetManager.getInstalledProvidersForProfile(profile))
                } catch (_: Throwable) {
                }
            }
            if (providers.isEmpty()) {
                try {
                    providers.addAll(appWidgetManager.installedProviders)
                } catch (_: Throwable) {
                }
            }

            providers.mapNotNull { info ->
                try {
                    val pkg = info.provider.packageName
                    val appInfo = packageManager.getApplicationInfo(pkg, 0)
                    val appLabel = packageManager.getApplicationLabel(appInfo).toString()
                    val widgetLabel = info.loadLabel(packageManager)?.toString()?.ifBlank { appLabel } ?: appLabel
                    val defX = WidgetSpanCalculator.cellsForDp(info.minWidth).coerceIn(1, gridCols)
                    val defY = WidgetSpanCalculator.cellsForDp(info.minHeight).coerceIn(1, gridRows)
                    val minX = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.minResizeWidth > 0) {
                        WidgetSpanCalculator.cellsForDp(info.minResizeWidth).coerceIn(1, defX)
                    } else {
                        1
                    }
                    val minY = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.minResizeHeight > 0) {
                        WidgetSpanCalculator.cellsForDp(info.minResizeHeight).coerceIn(1, defY)
                    } else {
                        1
                    }
                    WidgetProviderItem(
                        providerInfo = info,
                        appName = appLabel,
                        widgetLabel = widgetLabel,
                        providerKey = "${info.provider.flattenToShortString()}#${userManager.getSerialNumberForUser(info.profile)}",
                        defaultSpanX = defX,
                        defaultSpanY = defY,
                        minSpanX = minX,
                        minSpanY = minY,
                        resizeMode = info.resizeMode,
                        supportsConfigure = info.configure != null
                    )
                } catch (_: Throwable) {
                    null
                }
            }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { "${it.appName} ${it.widgetLabel}" })
        }

    fun isDefaultLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = appContext.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == appContext.packageName
    }
}
