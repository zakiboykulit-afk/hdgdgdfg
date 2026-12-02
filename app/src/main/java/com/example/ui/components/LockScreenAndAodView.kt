package com.example.ui.components

import android.app.Activity
import android.app.AlarmManager
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.service.SystemGestureHelper
import com.example.ui.customization.AodClockStyle
import com.example.ui.customization.AodWallpaperShape
import com.example.ui.customization.CustomizationConfig
import com.example.ui.customization.LiquidGlassConfig
import com.example.ui.customization.FingerprintAnimStyle
import com.example.ui.customization.FingerprintIconPreset
import com.example.ui.customization.LockCardProfile
import com.example.ui.customization.LockClockStyle
import com.example.ui.customization.LockCornerShortcut
import com.example.ui.customization.LockPasswordCodec
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.i18n.LocalAppLocale
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.fontFamilyFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

enum class LockDisplayState {
    SCREEN_OFF,
    AOD,
    LOCK_SCREEN
}

// Android 13+ (API 33) AGSL real-time optical water droplet refraction (non-colorful, only refraction)
private const val WATER_DROPLET_AGSL = """
uniform shader composable;
uniform float2 iResolution;
uniform float2 iCenter;
uniform float iTime;
uniform float iProgress;
uniform float iWaveRadius;
uniform float iWaveAmp;

half4 main(float2 fragCoord) {
    float2 delta = fragCoord - iCenter;
    float dist = length(delta);
    float2 dir = dist > 0.001 ? delta / dist : float2(0.0, 0.0);

    // 1. Compact water droplet meniscus lens centered on touch (small only when holding)
    float dropletR = mix(20.0, 48.0, iProgress);
    float normR = clamp(dist / max(dropletR, 1.0), 0.0, 1.0);
    float lensMask = 1.0 - smoothstep(0.0, dropletR, dist);
    float lensDisp = -lensMask * lensMask * (18.0 * iProgress) * sin(normR * 3.14159);

    // 2. Small compact localized ripple wave around fingerprint hold
    float waveWidth = 24.0;
    float waveDist = dist - min(iWaveRadius, 60.0);
    float envelope = exp(-abs(waveDist) / waveWidth) * iWaveAmp;
    float ripplePhase = waveDist * 0.2 - iTime * 14.0;
    float rippleDisp = sin(ripplePhase) * envelope * 14.0;

    float totalDisp = lensDisp + rippleDisp;

    // 3. Pure optical refraction (NO chromatic dispersion / color splitting)
    float2 refractedUv = clamp(fragCoord + dir * totalDisp, float2(0.0), iResolution - float2(1.0));
    half4 col = composable.eval(refractedUv);

    // 4. Subtle white/monochrome caustic spec (not colorful, only refraction rim)
    float crest = max(0.0, cos(ripplePhase)) * envelope;
    float meniscusRim = smoothstep(dropletR * 0.5, dropletR * 0.9, dist) * smoothstep(dropletR, dropletR * 0.75, dist) * iProgress;
    float spec = crest * 0.22 + meniscusRim * 0.28;
    col.rgb += half3(spec);

    return col;
}
"""

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
fun rememberDecodedPhotoBitmap(uriString: String): ImageBitmap? {
    val context = LocalContext.current
    val bitmapState by produceState<ImageBitmap?>(initialValue = null, uriString) {
        value = if (uriString.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                try {
                    val filePath = when {
                        uriString.startsWith("/") -> uriString
                        uriString.startsWith("file://") -> Uri.parse(uriString).path
                        else -> null
                    }
                    if (!filePath.isNullOrBlank()) {
                        val file = java.io.File(filePath)
                        if (file.exists()) {
                            val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeFile(file.absolutePath, optsBounds)
                            val maxDim = maxOf(optsBounds.outWidth, optsBounds.outHeight).coerceAtLeast(1)
                            var sample = 1
                            while (maxDim / sample > 1280) {
                                sample *= 2
                            }
                            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                        } else {
                            null
                        }
                    } else {
                        val uri = Uri.parse(uriString)
                        val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream, null, optsBounds)
                        }
                        val maxDim = maxOf(optsBounds.outWidth, optsBounds.outHeight).coerceAtLeast(1)
                        var sample = 1
                        while (maxDim / sample > 1280) {
                            sample *= 2
                        }
                        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
                        }
                    }
                } catch (_: Throwable) {
                    null
                }
            }
        }
    }
    return bitmapState
}

@Composable
fun rememberDrawableWallpaperBitmap(@androidx.annotation.DrawableRes resId: Int): ImageBitmap? {
    val context = LocalContext.current
    val bitmapState by produceState<ImageBitmap?>(initialValue = null, resId) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
            }.getOrNull()
        }
    }
    return bitmapState
}

@Composable
fun rememberSystemWallpaperBitmap(enabled: Boolean): ImageBitmap? {
    val context = LocalContext.current
    val bitmapState by produceState<ImageBitmap?>(initialValue = null, enabled) {
        value = if (!enabled) {
            null
        } else {
            withContext(Dispatchers.IO) {
                try {
                    val wm = WallpaperManager.getInstance(context)
                    if (wm.wallpaperInfo != null) {
                        // Live wallpaper active: reveal via BlendMode.Clear portal
                        null
                    } else {
                        val drawable = wm.peekDrawable()
                            ?: wm.peekFastDrawable()
                            ?: runCatching { wm.getBuiltInDrawable(1080, 1920, true, 0.5f, 0.5f) }.getOrNull()
                        if (drawable != null && drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0) {
                            val maxDim = 1080
                            val ratio = minOf(
                                1f,
                                maxDim.toFloat() / maxOf(drawable.intrinsicWidth, drawable.intrinsicHeight).toFloat()
                            )
                            val w = (drawable.intrinsicWidth * ratio).roundToInt().coerceAtLeast(1)
                            val h = (drawable.intrinsicHeight * ratio).roundToInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val canvas = AndroidCanvas(bmp)
                            drawable.setBounds(0, 0, w, h)
                            drawable.draw(canvas)
                            bmp.asImageBitmap()
                        } else {
                            null
                        }
                    }
                } catch (_: SecurityException) {
                    null
                } catch (_: Throwable) {
                    null
                }
            }
        }
    }
    return bitmapState
}

@Composable
fun rememberSystemWallpaperPalette(enabled: Boolean): Triple<Color, Color, Color> {
    val context = LocalContext.current
    val paletteState by produceState(
        initialValue = Triple(Color(0xFF1D4E6E), Color(0xFF3E7898), Color(0xFF0E1B28)),
        enabled
    ) {
        if (!enabled) return@produceState
        value = withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    val wm = WallpaperManager.getInstance(context)
                    val wc = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                    if (wc != null) {
                        val c1 = Color(wc.primaryColor.toArgb())
                        val c2 = Color((wc.secondaryColor ?: wc.primaryColor).toArgb())
                        val c3 = Color((wc.tertiaryColor ?: wc.secondaryColor ?: wc.primaryColor).toArgb())
                        Triple(c1, c2, c3)
                    } else {
                        Triple(Color(0xFF1D4E6E), Color(0xFF3E7898), Color(0xFF0E1B28))
                    }
                } else {
                    Triple(Color(0xFF1D4E6E), Color(0xFF3E7898), Color(0xFF0E1B28))
                }
            } catch (_: Throwable) {
                Triple(Color(0xFF1D4E6E), Color(0xFF3E7898), Color(0xFF0E1B28))
            }
        }
    }
    return paletteState
}

