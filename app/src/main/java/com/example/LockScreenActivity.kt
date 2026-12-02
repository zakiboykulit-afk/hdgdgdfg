package com.example

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.prefs.LauncherPreferences
import com.example.data.prefs.LauncherSettings
import com.example.ui.components.LocalLiquidGlassBackdrop
import com.example.ui.components.LockScreenAndAodView
import com.example.ui.components.MountainSuperWallpaperLayer
import com.example.ui.components.rememberDeviceTiltState
import com.example.ui.components.rememberRecordedLiquidGlassBackdrop
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.theme.FolioHomeTheme
import kotlinx.coroutines.launch

class LockScreenActivity : ComponentActivity() {

    private lateinit var preferences: LauncherPreferences
    private val launchGeneration = mutableIntStateOf(0)
    private val startInAodState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        applyLockWindowFlags()
        super.onCreate(savedInstanceState)

        preferences = LauncherPreferences(applicationContext)
        updateArgsFromIntent(intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            val settings by preferences.settings.collectAsStateWithLifecycle(
                initialValue = LauncherSettings()
            )
            val customization = settings.customization
            val gen by launchGeneration
            val startInAod by startInAodState
            val scope = rememberCoroutineScope()

            LaunchedEffect(customization.transparentSystemWallpaper) {
                try {
                    if (customization.transparentSystemWallpaper) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                        window.setFormat(PixelFormat.TRANSLUCENT)
                        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
                        window.setBackgroundDrawable(ColorDrawable(AndroidColor.BLACK))
                    }
                } catch (_: Throwable) {
                }
            }

            FolioHomeTheme(
                themeMode = customization.themeMode,
                accentPalette = customization.accentPalette,
                fontOption = customization.appFont,
                fontScale = customization.fontScale,
                fontWeightBias = customization.fontWeightBias,
                appLanguage = customization.appLanguage
            ) {
                key(gen) {
                    val isTransparentSysWallpaper = customization.transparentSystemWallpaper
                    val hasCustomPhoto = !isTransparentSysWallpaper && customization.lockCustomPhotoUri.isNotBlank()
                    val useSuperWallpaper = !isTransparentSysWallpaper && !hasCustomPhoto && customization.superWallpaper != SuperWallpaperPreset.NONE
                    val superWakeState = remember { mutableFloatStateOf(if (startInAod) 0f else 1f) }
                    val superDragState = remember { mutableFloatStateOf(0f) }
                    val superAodVisState = remember { mutableFloatStateOf(1f) }
                    val superBurnXState = remember { mutableIntStateOf(0) }
                    val superBurnYState = remember { mutableIntStateOf(0) }
                    val tiltState = if (useSuperWallpaper) rememberDeviceTiltState() else null
                    val (backdropState, backdropModifier) = rememberRecordedLiquidGlassBackdrop(enabled = useSuperWallpaper)

                    CompositionLocalProvider(LocalLiquidGlassBackdrop provides backdropState) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isTransparentSysWallpaper) {
                                    Modifier
                                } else {
                                    Modifier.background(androidx.compose.ui.graphics.Color.Black)
                                }
                            )
                    ) {
                        if (useSuperWallpaper) {
                            Box(modifier = Modifier.fillMaxSize().then(backdropModifier)) {
                                MountainSuperWallpaperLayer(
                                    preset = customization.superWallpaper,
                                    timeMood = customization.superWallpaperTimeMood,
                                    isShowingLockOrAod = true,
                                    burnShiftXProvider = { superBurnXState.intValue },
                                    burnShiftYProvider = { superBurnYState.intValue },
                                    wakeProgressProvider = { superWakeState.floatValue },
                                    aodVisibilityProvider = { superAodVisState.floatValue },
                                    lockDragFractionProvider = { superDragState.floatValue },
                                    unlockFlyProgress = 0f,
                                    homePageProgress = 0f,
                                    drawerProgress = 0f,
                                    appLaunchProgress = 0f,
                                    aodWallpaperShrink = customization.aodWallpaperShrink,
                                    aodWallpaperShape = customization.aodWallpaperShape,
                                    aodPortalSizeFraction = customization.aodPortalSizeFraction,
                                    screenCornerDp = customization.screenCornerDp,
                                    moonQualityMode = customization.moonQualityMode,
                                    tiltProvider = tiltState?.let { s -> { s.value } }
                                )
                            }
                        }
                        LockScreenAndAodView(
                            config = customization,
                            startInAod = startInAod,
                            startScreenOff = false,
                            hasExternalSuperWallpaperBackdrop = useSuperWallpaper,
                            onSuperWallpaperMotionChanged = { wake, drag, aodVis, bx, by ->
                                superWakeState.floatValue = wake
                                superDragState.floatValue = drag
                                superAodVisState.floatValue = aodVis
                                superBurnXState.intValue = bx
                                superBurnYState.intValue = by
                            },
                            onUpdateConfig = { updated ->
                                scope.launch {
                                    preferences.updateCustomizationConfig(updated)
                                }
                            },
                            onUnlockToHome = { _ -> dismissKeyguardAndFinish(openStudio = false) },
                            onOpenStudio = { dismissKeyguardAndFinish(openStudio = true) }
                        )
                    }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyLockWindowFlags()
        updateArgsFromIntent(intent)
        launchGeneration.intValue = launchGeneration.intValue + 1
    }

    private fun updateArgsFromIntent(intent: Intent?) {
        startInAodState.value = intent?.getBooleanExtra(EXTRA_START_IN_AOD, false) ?: false
    }

    @Suppress("DEPRECATION")
    private fun applyLockWindowFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun dismissKeyguardAndFinish(openStudio: Boolean) {
        val afterDismiss = {
            try {
                startActivity(
                    Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        if (openStudio) {
                            putExtra(EXTRA_OPEN_LOCK_STUDIO, true)
                        } else {
                            putExtra(EXTRA_PLAY_UNLOCK_ANIMATION, true)
                        }
                    }
                )
            } catch (_: Throwable) {
            }
            finish()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
            } else {
                @Suppress("DEPRECATION")
                overridePendingTransition(0, 0)
            }
        }

        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km != null && km.isKeyguardLocked) {
            try {
                km.requestDismissKeyguard(
                    this,
                    object : KeyguardManager.KeyguardDismissCallback() {
                        override fun onDismissSucceeded() {
                            afterDismiss()
                        }

                        override fun onDismissCancelled() {
                            // Keep lock screen visible if user cancelled system PIN/biometric prompt
                        }

                        override fun onDismissError() {
                            afterDismiss()
                        }
                    }
                )
                return
            } catch (_: Throwable) {
            }
        }
        afterDismiss()
    }

    companion object {
        const val EXTRA_START_IN_AOD = "extra_start_in_aod"
        const val EXTRA_OPEN_LOCK_STUDIO = "extra_open_lock_studio"
        const val EXTRA_PLAY_UNLOCK_ANIMATION = "extra_play_unlock_animation"

        fun createIntent(context: Context, startInAod: Boolean): Intent {
            return Intent(context, LockScreenActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
                putExtra(EXTRA_START_IN_AOD, startInAod)
            }
        }
    }
}
