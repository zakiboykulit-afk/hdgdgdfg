package com.example

import android.app.GrammaticalInflectionManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.cloud.AccountSyncViewModel
import com.example.data.cloud.CloudAccountRepository
import com.example.data.cloud.CloudSyncState
import com.example.data.cloud.LauncherBackup
import com.example.data.cloud.LauncherCloudCodec
import com.example.data.cloud.attemptAutoSignIn
import com.example.data.cloud.authStateFlow
import com.example.data.cloud.onGoogleSignInClicked
import com.example.data.cloud.signOutGoogle
import com.example.data.db.HomeItemEntity
import com.example.data.db.HomeItemType
import com.example.data.system.InstalledApp
import com.example.data.system.LauncherWidgetHostManager
import com.example.service.FolioLockAccessibilityService
import com.example.service.SystemGestureHelper
import com.example.ui.LauncherEvent
import com.example.ui.LauncherViewModel
import com.example.ui.components.AnimationLabSheet
import com.example.ui.components.AppActionSheet
import com.example.ui.components.AppDrawerSheet
import com.example.ui.components.CustomIconPackStudioSheet
import com.example.ui.components.CustomizationStudioSheet
import com.example.ui.components.FolderViewerModal
import com.example.ui.components.HomeAsteroidParticleCanvas
import com.example.ui.components.HomeContextMenuSheet
import com.example.ui.components.HomeWorkspace
import com.example.ui.components.LockScreenAndAodView
import com.example.ui.components.MountainSuperWallpaperLayer
import com.example.ui.components.StudioTab
import com.example.ui.components.WidgetPickerSheet
import com.example.ui.components.rememberDecodedPhotoBitmap
import com.example.ui.components.rememberDeviceTiltState
import com.example.ui.components.rememberDrawableWallpaperBitmap
import com.example.ui.components.rememberSystemWallpaperBitmap
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.screens.LauncherSettingsScreen
import com.example.ui.screens.LiquidGlassCustomizationScreen
import com.example.ui.theme.FolioHomeTheme
import com.example.ui.transition.AnimationConfig
import com.example.ui.transition.AppTransitionController
import com.example.ui.transition.AppTransitionOverlay
import com.example.ui.transition.SystemOverlayTransitionManager
import com.example.ui.transition.TransitionPhase
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()
    private val homePressSignal = mutableIntStateOf(0)
    private val resumeSignal = mutableIntStateOf(0)
    private val openLockStudioSignal = mutableIntStateOf(0)
    private val unlockAnimSignal = mutableIntStateOf(0)
    private val accessibilityEnabledState = mutableStateOf(false)
    private val overlayGrantedState = mutableStateOf(false)
    private lateinit var systemOverlayManager: SystemOverlayTransitionManager

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onWidgetBindResult(result.resultCode == RESULT_OK)
    }

    private val defaultHomeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshDefaultLauncherStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.getBooleanExtra(LockScreenActivity.EXTRA_OPEN_LOCK_STUDIO, false) == true) {
            openLockStudioSignal.intValue = openLockStudioSignal.intValue + 1
        }
        if (intent?.getBooleanExtra(LockScreenActivity.EXTRA_PLAY_UNLOCK_ANIMATION, false) == true) {
            unlockAnimSignal.intValue = unlockAnimSignal.intValue + 1
        }
        systemOverlayManager = SystemOverlayTransitionManager(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val customization = uiState.settings.customization

            LaunchedEffect(customization.grammaticalGender) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    try {
                        val mgr = getSystemService(GrammaticalInflectionManager::class.java)
                        mgr?.setRequestedApplicationGrammaticalGender(customization.grammaticalGender.apiValue)
                    } catch (_: Throwable) {
                    }
                }
            }

            FolioHomeTheme(
                themeMode = customization.themeMode,
                accentPalette = customization.accentPalette,
                fontOption = customization.appFont,
                fontScale = customization.fontScale,
                fontWeightBias = customization.fontWeightBias
            ) {
                val searchQuery by viewModel.drawerSearchQuery.collectAsStateWithLifecycle()
                val selectedAppMenu by viewModel.selectedAppMenu.collectAsStateWithLifecycle()
                val selectedAppShortcuts by viewModel.selectedAppShortcuts.collectAsStateWithLifecycle()
                val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
                val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()
                val selectedItemIds by viewModel.selectedItemIds.collectAsStateWithLifecycle()
                val activeEditingWidgetId by viewModel.activeEditingWidgetId.collectAsStateWithLifecycle()
                val activeOpenFolderId by viewModel.activeOpenFolderId.collectAsStateWithLifecycle()
                val isAccessibilityEnabled by accessibilityEnabledState
                val isOverlayGranted by overlayGrantedState

                var showHomeMenu by remember { mutableStateOf(false) }
                var showWidgetPicker by remember { mutableStateOf(false) }
                var showSettingsScreen by remember { mutableStateOf(false) }
                var showLiquidGlassScreen by remember { mutableStateOf(false) }
                var showAnimationLab by remember { mutableStateOf(false) }
                var showCustomizationStudio by remember { mutableStateOf(false) }
                var studioInitialTab by remember { mutableStateOf(StudioTab.SUITES) }
                var showCustomIconPackStudio by remember { mutableStateOf(false) }
                var customIconTargetApp by remember { mutableStateOf<InstalledApp?>(null) }
                var showLockAodScreen by remember { mutableStateOf(false) }
                var lockStartInAod by remember { mutableStateOf(false) }
                var lockStartScreenOff by remember { mutableStateOf(false) }
                var lockAnimateFromHome by remember { mutableStateOf(false) }
                var lockStartInEditMode by remember { mutableStateOf(false) }

                val openStudioCount by openLockStudioSignal
                LaunchedEffect(openStudioCount) {
                    if (openStudioCount > 0) {
                        showLockAodScreen = false
                        lockStartInEditMode = false
                        studioInitialTab = StudioTab.LOCK
                        showCustomizationStudio = true
                    }
                }

                val scope = rememberCoroutineScope()
                val rootView = LocalView.current
                val surfaceArgb = MaterialTheme.colorScheme.surface.toArgb()
                val drawerProgress = remember { Animatable(0f) }
                var drawerSearchFocusTrigger by remember { mutableIntStateOf(0) }
                val folderProgress = remember { Animatable(0f) }
                var displayedFolder by remember { mutableStateOf<HomeItemEntity?>(null) }
                var activeFolderOriginBounds by remember { mutableStateOf<Rect?>(null) }
                val folderBoundsMap = remember { mutableStateMapOf<Long, Rect>() }
                val activeFolder = activeOpenFolderId?.let { id ->
                    uiState.homeItems.firstOrNull { it.id == id && it.itemType == HomeItemType.FOLDER }
                }
                LaunchedEffect(activeFolder) {
                    if (activeFolder != null) {
                        displayedFolder = activeFolder
                    }
                }
                LaunchedEffect(activeOpenFolderId, customization.transitionSpeedScale, uiState.settings.animationSpeed) {
                    val speedScale = customization.transitionSpeedScale.coerceIn(0.25f, 2.50f)
                    if (activeOpenFolderId != null) {
                        if (activeFolderOriginBounds == null) {
                            activeFolderOriginBounds = folderBoundsMap[activeOpenFolderId]
                        }
                        val openStiffness = (460f * speedScale).coerceIn(130f, 1450f)
                        val openDamping = uiState.settings.animationSpeed.dampingRatio.coerceIn(0.76f, 0.94f)
                        folderProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(stiffness = openStiffness, dampingRatio = openDamping)
                        )
                    } else {
                        if (folderProgress.value > 0.001f) {
                            val closeStiffness = (560f * speedScale).coerceIn(160f, 1650f)
                            folderProgress.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(stiffness = closeStiffness, dampingRatio = 0.90f)
                            )
                        }
                        displayedFolder = null
                        activeFolderOriginBounds = null
                    }
                }
                val transitionController = remember(scope) {
                    AppTransitionController(scope, systemOverlayManager)
                }

                // Firebase Auth + Credential Manager (Gmail Sign-In & Firestore sync)
                val firebaseAuth = remember { Firebase.auth }
                val currentUser by firebaseAuth.authStateFlow()
                    .collectAsStateWithLifecycle(initialValue = firebaseAuth.currentUser)
                val credentialManager = remember { CredentialManager.create(this@MainActivity) }
                var isAuthBusy by remember { mutableStateOf(false) }
                var authErrorMessage by remember { mutableStateOf<String?>(null) }

                LaunchedEffect(Unit) {
                    attemptAutoSignIn(
                        context = this@MainActivity,
                        credentialManager = credentialManager,
                        scope = this
                    )
                }

                var pendingScreenshotApp by remember { mutableStateOf<InstalledApp?>(null) }
                val pickAppScreenshotLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    val targetApp = pendingScreenshotApp
                    pendingScreenshotApp = null
                    if (uri != null && targetApp != null) {
                        viewModel.setAppTransitionScreenshot(targetApp, uri)
                    }
                }

                val rawPageCount = uiState.settings.pageCount.coerceAtLeast(1)
                val isInfiniteScroll = customization.infiniteHomeScroll && rawPageCount > 1
                val virtualPageCount = if (isInfiniteScroll) rawPageCount * 200 else rawPageCount
                val pagerState = rememberPagerState(
                    initialPage = 0,
                    pageCount = { virtualPageCount }
                )
                val currentRealPage = pagerState.currentPage % rawPageCount

                LaunchedEffect(isInfiniteScroll, rawPageCount) {
                    if (isInfiniteScroll && pagerState.currentPage < rawPageCount) {
                        val centered = rawPageCount * 100 + (pagerState.currentPage % rawPageCount)
                        pagerState.scrollToPage(centered)
                    } else if (!isInfiniteScroll && pagerState.currentPage >= rawPageCount) {
                        pagerState.scrollToPage(pagerState.currentPage % rawPageCount)
                    }
                }

                val speed = uiState.settings.animationSpeed
                val effectiveDrawerStiffness = (speed.stiffness * customization.transitionSpeedScale.coerceIn(0.25f, 2.50f))
                    .coerceIn(130f, 1450f)
                val animConfig = uiState.settings.animationConfig

                val hasCustomPhoto = customization.lockCustomPhotoUri.isNotBlank()
                val isSuperWallpaper = !hasCustomPhoto && customization.superWallpaper != SuperWallpaperPreset.NONE
                val customPhotoBmp = rememberDecodedPhotoBitmap(customization.lockCustomPhotoUri)
                val systemWallpaperBmp = rememberSystemWallpaperBitmap(
                    enabled = !isSuperWallpaper && !hasCustomPhoto && customization.lockUseSystemWallpaper
                )
                val bundledHomeBmp = rememberDrawableWallpaperBitmap(R.drawable.img_mountain_home)
                val homeBackdropBmp = customPhotoBmp ?: systemWallpaperBmp ?: bundledHomeBmp

                val unlockFlyProgress = remember { Animatable(1f) }
                val homeUnlockProgress = remember { Animatable(1f) }
                val lockWakeProgressState = remember { mutableFloatStateOf(1f) }
                val lockDragFractionState = remember { mutableFloatStateOf(0f) }
                val lockAodVisibilityState = remember { mutableFloatStateOf(1f) }
                val lockBurnXState = remember { mutableIntStateOf(0) }
                val lockBurnYState = remember { mutableIntStateOf(0) }

                fun playHomeUnlockEntrance(startProgress: Float = 0f) {
                    val startP = startProgress.coerceIn(0f, 0.72f)
                    val remaining = (1f - startP).coerceIn(0.28f, 1f)
                    val flyDur = (customization.scaledTransitionMs(680, minMs = 140, maxMs = 2600) * remaining)
                        .roundToInt()
                        .coerceAtLeast(180)
                    val gridDur = (customization.scaledTransitionMs(560, minMs = 120, maxMs = 2200) * remaining)
                        .roundToInt()
                        .coerceAtLeast(160)
                    if (isSuperWallpaper) {
                        scope.launch {
                            unlockFlyProgress.snapTo(startP)
                            unlockFlyProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = flyDur,
                                    easing = CubicBezierEasing(0.18f, 1.0f, 0.30f, 1f)
                                )
                            )
                        }
                    }
                    scope.launch {
                        homeUnlockProgress.snapTo(startP)
                        homeUnlockProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = gridDur,
                                easing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1f)
                            )
                        )
                    }
                }

                LaunchedEffect(showLockAodScreen, lockAnimateFromHome) {
                    if (showLockAodScreen && !lockAnimateFromHome) {
                        unlockFlyProgress.snapTo(0f)
                        homeUnlockProgress.snapTo(0f)
                    }
                }

                fun triggerBuiltInHomeToAodTransition() {
                    val homeExitDur = customization.scaledTransitionMs(220, minMs = 70, maxMs = 900)
                    val flyExitDur = customization.scaledTransitionMs(540, minMs = 120, maxMs = 2200)
                    lockStartInAod = true
                    lockStartScreenOff = false
                    lockAnimateFromHome = true
                    // Go straight from Home Screen -> AOD (no intermediate Lock Screen stop or delay)
                    lockWakeProgressState.floatValue = 0f
                    lockDragFractionState.floatValue = 0f
                    lockAodVisibilityState.floatValue = 1f
                    showLockAodScreen = true
                    scope.launch {
                        launch {
                            homeUnlockProgress.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = homeExitDur,
                                    easing = CubicBezierEasing(0.25f, 0.85f, 0.30f, 1f)
                                )
                            )
                        }
                        unlockFlyProgress.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(
                                durationMillis = flyExitDur,
                                easing = CubicBezierEasing(0.20f, 0.90f, 0.25f, 1f)
                            )
                        )
                    }
                }

                // Trigger Home Unlock Animation when user unlocks system keyguard / real device screen
                DisposableEffect(this@MainActivity) {
                    val receiver = object : BroadcastReceiver() {
                        override fun onReceive(ctx: Context?, intent: Intent?) {
                            if (intent?.action == Intent.ACTION_USER_PRESENT) {
                                playHomeUnlockEntrance()
                            }
                        }
                    }
                    val filter = IntentFilter(Intent.ACTION_USER_PRESENT)
                    try {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
                        } else {
                            registerReceiver(receiver, filter)
                        }
                    } catch (_: Throwable) {
                    }
                    onDispose {
                        try {
                            unregisterReceiver(receiver)
                        } catch (_: Throwable) {
                        }
                    }
                }

                val unlockSignalCount by unlockAnimSignal
                LaunchedEffect(unlockSignalCount) {
                    if (unlockSignalCount > 0) {
                        showLockAodScreen = false
                        playHomeUnlockEntrance()
                    }
                }

                // Sync live window background blur behind the launcher on Android 12+ via quantized snapshotFlow (zero root recomposition or Binder spam)
                val effectiveBlurDp = animConfig.effectiveBlurRadiusDp()
                LaunchedEffect(effectiveBlurDp, rootView) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        var lastAppliedPx = -1
                        val densityScale = rootView.resources.displayMetrics.density
                        snapshotFlow {
                            val transitionBlurDp = effectiveBlurDp * transitionController.progress.value.coerceIn(0f, 1f)
                            val drawerBlurDp = effectiveBlurDp * 0.65f * drawerProgress.value.coerceIn(0f, 1f)
                            val folderBlurDp = effectiveBlurDp * 0.55f * folderProgress.value.coerceIn(0f, 1f)
                            val rawPx = (max(transitionBlurDp, max(drawerBlurDp, folderBlurDp)) * densityScale).roundToInt().coerceIn(0, 120)
                            if (rawPx == 0) 0 else ((rawPx + 4) / 8) * 8
                        }.collect { quantizedPx ->
                            if (quantizedPx != lastAppliedPx) {
                                lastAppliedPx = quantizedPx
                                try {
                                    window.setBackgroundBlurRadius(quantizedPx)
                                } catch (_: Throwable) {
                                }
                            }
                        }
                    }
                }

                // Trigger smooth return-to-icon parabolic morph when activity resumes from an external app
                val resumeCount by resumeSignal
                LaunchedEffect(resumeCount) {
                    if (resumeCount > 0) {
                        transitionController.startCloseIfReturning(
                            config = animConfig,
                            currentHomePage = currentRealPage
                        )
                    }
                }

                // Pressing system Home returns cleanly to Home Page 0 with return-to-icon animation
                val homeSignal by homePressSignal
                LaunchedEffect(homeSignal) {
                    if (homeSignal > 0) {
                        showHomeMenu = false
                        showWidgetPicker = false
                        showLiquidGlassScreen = false
                        showSettingsScreen = false
                        showAnimationLab = false
                        showCustomizationStudio = false
                        showLockAodScreen = false
                        lockAnimateFromHome = false
                        viewModel.closeFolder()
                        viewModel.dismissAppMenu()
                        viewModel.setEditMode(false)
                        viewModel.updateDrawerSearchQuery("")
                        transitionController.startCloseIfReturning(
                            config = animConfig,
                            currentHomePage = 0
                        )
                        scope.launch {
                            drawerProgress.animateTo(
                                0f,
                                spring(stiffness = effectiveDrawerStiffness, dampingRatio = speed.dampingRatio)
                            )
                        }
                        if (currentRealPage != 0) {
                            val homeTarget = if (isInfiniteScroll) {
                                pagerState.currentPage - currentRealPage
                            } else {
                                0
                            }
                            scope.launch { pagerState.animateScrollToPage(homeTarget) }
                        }
                    }
                }

                LaunchedEffect(Unit) {
                    viewModel.events.collect { event ->
                        when (event) {
                            is LauncherEvent.RequestBindWidget -> {
                                try {
                                    bindWidgetLauncher.launch(event.intent)
                                } catch (_: Throwable) {
                                    viewModel.onWidgetBindResult(false)
                                }
                            }
                            is LauncherEvent.RequestConfigureWidget -> {
                                try {
                                    viewModel.widgetHostManager.startConfigureActivity(
                                        this@MainActivity,
                                        event.appWidgetId
                                    )
                                } catch (_: Throwable) {
                                    viewModel.onWidgetConfigureResult(false)
                                }
                            }
                            is LauncherEvent.ShowMessage -> {
                                Toast.makeText(this@MainActivity, event.message, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                val isDrawerVisible by remember { derivedStateOf { drawerProgress.value > 0.01f } }
                val isDrawerFullyOpen by remember { derivedStateOf { drawerProgress.value > 0.95f } }

                // Predictive Back integration for in-flight app window scrub & drawer closing
                PredictiveBackHandler(
                    enabled = !showLockAodScreen &&
                        !showCustomizationStudio &&
                        activeOpenFolderId == null &&
                        !showAnimationLab &&
                        !showLiquidGlassScreen &&
                        !showSettingsScreen &&
                        !showWidgetPicker &&
                        !showHomeMenu &&
                        selectedAppMenu == null &&
                        (transitionController.phase == TransitionPhase.OPENED_EXTERNAL ||
                            transitionController.phase == TransitionPhase.OPENING ||
                            isDrawerVisible)
                ) { progressFlow ->
                    val wasAppActive = transitionController.phase == TransitionPhase.OPENED_EXTERNAL ||
                        transitionController.phase == TransitionPhase.OPENING
                    var lastSwipeBiasX = 0f
                    try {
                        progressFlow.collect { backEvent ->
                            if (wasAppActive) {
                                val screenW = rootView.width.toFloat().coerceAtLeast(1f)
                                lastSwipeBiasX = if (backEvent.touchX > 0f) {
                                    ((backEvent.touchX / screenW) * 2f - 1f).coerceIn(-1f, 1f)
                                } else {
                                    when (backEvent.swipeEdge) {
                                        0 -> -0.65f
                                        1 -> 0.65f
                                        else -> 0f
                                    }
                                }
                                transitionController.updatePredictiveScrub(backEvent.progress, lastSwipeBiasX)
                            } else if (isDrawerVisible) {
                                drawerProgress.snapTo((1f - backEvent.progress).coerceIn(0f, 1f))
                            }
                        }
                        if (wasAppActive) {
                            transitionController.finishPredictiveScrub(
                                config = animConfig,
                                swipeBiasX = lastSwipeBiasX,
                                currentHomePage = currentRealPage
                            )
                        } else {
                            viewModel.updateDrawerSearchQuery("")
                            drawerProgress.animateTo(
                                0f,
                                spring(stiffness = effectiveDrawerStiffness, dampingRatio = speed.dampingRatio)
                            )
                        }
                    } catch (_: CancellationException) {
                        if (wasAppActive) {
                            transitionController.cancelScrub(animConfig)
                        } else {
                            drawerProgress.animateTo(
                                1f,
                                spring(stiffness = effectiveDrawerStiffness, dampingRatio = speed.dampingRatio)
                            )
                        }
                    }
                }

                BackHandler(
                    enabled = showLockAodScreen ||
                        selectedAppMenu != null ||
                        activeOpenFolderId != null ||
                        showAnimationLab ||
                        showCustomizationStudio ||
                        showLiquidGlassScreen ||
                        showSettingsScreen ||
                        showWidgetPicker ||
                        showHomeMenu ||
                        isDrawerVisible ||
                        isSelectionMode ||
                        isEditMode ||
                        activeEditingWidgetId != null ||
                        currentRealPage != 0 ||
                        uiState.isDefaultLauncher
                ) {
                    when {
                        showLockAodScreen -> {
                            showLockAodScreen = false
                            lockAnimateFromHome = false
                        }
                        selectedAppMenu != null -> viewModel.dismissAppMenu()
                        activeOpenFolderId != null -> viewModel.closeFolder()
                        showAnimationLab -> showAnimationLab = false
                        showCustomizationStudio -> showCustomizationStudio = false
                        showLiquidGlassScreen -> showLiquidGlassScreen = false
                        showSettingsScreen -> showSettingsScreen = false
                        showWidgetPicker -> showWidgetPicker = false
                        showHomeMenu -> showHomeMenu = false
                        isDrawerVisible -> {
                            viewModel.updateDrawerSearchQuery("")
                            scope.launch {
                                drawerProgress.animateTo(
                                    0f,
                                    spring(stiffness = effectiveDrawerStiffness, dampingRatio = speed.dampingRatio)
                                )
                            }
                        }
                        isSelectionMode -> viewModel.setSelectionMode(false)
                        isEditMode || activeEditingWidgetId != null -> viewModel.setEditMode(false)
                        currentRealPage != 0 -> {
                            val homeTarget = if (isInfiniteScroll) pagerState.currentPage - currentRealPage else 0
                            scope.launch { pagerState.animateScrollToPage(homeTarget) }
                        }
                    }
                }

                fun launchAppWithMorph(app: InstalledApp, sourceBounds: Rect?, fromDrawer: Boolean) {
                    val iconBmp = viewModel.appsRepository.getIcon(app)
                    val androidBmp = viewModel.appsRepository.getAndroidIconBitmap(app)
                    val screenshotPair = viewModel.getTransitionScreenshot(app)
                    val accentArgb = viewModel.appsRepository.getIconAccentArgb(app, surfaceArgb)
                    val options = transitionController.buildLaunchOptions(
                        context = this@MainActivity,
                        rootView = rootView,
                        sourceBounds = sourceBounds
                    )
                    if (fromDrawer) {
                        viewModel.updateDrawerSearchQuery("")
                        scope.launch {
                            drawerProgress.animateTo(
                                0f,
                                spring(stiffness = effectiveDrawerStiffness, dampingRatio = speed.dampingRatio)
                            )
                        }
                    }
                    transitionController.startOpen(
                        app = app,
                        icon = iconBmp,
                        androidIconBitmap = androidBmp,
                        screenshot = screenshotPair?.imageBitmap,
                        androidScreenshotBitmap = screenshotPair?.androidBitmap,
                        surfaceColorArgb = surfaceArgb,
                        accentColorArgb = accentArgb,
                        sourceBounds = sourceBounds,
                        config = animConfig,
                        onReadyToLaunchApp = {
                            viewModel.launchApp(app, sourceBounds, options)
                        }
                    )
                }

                val lockWorkspaceAlphaState = animateFloatAsState(
                    targetValue = if (showLockAodScreen) 0f else 1f,
                    animationSpec = tween(durationMillis = 160),
                    label = "lockWorkspaceAlpha"
                )
                val baseScrimAlpha = if (isSuperWallpaper) {
                    minOf(uiState.settings.wallpaperScrimAlpha, 0.08f)
                } else {
                    uiState.settings.wallpaperScrimAlpha
                }
                val deviceTiltState = if (isSuperWallpaper) rememberDeviceTiltState() else null

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(customization.screenCornerDp.dp))
                ) {
                    val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    val effectiveGridZoom = animConfig.effectiveGridZoom()
                    val effectiveWallpaperScale = animConfig.effectiveWallpaperScale()

                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                    )

                    if (isSuperWallpaper) {
                        MountainSuperWallpaperLayer(
                            preset = customization.superWallpaper,
                            timeMood = customization.superWallpaperTimeMood,
                            isShowingLockOrAod = showLockAodScreen,
                            wallpaperTargetScale = effectiveWallpaperScale,
                            aodWallpaperShrink = customization.aodWallpaperShrink,
                            aodWallpaperShape = customization.aodWallpaperShape,
                            aodPortalSizeFraction = customization.aodPortalSizeFraction,
                            screenCornerDp = customization.screenCornerDp,
                            moonQualityMode = customization.moonQualityMode,
                            wakeProgressProvider = { lockWakeProgressState.floatValue },
                            aodVisibilityProvider = { lockAodVisibilityState.floatValue },
                            lockDragFractionProvider = { lockDragFractionState.floatValue },
                            unlockFlyProgressProvider = { unlockFlyProgress.value },
                            homePageProgressProvider = {
                                (pagerState.currentPage % rawPageCount).toFloat() + pagerState.currentPageOffsetFraction
                            },
                            drawerProgressProvider = { drawerProgress.value },
                            appLaunchProgressProvider = { transitionController.progress.value },
                            burnShiftXProvider = { lockBurnXState.intValue },
                            burnShiftYProvider = { lockBurnYState.intValue },
                            tiltProvider = deviceTiltState?.let { s -> { s.value } }
                        )
                    } else if (homeBackdropBmp != null) {
                        Image(
                            bitmap = homeBackdropBmp,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val tp = transitionController.progress.value.coerceIn(0f, 1f)
                                    val dp = drawerProgress.value.coerceIn(0f, 1f)
                                    val fp = folderProgress.value.coerceIn(0f, 1f)
                                    val zoomScale = lerp(
                                        1f,
                                        effectiveWallpaperScale.coerceIn(0.85f, 1.35f),
                                        tp
                                    ) + (dp * 0.05f) + (fp * 0.06f) + (if (isEditMode) 0.03f else 0f)
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    val pagePan = (((pagerState.currentPage % rawPageCount).toFloat() + pagerState.currentPageOffsetFraction - 0.5f)
                                        .coerceIn(-1.5f, 3.5f) * -18f)
                                    translationX = pagePan
                                }
                        )
                    } else {
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val tp = transitionController.progress.value.coerceIn(0f, 1f)
                                    val dp = drawerProgress.value.coerceIn(0f, 1f)
                                    val fp = folderProgress.value.coerceIn(0f, 1f)
                                    val zoomScale = lerp(
                                        1f,
                                        effectiveWallpaperScale.coerceIn(0.85f, 1.35f),
                                        tp
                                    ) + (dp * 0.05f) + (fp * 0.06f) + (if (isEditMode) 0.03f else 0f)
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                }
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                                            Color(0xFF0E141C)
                                        )
                                    )
                                )
                        )
                    }

                    // Combined hardware-composited wallpaper scrim + drawer/launch dim veil (zero FBO blur overhead)
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val wsAlpha = lockWorkspaceAlphaState.value
                                val tp = transitionController.progress.value.coerceIn(0f, 1f)
                                val dp = drawerProgress.value.coerceIn(0f, 1f)
                                val fp = folderProgress.value.coerceIn(0f, 1f)
                                val focusDim = max(tp * 0.28f, max(dp * 0.24f, fp * 0.16f))
                                alpha = (baseScrimAlpha * wsAlpha + focusDim * wsAlpha).coerceIn(0f, 0.78f)
                            }
                            .background(Color.Black)
                    )

                    // Canvas 3D Asteroid Particle System rendered strictly on the Home Screen, driven by tilt sensors
                    if (!showLockAodScreen && isSuperWallpaper &&
                        customization.superWallpaper == SuperWallpaperPreset.SATURN &&
                        deviceTiltState != null
                    ) {
                        HomeAsteroidParticleCanvas(
                            qualityMode = customization.moonQualityMode,
                            visibilityAlphaProvider = {
                                val flyRevealAlpha = ((unlockFlyProgress.value - 0.18f) / 0.82f).coerceIn(0f, 1f)
                                flyRevealAlpha * lockWorkspaceAlphaState.value
                            },
                            homePageProgressProvider = {
                                (pagerState.currentPage % rawPageCount).toFloat() + pagerState.currentPageOffsetFraction
                            },
                            drawerProgressProvider = { drawerProgress.value },
                            tiltProvider = { deviceTiltState.value }
                        )
                    }

                    HomeWorkspace(
                        uiState = uiState,
                        pagerState = pagerState,
                        appsRepository = viewModel.appsRepository,
                        widgetHostManager = viewModel.widgetHostManager,
                        isEditMode = isEditMode,
                        isSelectionMode = isSelectionMode,
                        selectedItemIds = selectedItemIds,
                        activeEditingWidgetId = activeEditingWidgetId,
                        hiddenMorphComponentKeys = transitionController.hiddenComponentKeys,
                        activeMorphFolderId = (activeFolder ?: displayedFolder)?.id,
                        folderOpenProgressProvider = { folderProgress.value },
                        onSetEditMode = { viewModel.setEditMode(it) },
                        onToggleSelectionMode = { viewModel.toggleSelectionMode() },
                        onToggleSelectItem = { itemId -> viewModel.toggleItemSelection(itemId) },
                        onClearSelection = { viewModel.clearSelection() },
                        onCreateFolderFromSelected = { viewModel.createFolderFromSelectedItems(currentRealPage) },
                        onRemoveSelected = { viewModel.removeSelectedItems() },
                        onSetActiveEditingWidget = { viewModel.setActiveEditingWidget(it) },
                        onRegisterIconBounds = { key, rect, page ->
                            if (!showLockAodScreen &&
                                !isDrawerVisible &&
                                unlockFlyProgress.value > 0.99f &&
                                transitionController.phase == TransitionPhase.IDLE
                            ) {
                                transitionController.registerIconBounds(key, rect, page)
                            }
                        },
                        onRegisterFolderBounds = { folderId, rect ->
                            folderBoundsMap[folderId] = rect
                        },
                        onLaunchApp = { app, bounds ->
                            launchAppWithMorph(app, bounds, fromDrawer = false)
                        },
                        onOpenAppMenu = { app -> viewModel.openAppMenu(app) },
                        onOpenAppInfo = { app -> viewModel.appsRepository.openAppInfo(app) },
                        onMoveOrSwapGridItem = { item, p, c, r -> viewModel.moveOrSwapGridItem(item, p, c, r) },
                        onMoveOrSwapDockItem = { item, slot -> viewModel.moveOrSwapDockItem(item, slot) },
                        onMoveBatchGridItems = { ids, p, c, r -> viewModel.moveBatchGridItems(ids, p, c, r) },
                        onMoveBatchDockItems = { ids, slot -> viewModel.moveBatchDockItems(ids, slot, currentRealPage) },
                        onRemoveHomeItem = { item -> viewModel.removeHomeItem(item) },
                        onResizeWidget = { item, dx, dy -> viewModel.resizeWidget(item, dx, dy) },
                        onAddPage = {
                            val newPageIdx = viewModel.addHomePage()
                            val targetVirtual = if (isInfiniteScroll) {
                                (pagerState.currentPage - currentRealPage) + newPageIdx
                            } else {
                                newPageIdx
                            }
                            scope.launch { pagerState.animateScrollToPage(targetVirtual) }
                        },
                        onRemovePage = { pageToRemove ->
                            val target = (pageToRemove - 1).coerceAtLeast(0)
                            viewModel.removePageIfEmpty(pageToRemove)
                            val targetVirtual = if (isInfiniteScroll) {
                                val nextCount = (rawPageCount - 1).coerceAtLeast(1)
                                nextCount * 100 + target.coerceIn(0, nextCount - 1)
                            } else {
                                target
                            }
                            scope.launch { pagerState.scrollToPage(targetVirtual) }
                        },
                        onSwapPages = { a, b ->
                            viewModel.swapPages(a, b)
                            val targetVirtual = if (isInfiniteScroll) {
                                (pagerState.currentPage - currentRealPage) + b
                            } else {
                                b
                            }
                            scope.launch { pagerState.animateScrollToPage(targetVirtual) }
                        },
                        onOpenWallpapers = { openSystemWallpaperPicker() },
                        onOpenWidgetPicker = { showWidgetPicker = true },
                        onOpenAnimationLab = { showAnimationLab = true },
                        onOpenCustomizationStudio = {
                            studioInitialTab = StudioTab.SUITES
                            showCustomizationStudio = true
                        },
                        onOpenDockStudio = {
                            studioInitialTab = StudioTab.HOME
                            showCustomizationStudio = true
                        },
                        onCreateFolder = { viewModel.createFolderOnHome(currentRealPage) },
                        onOpenFolder = { folder, bounds ->
                            activeFolderOriginBounds = bounds ?: folderBoundsMap[folder.id]
                            viewModel.openFolder(folder.id)
                        },
                        onOpenSettings = { showSettingsScreen = true },
                        onRequestDefaultLauncher = { requestDefaultHomeRole() },
                        onDismissDefaultBanner = { viewModel.dismissDefaultPrompt() },
                        onDoubleTapLock = {
                            if (customization.doubleTapOpensBuiltInAod) {
                                if (customization.realScreenOffAutoAod && FolioLockAccessibilityService.isServiceEnabled(this@MainActivity)) {
                                    if (!SystemGestureHelper.lockScreenAndAutoWakeAod(this@MainActivity)) {
                                        triggerBuiltInHomeToAodTransition()
                                    }
                                } else {
                                    triggerBuiltInHomeToAodTransition()
                                }
                            } else if (!SystemGestureHelper.lockScreen(this@MainActivity)) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Enable Folio Home Screen Lock in Accessibility settings",
                                    Toast.LENGTH_SHORT
                                ).show()
                                SystemGestureHelper.openAccessibilitySettings(this@MainActivity)
                            }
                        },
                        onSwipeDownNotifications = {
                            SystemGestureHelper.expandNotificationShade(this@MainActivity)
                        },
                        onOpenDrawer = {
                            scope.launch {
                                drawerProgress.animateTo(
                                    1f,
                                    spring(stiffness = effectiveDrawerStiffness, dampingRatio = speed.dampingRatio)
                                )
                            }
                        },
                        onOpenSearch = {
                            drawerSearchFocusTrigger++
                            scope.launch {
                                drawerProgress.animateTo(
                                    1f,
                                    spring(stiffness = effectiveDrawerStiffness, dampingRatio = speed.dampingRatio)
                                )
                            }
                        },
                        onOpenLiquidGlass = {
                            showLiquidGlassScreen = true
                        },
                        onDrawerVerticalDrag = { dy ->
                            scope.launch {
                                val next = (drawerProgress.value - (dy / containerHeightPx)).coerceIn(0f, 1f)
                                drawerProgress.snapTo(next)
                            }
                        },
                        onDrawerVerticalDragEnd = { totalDy ->
                            scope.launch {
                                val shouldOpen = drawerProgress.value > 0.22f || totalDy < -120f
                                drawerProgress.animateTo(
                                    targetValue = if (shouldOpen) 1f else 0f,
                                    animationSpec = spring(stiffness = effectiveDrawerStiffness, dampingRatio = speed.dampingRatio)
                                )
                            }
                        },
                        unlockRevealProgressProvider = { homeUnlockProgress.value },
                        launchTransitionProgressProvider = { transitionController.progress.value },
                        launchOriginRect = transitionController.originRect,
                        launchRecoilStrength = animConfig.homeRecoilStrength,
                        modifier = Modifier.graphicsLayer {
                            val tp = transitionController.progress.value.coerceIn(0f, 1f)
                            val drawerP = drawerProgress.value.coerceIn(0f, 1f)
                            val folderP = folderProgress.value.coerceIn(0f, 1f)
                            val flyP = unlockFlyProgress.value.coerceIn(0f, 1f)
                            val workspaceLaunchScale = lerp(1f, effectiveGridZoom.coerceIn(0.78f, 1.05f), tp)
                            val folderDepthScale = lerp(1f, 0.94f, folderP)
                            val flyRevealScale = if (isSuperWallpaper) lerp(0.92f, 1f, flyP) else 1f
                            val flyRevealAlpha = if (isSuperWallpaper) ((flyP - 0.18f) / 0.82f).coerceIn(0f, 1f) else 1f
                            val combinedScale = workspaceLaunchScale * folderDepthScale * flyRevealScale * (1f - drawerP * 0.03f)
                            scaleX = combinedScale
                            scaleY = combinedScale
                            alpha = ((1f - drawerP * 0.65f).coerceIn(0.35f, 1f)) *
                                (1f - folderP * 0.16f) *
                                lockWorkspaceAlphaState.value *
                                flyRevealAlpha
                        }
                    )

                    if (isDrawerVisible) {
                        AppDrawerSheet(
                            uiState = uiState,
                            searchQuery = searchQuery,
                            isDrawerFullyOpen = isDrawerFullyOpen,
                            searchFocusTrigger = drawerSearchFocusTrigger,
                            appsRepository = viewModel.appsRepository,
                            onSearchQueryChange = { viewModel.updateDrawerSearchQuery(it) },
                            onLaunchApp = { app, bounds ->
                                launchAppWithMorph(app, bounds, fromDrawer = true)
                            },
                            onOpenAppMenu = { app -> viewModel.openAppMenu(app) },
                            onOpenSettings = { showSettingsScreen = true },
                            onCloseDrawer = {
                                drawerSearchFocusTrigger = 0
                                viewModel.updateDrawerSearchQuery("")
                                scope.launch {
                                    drawerProgress.animateTo(
                                        0f,
                                        spring(stiffness = effectiveDrawerStiffness, dampingRatio = speed.dampingRatio)
                                    )
                                }
                            },
                            onPinMultipleToHome = { chosen ->
                                viewModel.pinAppsToHome(chosen, currentRealPage, enterSelectionAfter = true)
                            },
                            modifier = Modifier
                                .offset {
                                    IntOffset(0, ((1f - drawerProgress.value) * containerHeightPx).roundToInt())
                                }
                                .graphicsLayer {
                                    alpha = (drawerProgress.value * 1.6f).coerceIn(0f, 1f) * lockWorkspaceAlphaState.value
                                }
                        )
                    }

                    // Animated Open Folder Overlay (renders under AppTransitionOverlay so apps launch seamlessly out of folders)
                    val folderToRender = activeFolder ?: displayedFolder
                    if (folderToRender != null) {
                        FolderViewerModal(
                            folderItem = folderToRender,
                            allApps = uiState.allApps,
                            iconVersion = uiState.iconVersion,
                            appsRepository = viewModel.appsRepository,
                            customization = customization,
                            isOpen = activeOpenFolderId != null,
                            progressProvider = { folderProgress.value },
                            originBounds = activeFolderOriginBounds ?: folderBoundsMap[folderToRender.id],
                            onLaunchApp = { app, bounds ->
                                viewModel.closeFolder()
                                launchAppWithMorph(app, bounds, fromDrawer = false)
                            },
                            onAddAppToFolder = { folderId, app -> viewModel.addAppToFolder(folderId, app) },
                            onRemoveAppFromFolder = { folderId, key -> viewModel.removeAppFromFolder(folderId, key) },
                            onRenameFolder = { folderId, title -> viewModel.renameFolder(folderId, title) },
                            onDeleteFolder = { folderId -> viewModel.disbandFolder(folderId) },
                            onDismiss = { viewModel.closeFolder() }
                        )
                    }

                    // OxygenOS-style critically damped coordinate-morphing app open/close overlay
                    AppTransitionOverlay(controller = transitionController)

                    // Home Context Menu (kept available for non-gesture accessibility)
                    if (showHomeMenu) {
                        val pageEmpty = uiState.homeItems.none { it.page == currentRealPage }
                        HomeContextMenuSheet(
                            currentPage = currentRealPage,
                            pageCount = uiState.settings.pageCount,
                            currentPageIsEmpty = pageEmpty,
                            isDefaultLauncher = uiState.isDefaultLauncher,
                            onAddWidget = { showWidgetPicker = true },
                            onNewFolder = { viewModel.createFolderOnHome(currentRealPage) },
                            onOpenStudio = {
                                studioInitialTab = StudioTab.SUITES
                                showCustomizationStudio = true
                            },
                            onOpenLockAod = {
                                lockStartInAod = true
                                lockStartScreenOff = true
                                lockAnimateFromHome = false
                                lockStartInEditMode = false
                                showLockAodScreen = true
                            },
                            onCustomizeLockScreen = {
                                lockStartInAod = false
                                lockStartScreenOff = false
                                lockAnimateFromHome = false
                                lockStartInEditMode = true
                                showLockAodScreen = true
                            },
                            onEditLayout = { viewModel.setEditMode(true) },
                            onOpenWallpaperPicker = { openSystemWallpaperPicker() },
                            onAddPage = {
                                val newPageIdx = viewModel.addHomePage()
                                val targetVirtual = if (isInfiniteScroll) {
                                    (pagerState.currentPage - currentRealPage) + newPageIdx
                                } else {
                                    newPageIdx
                                }
                                scope.launch { pagerState.animateScrollToPage(targetVirtual) }
                            },
                            onRemoveCurrentPage = {
                                val target = (currentRealPage - 1).coerceAtLeast(0)
                                viewModel.removePageIfEmpty(currentRealPage)
                                val targetVirtual = if (isInfiniteScroll) {
                                    val nextCount = (rawPageCount - 1).coerceAtLeast(1)
                                    nextCount * 100 + target.coerceIn(0, nextCount - 1)
                                } else {
                                    target
                                }
                                scope.launch { pagerState.scrollToPage(targetVirtual) }
                            },
                            onOpenSettings = { showSettingsScreen = true },
                            onSetDefaultLauncher = { requestDefaultHomeRole() },
                            onDismiss = { showHomeMenu = false }
                        )
                    }

                    // Widget Picker Sheet
                    if (showWidgetPicker) {
                        WidgetPickerSheet(
                            widgets = uiState.installedWidgets,
                            iconCache = viewModel.appsRepository.iconCache,
                            onRefreshWidgets = { viewModel.refreshWidgets() },
                            onSelectWidget = { provider ->
                                viewModel.beginAddWidget(provider, currentRealPage)
                            },
                            onDismiss = { showWidgetPicker = false }
                        )
                    }

                    // Dedicated Native Launcher Settings Screen
                    AnimatedVisibility(
                        visible = showSettingsScreen,
                        enter = slideInVertically { it / 6 } + fadeIn(),
                        exit = slideOutVertically { it / 6 } + fadeOut()
                    ) {
                        val activeUser = currentUser
                        if (activeUser == null) {
                            LauncherSettingsScreen(
                                settings = uiState.settings,
                                hiddenApps = uiState.hiddenApps,
                                detectedIconPackShape = uiState.detectedIconPackShape,
                                isDefaultLauncher = uiState.isDefaultLauncher,
                                isAccessibilityLockEnabled = isAccessibilityEnabled,
                                isOverlayPermissionGranted = isOverlayGranted,
                                onSetDefaultLauncher = { requestDefaultHomeRole() },
                                onOpenAccessibilitySettings = {
                                    SystemGestureHelper.openAccessibilitySettings(this@MainActivity)
                                },
                                onOpenOverlaySettings = { openOverlayPermissionSettings() },
                                onOpenWallpaperPicker = { openSystemWallpaperPicker() },
                                onOpenCustomizationStudio = {
                                    studioInitialTab = StudioTab.SUITES
                                    showCustomizationStudio = true
                                },
                                onOpenLiquidGlass = { showLiquidGlassScreen = true },
                                onOpenLockPreview = {
                                    lockStartInAod = true
                                    lockStartScreenOff = true
                                    lockAnimateFromHome = false
                                    lockStartInEditMode = false
                                    showLockAodScreen = true
                                },
                                onCustomizeLockScreen = {
                                    lockStartInAod = false
                                    lockStartScreenOff = false
                                    lockAnimateFromHome = false
                                    lockStartInEditMode = true
                                    showSettingsScreen = false
                                    showLockAodScreen = true
                                },
                                onOpenCustomIconPackStudio = {
                                    customIconTargetApp = null
                                    showCustomIconPackStudio = true
                                },
                                onOpenAnimationLab = { showAnimationLab = true },
                                onUpdateAnimationConfig = { updated ->
                                    val enablingOverlay = updated.useSystemOverlay && !animConfig.useSystemOverlay
                                    viewModel.updateAnimationConfig(updated)
                                    if (enablingOverlay && !Settings.canDrawOverlays(this@MainActivity)) {
                                        openOverlayPermissionSettings()
                                    }
                                },
                                onUpdateAnimationSpeed = { viewModel.updateAnimationSpeed(it) },
                                onUpdateTransitionSpeedScale = { viewModel.updateTransitionSpeedScale(it) },
                                onUpdateUseSystemOverlayTransition = { enabled ->
                                    viewModel.updateUseSystemOverlayTransition(enabled)
                                    if (enabled && !Settings.canDrawOverlays(this@MainActivity)) {
                                        openOverlayPermissionSettings()
                                    }
                                },
                                onUpdateHomeGrid = { cols, rows -> viewModel.updateHomeGridSize(cols, rows) },
                                onUpdateDockSlots = { slots -> viewModel.updateDockSlots(slots) },
                                onUpdateDrawerColumns = { cols -> viewModel.updateDrawerColumns(cols) },
                                onUpdateIconScale = { scale -> viewModel.updateIconSizeScale(scale) },
                                onUpdateDoubleTapToLock = { enabled ->
                                    viewModel.updateDoubleTapToLock(enabled)
                                    if (enabled && !customization.doubleTapOpensBuiltInAod && !FolioLockAccessibilityService.isServiceEnabled(this@MainActivity)) {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Tap Enable to allow screen locking via Accessibility",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onUpdateSwipeDownNotifications = { viewModel.updateSwipeDownForNotifications(it) },
                                onUpdateShowHomeLabels = { viewModel.updateShowHomeLabels(it) },
                                onUpdateShowDrawerLabels = { viewModel.updateShowDrawerLabels(it) },
                                onUpdateShowDockLabels = { viewModel.updateShowDockLabels(it) },
                                onUpdateShowAtAGlance = { viewModel.updateShowAtAGlance(it) },
                                onUpdateShowRecentInDrawer = { viewModel.updateShowRecentInDrawer(it) },
                                onUpdateAutoFocusSearch = { viewModel.updateAutoFocusSearch(it) },
                                onUpdateWallpaperScrim = { viewModel.updateWallpaperScrim(it) },
                                onUnhideApp = { pkg -> viewModel.unhideApp(pkg) },
                                signedInEmail = null,
                                signedInDisplayName = null,
                                isAuthBusy = isAuthBusy,
                                authErrorMessage = authErrorMessage,
                                onSignInWithGmail = {
                                    isAuthBusy = true
                                    authErrorMessage = null
                                    onGoogleSignInClicked(
                                        context = this@MainActivity,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = { user ->
                                            isAuthBusy = false
                                            authErrorMessage = null
                                            val label = user?.email ?: "Gmail account"
                                            Toast.makeText(this@MainActivity, "Signed in as $label", Toast.LENGTH_SHORT).show()
                                        },
                                        onAuthError = { msg ->
                                            isAuthBusy = false
                                            authErrorMessage = msg
                                        },
                                        onAuthCancelled = {
                                            isAuthBusy = false
                                        }
                                    )
                                },
                                onNavigateBack = { showSettingsScreen = false }
                            )
                        } else {
                            key(activeUser.uid) {
                                val uid = activeUser.uid
                                val syncVm: AccountSyncViewModel = viewModel(
                                    key = uid,
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(this[APPLICATION_KEY])
                                            val databaseId = app.getString(R.string.firestore_database_id)
                                            val db = FirebaseFirestore.getInstance(databaseId)
                                            AccountSyncViewModel(CloudAccountRepository(db), uid)
                                        }
                                    }
                                )
                                val backupState by syncVm.latestBackupState.collectAsStateWithLifecycle()
                                val isBackupBusy by syncVm.isBusy.collectAsStateWithLifecycle()
                                val cloudMsg by syncVm.statusMessage.collectAsStateWithLifecycle()
                                val latestBackup: LauncherBackup? = (backupState as? CloudSyncState.Success)?.data

                                LaunchedEffect(uid, activeUser.email, activeUser.displayName) {
                                    val safeEmail = activeUser.email?.takeIf { it.isNotBlank() } ?: "$uid@gmail.com"
                                    syncVm.syncProfile(
                                        email = safeEmail,
                                        displayName = activeUser.displayName,
                                        photoUrl = activeUser.photoUrl?.toString()
                                    )
                                }

                                LauncherSettingsScreen(
                                    settings = uiState.settings,
                                    hiddenApps = uiState.hiddenApps,
                                    detectedIconPackShape = uiState.detectedIconPackShape,
                                    isDefaultLauncher = uiState.isDefaultLauncher,
                                    isAccessibilityLockEnabled = isAccessibilityEnabled,
                                    isOverlayPermissionGranted = isOverlayGranted,
                                    onSetDefaultLauncher = { requestDefaultHomeRole() },
                                    onOpenAccessibilitySettings = {
                                        SystemGestureHelper.openAccessibilitySettings(this@MainActivity)
                                    },
                                    onOpenOverlaySettings = { openOverlayPermissionSettings() },
                                    onOpenWallpaperPicker = { openSystemWallpaperPicker() },
                                    onOpenCustomizationStudio = {
                                        studioInitialTab = StudioTab.SUITES
                                        showCustomizationStudio = true
                                    },
                                    onOpenLiquidGlass = { showLiquidGlassScreen = true },
                                    onOpenLockPreview = {
                                        lockStartInAod = true
                                        lockStartScreenOff = true
                                        lockAnimateFromHome = false
                                        lockStartInEditMode = false
                                        showLockAodScreen = true
                                    },
                                    onCustomizeLockScreen = {
                                        lockStartInAod = false
                                        lockStartScreenOff = false
                                        lockAnimateFromHome = false
                                        lockStartInEditMode = true
                                        showSettingsScreen = false
                                        showLockAodScreen = true
                                    },
                                    onOpenCustomIconPackStudio = {
                                        customIconTargetApp = null
                                        showCustomIconPackStudio = true
                                    },
                                    onOpenAnimationLab = { showAnimationLab = true },
                                    onUpdateAnimationConfig = { updated ->
                                        val enablingOverlay = updated.useSystemOverlay && !animConfig.useSystemOverlay
                                        viewModel.updateAnimationConfig(updated)
                                        if (enablingOverlay && !Settings.canDrawOverlays(this@MainActivity)) {
                                            openOverlayPermissionSettings()
                                        }
                                    },
                                    onUpdateAnimationSpeed = { viewModel.updateAnimationSpeed(it) },
                                    onUpdateTransitionSpeedScale = { viewModel.updateTransitionSpeedScale(it) },
                                    onUpdateUseSystemOverlayTransition = { enabled ->
                                        viewModel.updateUseSystemOverlayTransition(enabled)
                                        if (enabled && !Settings.canDrawOverlays(this@MainActivity)) {
                                            openOverlayPermissionSettings()
                                        }
                                    },
                                    onUpdateHomeGrid = { cols, rows -> viewModel.updateHomeGridSize(cols, rows) },
                                    onUpdateDockSlots = { slots -> viewModel.updateDockSlots(slots) },
                                    onUpdateDrawerColumns = { cols -> viewModel.updateDrawerColumns(cols) },
                                    onUpdateIconScale = { scale -> viewModel.updateIconSizeScale(scale) },
                                    onUpdateDoubleTapToLock = { enabled ->
                                        viewModel.updateDoubleTapToLock(enabled)
                                        if (enabled && !customization.doubleTapOpensBuiltInAod && !FolioLockAccessibilityService.isServiceEnabled(this@MainActivity)) {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Tap Enable to allow screen locking via Accessibility",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    onUpdateSwipeDownNotifications = { viewModel.updateSwipeDownForNotifications(it) },
                                    onUpdateShowHomeLabels = { viewModel.updateShowHomeLabels(it) },
                                    onUpdateShowDrawerLabels = { viewModel.updateShowDrawerLabels(it) },
                                    onUpdateShowDockLabels = { viewModel.updateShowDockLabels(it) },
                                    onUpdateShowAtAGlance = { viewModel.updateShowAtAGlance(it) },
                                    onUpdateShowRecentInDrawer = { viewModel.updateShowRecentInDrawer(it) },
                                    onUpdateAutoFocusSearch = { viewModel.updateAutoFocusSearch(it) },
                                    onUpdateWallpaperScrim = { viewModel.updateWallpaperScrim(it) },
                                    onUnhideApp = { pkg -> viewModel.unhideApp(pkg) },
                                    signedInEmail = activeUser.email ?: activeUser.uid,
                                    signedInDisplayName = activeUser.displayName,
                                    isAuthBusy = isAuthBusy,
                                    authErrorMessage = authErrorMessage,
                                    cloudBackupSummary = latestBackup?.themeSuiteSummary,
                                    hasCloudBackup = latestBackup != null,
                                    isCloudBackupBusy = isBackupBusy,
                                    cloudStatusMessage = cloudMsg ?: (backupState as? CloudSyncState.Error)?.message,
                                    onSignOutGmail = {
                                        signOutGoogle(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onSignOutComplete = {
                                                Toast.makeText(this@MainActivity, "Signed out", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    },
                                    onBackupToCloud = {
                                        syncVm.backupNow(uiState.settings)
                                    },
                                    onRestoreFromCloud = {
                                        val b = latestBackup
                                        if (b != null) {
                                            val restoredCust = LauncherCloudCodec.decodeCustomizationJson(customization, b.customizationJson)
                                            if (restoredCust != null) {
                                                viewModel.updateCustomizationConfig(restoredCust)
                                            }
                                            val restoredAnim = AnimationConfig.fromJsonString(b.animationJson)
                                            if (restoredAnim != null) {
                                                viewModel.updateAnimationConfig(restoredAnim)
                                            }
                                            Toast.makeText(this@MainActivity, "Restored cloud backup", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onNavigateBack = { showSettingsScreen = false }
                                )
                            }
                        }
                    }

                    // Dedicated 'Liquid Glass' Customization Screen (Easy + Advanced real-time optics)
                    AnimatedVisibility(
                        visible = showLiquidGlassScreen,
                        enter = slideInVertically { it / 6 } + fadeIn(),
                        exit = slideOutVertically { it / 6 } + fadeOut()
                    ) {
                        LiquidGlassCustomizationScreen(
                            config = customization.liquidGlass,
                            onUpdateConfig = { updatedGlass ->
                                viewModel.updateCustomizationConfig(
                                    customization.copy(liquidGlass = updatedGlass)
                                )
                            },
                            onNavigateBack = { showLiquidGlassScreen = false }
                        )
                    }

                    // Full-Screen Animation Lab Studio
                    AnimatedVisibility(
                        visible = showAnimationLab,
                        enter = slideInVertically { it / 6 } + fadeIn(),
                        exit = slideOutVertically { it / 6 } + fadeOut()
                    ) {
                        AnimationLabSheet(
                            config = animConfig,
                            isOverlayPermissionGranted = isOverlayGranted,
                            onUpdateConfig = { updated ->
                                val enablingOverlay = updated.useSystemOverlay && !animConfig.useSystemOverlay
                                viewModel.updateAnimationConfig(updated)
                                if (enablingOverlay && !Settings.canDrawOverlays(this@MainActivity)) {
                                    openOverlayPermissionSettings()
                                }
                            },
                            onOpenOverlaySettings = { openOverlayPermissionSettings() },
                            onDismiss = { showAnimationLab = false }
                        )
                    }

                    // Full Customization Studio Sheet (Suites, Theme & Font, Home & Folders, Lock & AOD, Motion)
                    if (showCustomizationStudio) {
                        CustomizationStudioSheet(
                            config = customization,
                            animConfig = animConfig,
                            dockSlots = uiState.settings.dockSlots,
                            iconSizeScale = uiState.settings.iconSizeScale,
                            allApps = uiState.allApps,
                            iconVersion = uiState.iconVersion,
                            appsRepository = viewModel.appsRepository,
                            customIconPacks = uiState.customIconPacks,
                            installedIconPacks = uiState.installedIconPacks,
                            detectedIconPackShape = uiState.detectedIconPackShape,
                            initialTab = studioInitialTab,
                            onUpdateConfig = { updated -> viewModel.updateCustomizationConfig(updated) },
                            onUpdateDockSlots = { slots -> viewModel.updateDockSlots(slots) },
                            onUpdateIconScale = { scale -> viewModel.updateIconSizeScale(scale) },
                            onApplySuite = { suite -> viewModel.applyThemeSuite(suite) },
                            onSelectIconPack = { pkg -> viewModel.selectIconPack(pkg) },
                            onDetectAndApplyIconShape = { viewModel.detectAndApplyIconPackShape() },
                            onApplyRandomIconPack = { viewModel.applyRandomIconPack() },
                            onRefreshIconPacks = { viewModel.refreshIconPacks() },
                            onOpenCustomIconPackStudio = {
                                customIconTargetApp = null
                                showCustomIconPackStudio = true
                            },
                            onOpenLockEditMode = {
                                lockStartInAod = false
                                lockStartScreenOff = false
                                lockAnimateFromHome = false
                                lockStartInEditMode = true
                                showCustomizationStudio = false
                                showLockAodScreen = true
                            },
                            onOpenAnimationLab = {
                                showCustomizationStudio = false
                                showAnimationLab = true
                            },
                            onPreviewUnlockAnimation = {
                                showCustomizationStudio = false
                                playHomeUnlockEntrance()
                            },
                            onLaunchLockPreview = { startInAod, startOff ->
                                lockStartInAod = startInAod
                                lockStartScreenOff = startOff
                                lockAnimateFromHome = false
                                lockStartInEditMode = false
                                showCustomizationStudio = false
                                showLockAodScreen = true
                            },
                            onDismiss = { showCustomizationStudio = false }
                        )
                    }

                    // Custom Icon Pack Studio (Loads all actual installed apps)
                    if (showCustomIconPackStudio) {
                        CustomIconPackStudioSheet(
                            allApps = uiState.allApps,
                            iconVersion = uiState.iconVersion,
                            appsRepository = viewModel.appsRepository,
                            customIconPacks = uiState.customIconPacks,
                            installedIconPacks = uiState.installedIconPacks,
                            selectedIconPackPackage = customization.selectedIconPackPackage,
                            initialTargetApp = customIconTargetApp,
                            onCreatePack = { name -> viewModel.createCustomIconPack(name) },
                            onActivatePack = { packId -> viewModel.activateCustomIconPack(packId) },
                            onUpdatePackAppearance = { packId, style, accentHex, innerScale ->
                                viewModel.updateCustomIconPackAppearance(
                                    packId = packId,
                                    globalStyle = style,
                                    accentHex = accentHex,
                                    iconInnerScale = innerScale
                                )
                            },
                            onDeletePack = { packId -> viewModel.deleteCustomIconPack(packId) },
                            onSetAppIconUri = { packId, app, uri ->
                                viewModel.setCustomAppIconFromUri(packId, app, uri)
                            },
                            onSetAppIconPackDrawable = { packId, app, extPkg, drawableName ->
                                viewModel.setCustomAppIconFromPackDrawable(packId, app, extPkg, drawableName)
                            },
                            onSetAppIconBgTint = { packId, app, tintHex ->
                                viewModel.setCustomAppIconBgTint(packId, app, tintHex)
                            },
                            onClearAppIcon = { packId, app ->
                                viewModel.clearCustomAppIcon(packId, app)
                            },
                            onRefreshApps = {
                                viewModel.appsRepository.refreshAppsAsync()
                                viewModel.refreshIconPacks()
                            },
                            onDismiss = {
                                showCustomIconPackStudio = false
                                customIconTargetApp = null
                            }
                        )
                    }

                    // App Long-Press Action Sheet
                    val appForMenu = selectedAppMenu
                    if (appForMenu != null) {
                        val iconBmp = remember(appForMenu.componentKey, uiState.iconVersion) {
                            viewModel.appsRepository.getIcon(appForMenu)
                        }
                        AppActionSheet(
                            app = appForMenu,
                            iconBitmap = iconBmp,
                            shortcuts = selectedAppShortcuts,
                            transitionScreenshotPath = uiState.settings.appTransitionScreenshots[appForMenu.componentKey],
                            onLaunchShortcut = { shortcut -> viewModel.launchShortcut(shortcut) },
                            onCustomizeAppIcon = {
                                customIconTargetApp = appForMenu
                                showCustomIconPackStudio = true
                            },
                            onPickTransitionScreenshot = {
                                pendingScreenshotApp = appForMenu
                                pickAppScreenshotLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onClearTransitionScreenshot = {
                                viewModel.clearAppTransitionScreenshot(appForMenu)
                            },
                            onPinToHome = {
                                viewModel.pinAppToHome(appForMenu, currentRealPage)
                                scope.launch { drawerProgress.animateTo(0f) }
                            },
                            onPinToDock = {
                                viewModel.pinAppToDock(appForMenu)
                                scope.launch { drawerProgress.animateTo(0f) }
                            },
                            onCreateFolderWithApp = {
                                viewModel.createFolderOnHome(currentRealPage, appForMenu.label, appForMenu)
                                scope.launch { drawerProgress.animateTo(0f) }
                            },
                            onSelectMultiple = {
                                viewModel.selectAppForMultiMove(appForMenu)
                                scope.launch { drawerProgress.animateTo(0f) }
                            },
                            onOpenAppInfo = { viewModel.appsRepository.openAppInfo(appForMenu) },
                            onHideApp = { viewModel.hideApp(appForMenu.packageName) },
                            onUninstallApp = { viewModel.appsRepository.uninstallApp(appForMenu) },
                            onDismiss = { viewModel.dismissAppMenu() }
                        )
                    }

                    // Custom Lock Screen & Always-On Display Ambient Mode
                    AnimatedVisibility(
                        visible = showLockAodScreen,
                        enter = fadeIn(
                            animationSpec = tween(
                                durationMillis = customization.scaledTransitionMs(220, minMs = 70, maxMs = 900)
                            )
                        ),
                        exit = fadeOut(
                            animationSpec = tween(
                                durationMillis = customization.scaledTransitionMs(200, minMs = 70, maxMs = 900)
                            )
                        )
                    ) {
                        LockScreenAndAodView(
                            config = customization,
                            startInAod = lockStartInAod,
                            startScreenOff = lockStartScreenOff,
                            animateEntryFromHome = lockAnimateFromHome,
                            startInEditMode = lockStartInEditMode,
                            hasExternalSuperWallpaperBackdrop = isSuperWallpaper,
                            onSuperWallpaperMotionChanged = { wake, drag, aodVis, bx, by ->
                                lockWakeProgressState.floatValue = wake
                                lockDragFractionState.floatValue = drag
                                lockAodVisibilityState.floatValue = aodVis
                                lockBurnXState.intValue = bx
                                lockBurnYState.intValue = by
                            },
                            onUpdateConfig = { updated -> viewModel.updateCustomizationConfig(updated) },
                            onUnlockToHome = { initialProgress ->
                                showLockAodScreen = false
                                lockAnimateFromHome = false
                                lockStartInEditMode = false
                                playHomeUnlockEntrance(initialProgress)
                            },
                            onOpenStudio = {
                                showLockAodScreen = false
                                lockAnimateFromHome = false
                                lockStartInEditMode = false
                                studioInitialTab = StudioTab.LOCK
                                showCustomizationStudio = true
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.widgetHostManager.startListening()
    }

    override fun onResume() {
        super.onResume()
        accessibilityEnabledState.value = FolioLockAccessibilityService.isServiceEnabled(this)
        overlayGrantedState.value = Settings.canDrawOverlays(this)
        viewModel.refreshDefaultLauncherStatus()
        viewModel.appsRepository.refreshAppsAsync()
        resumeSignal.intValue = resumeSignal.intValue + 1
    }

    override fun onStop() {
        viewModel.widgetHostManager.stopListening()
        super.onStop()
    }

    override fun onDestroy() {
        if (::systemOverlayManager.isInitialized) {
            systemOverlayManager.dismiss()
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(LockScreenActivity.EXTRA_OPEN_LOCK_STUDIO, false)) {
            openLockStudioSignal.intValue = openLockStudioSignal.intValue + 1
        }
        if (intent.getBooleanExtra(LockScreenActivity.EXTRA_PLAY_UNLOCK_ANIMATION, false)) {
            unlockAnimSignal.intValue = unlockAnimSignal.intValue + 1
        }
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            homePressSignal.intValue = homePressSignal.intValue + 1
        }
    }

    @Deprecated("Required by AppWidgetHost.startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == LauncherWidgetHostManager.REQUEST_CONFIGURE_APPWIDGET) {
            viewModel.onWidgetConfigureResult(resultCode == RESULT_OK)
        }
    }

    private fun requestDefaultHomeRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                try {
                    defaultHomeRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    return
                } catch (_: Throwable) {
                }
            }
        }
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: Throwable) {
            Toast.makeText(this, "Open Android Settings > Apps > Default apps > Home app", Toast.LENGTH_LONG).show()
        }
    }

    private fun openSystemWallpaperPicker() {
        try {
            val intent = Intent(Intent.ACTION_SET_WALLPAPER)
            startActivity(Intent.createChooser(intent, getString(R.string.change_wallpaper)))
        } catch (_: Throwable) {
            Toast.makeText(this, "Unable to open system wallpaper picker", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openOverlayPermissionSettings() {
        try {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        } catch (_: Throwable) {
            Toast.makeText(
                this,
                "Open Android Settings > Apps > Special app access > Display over other apps",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