internal fun resolveInitialLockDisplayState(
    startInAod: Boolean,
    startScreenOff: Boolean,
    aodEnabled: Boolean
): LockDisplayState = when {
    startScreenOff -> LockDisplayState.SCREEN_OFF
    startInAod && aodEnabled -> LockDisplayState.AOD
    else -> LockDisplayState.LOCK_SCREEN
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun LockScreenAndAodView(
    config: CustomizationConfig,
    startInAod: Boolean = false,
    startScreenOff: Boolean = false,
    animateEntryFromHome: Boolean = false,
    startInEditMode: Boolean = false,
    hasExternalSuperWallpaperBackdrop: Boolean = false,
    onSuperWallpaperMotionChanged: ((wakeProgress: Float, dragFraction: Float, aodVisibility: Float, burnX: Int, burnY: Int) -> Unit)? = null,
    onUpdateConfig: (CustomizationConfig) -> Unit = {},
    onUnlockToHome: (initialProgress: Float) -> Unit,
    onOpenStudio: () -> Unit = {}
) {
    val initialState = resolveInitialLockDisplayState(
        startInAod = startInAod,
        startScreenOff = startScreenOff,
        aodEnabled = config.aodEnabled
    )
    var displayState by remember(startInAod, startScreenOff, animateEntryFromHome) { mutableStateOf(initialState) }
    var isResizingClock by remember { mutableStateOf(false) }
    var isLockEditMode by remember(startInAod, startScreenOff, animateEntryFromHome, startInEditMode) {
        mutableStateOf(startInEditMode && !startInAod && !startScreenOff)
    }
    var showPasswordPrompt by remember { mutableStateOf(false) }

    fun requestNonFingerprintUnlock(initialProgress: Float = 0f) {
        if (config.lockPasswordEnabled && config.lockPasswordHash.isNotBlank()) {
            displayState = LockDisplayState.LOCK_SCREEN
            showPasswordPrompt = true
        } else {
            onUnlockToHome(initialProgress.coerceIn(0f, 0.72f))
        }
    }

    BackHandler(enabled = !isLockEditMode) {
        when {
            showPasswordPrompt -> showPasswordPrompt = false
            isResizingClock -> isResizingClock = false
            displayState == LockDisplayState.LOCK_SCREEN -> {
                displayState = if (config.aodEnabled) LockDisplayState.AOD else LockDisplayState.SCREEN_OFF
            }
            displayState == LockDisplayState.AOD -> displayState = LockDisplayState.SCREEN_OFF
            else -> requestNonFingerprintUnlock(0f)
        }
    }

    val context = LocalContext.current
    val hostView = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val appLocale = LocalAppLocale.current
    val appStrings = LocalAppStrings.current

    // Auto-wake from SCREEN_OFF into real-style AOD when configured
    LaunchedEffect(displayState, config.realScreenOffAutoAod, config.aodEnabled, config.transitionSpeedScale) {
        if (displayState == LockDisplayState.SCREEN_OFF && config.realScreenOffAutoAod && config.aodEnabled) {
            delay(config.scaledTransitionMs(460, minMs = 140, maxMs = 1600).toLong())
            if (displayState == LockDisplayState.SCREEN_OFF) {
                displayState = LockDisplayState.AOD
            }
        }
    }

    // Show system status bar on Lock Screen, hide both bars on AOD / Screen-Off
    LaunchedEffect(displayState) {
        val window = context.findHostActivity()?.window ?: return@LaunchedEffect
        try {
            val controller = WindowCompat.getInsetsController(window, hostView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            when (displayState) {
                LockDisplayState.LOCK_SCREEN -> {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                    controller.hide(WindowInsetsCompat.Type.navigationBars())
                    controller.isAppearanceLightStatusBars = false
                }
                LockDisplayState.AOD, LockDisplayState.SCREEN_OFF -> {
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
            }

            val lp = window.attributes
            lp.screenBrightness = when (displayState) {
                LockDisplayState.SCREEN_OFF, LockDisplayState.AOD -> 0.01f
                LockDisplayState.LOCK_SCREEN -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
            window.attributes = lp
        } catch (_: Throwable) {
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            val window = context.findHostActivity()?.window ?: return@onDispose
            try {
                val controller = WindowCompat.getInsetsController(window, hostView)
                controller.show(WindowInsetsCompat.Type.systemBars())
                val lp = window.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = lp
            } catch (_: Throwable) {
            }
        }
    }

    var flashlightOn by remember { mutableStateOf(false) }
    val dragOffsetYAnim = remember { Animatable(0f) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryPct by remember { mutableIntStateOf(readBatteryPercent(context)) }
    var isCharging by remember { mutableStateOf(readBatteryCharging(context)) }
    val nextAlarmText = remember(nowMillis, appLocale) { readNextAlarmLabel(context, appLocale) }

    // Precision 1-second ticker while Lock Screen is actively visible (keeps runtime timezone shifts tight without waking AOD)
    LaunchedEffect(displayState) {
        if (displayState == LockDisplayState.LOCK_SCREEN) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    // Burn-in pixel shift in AOD mode (stored in non-delegated state so shifts don't recompose the lock tree)
    val burnShiftXState = remember { mutableIntStateOf(0) }
    val burnShiftYState = remember { mutableIntStateOf(0) }
    LaunchedEffect(displayState, config.aodShiftBurnIn) {
        if (displayState == LockDisplayState.AOD && config.aodShiftBurnIn) {
            var step = 0
            while (true) {
                delay(45_000L)
                step = (step + 1) % 4
                burnShiftXState.intValue = when (step) { 1 -> 6; 3 -> -6; else -> 0 }
                burnShiftYState.intValue = when (step) { 1 -> 4; 2 -> -4; else -> 0 }
            }
        } else {
            burnShiftXState.intValue = 0
            burnShiftYState.intValue = 0
        }
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                nowMillis = System.currentTimeMillis()
                batteryPct = readBatteryPercent(context)
                isCharging = readBatteryCharging(context)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        context.registerReceiver(receiver, filter)
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Throwable) {
            }
            if (flashlightOn) {
                toggleTorch(context, false)
            }
        }
    }

    // Huawei-style continuous shrink/expand transition progress:
    // wakeProgress: 0f = AOD / SCREEN_OFF (wallpaper shrunk into portal above AOD clock), 1f = LOCK_SCREEN (full-screen wallpaper)
    // aodVisibility: 0f = SCREEN_OFF (pure black), 1f = AOD or LOCK_SCREEN
    val shrinkEasing = remember { CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f) }
    val baseWakeDurationMs = when {
        config.superWallpaper.isProceduralPlanet && config.lockCustomPhotoUri.isBlank() -> 540
        config.aodWallpaperShrink && config.aodEnabled -> 420
        else -> 240
    }
    val wakeDurationMs = config.scaledTransitionMs(baseWakeDurationMs, minMs = 100, maxMs = 2200)
    val aodVisDurationMs = config.scaledTransitionMs(190, minMs = 70, maxMs = 800)
    val wakeProgressState: State<Float> = animateFloatAsState(
        targetValue = if (displayState == LockDisplayState.LOCK_SCREEN) 1f else 0f,
        animationSpec = tween(
            durationMillis = wakeDurationMs,
            easing = shrinkEasing
        ),
        label = "aodToLockWakeProgress"
    )
    val aodVisibilityState: State<Float> = animateFloatAsState(
        targetValue = if (displayState == LockDisplayState.SCREEN_OFF) 0f else 1f,
        animationSpec = tween(durationMillis = aodVisDurationMs, easing = FastOutSlowInEasing),
        label = "screenOffToAodVisibility"
    )

    val isTransparentSysWallpaper = config.transparentSystemWallpaper
    val hasCustomPhoto = !isTransparentSysWallpaper && config.lockCustomPhotoUri.isNotBlank()
    val isSuperWallpaper = !isTransparentSysWallpaper && !hasCustomPhoto && config.superWallpaper != SuperWallpaperPreset.NONE
    val customPhoto = if (isTransparentSysWallpaper) null else rememberDecodedPhotoBitmap(config.lockCustomPhotoUri)
    val systemWallpaperBitmap = rememberSystemWallpaperBitmap(
        enabled = !isTransparentSysWallpaper && config.lockUseSystemWallpaper
    )
    val bundledLockWallpaperBitmap = if (isTransparentSysWallpaper) null else rememberDrawableWallpaperBitmap(R.drawable.img_mountain_lock)
    val systemPalette = rememberSystemWallpaperPalette(
        enabled = !isTransparentSysWallpaper && config.lockUseSystemWallpaper
    )
    val activeWallpaperBitmap = if (isTransparentSysWallpaper) {
        null
    } else {
        customPhoto
            ?: (if (config.lockUseSystemWallpaper) systemWallpaperBitmap else null)
            ?: bundledLockWallpaperBitmap
    }

    val containerSizeState = remember { mutableStateOf(IntSize.Zero) }
    LaunchedEffect(onSuperWallpaperMotionChanged) {
        if (onSuperWallpaperMotionChanged == null) return@LaunchedEffect
        snapshotFlow {
            val cs = containerSizeState.value
            val thresholdPx = maxOf(cs.height * 0.28f, with(density) { 180.dp.toPx() }).coerceAtLeast(180f)
            val dragFrac = ((-dragOffsetYAnim.value) / thresholdPx).coerceIn(0f, 1f)
            MotionSnapshot(
                wake = wakeProgressState.value,
                dragFraction = dragFrac,
                aodVisibility = aodVisibilityState.value,
                burnX = burnShiftXState.intValue,
                burnY = burnShiftYState.intValue
            )
        }.collect { s ->
            onSuperWallpaperMotionChanged(s.wake, s.dragFraction, s.aodVisibility, s.burnX, s.burnY)
        }
    }

    val fpAsset = rememberFingerprintAsset(config.fingerprintCustomImagePath)
    val fingerprintBitmap = fpAsset.bitmap

    // Water droplet optical refraction & fingerprint press state
    var sensorCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var touchCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var isPressingFingerprint by remember { mutableStateOf(false) }
    var unlockTriggered by remember { mutableStateOf(false) }
    val dropletProgress = remember { Animatable(0f) }
    val waveRadius = remember { Animatable(0f) }
    val waveAmp = remember { Animatable(0f) }
    val shaderTimeState = remember { mutableFloatStateOf(0f) }

    val dropletRuntimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                RuntimeShader(WATER_DROPLET_AGSL)
            } catch (_: Throwable) {
                null
            }
        } else {
            null
        }
    }

    val rippleActive by remember {
        derivedStateOf {
            isPressingFingerprint || dropletProgress.value > 0.01f || waveAmp.value > 0.01f
        }
    }

    // Continuous shader clock only while droplet/ripple is active
    LaunchedEffect(rippleActive) {
        if (rippleActive) {
            val startNanos = System.nanoTime()
            while (true) {
                withFrameNanos { frameNanos ->
                    shaderTimeState.floatValue = ((frameNanos - startNanos) / 1_000_000_000f)
                }
            }
        }
    }

    // Gated pulse & scan clocks so SCREEN_OFF and idle LOCK_SCREEN run zero infinite animations
    val fpBreathingAlphaState: State<Float> = if (displayState == LockDisplayState.AOD) {
        rememberInfiniteTransition(label = "fpAodPulse").animateFloat(
            initialValue = 0.62f,
            targetValue = 0.94f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "fpBreathingAlpha"
        )
    } else {
        remember { mutableFloatStateOf(0.85f) }
    }

    val scanBeamActive by remember(config.fingerprintAnimStyle) {
        derivedStateOf {
            config.fingerprintAnimStyle == FingerprintAnimStyle.CYBER_BEAM &&
                (isPressingFingerprint || dropletProgress.value > 0.01f)
        }
    }
    val fpScanPhaseState: State<Float> = if (scanBeamActive) {
        rememberInfiniteTransition(label = "fpScanPulse").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1350, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "fpScanPhase"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val screenShape = RoundedCornerShape(config.screenCornerDp.dp)

    // Root container with rounded screen corners + AGSL optical refraction RenderEffect
    // Note: Keep root background transparent so real system wallpaper shows underneath on LOCK_SCREEN!
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(screenShape)
            .onSizeChanged { containerSizeState.value = it }
            .graphicsLayer {
                val useShaderRefraction = config.fingerprintAnimStyle == FingerprintAnimStyle.WATER_DROPLET ||
                    config.fingerprintAnimStyle == FingerprintAnimStyle.AURORA_WAVE ||
                    config.fingerprintAnimStyle == FingerprintAnimStyle.WHITE_WAVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    dropletRuntimeShader != null &&
                    rippleActive &&
                    useShaderRefraction &&
                    size.width > 1f &&
                    size.height > 1f
                ) {
                    val center = if (touchCenterInRoot != Offset.Zero) touchCenterInRoot else sensorCenterInRoot
                    try {
                        dropletRuntimeShader.setFloatUniform("iResolution", size.width, size.height)
                        dropletRuntimeShader.setFloatUniform("iCenter", center.x, center.y)
                        dropletRuntimeShader.setFloatUniform("iTime", shaderTimeState.floatValue)
                        dropletRuntimeShader.setFloatUniform("iProgress", dropletProgress.value)
                        dropletRuntimeShader.setFloatUniform("iWaveRadius", waveRadius.value)
                        dropletRuntimeShader.setFloatUniform("iWaveAmp", waveAmp.value)
                        renderEffect = RenderEffect
                            .createRuntimeShaderEffect(dropletRuntimeShader, "composable")
                            .asComposeRenderEffect()
                    } catch (_: Throwable) {
                        renderEffect = null
                    }
                } else {
                    renderEffect = null
                }
            }
            .pointerInput(displayState, config.aodEnabled, isResizingClock, isLockEditMode, showPasswordPrompt, config.lockPasswordEnabled, config.lockPasswordHash) {
                if (!isLockEditMode) {
                    detectTapGestures(
                        onTap = {
                            if (showPasswordPrompt) return@detectTapGestures
                            if (isResizingClock) {
                                isResizingClock = false
                            } else {
                                displayState = when (displayState) {
                                    LockDisplayState.SCREEN_OFF ->
                                        if (config.aodEnabled) LockDisplayState.AOD else LockDisplayState.LOCK_SCREEN
                                    LockDisplayState.AOD -> LockDisplayState.LOCK_SCREEN
                                    LockDisplayState.LOCK_SCREEN ->
                                        if (config.aodEnabled) LockDisplayState.AOD else LockDisplayState.SCREEN_OFF
                                }
                            }
                        },
                        onDoubleTap = {
                            if (!showPasswordPrompt && displayState == LockDisplayState.AOD) {
                                requestNonFingerprintUnlock(0f)
                            }
                        },
                        onLongPress = {
                            if (!showPasswordPrompt && displayState == LockDisplayState.LOCK_SCREEN) {
                                hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                isLockEditMode = true
                            }
                        }
                    )
                }
            }
            .pointerInput(displayState, showPasswordPrompt, isLockEditMode, config.lockPasswordEnabled, config.lockPasswordHash) {
                if (displayState != LockDisplayState.SCREEN_OFF && !showPasswordPrompt && !isLockEditMode) {
                    val tracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = {
                            tracker.resetTracking()
                            scope.launch { dragOffsetYAnim.stop() }
                        },
                        onDragEnd = {
                            val cs = containerSizeState.value
                            val thresholdPx = maxOf(cs.height * 0.28f, with(density) { 180.dp.toPx() }).coerceAtLeast(180f)
                            val curOffset = dragOffsetYAnim.value
                            val vy = tracker.calculateVelocity().y
                            val frac = ((-curOffset) / thresholdPx).coerceIn(0f, 0.72f)
                            val shouldUnlock = curOffset <= -thresholdPx ||
                                (curOffset <= -thresholdPx * 0.42f && vy < -1250f)
                            if (shouldUnlock) {
                                scope.launch { dragOffsetYAnim.snapTo(0f) }
                                requestNonFingerprintUnlock(frac)
                            } else {
                                scope.launch {
                                    dragOffsetYAnim.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(stiffness = 460f, dampingRatio = 0.85f)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                dragOffsetYAnim.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(stiffness = 460f, dampingRatio = 0.85f)
                                )
                            }
                        },
                        onVerticalDrag = { change, dy ->
                            tracker.addPosition(change.uptimeMillis, change.position)
                            if (dy < 0f || dragOffsetYAnim.value < 0f) {
                                scope.launch {
                                    dragOffsetYAnim.snapTo((dragOffsetYAnim.value + dy).coerceAtMost(0f))
                                }
                            }
                        }
                    )
                }
            }
            .testTag("lock_aod_screen")
    ) {
        // Outer full-screen layout bounds so Wallpaper Shrink Portal & Clock share exact coordinates
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val fullWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val fullHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            val screenCornerPx = with(density) { config.screenCornerDp.dp.toPx() }
            val isShrunkPortalActive = config.aodEnabled && config.aodWallpaperShrink
            val shrinkEnabled = isShrunkPortalActive &&
                !isSuperWallpaper &&
                !hasExternalSuperWallpaperBackdrop

            val portalSizePx = (minOf(fullWidthPx, fullHeightPx) * config.aodPortalSizeFraction.coerceIn(0.26f, 0.54f))
                .coerceIn(with(density) { 126.dp.toPx() }, with(density) { 198.dp.toPx() })
            val portalTopPx = fullHeightPx * 0.17f

            val portalTopCornerPx = when (config.aodWallpaperShape) {
                AodWallpaperShape.CIRCLE -> portalSizePx / 2f
                AodWallpaperShape.SQUIRCLE -> portalSizePx * 0.30f
                AodWallpaperShape.ROUNDED_SQUARE -> with(density) { 26.dp.toPx() }
                AodWallpaperShape.ARCH -> portalSizePx / 2f
            }
            val portalBottomCornerPx = when (config.aodWallpaperShape) {
                AodWallpaperShape.CIRCLE -> portalSizePx / 2f
                AodWallpaperShape.SQUIRCLE -> portalSizePx * 0.30f
                AodWallpaperShape.ROUNDED_SQUARE -> with(density) { 26.dp.toPx() }
                AodWallpaperShape.ARCH -> with(density) { 20.dp.toPx() }
            }

            val isPastHalfWake by remember { derivedStateOf { wakeProgressState.value > 0.5f } }
            val showLockControls by remember { derivedStateOf { wakeProgressState.value > 0.01f } }
            val showShortcuts by remember { derivedStateOf { wakeProgressState.value > 0.05f } }
            val showPortalRim by remember { derivedStateOf { ((1f - wakeProgressState.value) * aodVisibilityState.value) > 0.01f } }
            val showAodScreenOffVeil by remember { derivedStateOf { aodVisibilityState.value < 0.995f } }
            val showFallbackBlackVeil by remember { derivedStateOf { wakeProgressState.value < 0.995f } }

            // Layout + clip modifier driven strictly in Layout/GraphicsLayer phases for zero-recomposition shrink/expand
            val morphingPortalModifier = Modifier
                .layout { measurable, constraints ->
                    val wake = wakeProgressState.value
                    val pCenterX = (fullWidthPx / 2f) + (burnShiftXState.intValue * (1f - wake))
                    val pCenterY = portalTopPx + (portalSizePx / 2f) + (burnShiftYState.intValue * (1f - wake))
                    val curW = lerp(portalSizePx, fullWidthPx, wake).roundToInt().coerceAtLeast(1)
                    val curH = lerp(portalSizePx, fullHeightPx, wake).roundToInt().coerceAtLeast(1)
                    val curCx = lerp(pCenterX, fullWidthPx / 2f, wake)
                    val curCy = lerp(pCenterY, fullHeightPx / 2f, wake)
                    val left = (curCx - curW / 2f).roundToInt()
                    val top = (curCy - curH / 2f).roundToInt()
                    val placeable = measurable.measure(Constraints.fixed(curW, curH))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.placeRelative(left, top)
                    }
                }

            val useLocalBackdrop = !isTransparentSysWallpaper && !hasExternalSuperWallpaperBackdrop
            val (localBackdropState, localBackdropModifier) = rememberRecordedLiquidGlassBackdrop(
                enabled = useLocalBackdrop
            )
            val parentBackdrop = LocalLiquidGlassBackdrop.current
            val resolvedBackdrop = if (useLocalBackdrop) localBackdropState else parentBackdrop

            // 1. Wallpaper layer (skipped when external Super Wallpaper layer drives AOD -> Lock -> Home continuously)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(localBackdropModifier)
                    .graphicsLayer {
                        val dragY = dragOffsetYAnim.value
                        val dragScale = 1f - (dragY / -1400f).coerceIn(0f, 0.10f)
                        scaleX = dragScale
                        scaleY = dragScale
                        translationY = dragY * 0.35f
                    }
            ) {
                if (isTransparentSysWallpaper) {
                    // Transparent lock screen reveals Android's real system/live wallpaper underneath;
                    // fade in an OLED black veil only when dimming into AOD / SCREEN_OFF.
                    if (showFallbackBlackVeil) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = (1f - wakeProgressState.value).coerceIn(0f, 1f) }
                                .background(Color.Black)
                        )
                    }
                } else if (hasExternalSuperWallpaperBackdrop && isSuperWallpaper) {
                    // External Super Wallpaper layer renders pure OLED AOD -> Lock -> Home with zero blur
                } else if (shrinkEnabled) {
                    // Pure black OLED backdrop behind the shrinking in-app wallpaper portal
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                    )
                    if (activeWallpaperBitmap != null) {
                        Box(
                            modifier = morphingPortalModifier.graphicsLayer {
                                val wake = wakeProgressState.value
                                val aodVis = aodVisibilityState.value
                                val topC = lerp(portalTopCornerPx, screenCornerPx, wake)
                                val botC = lerp(portalBottomCornerPx, screenCornerPx, wake)
                                shape = RoundedCornerShape(topStart = topC, topEnd = topC, bottomStart = botC, bottomEnd = botC)
                                clip = true
                                alpha = lerp(0.96f * aodVis, 1.0f, wake)
                            }
                        ) {
                            Image(
                                bitmap = activeWallpaperBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val depthScale = if (config.lockWallpaperDepth) 1.04f else 1.0f
                                        val shrinkZoom = lerp(1.06f, depthScale, wakeProgressState.value)
                                        scaleX = shrinkZoom
                                        scaleY = shrinkZoom
                                    }
                            )
                            if (showLockControls) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = wakeProgressState.value }
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Black.copy(alpha = 0.36f),
                                                    Color.Black.copy(alpha = 0.12f),
                                                    Color.Black.copy(alpha = 0.48f)
                                                )
                                            )
                                        )
                                )
                            }
                        }
                    } else {
                        // Scoped API 33+ or solid fallback: shrink a WallpaperColors/accent scenic gradient & horizon inside portal
                        val (palPrimary, palSecondary, palTertiary) = systemPalette
                        if (showFallbackBlackVeil) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = (1f - wakeProgressState.value).coerceIn(0f, 1f) }
                                    .background(Color.Black)
                            )
                        }
                        Box(
                            modifier = morphingPortalModifier.graphicsLayer {
                                val wake = wakeProgressState.value
                                val aodVis = aodVisibilityState.value
                                val topC = lerp(portalTopCornerPx, screenCornerPx, wake)
                                val botC = lerp(portalBottomCornerPx, screenCornerPx, wake)
                                shape = RoundedCornerShape(topStart = topC, topEnd = topC, bottomStart = botC, bottomEnd = botC)
                                clip = true
                                alpha = lerp(0.95f * aodVis, 1.0f, wake)
                            }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val topCol = if (config.lockUseSystemWallpaper) palPrimary else Color(config.lockWallpaperTintHex)
                                val midCol = if (config.lockUseSystemWallpaper) palSecondary else Color(config.aodAccentColorHex)
                                val lowCol = if (config.lockUseSystemWallpaper) palTertiary else Color(0xFF0E141C)
                                drawRect(
                                    brush = Brush.verticalGradient(listOf(topCol, midCol.copy(alpha = 0.85f), lowCol))
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(midCol.copy(alpha = 0.62f), Color.Transparent),
                                        center = Offset(size.width * 0.35f, size.height * 0.32f),
                                        radius = size.minDimension * 0.65f
                                    ),
                                    radius = size.minDimension * 0.65f,
                                    center = Offset(size.width * 0.35f, size.height * 0.32f)
                                )
                                val ridge = Path().apply {
                                    moveTo(0f, size.height * 0.78f)
                                    lineTo(size.width * 0.28f, size.height * 0.56f)
                                    lineTo(size.width * 0.52f, size.height * 0.68f)
                                    lineTo(size.width * 0.78f, size.height * 0.48f)
                                    lineTo(size.width, size.height * 0.70f)
                                    lineTo(size.width, size.height)
                                    lineTo(0f, size.height)
                                    close()
                                }
                                drawPath(
                                    path = ridge,
                                    brush = Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.42f), Color.Black.copy(alpha = 0.85f))
                                    )
                                )
                            }
                        }
                    }

                    // Delicate glowing/feathered portal rim (and BATTERY_RING arc) drawn strictly in Canvas
                    if (showPortalRim) {
                        val rimColor = Color(config.lockClockColorHex)
                        Canvas(
                            modifier = morphingPortalModifier.graphicsLayer {
                                alpha = ((1f - wakeProgressState.value) * aodVisibilityState.value).coerceIn(0f, 1f)
                            }
                        ) {
                            val wake = wakeProgressState.value
                            val topC = lerp(portalTopCornerPx, screenCornerPx, wake)
                            val botC = lerp(portalBottomCornerPx, screenCornerPx, wake)
                            val borderW = if (config.aodStyle == AodClockStyle.BATTERY_RING) 2.5.dp.toPx() else 1.dp.toPx()
                            val rr = RoundRect(
                                rect = Rect(0f, 0f, size.width, size.height),
                                topLeft = CornerRadius(topC, topC),
                                topRight = CornerRadius(topC, topC),
                                bottomRight = CornerRadius(botC, botC),
                                bottomLeft = CornerRadius(botC, botC)
                            )
                            val rimPath = Path().apply { addRoundRect(rr) }
                            drawPath(
                                path = rimPath,
                                brush = Brush.verticalGradient(
                                    listOf(
                                        rimColor.copy(alpha = 0.42f),
                                        Color.White.copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                ),
                                style = Stroke(width = borderW)
                            )
                            if (config.aodStyle == AodClockStyle.BATTERY_RING) {
                                if (config.aodWallpaperShape == AodWallpaperShape.CIRCLE) {
                                    drawArc(
                                        color = rimColor.copy(alpha = 0.85f),
                                        startAngle = -90f,
                                        sweepAngle = 360f * (batteryPct / 100f),
                                        useCenter = false,
                                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                } else {
                                    val pm = PathMeasure().apply { setPath(rimPath, false) }
                                    val progressPath = Path()
                                    pm.getSegment(0f, pm.length * (batteryPct / 100f), progressPath, true)
                                    drawPath(
                                        path = progressPath,
                                        color = rimColor.copy(alpha = 0.85f),
                                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }
                    }

                    // Pure black overlay when turning screen completely off (SCREEN_OFF)
                    if (showAodScreenOffVeil && activeWallpaperBitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = (1f - aodVisibilityState.value).coerceIn(0f, 1f) }
                                .background(Color.Black)
                        )
                    }
                } else {
                    // Classic non-shrinking AOD fallback when user turns off Wallpaper Shrink
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black))
                    if (activeWallpaperBitmap != null) {
                        Image(
                            bitmap = activeWallpaperBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val wake = wakeProgressState.value
                                    val aodVis = aodVisibilityState.value
                                    val depthScale = if (config.lockWallpaperDepth) 1.04f else 1.0f
                                    scaleX = depthScale
                                    scaleY = depthScale
                                    alpha = if (config.aodStyle == AodClockStyle.PHOTO_DIM) {
                                        lerp(0.24f * aodVis, 1.0f, wake)
                                    } else {
                                        wake * aodVis
                                    }
                                }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = wakeProgressState.value }
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.42f),
                                            Color.Black.copy(alpha = 0.14f),
                                            Color.Black.copy(alpha = 0.54f)
                                        )
                                    )
                                )
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = wakeProgressState.value }
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.58f),
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.36f),
                                            Color(0xFF121518)
                                        )
                                    )
                                )
                        )
                    }
                    if (showFallbackBlackVeil) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val wake = wakeProgressState.value
                                    alpha = if (config.aodStyle == AodClockStyle.PHOTO_DIM &&
                                        activeWallpaperBitmap != null &&
                                        displayState != LockDisplayState.SCREEN_OFF
                                    ) {
                                        (1f - wake) * 0.78f
                                    } else {
                                        1f - wake
                                    }
                                }
                                .background(Color.Black)
                        )
                    }
                }
            }

            if (config.lockWallpaperTintAlpha > 0.01f && displayState != LockDisplayState.SCREEN_OFF) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = wakeProgressState.value }
                        .background(
                            Color(config.lockWallpaperTintHex).copy(
                                alpha = config.lockWallpaperTintAlpha.coerceIn(0f, 0.85f)
                            )
                        )
                )
            }

            // 2. Unified Moving Clock + Telemetry + Action Chrome Layer (Status & Nav bars are hidden)
            CompositionLocalProvider(LocalLiquidGlassBackdrop provides resolvedBackdrop) {
            if (!isLockEditMode) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 22.dp)
                    .graphicsLayer {
                        val dragY = dragOffsetYAnim.value
                        val dragScale = 1f - (dragY / -1400f).coerceIn(0f, 0.10f)
                        val csH = containerSizeState.value.height.toFloat().coerceAtLeast(fullHeightPx)
                        val thresholdPx = maxOf(csH * 0.28f, 180.dp.toPx()).coerceAtLeast(180f)
                        val frac = ((-dragY) / thresholdPx).coerceIn(0f, 1f)
                        scaleX = dragScale
                        scaleY = dragScale
                        translationY = dragY * 0.42f
                        alpha = aodVisibilityState.value *
                            (1f - (frac - 0.18f).coerceAtLeast(0f) * 0.55f).coerceIn(0.35f, 1f)
                    }
            ) {
                val maxHeightPx = with(density) { maxHeight.toPx() }
                val clockHeightPxState = remember { mutableIntStateOf(0) }
                val isLunarClock = config.lockClockStyle == LockClockStyle.LUNAR_MINIMAL

                val lockTopY = with(density) { if (isLunarClock) 46.dp.toPx() else 54.dp.toPx() }
                val aodBelowPortalY = (portalTopPx - with(density) { 22.dp.toPx() }) +
                    portalSizePx +
                    with(density) { 20.dp.toPx() }

                val minFullDimPx = minOf(fullWidthPx, fullHeightPx)
                val padHPx = with(density) { 24.dp.toPx() }
                val padVPx = with(density) { 22.dp.toPx() }
                val moonLeftRoot = fullWidthPx * 0.52f - minFullDimPx * 0.275f
                val moonTopRoot = fullHeightPx * 0.42f - minFullDimPx * 0.275f
                val aodLunarClockX = (moonLeftRoot - padHPx - with(density) { 30.dp.toPx() }).coerceAtLeast(0f)
                val aodLunarClockY = (moonTopRoot - padVPx + minFullDimPx * 0.275f * 0.16f).coerceAtLeast(lockTopY)
                val clearanceBelowPortalPx = with(density) { 172.dp.toPx() }
                val minAvailablePortalPx = with(density) { 96.dp.toPx() }

                fun computeAodClockY(measuredClockH: Int): Float = when {
                    isLunarClock -> aodLunarClockY
                    isSuperWallpaper -> (maxHeightPx * 0.09f).coerceAtLeast(lockTopY)
                    isShrunkPortalActive -> aodBelowPortalY
                    else -> ((maxHeightPx - measuredClockH) * 0.38f).coerceAtLeast(lockTopY)
                }

                val showAodAmbientExtras by remember(isLunarClock) {
                    derivedStateOf {
                        !isLunarClock && ((1f - wakeProgressState.value) * aodVisibilityState.value) > 0.01f
                    }
                }

                // AOD-only Ambient Ring / Monogram Badge (fades out as clock glides to Lock Screen top)
                if (showAodAmbientExtras) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset {
                                val wake = wakeProgressState.value
                                val curY = lerp(computeAodClockY(clockHeightPxState.intValue), lockTopY, wake)
                                IntOffset(
                                    (burnShiftXState.intValue * (1f - wake)).roundToInt(),
                                    (curY + (burnShiftYState.intValue * (1f - wake))).roundToInt()
                                )
                            }
                            .graphicsLayer {
                                alpha = ((1f - wakeProgressState.value) * aodVisibilityState.value).coerceIn(0f, 1f)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when (config.aodStyle) {
                            AodClockStyle.BATTERY_RING -> {
                                if (!shrinkEnabled) {
                                    val ringColor = Color(config.lockClockColorHex)
                                    val ringSize = 186.dp
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(ringSize)
                                            .offset(y = (-24).dp)
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawArc(
                                                color = ringColor.copy(alpha = 0.16f),
                                                startAngle = -90f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                            drawArc(
                                                color = ringColor.copy(alpha = 0.85f),
                                                startAngle = -90f,
                                                sweepAngle = 360f * (batteryPct / 100f),
                                                useCenter = false,
                                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                        }
                                    }
                                }
                            }
                            AodClockStyle.MONOGRAM_BADGE -> {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    modifier = Modifier
                                        .offset(y = if (isShrunkPortalActive) (-28).dp else (-44).dp)
                                        .border(
                                            1.dp,
                                            Color(config.lockClockColorHex).copy(alpha = 0.35f),
                                            RoundedCornerShape(24.dp)
                                        )
                                ) {
                                    Text(
                                        text = config.aodMonogramText.ifBlank { "CRYSTAL" },
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            letterSpacing = 3.sp,
                                            fontFamily = fontFamilyFor(config.lockClockFont)
                                        ),
                                        color = Color(config.lockClockColorHex).copy(alpha = 0.88f),
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp)
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                }

                // Shared Moving Clock + Date + Lock Telemetry Column
                // Glides smoothly from AOD (center / left-of-moon) <-> Lock Screen top on single tap without recomposition
                Column(
                    horizontalAlignment = if (isLunarClock) Alignment.Start else Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .align(if (isLunarClock) Alignment.TopStart else Alignment.TopCenter)
                        .onSizeChanged { clockHeightPxState.intValue = it.height }
                        .graphicsLayer {
                            val wake = wakeProgressState.value
                            val measuredH = clockHeightPxState.intValue
                            val curX = if (isLunarClock) lerp(aodLunarClockX, 0f, wake) else 0f
                            val curY = lerp(computeAodClockY(measuredH), lockTopY, wake)
                            val availableBelowPortal = (maxHeightPx - aodBelowPortalY - clearanceBelowPortalPx)
                                .coerceAtLeast(minAvailablePortalPx)
                            val aodFitScale = when {
                                isLunarClock -> 1f
                                isShrunkPortalActive && measuredH > availableBelowPortal ->
                                    (availableBelowPortal / measuredH.toFloat()).coerceIn(0.46f, 0.92f)
                                isShrunkPortalActive -> 0.88f
                                isSuperWallpaper -> 0.88f
                                else -> 0.92f
                            }
                            val combinedClockScale = lerp(aodFitScale, 1.0f, wake) *
                                (if (isLunarClock) 1f else lerp(0.90f, 1.0f, wake))
                            transformOrigin = if (isLunarClock) TransformOrigin(0f, 0f) else TransformOrigin(0.5f, 0f)
                            translationX = curX + (burnShiftXState.intValue * (1f - wake))
                            translationY = curY + (burnShiftYState.intValue * (1f - wake))
                            scaleX = combinedClockScale
                            scaleY = combinedClockScale
                        }
                ) {
                    Box(
                        contentAlignment = if (isLunarClock) Alignment.TopStart else Alignment.Center,
                        modifier = Modifier.pointerInput(isPastHalfWake) {
                            if (isPastHalfWake) {
                                detectTapGestures(
                                    onLongPress = {
                                        hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        isResizingClock = !isResizingClock
                                    }
                                )
                            }
                        }
                    ) {
                        if (isLunarClock) {
                            LunarLockClockIsolation(
                                config = config,
                                nowMillis = nowMillis,
                                isAmbient = !isPastHalfWake,
                                wakeProgressState = wakeProgressState,
                                batteryPct = batteryPct,
                                isCharging = isCharging
                            )
                        } else {
                            LockClockDisplay(
                                config = config,
                                nowMillis = nowMillis,
                                isAmbient = !isPastHalfWake,
                                scaleMultiplier = 1f,
                                ambientFraction = if (isPastHalfWake) 0f else 1f,
                                batteryPct = batteryPct,
                                isCharging = isCharging
                            )
                        }

                        if (isResizingClock && isPastHalfWake) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .border(
                                        width = 1.5.dp,
                                        color = Color.White.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "${String.format("%.2fx", config.lockClockSizeScale)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                val latestCfg by rememberUpdatedState(config)
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 8.dp, y = 8.dp)
                                        .size(34.dp)
                                        .testTag("lock_clock_drag_handle")
                                        .pointerInput(Unit) {
                                            var sScale = latestCfg.lockClockSizeScale
                                            detectDragGestures(
                                                onDragStart = {
                                                    sScale = latestCfg.lockClockSizeScale
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    sScale = (sScale + (dragAmount.x + dragAmount.y) / 360f).coerceIn(0.65f, 1.60f)
                                                    onUpdateConfig(
                                                        latestCfg.copy(
                                                            lockClockSizeScale = sScale
                                                        )
                                                    )
                                                }
                                            )
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.AspectRatio,
                                            contentDescription = "Drag to resize clock",
                                            tint = Color.Black,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Ambient battery text when in AOD (LUNAR_MINIMAL embeds battery directly under AOD date)
                    if (!isLunarClock && config.lockWidgetsEnabled && !isPastHalfWake) {
                        Text(
                            text = "${if (isCharging) appStrings.chargingPrefix else ""}$batteryPct%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.graphicsLayer {
                                alpha = 0.62f * (1f - wakeProgressState.value * 2f).coerceIn(0f, 1f)
                            }
                        )
                    }

                    // Lock screen telemetry pills, Focus badge, Weather & Activity Ring widget, + personal note
                    if (showLockControls) {
                        Column(
                            horizontalAlignment = if (isLunarClock) Alignment.Start else Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.graphicsLayer { alpha = wakeProgressState.value }
                        ) {
                            if (config.lockFocusLabel.isNotBlank()) {
                                LockTelemetryPill(
                                    icon = Icons.Outlined.Tune,
                                    text = config.lockFocusLabel,
                                    liquidGlass = config.liquidGlass
                                )
                            }

                            if (config.lockWidgetsEnabled) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (config.lockShowWeatherRingWidget) {
                                        LockWeatherActivityWidgetChip(
                                            batteryPct = batteryPct,
                                            accentColor = Color(config.aodAccentColorHex),
                                            liquidGlass = config.liquidGlass
                                        )
                                    }
                                    LockTelemetryPill(
                                        icon = if (isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                                        text = "$batteryPct%",
                                        liquidGlass = config.liquidGlass
                                    )
                                    if (nextAlarmText != null) {
                                        LockTelemetryPill(
                                            icon = Icons.Outlined.Alarm,
                                            text = nextAlarmText,
                                            liquidGlass = config.liquidGlass
                                        )
                                    }
                                }
                            }

                            if (config.lockPersonalNote.isNotBlank()) {
                                LiquidGlassSurface(
                                    liquidGlass = config.liquidGlass,
                                    shape = RoundedCornerShape(16.dp),
                                    baseTintColor = Color(0xFFF6FAFF)
                                ) {
                                    Text(
                                        text = config.lockPersonalNote,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = if (isLunarClock) TextAlign.Start else TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Area: In-display Optical Fingerprint Sensor (visible on AOD & Lock Screen) + Corner Shortcuts
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // In-Display Fingerprint Sensor
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(92.dp)
                            .testTag("lock_fingerprint_sensor")
                            .onGloballyPositioned { coords: LayoutCoordinates ->
                                val pos = coords.positionInRoot()
                                sensorCenterInRoot = Offset(
                                    pos.x + coords.size.width / 2f,
                                    pos.y + coords.size.height / 2f
                                )
                            }
                            .pointerInput(displayState) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    if (displayState == LockDisplayState.SCREEN_OFF) {
                                        displayState = if (config.aodEnabled) LockDisplayState.AOD else LockDisplayState.LOCK_SCREEN
                                    }
                                    isPressingFingerprint = true
                                    unlockTriggered = false
                                    touchCenterInRoot = Offset(
                                        sensorCenterInRoot.x - (size.width / 2f) + down.position.x,
                                        sensorCenterInRoot.y - (size.height / 2f) + down.position.y
                                    )
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)

                                    val cs = containerSizeState.value
                                    val maxDist = hypot(
                                        cs.width.toFloat().coerceAtLeast(1080f),
                                        cs.height.toFloat().coerceAtLeast(1920f)
                                    )

                                    val holdJob = scope.launch {
                                        waveAmp.snapTo(0.85f)
                                        waveRadius.snapTo(40f)
                                        launch {
                                            waveRadius.animateTo(
                                                targetValue = maxDist * 0.55f,
                                                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                                            )
                                        }
                                        dropletProgress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 480, easing = LinearEasing)
                                        )
                                        if (isPressingFingerprint && !unlockTriggered) {
                                            unlockTriggered = true
                                            val confirmCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                                HapticFeedbackConstants.CONFIRM
                                            } else {
                                                HapticFeedbackConstants.LONG_PRESS
                                            }
                                            hostView.performHapticFeedback(confirmCode)
                                            launch {
                                                waveAmp.snapTo(1.15f)
                                                waveRadius.animateTo(
                                                    targetValue = maxDist,
                                                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                                                )
                                                waveAmp.animateTo(0f, tween(200))
                                            }
                                            delay(210)
                                            onUnlockToHome(0f)
                                        }
                                    }

                                    val up = waitForUpOrCancellation()
                                    up?.consume()
                                    isPressingFingerprint = false
                                    if (!unlockTriggered) {
                                        holdJob.cancel()
                                        scope.launch {
                                            launch {
                                                dropletProgress.animateTo(0f, spring(stiffness = 460f, dampingRatio = 0.85f))
                                            }
                                            launch {
                                                waveAmp.animateTo(0f, tween(durationMillis = 320))
                                            }
                                        }
                                    }
                                }
                            }
                    ) {
                        BiometricFingerprintVisual(
                            style = config.fingerprintAnimStyle,
                            iconPreset = config.fingerprintIconPreset,
                            customGlyph = config.fingerprintCustomGlyph,
                            fingerprintBitmap = fingerprintBitmap,
                            originalBitmap = fpAsset.originalBitmap,
                            isCustomPng = fpAsset.isCustomPng,
                            customText = config.fingerprintCustomText,
                            pressProgress = 0f,
                            scanPhase = 0f,
                            wakeProgress = 1f,
                            isAmbient = displayState == LockDisplayState.AOD,
                            breathingAlpha = 0.85f,
                            accentColor = Color(config.aodAccentColorHex),
                            unlockBurstActive = unlockTriggered,
                            pressProgressProvider = { dropletProgress.value },
                            scanPhaseProvider = { fpScanPhaseState.value },
                            breathingAlphaProvider = { fpBreathingAlphaState.value }
                        )
                    }

                    if (config.fingerprintCustomText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = config.fingerprintCustomText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .graphicsLayer {
                                    alpha = lerp(
                                        0.76f * fpBreathingAlphaState.value,
                                        0.94f,
                                        wakeProgressState.value
                                    ) * aodVisibilityState.value
                                }
                                .testTag("lock_fingerprint_custom_text")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Bottom row: Left Corner Shortcut | Hint | Right Corner Shortcut
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.graphicsLayer { alpha = wakeProgressState.value }) {
                            if (showShortcuts) {
                                LockCornerActionButton(
                                    shortcut = config.lockLeftShortcut,
                                    flashlightOn = flashlightOn,
                                    liquidGlass = config.liquidGlass,
                                    buttonSizeDp = config.lockLeftShortcutSizeDp,
                                    testTag = "lock_left_shortcut",
                                    onClick = {
                                        handleCornerShortcut(
                                            context = context,
                                            shortcut = config.lockLeftShortcut,
                                            currentFlashOn = flashlightOn,
                                            onToggleFlash = { flashlightOn = it }
                                        )
                                    }
                                )
                            } else {
                                Spacer(modifier = Modifier.size(config.lockLeftShortcutSizeDp.coerceIn(36f, 76f).dp))
                            }
                        }

                        Text(
                            text = when (displayState) {
                                LockDisplayState.SCREEN_OFF -> ""
                                LockDisplayState.AOD -> appStrings.aodTapHint
                                LockDisplayState.LOCK_SCREEN -> appStrings.lockSwipeHint
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.graphicsLayer {
                                alpha = lerp(0.46f, 0.72f, wakeProgressState.value)
                            }
                        )

                        Box(modifier = Modifier.graphicsLayer { alpha = wakeProgressState.value }) {
                            if (showShortcuts) {
                                LockCornerActionButton(
                                    shortcut = config.lockRightShortcut,
                                    flashlightOn = flashlightOn,
                                    liquidGlass = config.liquidGlass,
                                    buttonSizeDp = config.lockRightShortcutSizeDp,
                                    testTag = "lock_right_shortcut",
                                    onClick = {
                                        handleCornerShortcut(
                                            context = context,
                                            shortcut = config.lockRightShortcut,
                                            currentFlashOn = flashlightOn,
                                            onToggleFlash = { flashlightOn = it }
                                        )
                                    }
                                )
                            } else {
                                Spacer(modifier = Modifier.size(config.lockRightShortcutSizeDp.coerceIn(36f, 76f).dp))
                            }
                        }
                    }
                }
            }
            }

        // 3. Fingerprint Hold / Unlock Fullscreen Animation Overlay
        if (rippleActive && !isLockEditMode) {
            val center = if (touchCenterInRoot != Offset.Zero) touchCenterInRoot else sensorCenterInRoot
            FingerprintRippleEffectOverlay(
                style = config.fingerprintAnimStyle,
                customGlyph = config.fingerprintCustomGlyph,
                accentColor = Color(config.aodAccentColorHex),
                center = center,
                pressProgressProvider = { dropletProgress.value },
                waveRadiusProvider = { waveRadius.value },
                waveAmpProvider = { waveAmp.value },
                scanPhaseProvider = { fpScanPhaseState.value },
                modifier = Modifier.fillMaxSize()
            )
        }

        val lockPhotoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Throwable) {
                }
                val uriStr = uri.toString()
                val decoded = LockCardProfile.decodeProfiles(config.lockProfilesJson)
                val profiles = if (decoded.isEmpty()) LockCardProfile.defaultPresets(config) else decoded
                val activeIndex = profiles.indexOfFirst { it.id == config.activeLockProfileId }.coerceAtLeast(0)
                val updatedProfile = profiles.getOrNull(activeIndex)?.copy(
                    lockCustomPhotoUri = uriStr,
                    lockUseSystemWallpaper = false,
                    superWallpaper = SuperWallpaperPreset.NONE
                )
                val updatedProfiles = if (updatedProfile != null) {
                    profiles.toMutableList().apply { set(activeIndex, updatedProfile) }
                } else profiles

                onUpdateConfig(
                    config.copy(
                        lockCustomPhotoUri = uriStr,
                        lockUseSystemWallpaper = false,
                        superWallpaper = SuperWallpaperPreset.NONE,
                        lockProfilesJson = LockCardProfile.encodeProfiles(updatedProfiles)
                    )
                )
            }
        }

        if (isLockEditMode) {
            LockScreenEditOverlay(
                config = config,
                nowMillis = nowMillis,
                batteryPct = batteryPct,
                isCharging = isCharging,
                nextAlarmText = nextAlarmText,
                activeWallpaperBitmap = activeWallpaperBitmap,
                onUpdateConfig = onUpdateConfig,
                onPickCustomPhoto = {
                    lockPhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onExitEditMode = {
                    displayState = LockDisplayState.LOCK_SCREEN
                    isLockEditMode = false
                }
            )
        }
        } // end CompositionLocalProvider(LocalLiquidGlassBackdrop)

        // Lock Password / PIN prompt (ONLY for swipe-up / double-tap unlock; Fingerprint hold skips this completely!)
        if (showPasswordPrompt) {
            LockPasswordOverlay(
                config = config,
                nowMillis = nowMillis,
                onSuccess = {
                    showPasswordPrompt = false
                    onUnlockToHome(0f)
                },
                onDismiss = {
                    showPasswordPrompt = false
                }
            )
        }
    }
}
}

data class FingerprintAsset(
    val bitmap: ImageBitmap? = null,
    val originalBitmap: ImageBitmap? = null,
    val isCustomPng: Boolean = false
)

@Composable
fun rememberFingerprintAsset(customImagePath: String = ""): FingerprintAsset {
    val context = LocalContext.current
    val asset by produceState(initialValue = FingerprintAsset(), customImagePath, context) {
        value = withContext(Dispatchers.IO) {
            val originalBmp = runCatching {
                BitmapFactory.decodeResource(context.resources, R.drawable.ic_fingerprint_sensor)?.asImageBitmap()
            }.getOrNull()
            val customBmp = if (customImagePath.isNotBlank()) {
                runCatching {
                    val filePath = if (customImagePath.startsWith("file://")) {
                        Uri.parse(customImagePath).path
                    } else {
                        customImagePath
                    }
                    if (!filePath.isNullOrBlank()) {
                        val file = java.io.File(filePath)
                        if (file.exists()) {
                            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                        } else null
                    } else {
                        context.contentResolver.openInputStream(Uri.parse(customImagePath))?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }
                }.getOrNull()
            } else {
                null
            }
            if (customBmp != null) {
                FingerprintAsset(bitmap = customBmp, originalBitmap = originalBmp, isCustomPng = true)
            } else {
                FingerprintAsset(bitmap = originalBmp, originalBitmap = originalBmp, isCustomPng = false)
            }
        }
    }
    return asset
}

@Composable
fun rememberFingerprintAssetBitmap(): ImageBitmap? = rememberFingerprintAsset("").bitmap

private data class MotionSnapshot(
    val wake: Float,
    val dragFraction: Float,
    val aodVisibility: Float,
    val burnX: Int,
    val burnY: Int
)

@Composable
private fun LunarLockClockIsolation(
    config: CustomizationConfig,
    nowMillis: Long,
    isAmbient: Boolean,
    wakeProgressState: State<Float>,
    batteryPct: Int,
    isCharging: Boolean
) {
    LockClockDisplay(
        config = config,
        nowMillis = nowMillis,
        isAmbient = isAmbient,
        scaleMultiplier = 1f,
        ambientFraction = (1f - wakeProgressState.value).coerceIn(0f, 1f),
        batteryPct = batteryPct,
        isCharging = isCharging
    )
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun BiometricFingerprintVisual(
    style: FingerprintAnimStyle,
    fingerprintBitmap: ImageBitmap?,
    originalBitmap: ImageBitmap? = null,
    iconPreset: FingerprintIconPreset = FingerprintIconPreset.ORIGINAL,
    customGlyph: String = "印",
    isCustomPng: Boolean = false,
    customText: String = "",
    pressProgress: Float,
    scanPhase: Float,
    wakeProgress: Float = 1f,
    isAmbient: Boolean = false,
    breathingAlpha: Float = 0.85f,
    accentColor: Color = Color(0xFF56F0FF),
    unlockBurstActive: Boolean = false,
    modifier: Modifier = Modifier,
    pressProgressProvider: (() -> Float)? = null,
    scanPhaseProvider: (() -> Float)? = null,
    breathingAlphaProvider: (() -> Float)? = null
) {
    fun currentPress(): Float = (pressProgressProvider?.invoke() ?: pressProgress).coerceIn(0f, 1f)
    fun currentScale(): Float {
        val pressVal = currentPress()
        return 1f + sin(pressVal * PI).toFloat() * 0.16f + (if (unlockBurstActive) 0.14f else 0f)
    }
    fun currentAlpha(): Float = if (isAmbient) (breathingAlphaProvider?.invoke() ?: breathingAlpha) else 0.96f

    val effectivePreset = when {
        iconPreset == FingerprintIconPreset.CUSTOM_PNG && isCustomPng && fingerprintBitmap != null ->
            FingerprintIconPreset.CUSTOM_PNG
        iconPreset == FingerprintIconPreset.CUSTOM_PNG && !isCustomPng ->
            FingerprintIconPreset.ORIGINAL
        else -> iconPreset
    }
    val resolvedGlyph = customGlyph.trim().ifBlank { "印" }.take(2)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(76.dp)
    ) {
        // Hold-responsive ambient aura behind the sensor icon
        Canvas(
            modifier = Modifier
                .size(76.dp)
                .graphicsLayer {
                    val s = currentScale()
                    scaleX = s
                    scaleY = s
                }
        ) {
            val pressVal = currentPress()
            val phase = scanPhaseProvider?.invoke() ?: scanPhase
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = size.minDimension * 0.44f

            when (style) {
                FingerprintAnimStyle.HALO_GLOWING -> {
                    val idlePulse = 0.25f + 0.15f * sin(phase * 2f * PI).toFloat()
                    val strength = (idlePulse + pressVal * 0.72f).coerceIn(0f, 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.42f * strength),
                                accentColor.copy(alpha = 0.28f * strength),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = baseR * (1.05f + pressVal * 0.25f)
                        ),
                        radius = baseR * (1.05f + pressVal * 0.25f),
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.35f + 0.50f * pressVal),
                        radius = baseR * 0.86f,
                        center = Offset(cx, cy),
                        style = Stroke(width = (1.5f + 1.8f * pressVal).dp.toPx())
                    )
                }
                FingerprintAnimStyle.EVERYTHING_WHITE -> {
                    if (pressVal > 0.02f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.88f * pressVal),
                                    Color.White.copy(alpha = 0.46f * pressVal),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = baseR * (0.95f + pressVal * 0.35f)
                            ),
                            radius = baseR * (0.95f + pressVal * 0.35f),
                            center = Offset(cx, cy)
                        )
                    }
                }
                FingerprintAnimStyle.WHITE_WAVE -> {
                    if (pressVal > 0.02f) {
                        val r1 = baseR * (0.72f + pressVal * 0.38f)
                        drawCircle(
                            color = Color.White.copy(alpha = (0.75f * (1f - pressVal * 0.3f)).coerceIn(0f, 0.85f)),
                            radius = r1,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.4.dp.toPx())
                        )
                    }
                }
                FingerprintAnimStyle.OPTICAL_PULSE -> {
                    if (pressVal > 0.02f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF42FFB8).copy(alpha = 0.48f * pressVal),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = baseR
                            ),
                            radius = baseR,
                            center = Offset(cx, cy)
                        )
                    }
                }
                FingerprintAnimStyle.MINIMAL_HALO -> {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f + 0.48f * pressVal),
                        radius = baseR * 0.82f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
                else -> Unit
            }
        }

        // Foreground Sensor Visual Preset
        when (effectivePreset) {
            FingerprintIconPreset.ORIGINAL -> {
                val bmp = originalBitmap ?: fingerprintBitmap
                if (bmp != null) {
                    val tintCol = when (style) {
                        FingerprintAnimStyle.CYBER_BEAM -> Color(0xFF66EEFF)
                        FingerprintAnimStyle.OPTICAL_PULSE -> Color(0xFF42FFB8)
                        FingerprintAnimStyle.WHITE_WAVE,
                        FingerprintAnimStyle.SCAN_WHITE,
                        FingerprintAnimStyle.EVERYTHING_WHITE,
                        FingerprintAnimStyle.HALO_GLOWING,
                        FingerprintAnimStyle.MINIMAL_HALO -> Color.White
                        FingerprintAnimStyle.AURORA_WAVE -> Color(0xFF9CAEFF)
                        FingerprintAnimStyle.CHINESE_GLYPH -> Color(0xFFFFF4D6)
                        FingerprintAnimStyle.WATER_DROPLET -> Color(0xFF8BE8FF)
                    }
                    val pressVal = currentPress()
                    val fpFilter = if (pressVal > 0.04f) {
                        val alphaMul = if (style == FingerprintAnimStyle.EVERYTHING_WHITE) 0.92f else 0.42f
                        ColorFilter.tint(tintCol.copy(alpha = (alphaMul * pressVal).coerceIn(0f, 0.92f)), BlendMode.SrcAtop)
                    } else null
                    Image(
                        bitmap = bmp,
                        contentDescription = "Fingerprint sensor",
                        contentScale = ContentScale.Fit,
                        colorFilter = fpFilter,
                        modifier = Modifier
                            .size(60.dp)
                            .graphicsLayer {
                                val s = currentScale()
                                scaleX = s
                                scaleY = s
                                alpha = currentAlpha()
                            }
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = "Fingerprint sensor",
                        tint = Color.White,
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                val s = currentScale()
                                scaleX = s
                                scaleY = s
                                alpha = currentAlpha()
                            }
                    )
                }
            }

            FingerprintIconPreset.CUSTOM_PNG -> {
                val bmp = fingerprintBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Custom fingerprint icon",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(58.dp)
                            .graphicsLayer {
                                val s = currentScale()
                                scaleX = s
                                scaleY = s
                                alpha = currentAlpha()
                            }
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = "Fingerprint sensor",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            FingerprintIconPreset.CHINESE_SEAL -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(58.dp)
                        .graphicsLayer {
                            val s = currentScale()
                            scaleX = s
                            scaleY = s
                            alpha = currentAlpha()
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pressVal = currentPress()
                        drawCircle(
                            color = Color.White.copy(alpha = 0.12f + 0.25f * pressVal),
                            radius = size.minDimension * 0.47f
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.72f + 0.24f * pressVal),
                            radius = size.minDimension * 0.47f,
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.34f),
                            radius = size.minDimension * 0.39f,
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                    }
                    Text(
                        text = resolvedGlyph,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(
                                color = Color.White.copy(alpha = 0.65f),
                                offset = Offset.Zero,
                                blurRadius = 10f
                            )
                        ),
                        color = Color.White
                    )
                }
            }

            FingerprintIconPreset.CLASSIC_BIOMETRIC -> {
                Canvas(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            val s = currentScale()
                            scaleX = s
                            scaleY = s
                            alpha = currentAlpha()
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = size.minDimension * 0.46f
                    val strokeW = 2.1.dp.toPx()
                    val pressVal = currentPress()
                    val ridgeColor = if (style == FingerprintAnimStyle.EVERYTHING_WHITE && pressVal > 0.2f) {
                        Color.White
                    } else {
                        Color.White.copy(alpha = 0.92f)
                    }
                    for (i in 1..6) {
                        val f = i / 6f
                        val rw = maxR * f * 0.88f
                        val rh = maxR * f * 1.08f
                        val topLeft = Offset(cx - rw, cy - rh)
                        val ovalSize = Size(rw * 2f, rh * 2f)
                        val startA = -70f + (i * 22f)
                        drawArc(
                            color = ridgeColor,
                            startAngle = startA,
                            sweepAngle = 210f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = ovalSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ridgeColor.copy(alpha = 0.72f),
                            startAngle = startA + 232f,
                            sweepAngle = 95f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = ovalSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            FingerprintIconPreset.CONCENTRIC_SONAR -> {
                Canvas(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            val s = currentScale()
                            scaleX = s
                            scaleY = s
                            alpha = currentAlpha()
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val maxR = size.minDimension * 0.46f
                    listOf(0.96f, 0.70f, 0.44f).forEachIndexed { idx, frac ->
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f - idx * 0.14f),
                            radius = maxR * frac,
                            center = Offset(cx, cy),
                            style = Stroke(width = (1.8f - idx * 0.2f).dp.toPx())
                        )
                    }
                    drawCircle(color = Color.White, radius = maxR * 0.14f, center = Offset(cx, cy))
                }
            }

            FingerprintIconPreset.CRYSTAL_PRISM -> {
                Canvas(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            val s = currentScale()
                            scaleX = s
                            scaleY = s
                            alpha = currentAlpha()
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.44f
                    val outer = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r * 0.78f, cy - r * 0.35f)
                        lineTo(cx + r * 0.78f, cy + r * 0.35f)
                        lineTo(cx, cy + r)
                        lineTo(cx - r * 0.78f, cy + r * 0.35f)
                        lineTo(cx - r * 0.78f, cy - r * 0.35f)
                        close()
                    }
                    drawPath(outer, color = Color.White.copy(alpha = 0.14f))
                    drawPath(outer, color = Color.White.copy(alpha = 0.90f), style = Stroke(width = 2.dp.toPx()))
                    val inner = Path().apply {
                        moveTo(cx, cy - r * 0.52f)
                        lineTo(cx + r * 0.44f, cy)
                        lineTo(cx, cy + r * 0.52f)
                        lineTo(cx - r * 0.44f, cy)
                        close()
                    }
                    drawPath(inner, color = Color.White.copy(alpha = 0.65f), style = Stroke(width = 1.4.dp.toPx()))
                }
            }

            FingerprintIconPreset.CYBER_RETICLE -> {
                Canvas(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            val s = currentScale()
                            scaleX = s
                            scaleY = s
                            alpha = currentAlpha()
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.42f
                    val sw = 2.2.dp.toPx()
                    listOf(25f, 115f, 205f, 295f).forEach { start ->
                        drawArc(
                            color = Color.White,
                            startAngle = start,
                            sweepAngle = 40f,
                            useCenter = false,
                            topLeft = Offset(cx - r, cy - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                    }
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = r * 0.56f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    drawCircle(color = Color.White, radius = r * 0.16f, center = Offset(cx, cy))
                }
            }

            FingerprintIconPreset.PURE_HALO_RING -> {
                Canvas(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            val s = currentScale()
                            scaleX = s
                            scaleY = s
                            alpha = currentAlpha()
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.40f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f),
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.8.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = r * 0.62f,
                        center = Offset(cx, cy)
                    )
                }
            }

            FingerprintIconPreset.STARLIGHT_ORB -> {
                Canvas(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            val s = currentScale()
                            scaleX = s
                            scaleY = s
                            alpha = currentAlpha()
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.44f
                    val star = Path().apply {
                        moveTo(cx, cy - r)
                        quadraticTo(cx, cy, cx + r, cy)
                        quadraticTo(cx, cy, cx, cy + r)
                        quadraticTo(cx, cy, cx - r, cy)
                        quadraticTo(cx, cy, cx, cy - r)
                        close()
                    }
                    drawPath(star, color = Color.White.copy(alpha = 0.92f))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.40f),
                        radius = r * 0.72f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
        }

        // Direct scan shimmer across the fingerprint glyph on press (reads providers strictly in Draw/GraphicsLayer)
        if (style == FingerprintAnimStyle.CYBER_BEAM || style == FingerprintAnimStyle.SCAN_WHITE) {
            val isWhiteScan = style == FingerprintAnimStyle.SCAN_WHITE
            Canvas(
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        val s = currentScale()
                        scaleX = s
                        scaleY = s
                    }
            ) {
                val pressVal = currentPress()
                if (pressVal <= 0.02f) return@Canvas
                val phase = scanPhaseProvider?.invoke() ?: scanPhase
                val beamNorm = (sin(phase * 2f * PI).toFloat() * 0.5f + 0.5f)
                val beamY = lerp(size.height * 0.14f, size.height * 0.86f, beamNorm)
                val beamColors = if (isWhiteScan) {
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.75f), Color.White, Color.White.copy(alpha = 0.75f), Color.Transparent)
                } else {
                    listOf(Color.Transparent, Color(0xFF00F0FF), Color.White, Color(0xFF00F0FF), Color.Transparent)
                }
                drawLine(
                    brush = Brush.horizontalGradient(beamColors),
                    start = Offset(size.width * 0.10f, beamY),
                    end = Offset(size.width * 0.90f, beamY),
                    strokeWidth = (if (isWhiteScan) 3.2f else 2.6f).dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun FingerprintRippleEffectOverlay(
    style: FingerprintAnimStyle,
    customGlyph: String,
    accentColor: Color,
    center: Offset,
    pressProgressProvider: () -> Float,
    waveRadiusProvider: () -> Float,
    waveAmpProvider: () -> Float,
    scanPhaseProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val resolvedGlyph = customGlyph.trim().ifBlank { "印" }.take(2)
    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            if (center == Offset.Zero) return@Canvas
            val press = pressProgressProvider().coerceIn(0f, 1f)
            val radius = waveRadiusProvider().coerceAtLeast(1f)
            val amp = waveAmpProvider().coerceIn(0f, 1.5f)
            val scan = scanPhaseProvider()

            when (style) {
                FingerprintAnimStyle.AURORA_WAVE -> {
                    if (press > 0.01f) {
                        val dropR = lerp(24.dp.toPx(), 82.dp.toPx(), press)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF66F3FF).copy(alpha = 0.28f * press),
                                    Color(0xFFB58BFF).copy(alpha = 0.34f * press),
                                    Color.White.copy(alpha = 0.45f * press),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = dropR
                            ),
                            radius = dropR,
                            center = center,
                            blendMode = BlendMode.Screen
                        )
                    }
                    if (amp > 0.01f && radius > 4f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.72f to Color.Transparent,
                                    0.85f to Color(0xFF00E5FF).copy(alpha = 0.34f * amp),
                                    0.92f to Color(0xFFFF6EC7).copy(alpha = 0.24f * amp),
                                    0.97f to Color.White.copy(alpha = 0.44f * amp),
                                    1.0f to Color.Transparent
                                ),
                                center = center,
                                radius = radius
                            ),
                            radius = radius,
                            center = center,
                            blendMode = BlendMode.Screen
                        )
                        drawCircle(
                            color = Color(0xFF7AF5FF).copy(alpha = 0.28f * amp),
                            radius = (radius * 0.62f).coerceAtLeast(1f),
                            center = center,
                            style = Stroke(width = 3.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                    }
                }

                FingerprintAnimStyle.WHITE_WAVE -> {
                    if (press > 0.01f) {
                        val dropR = lerp(24.dp.toPx(), 96.dp.toPx(), press)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.36f * press),
                                    Color(0xFFEAF4FF).copy(alpha = 0.52f * press),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = dropR
                            ),
                            radius = dropR,
                            center = center,
                            blendMode = BlendMode.Screen
                        )
                    }
                    if (amp > 0.01f && radius > 4f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.74f to Color.Transparent,
                                    0.88f to Color.White.copy(alpha = 0.38f * amp),
                                    0.95f to Color.White.copy(alpha = 0.65f * amp),
                                    1.0f to Color.Transparent
                                ),
                                center = center,
                                radius = radius
                            ),
                            radius = radius,
                            center = center,
                            blendMode = BlendMode.Screen
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.40f * amp),
                            radius = (radius * 0.68f).coerceAtLeast(1f),
                            center = center,
                            style = Stroke(width = 2.6.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.24f * amp),
                            radius = (radius * 0.42f).coerceAtLeast(1f),
                            center = center,
                            style = Stroke(width = 1.6.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                    }
                }

                FingerprintAnimStyle.SCAN_WHITE -> {
                    if (press > 0.01f) {
                        val sweepR = lerp(34.dp.toPx(), 130.dp.toPx(), press)
                        val beamNorm = (sin(scan * 2f * PI).toFloat() * 0.5f + 0.5f)
                        val beamY = center.y + lerp(-sweepR * 0.7f, sweepR * 0.7f, beamNorm)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.42f * press),
                            radius = sweepR * 0.55f,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.White, Color.White, Color.Transparent),
                                startX = center.x - sweepR,
                                endX = center.x + sweepR
                            ),
                            start = Offset(center.x - sweepR, beamY),
                            end = Offset(center.x + sweepR, beamY),
                            strokeWidth = 3.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    if (amp > 0.01f && radius > 4f) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.55f * amp),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                    }
                }

                FingerprintAnimStyle.EVERYTHING_WHITE -> {
                    val washR = maxOf(lerp(44.dp.toPx(), size.maxDimension * 0.42f, press), radius * 0.92f)
                    val washAlpha = (press * 0.62f + amp * 0.34f).coerceIn(0f, 0.92f)
                    if (washAlpha > 0.01f && washR > 2f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.White.copy(alpha = washAlpha),
                                    0.45f to Color.White.copy(alpha = washAlpha * 0.78f),
                                    0.82f to Color.White.copy(alpha = washAlpha * 0.28f),
                                    1.0f to Color.Transparent
                                ),
                                center = center,
                                radius = washR
                            ),
                            radius = washR,
                            center = center,
                            blendMode = BlendMode.Screen
                        )
                    }
                }

                FingerprintAnimStyle.CHINESE_GLYPH -> {
                    val haloR = lerp(42.dp.toPx(), 112.dp.toPx(), press)
                    if (press > 0.01f || amp > 0.01f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFF7DE).copy(alpha = 0.45f * press),
                                    Color.White.copy(alpha = 0.24f * press),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = haloR
                            ),
                            radius = haloR,
                            center = center,
                            blendMode = BlendMode.Screen
                        )
                        val ringR = maxOf(haloR * 0.85f, radius * 0.48f)
                        drawCircle(
                            color = Color(0xFFFFF2CC).copy(alpha = (0.55f * press + 0.35f * amp).coerceIn(0f, 0.85f)),
                            radius = ringR,
                            center = center,
                            style = Stroke(width = 2.2.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                    }
                }

                FingerprintAnimStyle.HALO_GLOWING -> {
                    val glowR = lerp(52.dp.toPx(), 168.dp.toPx(), press)
                    val glowAlpha = (0.58f * press + 0.32f * amp).coerceIn(0f, 0.88f)
                    if (glowAlpha > 0.01f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = glowAlpha),
                                    accentColor.copy(alpha = glowAlpha * 0.62f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = glowR
                            ),
                            radius = glowR,
                            center = center,
                            blendMode = BlendMode.Screen
                        )
                        if (amp > 0.01f && radius > 4f) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.38f * amp),
                                radius = radius * 0.72f,
                                center = center,
                                style = Stroke(width = 2.4.dp.toPx()),
                                blendMode = BlendMode.Screen
                            )
                        }
                    }
                }

                FingerprintAnimStyle.CYBER_BEAM -> {
                    if (amp > 0.01f && radius > 4f) {
                        drawCircle(
                            color = Color(0xFF00F0FF).copy(alpha = 0.48f * amp),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f * amp),
                            radius = (radius * 0.65f).coerceAtLeast(1f),
                            center = center,
                            style = Stroke(width = 1.6.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                    }
                }

                FingerprintAnimStyle.OPTICAL_PULSE -> {
                    if (press > 0.01f) {
                        val pulseR = lerp(28.dp.toPx(), 96.dp.toPx(), press)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF42FFB8).copy(alpha = 0.50f * press),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = pulseR
                            ),
                            radius = pulseR,
                            center = center,
                            blendMode = BlendMode.Screen
                        )
                    }
                    if (amp > 0.01f && radius > 4f) {
                        drawCircle(
                            color = Color(0xFF42FFB8).copy(alpha = 0.45f * amp),
                            radius = radius * 0.8f,
                            center = center,
                            style = Stroke(width = 3.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                    }
                }

                FingerprintAnimStyle.MINIMAL_HALO -> {
                    if (amp > 0.01f && radius > 4f) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.30f * amp),
                            radius = radius * 0.55f,
                            center = center,
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                    }
                }

                FingerprintAnimStyle.WATER_DROPLET -> {
                    if (press > 0.01f) {
                        val dropR = lerp(24.dp.toPx(), 78.dp.toPx(), press)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFFA6EEFF).copy(alpha = 0.28f * press),
                                    Color.White.copy(alpha = 0.44f * press),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = dropR
                            ),
                            radius = dropR,
                            center = center,
                            blendMode = BlendMode.Screen
                        )
                    }
                    if (amp > 0.01f && radius > 4f) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.40f * amp),
                            radius = radius * 0.72f,
                            center = center,
                            style = Stroke(width = 2.4.dp.toPx()),
                            blendMode = BlendMode.Screen
                        )
                    }
                }
            }
        }

        if (style == FingerprintAnimStyle.CHINESE_GLYPH && center != Offset.Zero) {
            val density = LocalDensity.current
            val glyphBoxSizePx = with(density) { 120.dp.toPx() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset {
                        val p = pressProgressProvider().coerceIn(0f, 1f)
                        IntOffset(
                            (center.x - glyphBoxSizePx / 2f).roundToInt(),
                            (center.y - glyphBoxSizePx / 2f - with(density) { (78f * p).dp.toPx() }).roundToInt()
                        )
                    }
                    .size(120.dp)
                    .graphicsLayer {
                        val p = pressProgressProvider().coerceIn(0f, 1f)
                        val amp = waveAmpProvider().coerceIn(0f, 1.5f)
                        val s = 0.75f + p * 0.65f + amp * 0.12f
                        scaleX = s
                        scaleY = s
                        alpha = (p * 1.15f).coerceIn(0f, 1f)
                    }
            ) {
                Text(
                    text = resolvedGlyph,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(
                            color = Color(0xFFFFE7A3).copy(alpha = 0.90f),
                            offset = Offset.Zero,
                            blurRadius = 26f
                        )
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun LockPasswordOverlay(
    config: CustomizationConfig,
    nowMillis: Long,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val hostView = LocalView.current
    val scope = rememberCoroutineScope()
    var entered by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    fun triggerError() {
        isError = true
        entered = ""
        hostView.performHapticFeedback(HapticFeedbackConstants.REJECT)
        scope.launch {
            listOf(-22f, 22f, -14f, 14f, -6f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(durationMillis = 48))
            }
        }
    }

    fun submitInput(candidate: String) {
        if (LockPasswordCodec.verifyPassword(candidate, config.lockPasswordHash)) {
            onSuccess()
        } else {
            triggerError()
        }
    }

    val appLocale = LocalAppLocale.current
    val timeLabel = remember(nowMillis, appLocale) {
        SimpleDateFormat("HH:mm", appLocale).format(Date(nowMillis))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .pointerInput(Unit) {
                detectTapGestures { /* absorb taps */ }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("lock_password_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White.copy(alpha = 0.72f)
            )
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = if (isError) Color(0xFFFF8A80) else Color.White,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = when {
                    isError -> if (config.lockPasswordIsNumeric) "Wrong PIN — try again" else "Wrong password — try again"
                    config.lockPasswordIsNumeric -> "Enter PIN"
                    else -> "Enter Password"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isError) Color(0xFFFF8A80) else Color.White
            )

            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.10f),
                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = null,
                        tint = Color(config.aodAccentColorHex),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Fingerprint unlocks without PIN",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }

            if (config.lockPasswordIsNumeric) {
                val dotCount = config.lockPasswordLength.coerceIn(4, 8)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    repeat(dotCount) { idx ->
                        val filled = idx < entered.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) Color.White else Color.Transparent
                                )
                                .border(
                                    1.5.dp,
                                    if (isError) Color(0xFFFF8A80) else Color.White.copy(alpha = 0.72f),
                                    CircleShape
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val dialRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CANCEL", "0", "DEL")
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    dialRows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "CANCEL" -> {
                                        Surface(
                                            onClick = onDismiss,
                                            shape = CircleShape,
                                            color = Color.Transparent,
                                            modifier = Modifier
                                                .size(66.dp)
                                                .testTag("pin_key_cancel")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "Back",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    }
                                    "DEL" -> {
                                        Surface(
                                            onClick = {
                                                if (entered.isNotEmpty()) {
                                                    entered = entered.dropLast(1)
                                                    isError = false
                                                }
                                            },
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.08f),
                                            modifier = Modifier
                                                .size(66.dp)
                                                .testTag("pin_key_backspace")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                                    contentDescription = "Backspace",
                                                    tint = Color.White
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        Surface(
                                            onClick = {
                                                hostView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                isError = false
                                                val next = entered + key
                                                entered = next
                                                if (next.length >= dotCount) {
                                                    submitInput(next)
                                                }
                                            },
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.14f),
                                            modifier = Modifier
                                                .size(66.dp)
                                                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                                .testTag("pin_key_$key")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = key,
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = entered,
                    onValueChange = {
                        entered = it
                        isError = false
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    placeholder = { Text("Password", color = Color.White.copy(alpha = 0.55f)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitInput(entered) }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(config.aodAccentColorHex),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
                        cursorColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lock_password_field")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Back", color = Color.White)
                    }
                    Button(
                        onClick = { submitInput(entered) },
                        enabled = entered.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("password_submit_button")
                    ) {
                        Text("Unlock")
                    }
                }
            }
        }
    }
}

private data class LockClockTimeData(
    val hourText: String,
    val minText: String,
    val dateText: String,
    val shortDayUpper: String,
    val dotDateText: String,
    val fullDayText: String,
    val slashDateText: String,
    val zoneLabel: String,
    val analogHours: Int,
    val analogMinutes: Int
)

private fun resolveLockClockTimeData(
    nowMillis: Long,
    zoneIdRaw: String,
    is24Hour: Boolean,
    datePattern: String,
    locale: Locale = Locale.getDefault()
): LockClockTimeData {
    val hourPattern = if (is24Hour) "HH" else "hh"
    val trimmedZone = zoneIdRaw.trim()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val zoneId: ZoneId = if (trimmedZone.isNotEmpty()) {
            try {
                ZoneId.of(trimmedZone)
            } catch (_: Throwable) {
                ZoneId.systemDefault()
            }
        } else {
            ZoneId.systemDefault()
        }
        val zdt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zoneId)
        val label = if (trimmedZone.isNotEmpty()) trimmedZone else zoneId.id
        return LockClockTimeData(
            hourText = zdt.format(DateTimeFormatter.ofPattern(hourPattern, locale)),
            minText = zdt.format(DateTimeFormatter.ofPattern("mm", locale)),
            dateText = zdt.format(DateTimeFormatter.ofPattern(datePattern, locale)),
            shortDayUpper = zdt.format(DateTimeFormatter.ofPattern("EEE", locale)).uppercase(locale),
            dotDateText = zdt.format(DateTimeFormatter.ofPattern("dd.MM", locale)),
            fullDayText = zdt.format(DateTimeFormatter.ofPattern("EEEE", locale)),
            slashDateText = zdt.format(DateTimeFormatter.ofPattern("M/d", locale)),
            zoneLabel = label,
            analogHours = zdt.hour % 12,
            analogMinutes = zdt.minute
        )
    } else {
        val tz: TimeZone = if (trimmedZone.isNotEmpty()) TimeZone.getTimeZone(trimmedZone) else TimeZone.getDefault()
        fun fmt(pattern: String): String =
            SimpleDateFormat(pattern, locale).apply { timeZone = tz }.format(Date(nowMillis))
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        return LockClockTimeData(
            hourText = fmt(hourPattern),
            minText = fmt("mm"),
            dateText = fmt(datePattern),
            shortDayUpper = fmt("EEE").uppercase(locale),
            dotDateText = fmt("dd.MM"),
            fullDayText = fmt("EEEE"),
            slashDateText = fmt("M/d"),
            zoneLabel = if (trimmedZone.isNotEmpty()) trimmedZone else tz.id,
            analogHours = cal.get(Calendar.HOUR),
            analogMinutes = cal.get(Calendar.MINUTE)
        )
    }
}

@Composable
fun LockClockDisplay(
    config: CustomizationConfig,
    nowMillis: Long,
    isAmbient: Boolean,
    scaleMultiplier: Float = 1f,
    ambientFraction: Float = if (isAmbient) 1f else 0f,
    batteryPct: Int = 85,
    isCharging: Boolean = false,
    showDate: Boolean = true
) {
    val context = LocalContext.current
    val is24Hour = DateFormat.is24HourFormat(context)
    val fontFamily = fontFamilyFor(config.lockClockFont)
    val effectiveOpacity = (config.lockClockOpacity.coerceIn(0.15f, 1.0f)) *
        (if (isAmbient) 0.86f else 1.0f)
    val rawTint = Color(config.lockClockColorHex)
    val baseColor = rawTint.copy(alpha = effectiveOpacity)
    val s = config.lockClockSizeScale * scaleMultiplier
    val wScale = config.lockClockWidthScale.coerceIn(0.55f, 1.65f)
    val hScale = config.lockClockHeightScale.coerceIn(0.70f, 2.50f)
    val customWeight = FontWeight(config.lockClockWeight.coerceIn(100, 900))
    val blurDp = config.lockClockBlurDp.coerceIn(0f, 20f)

    val appLocale = LocalAppLocale.current
    val timeData = remember(
        nowMillis,
        config.lockClockTimeZoneId,
        is24Hour,
        config.lockDateFormat,
        appLocale
    ) {
        resolveLockClockTimeData(
            nowMillis = nowMillis,
            zoneIdRaw = config.lockClockTimeZoneId,
            is24Hour = is24Hour,
            datePattern = config.lockDateFormat.pattern,
            locale = appLocale
        )
    }
    val hourText = timeData.hourText
    val minText = timeData.minText
    val fullTimeText = "$hourText:$minText"
    val dateText = timeData.dateText
    val shortDayUpper = timeData.shortDayUpper
    val dotDateText = timeData.dotDateText
    val fullDayText = timeData.fullDayText
    val slashDateText = timeData.slashDateText
    val showZoneLine = config.lockShowTimeZoneLabel || config.lockClockTimeZoneId.isNotBlank()

    val blurModifier = if (blurDp > 0.25f) {
        Modifier.blur(radius = (blurDp * scaleMultiplier).dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
    } else {
        Modifier
    }

    // Scales layout bounds + visual geometry proportionally so tall/wide clocks (up to 2.5x) never overlap date or timezone labels
    val stretchLayoutModifier = Modifier
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
            val scaledW = (placeable.width * wScale).roundToInt().coerceAtLeast(1)
            val scaledH = (placeable.height * hScale).roundToInt().coerceAtLeast(1)
            layout(scaledW, scaledH) {
                val dx = (scaledW - placeable.width) / 2
                val dy = (scaledH - placeable.height) / 2
                placeable.placeRelativeWithLayer(dx, dy) {
                    scaleX = wScale
                    scaleY = hScale
                    transformOrigin = TransformOrigin.Center
                }
            }
        }

    val activeStretchModifier = if (
        kotlin.math.abs(wScale - 1f) > 0.01f || kotlin.math.abs(hScale - 1f) > 0.01f
    ) {
        stretchLayoutModifier
    } else {
        Modifier
    }

    if (config.lockClockStyle == LockClockStyle.LUNAR_MINIMAL) {
        val amb = ambientFraction.coerceIn(0f, 1f)
        val lockVis = (1f - amb * 1.45f).coerceIn(0f, 1f)
        val aodVis = ((amb - 0.35f) / 0.65f).coerceIn(0f, 1f)
        val timeFontSp = lerp(68f, 43f, amb) * s
        val lunarShadow = Shadow(
            color = Color.Black.copy(alpha = lerp(0.28f, 0.78f, amb)),
            offset = Offset(0f, 2f),
            blurRadius = lerp(4f, 8f, amb)
        )
        val thinWeight = FontWeight(config.lockClockWeight.coerceIn(100, 400))

        Column(
            horizontalAlignment = Alignment.Start,
            modifier = activeStretchModifier
        ) {
            Text(
                text = fullTimeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = fontFamily,
                    fontSize = timeFontSp.sp,
                    lineHeight = (timeFontSp * 1.02f).sp,
                    letterSpacing = (-1.5f * s).sp,
                    fontWeight = thinWeight,
                    shadow = lunarShadow,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = rawTint.copy(alpha = (effectiveOpacity * lerp(0.96f, 0.80f, amb)).coerceIn(0.15f, 1f)),
                modifier = blurModifier
            )

            Box(contentAlignment = Alignment.TopStart) {
                if (lockVis > 0.01f) {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier.graphicsLayer { alpha = lockVis }
                    ) {
                        Text(
                            text = shortDayUpper,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = fontFamily,
                                fontSize = (40f * s).sp,
                                lineHeight = (44f * s).sp,
                                fontWeight = thinWeight,
                                shadow = lunarShadow,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = rawTint.copy(alpha = (effectiveOpacity * 0.88f).coerceIn(0.15f, 1f))
                        )
                        Text(
                            text = dotDateText,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = fontFamily,
                                fontSize = (40f * s).sp,
                                lineHeight = (44f * s).sp,
                                fontWeight = thinWeight,
                                shadow = lunarShadow,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = rawTint.copy(alpha = (effectiveOpacity * 0.88f).coerceIn(0.15f, 1f))
                        )
                    }
                }

                if (aodVis > 0.01f) {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy((2f * s).dp),
                        modifier = Modifier
                            .padding(start = (24f * s).dp, top = (2f * s).dp)
                            .graphicsLayer { alpha = aodVis }
                    ) {
                        Text(
                            text = fullDayText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = fontFamily,
                                fontSize = (13.5f * s).sp,
                                lineHeight = (16f * s).sp,
                                fontWeight = FontWeight.Normal,
                                shadow = lunarShadow,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = rawTint.copy(alpha = 0.78f)
                        )
                        Text(
                            text = slashDateText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = fontFamily,
                                fontSize = (13.5f * s).sp,
                                lineHeight = (16f * s).sp,
                                fontWeight = FontWeight.Normal,
                                shadow = lunarShadow,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = rawTint.copy(alpha = 0.78f)
                        )
                        if (config.lockWidgetsEnabled) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((3f * s).dp),
                                modifier = Modifier.padding(top = (2f * s).dp)
                            ) {
                                Icon(
                                    imageVector = if (isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                                    contentDescription = null,
                                    tint = rawTint.copy(alpha = 0.72f),
                                    modifier = Modifier.size((13f * s).dp)
                                )
                                Text(
                                    text = "$batteryPct%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = fontFamily,
                                        fontSize = (12f * s).sp,
                                        shadow = lunarShadow,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = rawTint.copy(alpha = 0.72f)
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (showDate && (config.lockClockStyle == LockClockStyle.TALL_GLASS || config.lockClockStyle == LockClockStyle.IOS_LONG)) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = fontFamily,
                    fontSize = (17f * s).sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.28f),
                        offset = Offset(0f, 2f),
                        blurRadius = 6f
                    )
                ),
                color = rawTint.copy(alpha = (effectiveOpacity + 0.14f).coerceIn(0.45f, 0.96f))
            )
            Spacer(modifier = Modifier.height((6f * s).dp))
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = activeStretchModifier
        ) {
            when (config.lockClockStyle) {
                LockClockStyle.LUNAR_MINIMAL -> Unit
                LockClockStyle.IOS_LONG -> {
                    val longStyle = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = fontFamily,
                        fontSize = (120f * s).sp,
                        lineHeight = (120f * s).sp,
                        letterSpacing = (-2.5f * s).sp,
                        fontWeight = customWeight,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = if (isAmbient) 0.60f else 0.30f),
                            offset = Offset(0f, 3f),
                            blurRadius = 10f
                        ),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                    Text(
                        text = fullTimeText,
                        style = longStyle,
                        color = baseColor,
                        maxLines = 1,
                        modifier = blurModifier
                    )
                }
                LockClockStyle.STENCIL_POSTER -> {
                    val stencilStyle = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = fontFamily,
                        fontSize = (92f * s).sp,
                        lineHeight = (94f * s).sp,
                        letterSpacing = (-3f * s).sp,
                        fontWeight = customWeight,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = fullTimeText,
                            style = stencilStyle.copy(
                                drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = (2.2f * s).coerceAtLeast(1f)
                                )
                            ),
                            color = baseColor,
                            modifier = blurModifier
                        )
                    }
                }
                LockClockStyle.NEON_OUTLINE -> {
                    val outlineStyle = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = fontFamily,
                        fontSize = (72f * s).sp,
                        lineHeight = (76f * s).sp,
                        fontWeight = customWeight,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = fullTimeText,
                            style = outlineStyle.copy(
                                shadow = Shadow(
                                    color = rawTint,
                                    offset = Offset(0f, 0f),
                                    blurRadius = 24f
                                ),
                                drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = (1.8f * s).coerceAtLeast(1f)
                                )
                            ),
                            color = rawTint,
                            modifier = blurModifier
                        )
                    }
                }
                LockClockStyle.TALL_GLASS -> {
                    val glassBrush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to rawTint.copy(alpha = (effectiveOpacity * 0.96f).coerceIn(0.15f, 0.95f)),
                            0.42f to rawTint.copy(alpha = (effectiveOpacity * 0.56f).coerceIn(0.10f, 0.72f)),
                            0.78f to rawTint.copy(alpha = (effectiveOpacity * 0.78f).coerceIn(0.14f, 0.86f)),
                            1.0f to rawTint.copy(alpha = (effectiveOpacity * 0.48f).coerceIn(0.10f, 0.68f))
                        )
                    )
                    val tallTextStyle = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = fontFamily,
                        fontSize = (86f * s).sp,
                        lineHeight = (88f * s).sp,
                        letterSpacing = (-2.5f * s).sp,
                        fontWeight = customWeight,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = blurModifier
                    ) {
                        // Subtle translucent inner glow behind glass digits
                        Text(
                            text = fullTimeText,
                            style = tallTextStyle.copy(
                                shadow = Shadow(
                                    color = rawTint.copy(alpha = 0.28f * effectiveOpacity),
                                    offset = Offset(0f, 3f),
                                    blurRadius = 18f
                                )
                            ),
                            color = rawTint.copy(alpha = (effectiveOpacity * 0.22f).coerceIn(0.06f, 0.30f))
                        )
                        // Frosted liquid-glass fill gradient
                        Text(
                            text = fullTimeText,
                            style = tallTextStyle.copy(brush = glassBrush)
                        )
                        // Crisp specular glass rim highlight
                        Text(
                            text = fullTimeText,
                            style = tallTextStyle.copy(
                                drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = (1.6f * s).coerceAtLeast(1f)
                                )
                            ),
                            color = Color.White.copy(alpha = (effectiveOpacity * 0.42f).coerceIn(0.12f, 0.55f))
                        )
                    }
                }
                LockClockStyle.DIGITAL_BOLD -> {
                    Text(
                        text = fullTimeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = fontFamily,
                            fontSize = (64f * s).sp,
                            lineHeight = (68f * s).sp,
                            fontWeight = customWeight,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = baseColor,
                        modifier = blurModifier
                    )
                }
                LockClockStyle.STACKED_TWO_LINE -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = blurModifier
                    ) {
                        Text(
                            text = hourText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = fontFamily,
                                fontSize = (62f * s).sp,
                                lineHeight = (60f * s).sp,
                                fontWeight = customWeight,
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = baseColor
                        )
                        Text(
                            text = minText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = fontFamily,
                                fontSize = (62f * s).sp,
                                lineHeight = (60f * s).sp,
                                fontWeight = FontWeight((config.lockClockWeight - 150).coerceIn(100, 900)),
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = baseColor.copy(alpha = (effectiveOpacity * 0.82f).coerceIn(0.12f, 0.95f))
                        )
                    }
                }
                LockClockStyle.EDITORIAL_SERIF -> {
                    Text(
                        text = fullTimeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = fontFamily,
                            fontSize = (58f * s).sp,
                            lineHeight = (62f * s).sp,
                            fontWeight = customWeight,
                            letterSpacing = 1.5.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = baseColor,
                        modifier = blurModifier
                    )
                }
                LockClockStyle.ANALOG_CLASSIC -> {
                    val hours = timeData.analogHours
                    val minutes = timeData.analogMinutes
                    val dialSize = (128f * s).dp
                    Canvas(modifier = Modifier.size(dialSize)) {
                        val radius = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(
                            color = baseColor.copy(alpha = effectiveOpacity * 0.28f),
                            radius = radius,
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                        for (tick in 0 until 12) {
                            val angle = (tick * 30.0 - 90.0) * PI / 180.0
                            val startR = radius * 0.82f
                            val endR = radius * 0.93f
                            drawLine(
                                color = baseColor.copy(alpha = effectiveOpacity * 0.65f),
                                start = Offset(
                                    center.x + (cos(angle) * startR).toFloat(),
                                    center.y + (sin(angle) * startR).toFloat()
                                ),
                                end = Offset(
                                    center.x + (cos(angle) * endR).toFloat(),
                                    center.y + (sin(angle) * endR).toFloat()
                                ),
                                strokeWidth = if (tick % 3 == 0) 2.5.dp.toPx() else 1.2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        val hourAngle = ((hours + minutes / 60f) * 30.0 - 90.0) * PI / 180.0
                        drawLine(
                            color = baseColor,
                            start = center,
                            end = Offset(
                                center.x + (cos(hourAngle) * radius * 0.48f).toFloat(),
                                center.y + (sin(hourAngle) * radius * 0.48f).toFloat()
                            ),
                            strokeWidth = 3.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        val minAngle = (minutes * 6.0 - 90.0) * PI / 180.0
                        drawLine(
                            color = baseColor.copy(alpha = effectiveOpacity * 0.9f),
                            start = center,
                            end = Offset(
                                center.x + (cos(minAngle) * radius * 0.72f).toFloat(),
                                center.y + (sin(minAngle) * radius * 0.72f).toFloat()
                            ),
                            strokeWidth = 2.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = baseColor, radius = 4.dp.toPx(), center = center)
                    }
                }
                LockClockStyle.MINIMAL_PILL -> {
                    LiquidGlassSurface(
                        liquidGlass = config.liquidGlass,
                        shape = RoundedCornerShape(30.dp),
                        baseTintColor = Color(0xFFF6FAFF)
                    ) {
                        Text(
                            text = fullTimeText,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = fontFamily,
                                fontSize = (42f * s).sp,
                                fontWeight = customWeight
                            ),
                            color = baseColor,
                            modifier = Modifier
                                .padding(horizontal = 24.dp, vertical = 10.dp)
                                .then(blurModifier)
                        )
                    }
                }
            }
        }

        if (showZoneLine) {
            Spacer(modifier = Modifier.height((8f * s).dp))
            Text(
                text = timeData.zoneLabel,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = fontFamily,
                    fontSize = (13.5f * s).sp,
                    letterSpacing = 1.2.sp,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.35f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 4f
                    )
                ),
                color = rawTint.copy(alpha = (effectiveOpacity * 0.68f).coerceIn(0.32f, 0.85f)),
                modifier = Modifier.testTag("lock_clock_timezone_label")
            )
        }

        if (showDate && config.lockClockStyle != LockClockStyle.TALL_GLASS && config.lockClockStyle != LockClockStyle.IOS_LONG) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = fontFamily,
                    fontSize = (15f * s).sp
                ),
                color = rawTint.copy(alpha = (effectiveOpacity * 0.88f).coerceIn(0.35f, 0.96f))
            )
        }
    }
}

@Composable
internal fun LockTelemetryPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    liquidGlass: LiquidGlassConfig
) {
    LiquidGlassSurface(
        liquidGlass = liquidGlass,
        shape = CircleShape,
        baseTintColor = Color(0xFFF6FAFF)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun LockCornerActionButton(
    shortcut: LockCornerShortcut,
    flashlightOn: Boolean,
    liquidGlass: LiquidGlassConfig,
    buttonSizeDp: Float = 48f,
    testTag: String,
    onClick: () -> Unit
) {
    val clampedSize = buttonSizeDp.coerceIn(36f, 76f)
    val btnDp = clampedSize.dp
    val iconDp = (clampedSize * 0.45f).dp
    if (shortcut == LockCornerShortcut.NONE) {
        Spacer(modifier = Modifier.size(btnDp))
        return
    }
    val icon = when (shortcut) {
        LockCornerShortcut.FLASHLIGHT ->
            if (flashlightOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff
        LockCornerShortcut.CAMERA -> Icons.Outlined.CameraAlt
        LockCornerShortcut.PHONE -> Icons.Outlined.Phone
        LockCornerShortcut.SETTINGS -> Icons.Outlined.Tune
        LockCornerShortcut.NONE -> Icons.Outlined.Tune
    }
    val active = shortcut == LockCornerShortcut.FLASHLIGHT && flashlightOn

    LiquidGlassSurface(
        liquidGlass = liquidGlass,
        shape = CircleShape,
        baseTintColor = if (active) Color.White else Color(0xFFF6FAFF),
        fallbackAlphaOverride = if (active) 0.90f else null,
        modifier = Modifier
            .size(btnDp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = shortcut.displayName,
            tint = if (active) Color.Black else Color.White,
            modifier = Modifier.size(iconDp)
        )
    }
}

@Composable
internal fun LockWeatherActivityWidgetChip(
    batteryPct: Int,
    accentColor: Color,
    liquidGlass: LiquidGlassConfig
) {
    LiquidGlassSurface(
        liquidGlass = liquidGlass,
        shape = RoundedCornerShape(50),
        baseTintColor = Color(0xFFF6FAFF),
        modifier = Modifier.testTag("lock_weather_activity_widget")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(22.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 2.4.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        style = Stroke(width = strokeW)
                    )
                    drawArc(
                        color = accentColor.copy(alpha = 0.94f),
                        startAngle = -90f,
                        sweepAngle = 360f * (batteryPct / 100f),
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.WbSunny,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                )
            }
            val appStrings = LocalAppStrings.current
            Text(
                text = "${appStrings.clearWeatherLabel} · $batteryPct%",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
    }
}

private fun handleCornerShortcut(
    context: Context,
    shortcut: LockCornerShortcut,
    currentFlashOn: Boolean,
    onToggleFlash: (Boolean) -> Unit
) {
    when (shortcut) {
        LockCornerShortcut.FLASHLIGHT -> {
            val next = !currentFlashOn
            if (toggleTorch(context, next)) {
                onToggleFlash(next)
            }
        }
        LockCornerShortcut.CAMERA -> {
            try {
                context.startActivity(
                    Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Throwable) {
            }
        }
        LockCornerShortcut.PHONE -> {
            try {
                context.startActivity(
                    Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Throwable) {
            }
        }
        LockCornerShortcut.SETTINGS -> {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Throwable) {
            }
        }
        LockCornerShortcut.NONE -> Unit
    }
}

private fun toggleTorch(context: Context, enable: Boolean): Boolean {
    return try {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
        val camId = cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false
        cm.setTorchMode(camId, enable)
        true
    } catch (_: Throwable) {
        false
    }
}

private fun readBatteryPercent(context: Context): Int {
    return try {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else 85
    } catch (_: Throwable) {
        85
    }
}

private fun readBatteryCharging(context: Context): Boolean {
    return try {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
    } catch (_: Throwable) {
        false
    }
}

private fun readNextAlarmLabel(context: Context, locale: Locale = Locale.getDefault()): String? {
    return try {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
        val next = am.nextAlarmClock ?: return null
        SimpleDateFormat("EEE h:mm a", locale).format(Date(next.triggerTime))
    } catch (_: Throwable) {
        null
    }
}
