package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.R
import com.example.data.system.DetectedShapeCategory
import com.example.data.system.IconPackShapeResult
import com.example.ui.customization.AodWallpaperShape
import com.example.ui.customization.CustomizationConfig
import com.example.ui.customization.DockStyle
import com.example.ui.customization.FolderCoverStyle
import com.example.ui.customization.HomePageTransition
import com.example.ui.customization.HomeUnlockAnimationStyle
import com.example.ui.customization.IconShapeMask
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.customization.ThemeMode
import com.example.ui.theme.fontFamilyFor
import com.example.ui.transition.AnimationConfig
import com.example.ui.transition.AnimationCurve
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SuitesDualPreviewCard(
    config: CustomizationConfig,
    iconSizeScale: Float = 1.0f,
    detectedShape: IconPackShapeResult? = null
) {
    val iconShape = config.resolvedIconShape(detectedShape) ?: RoundedCornerShape(8.dp)
    val accentColor = Color(config.accentPalette.previewHex)
    val fontFam = fontFamilyFor(config.appFont)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("suites_dual_preview")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Live Suite Preview (Lock + Home)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mini Lock Screen
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(10f / 14f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF10151C))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (config.superWallpaper == SuperWallpaperPreset.MOON) {
                        MoonSuperWallpaperLayer(
                            timeMood = config.superWallpaperTimeMood,
                            isShowingLockOrAod = true,
                            wakeProgress = 1f,
                            aodVisibility = 1f,
                            lockDragFraction = 0f,
                            unlockFlyProgress = 0f,
                            homePageProgress = 0f,
                            drawerProgress = 0f,
                            appLaunchProgress = 0f,
                            qualityMode = config.moonQualityMode,
                            animateLiveSpin = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (config.superWallpaper.isProceduralPlanet) {
                        PlanetarySuperWallpaperLayer(
                            preset = config.superWallpaper,
                            timeMood = config.superWallpaperTimeMood,
                            isShowingLockOrAod = true,
                            wakeProgress = 1f,
                            aodVisibility = 1f,
                            lockDragFraction = 0f,
                            unlockFlyProgress = 0f,
                            homePageProgress = 0f,
                            drawerProgress = 0f,
                            appLaunchProgress = 0f,
                            qualityMode = config.moonQualityMode,
                            animateLiveSpin = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (config.superWallpaper == SuperWallpaperPreset.SNOW_MOUNTAIN) {
                        Image(
                            painter = painterResource(id = R.drawable.img_mountain_lock),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(accentColor.copy(alpha = 0.72f), Color(0xFF11161E))
                                    )
                                )
                        )
                    }
                    Column(
                        horizontalAlignment = if (config.lockClockStyle == com.example.ui.customization.LockClockStyle.LUNAR_MINIMAL) {
                            Alignment.Start
                        } else {
                            Alignment.CenterHorizontally
                        },
                        modifier = Modifier
                            .then(
                                if (config.lockClockStyle == com.example.ui.customization.LockClockStyle.LUNAR_MINIMAL) {
                                    Modifier.fillMaxWidth().padding(start = 10.dp, top = 12.dp)
                                } else {
                                    Modifier.padding(top = 14.dp)
                                }
                            )
                    ) {
                        LockClockDisplay(
                            config = config,
                            nowMillis = System.currentTimeMillis(),
                            isAmbient = false,
                            scaleMultiplier = 0.25f
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = "Lock · ${config.lockClockStyle.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // Mini Home Screen
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(10f / 14f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF12161C))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                ) {
                    if (config.superWallpaper == SuperWallpaperPreset.MOON) {
                        MoonSuperWallpaperLayer(
                            timeMood = config.superWallpaperTimeMood,
                            isShowingLockOrAod = false,
                            wakeProgress = 1f,
                            aodVisibility = 1f,
                            lockDragFraction = 0f,
                            unlockFlyProgress = 1f,
                            homePageProgress = 0f,
                            drawerProgress = 0f,
                            appLaunchProgress = 0f,
                            qualityMode = config.moonQualityMode,
                            animateLiveSpin = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (config.superWallpaper.isProceduralPlanet) {
                        PlanetarySuperWallpaperLayer(
                            preset = config.superWallpaper,
                            timeMood = config.superWallpaperTimeMood,
                            isShowingLockOrAod = false,
                            wakeProgress = 1f,
                            aodVisibility = 1f,
                            lockDragFraction = 0f,
                            unlockFlyProgress = 1f,
                            homePageProgress = 0f,
                            drawerProgress = 0f,
                            appLaunchProgress = 0f,
                            qualityMode = config.moonQualityMode,
                            animateLiveSpin = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (config.superWallpaper == SuperWallpaperPreset.SNOW_MOUNTAIN) {
                        Image(
                            painter = painterResource(id = R.drawable.img_mountain_home),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(accentColor.copy(alpha = 0.65f), Color(0xFF18202A))
                                    )
                                )
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Monday · 22°",
                                fontFamily = fontFam,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = config.appFont.displayName,
                                fontFamily = fontFam,
                                fontSize = 8.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                        val miniIconDp = (20f * iconSizeScale.coerceIn(0.65f, 1.45f)).dp.coerceIn(14.dp, 26.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf(
                                    accentColor,
                                    Color(0xFF4C8DF6),
                                    Color(0xFF39B98A),
                                    Color(0xFFE07A5F)
                                ).forEach { col ->
                                    Box(
                                        modifier = Modifier
                                            .size(miniIconDp)
                                            .clip(iconShape)
                                            .background(col)
                                    )
                                }
                            }
                            if (config.dockStyle != DockStyle.HIDDEN) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape((config.dockCornerDp * 0.45f).dp))
                                        .background(Color.Black.copy(alpha = config.dockOpacity.coerceIn(0.12f, 0.85f)))
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    repeat(4) { idx ->
                                        Box(
                                            modifier = Modifier
                                                .size((miniIconDp * 0.85f).coerceAtLeast(12.dp))
                                                .clip(iconShape)
                                                .background(if (idx % 2 == 0) Color.White.copy(alpha = 0.9f) else accentColor)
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

@Composable
fun ThemeAndFontPreviewCard(config: CustomizationConfig) {
    val fontFam = fontFamilyFor(config.appFont)
    val accentColor = Color(config.accentPalette.previewHex)
    val isDarkPreview = config.themeMode == ThemeMode.DARK
    val cardBg = when (config.themeMode) {
        ThemeMode.LIGHT -> Color(0xFFF6F5F2)
        ThemeMode.DARK -> Color(0xFF15191F)
        ThemeMode.SYSTEM -> MaterialTheme.colorScheme.surface
    }
    val cardFg = when (config.themeMode) {
        ThemeMode.LIGHT -> Color(0xFF1B1E23)
        ThemeMode.DARK -> Color(0xFFF1F3F6)
        ThemeMode.SYSTEM -> MaterialTheme.colorScheme.onSurface
    }
    val weight = when (config.fontWeightBias) {
        1 -> FontWeight.Medium
        2 -> FontWeight.Bold
        else -> FontWeight.Normal
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("theme_font_preview")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Theme & Typography Preview",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${config.themeMode.displayName} · ${(config.fontScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cardBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        accentColor.copy(alpha = if (isDarkPreview) 0.45f else 0.25f),
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Good Evening, Folio",
                                fontFamily = fontFam,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = (18f * config.fontScale).sp,
                                color = cardFg
                            )
                            Text(
                                text = "Quick crisp typography sample in ${config.appFont.displayName}.",
                                fontFamily = fontFam,
                                fontWeight = weight,
                                fontSize = (12.5f * config.fontScale).sp,
                                color = cardFg.copy(alpha = 0.72f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accentColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WbSunny,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(shape = CircleShape, color = accentColor) {
                            Text(
                                text = config.accentPalette.displayName,
                                fontFamily = fontFam,
                                fontSize = (11f * config.fontScale).sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(shape = CircleShape, color = accentColor.copy(alpha = 0.18f)) {
                            Text(
                                text = "Aa Bb 123",
                                fontFamily = fontFam,
                                fontSize = (11f * config.fontScale).sp,
                                fontWeight = weight,
                                color = cardFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CombinedHomeGridDockPreviewCard(
    config: CustomizationConfig,
    iconSizeScale: Float = 1.0f,
    detectedShape: IconPackShapeResult? = null
) {
    val iconShape = config.resolvedIconShape(detectedShape) ?: RoundedCornerShape(9.dp)
    val accentColor = Color(config.accentPalette.previewHex)
    val screenCorner = config.screenCornerDp.coerceIn(0f, 32f).dp

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_grid_dock_preview")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Home Screen, Padding & Dock",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Y: ${config.homeGridVerticalOffsetDp.roundToInt()}dp · Dock: ${config.dockVerticalOffsetDp.roundToInt()}dp",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Outer Screen Frame representing Entire Home Screen Padding + Vertical Offsets
            val outerPadH = (config.homeScreenPaddingHorizontalDp * 0.42f).dp.coerceIn(0.dp, 20.dp)
            val outerPadV = (config.homeScreenPaddingVerticalDp * 0.35f).dp.coerceIn(0.dp, 22.dp)
            val gridPadH = (config.homeGridPaddingHorizontalDp * 0.36f).dp.coerceIn(0.dp, 16.dp)
            val gridPadV = (config.homeGridPaddingVerticalDp * 0.36f).dp.coerceIn(0.dp, 12.dp)
            val miniIconSize = (24f * iconSizeScale.coerceIn(0.65f, 1.45f)).dp.coerceIn(15.dp, 32.dp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .clip(RoundedCornerShape(screenCorner))
                    .background(Color(0xFF10151C))
                    .border(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(screenCorner))
            ) {
                if (config.superWallpaper == SuperWallpaperPreset.MOON) {
                    MoonSuperWallpaperLayer(
                        timeMood = config.superWallpaperTimeMood,
                        isShowingLockOrAod = false,
                        wakeProgress = 1f,
                        aodVisibility = 1f,
                        lockDragFraction = 0f,
                        unlockFlyProgress = 1f,
                        homePageProgress = 0f,
                        drawerProgress = 0f,
                        appLaunchProgress = 0f,
                        qualityMode = config.moonQualityMode,
                        animateLiveSpin = false,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (config.superWallpaper.isProceduralPlanet) {
                    PlanetarySuperWallpaperLayer(
                        preset = config.superWallpaper,
                        timeMood = config.superWallpaperTimeMood,
                        isShowingLockOrAod = false,
                        wakeProgress = 1f,
                        aodVisibility = 1f,
                        lockDragFraction = 0f,
                        unlockFlyProgress = 1f,
                        homePageProgress = 0f,
                        drawerProgress = 0f,
                        appLaunchProgress = 0f,
                        qualityMode = config.moonQualityMode,
                        animateLiveSpin = false,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_mountain_home),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Dashed inset indicator when Entire Home Screen padding > 0
                if (outerPadH > 1.dp || outerPadV > 1.dp) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val l = outerPadH.toPx()
                        val t = outerPadV.toPx()
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.32f),
                            topLeft = Offset(l, t),
                            size = Size((size.width - l * 2f).coerceAtLeast(4f), (size.height - t * 2f).coerceAtLeast(4f)),
                            cornerRadius = CornerRadius(10.dp.toPx()),
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                            )
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = outerPadH, vertical = outerPadV)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Home Page Grid container shifted vertically by homeGridVerticalOffsetDp
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .offset(y = (config.homeGridVerticalOffsetDp * 0.22f).dp.coerceIn(-22.dp, 22.dp))
                            .padding(horizontal = gridPadH, vertical = gridPadV),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val iconGradients = listOf(
                            listOf(Color(0xFF56C2F6), Color(0xFF2D6CE0)),
                            listOf(Color(0xFF8E7CFF), Color(0xFFD95CF6)),
                            listOf(Color(0xFF48D19A), Color(0xFF1F9D75)),
                            listOf(Color(0xFFFF9068), Color(0xFFE54777)),
                            listOf(Color(0xFFF6C244), Color(0xFFEE8A2E)),
                            listOf(Color(0xFFE06C9F), Color(0xFF8C49B8)),
                            listOf(accentColor, accentColor.copy(alpha = 0.72f)),
                            listOf(Color(0xFF6B8AFE), Color(0xFF3E4BC8))
                        )
                        repeat(2) { rowIdx ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                repeat(4) { colIdx ->
                                    val grad = iconGradients[(rowIdx * 4 + colIdx) % iconGradients.size]
                                    Box(
                                        modifier = Modifier
                                            .size(miniIconSize)
                                            .clip(iconShape)
                                            .then(
                                                if (config.appBackgroundEnabled) {
                                                    Modifier.background(
                                                        Brush.linearGradient(
                                                            grad.map { it.copy(alpha = config.appBackgroundOpacity.coerceIn(0.2f, 1f)) }
                                                        )
                                                    )
                                                } else {
                                                    Modifier.background(Brush.linearGradient(grad))
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(miniIconSize * 0.42f)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.85f))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Separated Dock with independent vertical offset
                    if (config.dockStyle != DockStyle.HIDDEN) {
                        val dockPadH = (config.dockPaddingHorizontalDp * 0.36f).dp.coerceIn(2.dp, 16.dp)
                        val dockPadV = (config.dockPaddingVerticalDp * 0.36f).dp.coerceIn(2.dp, 10.dp)
                        val dockBg = when (config.dockStyle) {
                            DockStyle.TRANSPARENT -> Color.Transparent
                            DockStyle.SOLID_SURFACE -> Color(0xFF1F2630).copy(alpha = (config.dockOpacity + 0.32f).coerceIn(0.35f, 0.95f))
                            else -> Color.Black.copy(alpha = config.dockOpacity)
                        }
                        val dockShape = RoundedCornerShape(config.dockCornerDp.dp.coerceAtMost(22.dp))
                        val dockMarginH = if (config.dockStyle == DockStyle.FLOATING_CAPSULE) 14.dp else 0.dp

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = dockMarginH)
                                .offset(y = (config.dockVerticalOffsetDp * 0.22f).dp.coerceIn(-24.dp, 24.dp))
                                .clip(dockShape)
                                .background(dockBg)
                                .border(
                                    0.7.dp,
                                    Color.White.copy(alpha = if (config.dockStyle == DockStyle.TRANSPARENT) 0f else 0.16f),
                                    dockShape
                                )
                                .padding(horizontal = dockPadH, vertical = dockPadV),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val dockIconSize = (miniIconSize * 0.90f).coerceIn(14.dp, 28.dp)
                            repeat(4) { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(dockIconSize)
                                        .clip(iconShape)
                                        .background(
                                            when (idx) {
                                                0 -> Color(0xFF43B581)
                                                1 -> Color(0xFF5865F2)
                                                2 -> Color(0xFFFA8231)
                                                else -> Color.White.copy(alpha = 0.9f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun IconSizeAndCornerPreviewCard(
    config: CustomizationConfig,
    iconSizeScale: Float,
    detectedShape: IconPackShapeResult? = null
) {
    val effectiveMask = config.resolvedEffectiveMask(detectedShape)
    val iconShape = config.resolvedIconShape(detectedShape) ?: RoundedCornerShape(percent = 24)
    val previewSize = (46f * iconSizeScale.coerceIn(0.65f, 1.45f)).dp
    val cornerLabel = when (config.iconShapeMask) {
        IconShapeMask.CUSTOM -> "${config.iconCornerRadiusPercent.roundToInt()}% radius"
        IconShapeMask.MATCH_PACK -> {
            if (detectedShape != null) {
                val base = "Auto · ${detectedShape.category.displayName}"
                if (detectedShape.category == DetectedShapeCategory.TEARDROP) {
                    "$base (${detectedShape.teardropCorner.displayName})"
                } else base
            } else {
                "Auto · Pack"
            }
        }
        else -> effectiveMask.displayName
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("icon_size_corner_preview")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Icon Preview ($cornerLabel)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${(iconSizeScale * 100).roundToInt()}% scale",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val samples = listOf(
                    Color(0xFF2B82F6) to Icons.Outlined.Explore,
                    Color(0xFFE05D44) to Icons.Outlined.CameraAlt,
                    Color(0xFF28A879) to Icons.Outlined.MusicNote,
                    Color(0xFF7B5BF2) to Icons.Outlined.Alarm
                )
                samples.forEach { (bg, icon) ->
                    Box(
                        modifier = Modifier
                            .size(previewSize)
                            .clip(iconShape)
                            .background(bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size((previewSize * 0.48f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FolderAndWidgetPreviewCard(
    config: CustomizationConfig,
    iconSizeScale: Float = 1.0f,
    detectedShape: IconPackShapeResult? = null
) {
    val iconShape = config.resolvedIconShape(detectedShape) ?: RoundedCornerShape(percent = 24)
    val folderCorner = config.folderCornerDp.dp.coerceIn(6.dp, 24.dp)
    val widgetCorner = config.widgetCornerDp.dp.coerceIn(0.dp, 24.dp)
    val accent = Color(config.accentPalette.previewHex)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("folder_widget_preview")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Live Folder Cover & Grid Info
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size((54f * iconSizeScale.coerceIn(0.75f, 1.25f)).dp)
                        .clip(
                            if (config.folderCoverStyle == FolderCoverStyle.PILL_RING) CircleShape
                            else RoundedCornerShape(folderCorner * 0.7f)
                        )
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
                        .border(
                            width = if (config.folderCoverStyle == FolderCoverStyle.PILL_RING) 2.dp else 1.dp,
                            color = accent.copy(alpha = 0.65f),
                            shape = if (config.folderCoverStyle == FolderCoverStyle.PILL_RING) CircleShape
                            else RoundedCornerShape(folderCorner * 0.7f)
                        )
                        .padding(7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (config.folderCoverStyle == FolderCoverStyle.STACKED) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .offset(x = 4.dp, y = (-3).dp)
                                .clip(iconShape)
                                .background(accent.copy(alpha = 0.55f))
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .offset(x = (-3).dp, y = 2.dp)
                                .clip(iconShape)
                                .background(accent)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(2) { r ->
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    repeat(2) { c ->
                                        val tint = if ((r + c) % 2 == 0) accent else Color(0xFF4C8DF6)
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(iconShape)
                                                .background(tint)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    text = "${config.folderGridCols}×${config.folderGridCols} Folder",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Live Widget Corner & Backdrop Preview
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(66.dp)
                    .clip(RoundedCornerShape(widgetCorner))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = (0.28f + config.widgetBackdropAlpha).coerceIn(0.15f, 0.92f)),
                                Color(0xFF1A222D).copy(alpha = (0.35f + config.widgetBackdropAlpha).coerceIn(0.25f, 0.95f))
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(widgetCorner))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Widget Frame",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Corner ${config.widgetCornerDp.roundToInt()}dp · Frosted ${(config.widgetBackdropAlpha * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.WbSunny,
                        contentDescription = null,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PageAndUnlockPreviewCard(
    config: CustomizationConfig,
    detectedShape: IconPackShapeResult? = null
) {
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(1f) }
    val iconShape = config.resolvedIconShape(detectedShape) ?: RoundedCornerShape(6.dp)
    val accent = Color(config.accentPalette.previewHex)

    fun replay() {
        scope.launch {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1f))
            )
        }
    }

    LaunchedEffect(config.homeUnlockAnimation, config.homePageTransition) {
        replay()
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { replay() }
            .testTag("page_unlock_preview")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val p = progress.value
            val pageRot = when (config.homePageTransition) {
                HomePageTransition.TILT_CAROUSEL -> (1f - p) * 14f
                else -> 0f
            }
            val pageScale = when (config.homePageTransition) {
                HomePageTransition.DEPTH_SCALE -> lerp(0.86f, 1f, p)
                else -> 1f
            }

            Box(
                modifier = Modifier
                    .size(width = 88.dp, height = 58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF151A22))
                    .graphicsLayer {
                        rotationY = pageRot
                        scaleX = pageScale
                        scaleY = pageScale
                    }
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(4) { idx ->
                        val stagger = (idx * 0.14f)
                        val itemP = ((p - stagger) / (1f - stagger)).coerceIn(0f, 1f)
                        val ty = when (config.homeUnlockAnimation) {
                            HomeUnlockAnimationStyle.WATERFALL_CASCADE -> lerp(-24f, 0f, itemP)
                            HomeUnlockAnimationStyle.FLY_ZOOM -> lerp(26f, 0f, itemP)
                            HomeUnlockAnimationStyle.RADIAL_BURST -> lerp(if (idx < 2) -18f else 18f, 0f, itemP)
                            HomeUnlockAnimationStyle.NONE -> 0f
                        }
                        val s = when (config.homeUnlockAnimation) {
                            HomeUnlockAnimationStyle.NONE -> 1f
                            HomeUnlockAnimationStyle.FLY_ZOOM -> lerp(0.45f, 1f, itemP)
                            else -> lerp(0.72f, 1f, itemP)
                        }
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer {
                                    translationY = ty
                                    scaleX = s
                                    scaleY = s
                                    alpha = if (config.homeUnlockAnimation == HomeUnlockAnimationStyle.NONE) 1f else itemP
                                }
                                .clip(iconShape)
                                .background(if (idx % 2 == 0) accent else Color(0xFF56C2F6))
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${config.homePageTransition.displayName} · ${config.homeUnlockAnimation.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Tap to replay transition & cascade",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = "Replay preview",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun DualLockAndAodShrinkPreviewCard(
    config: CustomizationConfig,
    onOpenLockPreview: () -> Unit,
    onOpenAodPreview: () -> Unit
) {
    val photoBmp = rememberDecodedPhotoBitmap(config.lockCustomPhotoUri)
    var isShrunkToAod by remember { mutableStateOf(true) }
    val animProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isShrunkToAod && config.aodWallpaperShrink) 0f else 1f,
        animationSpec = tween(durationMillis = 480, easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1f)),
        label = "studioAodShrinkPreview"
    )
    val accent = Color(config.aodAccentColorHex)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lock_aod_shrink_preview")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Lock Screen & AOD Shrink Preview",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(
                    onClick = { isShrunkToAod = !isShrunkToAod },
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isShrunkToAod) "Wake Lock" else "Shrink AOD",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Full Lock Screen Preview
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF10151C))
                        .border(1.2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable { onOpenLockPreview() },
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (config.superWallpaper == SuperWallpaperPreset.NONE && photoBmp != null) {
                        Image(
                            bitmap = photoBmp,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (config.superWallpaper == SuperWallpaperPreset.MOON) {
                        MoonSuperWallpaperLayer(
                            timeMood = config.superWallpaperTimeMood,
                            isShowingLockOrAod = true,
                            wakeProgress = 1f,
                            aodVisibility = 1f,
                            lockDragFraction = 0f,
                            unlockFlyProgress = 0f,
                            homePageProgress = 0f,
                            drawerProgress = 0f,
                            appLaunchProgress = 0f,
                            qualityMode = config.moonQualityMode,
                            animateLiveSpin = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (config.superWallpaper.isProceduralPlanet) {
                        PlanetarySuperWallpaperLayer(
                            preset = config.superWallpaper,
                            timeMood = config.superWallpaperTimeMood,
                            isShowingLockOrAod = true,
                            wakeProgress = 1f,
                            aodVisibility = 1f,
                            lockDragFraction = 0f,
                            unlockFlyProgress = 0f,
                            homePageProgress = 0f,
                            drawerProgress = 0f,
                            appLaunchProgress = 0f,
                            qualityMode = config.moonQualityMode,
                            animateLiveSpin = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_mountain_lock),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .then(
                                if (config.lockClockStyle == com.example.ui.customization.LockClockStyle.LUNAR_MINIMAL) {
                                    Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 14.dp)
                                } else {
                                    Modifier.align(Alignment.TopCenter).padding(top = 18.dp)
                                }
                            )
                    ) {
                        LockClockDisplay(
                            config = config,
                            nowMillis = System.currentTimeMillis(),
                            isAmbient = false,
                            scaleMultiplier = 0.28f
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = "Lock View",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // Interactive AOD Shrinking Wallpaper Preview
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable { onOpenAodPreview() }
                ) {
                    val w = maxWidth
                    val h = maxHeight
                    val portalSize = w * config.aodPortalSizeFraction.coerceIn(0.28f, 0.56f) * 1.15f
                    val curW = lerp(portalSize.value, w.value, animProgress).dp
                    val curH = lerp(portalSize.value, h.value, animProgress).dp
                    val portalTop = lerp((h.value * 0.16f), 0f, animProgress).dp
                    val portalLeft = ((w - curW) / 2f)

                    val portalTopCorner = when (config.aodWallpaperShape) {
                        AodWallpaperShape.CIRCLE -> portalSize / 2f
                        AodWallpaperShape.SQUIRCLE -> portalSize * 0.30f
                        AodWallpaperShape.ROUNDED_SQUARE -> 10.dp
                        AodWallpaperShape.ARCH -> portalSize / 2f
                    }
                    val portalBottomCorner = when (config.aodWallpaperShape) {
                        AodWallpaperShape.CIRCLE -> portalSize / 2f
                        AodWallpaperShape.SQUIRCLE -> portalSize * 0.30f
                        AodWallpaperShape.ROUNDED_SQUARE -> 10.dp
                        AodWallpaperShape.ARCH -> 8.dp
                    }
                    val curTopC = lerp(portalTopCorner.value, 16f, animProgress).dp
                    val curBotC = lerp(portalBottomCorner.value, 16f, animProgress).dp
                    val shrinkShape = RoundedCornerShape(curTopC, curTopC, curBotC, curBotC)

                    if (config.superWallpaper == SuperWallpaperPreset.MOON && config.aodEnabled) {
                        MoonSuperWallpaperLayer(
                            timeMood = config.superWallpaperTimeMood,
                            isShowingLockOrAod = true,
                            wakeProgress = animProgress,
                            aodVisibility = 1f,
                            lockDragFraction = 0f,
                            unlockFlyProgress = 0f,
                            homePageProgress = 0f,
                            drawerProgress = 0f,
                            appLaunchProgress = 0f,
                            qualityMode = config.moonQualityMode,
                            animateLiveSpin = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (config.superWallpaper.isProceduralPlanet && config.aodEnabled) {
                        PlanetarySuperWallpaperLayer(
                            preset = config.superWallpaper,
                            timeMood = config.superWallpaperTimeMood,
                            isShowingLockOrAod = true,
                            wakeProgress = animProgress,
                            aodVisibility = 1f,
                            lockDragFraction = 0f,
                            unlockFlyProgress = 0f,
                            homePageProgress = 0f,
                            drawerProgress = 0f,
                            appLaunchProgress = 0f,
                            qualityMode = config.moonQualityMode,
                            animateLiveSpin = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (config.aodEnabled && (config.aodWallpaperShrink || animProgress > 0.05f)) {
                        Box(
                            modifier = Modifier
                                .offset(x = portalLeft, y = portalTop)
                                .size(curW, curH)
                                .clip(shrinkShape)
                                .border(
                                    1.dp,
                                    accent.copy(alpha = (1f - animProgress) * 0.72f),
                                    shrinkShape
                                )
                        ) {
                            if (config.superWallpaper == SuperWallpaperPreset.NONE && photoBmp != null) {
                                Image(
                                    bitmap = photoBmp,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_mountain_lock),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    val clockTop = when {
                        config.lockClockStyle == com.example.ui.customization.LockClockStyle.LUNAR_MINIMAL ->
                            lerp(h.value * 0.34f, 14f, animProgress).dp
                        config.superWallpaper == SuperWallpaperPreset.MOON -> 14.dp
                        config.aodWallpaperShrink -> lerp(h.value * 0.16f + portalSize.value + 8f, 18f, animProgress).dp
                        else -> 56.dp
                    }
                    val clockStart = if (config.lockClockStyle == com.example.ui.customization.LockClockStyle.LUNAR_MINIMAL) {
                        lerp(14f, 10f, animProgress).dp
                    } else 0.dp
                    Box(
                        modifier = Modifier
                            .then(
                                if (config.lockClockStyle == com.example.ui.customization.LockClockStyle.LUNAR_MINIMAL) {
                                    Modifier.align(Alignment.TopStart).padding(start = clockStart, top = clockTop)
                                } else {
                                    Modifier.align(Alignment.TopCenter).padding(top = clockTop)
                                }
                            )
                    ) {
                        LockClockDisplay(
                            config = config,
                            nowMillis = System.currentTimeMillis(),
                            isAmbient = animProgress < 0.5f,
                            scaleMultiplier = 0.23f,
                            ambientFraction = (1f - animProgress).coerceIn(0f, 1f)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    ) {
                        Text(
                            text = if (isShrunkToAod) "AOD Shrink" else "Lock Wake",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FingerprintStylePreviewCard(config: CustomizationConfig) {
    val fpAsset = rememberFingerprintAsset(config.fingerprintCustomImagePath)
    val fpBmp = fpAsset.bitmap
    val scope = rememberCoroutineScope()
    val pressAnim = remember { Animatable(0f) }
    var isHolding by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "studioFpScan")
    val scanPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "studioFpScanPhase"
    )
    val demoPulse by inf.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "studioFpDemoPulse"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0D1117),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(config.aodAccentColorHex).copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .testTag("fingerprint_style_preview")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(76.dp)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                isHolding = true
                                scope.launch {
                                    pressAnim.animateTo(1f, tween(450, easing = LinearEasing))
                                }
                                waitForUpOrCancellation()
                                isHolding = false
                                scope.launch {
                                    pressAnim.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
                                }
                            }
                        }
                ) {
                    BiometricFingerprintVisual(
                        style = config.fingerprintAnimStyle,
                        fingerprintBitmap = fpBmp,
                        isCustomPng = fpAsset.isCustomPng,
                        customText = config.fingerprintCustomText,
                        pressProgress = if (isHolding || pressAnim.value > 0.05f) pressAnim.value else demoPulse,
                        scanPhase = scanPhase,
                        wakeProgress = 1f,
                        isAmbient = false,
                        accentColor = Color(config.aodAccentColorHex)
                    )
                }
                if (config.fingerprintCustomText.isNotBlank()) {
                    Text(
                        text = config.fingerprintCustomText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (fpAsset.isCustomPng) "Custom Fingerprint PNG" else config.fingerprintAnimStyle.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Hold pad to test scan. Halo rings removed; supports custom PNG import & label text.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
        }
    }
}

@Composable
fun LockPasswordPreviewCard(config: CustomizationConfig) {
    val active = config.lockPasswordEnabled && config.lockPasswordHash.isNotBlank()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (active) Color(0xFF101720) else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (active) Color(config.aodAccentColorHex).copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                RoundedCornerShape(16.dp)
            )
            .testTag("lock_password_preview")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) Color(config.aodAccentColorHex).copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = if (active) Color(config.aodAccentColorHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = when {
                        !active -> "Swipe Unlock Open (No PIN)"
                        config.lockPasswordIsNumeric -> "PIN Lock Active (${config.lockPasswordLength} digits)"
                        else -> "Alphanumeric Password Active"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                if (active && config.lockPasswordIsNumeric) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(config.lockPasswordLength.coerceIn(4, 8)) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (idx < 2) Color.White else Color.Transparent)
                                    .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = null,
                        tint = if (active) Color(0xFF56F0FF) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (active) "Required on swipe/double-tap · Fingerprint unlocks directly"
                        else "Set a PIN or password for swipe-up & double-tap unlock",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun EmbeddedMotionPreviewCard(
    animConfig: AnimationConfig,
    onOpenAnimationLab: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val surface = MaterialTheme.colorScheme.surface
    val onSurface = MaterialTheme.colorScheme.onSurface
    val density = LocalDensity.current

    val cycle = remember { Animatable(0f) }
    var isOpening by remember { mutableStateOf(true) }

    LaunchedEffect(animConfig) {
        while (true) {
            isOpening = true
            cycle.animateTo(1f, animConfig.toOpenAnimationSpec())
            delay(450L)
            isOpening = false
            cycle.animateTo(0f, animConfig.toCloseAnimationSpec())
            delay(500L)
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenAnimationLab() }
            .testTag("embedded_motion_preview")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mini Morph Window
            BoxWithConstraints(
                modifier = Modifier
                    .width(74.dp)
                    .aspectRatio(9f / 17.5f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(surface)
                    .border(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            ) {
                val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                val p = cycle.value.coerceIn(0f, 1f)
                val iconSz = with(density) { 14.dp.toPx() }
                val startRect = android.graphics.RectF(
                    wPx * 0.22f,
                    hPx - iconSz - with(density) { 12.dp.toPx() },
                    wPx * 0.22f + iconSz,
                    hPx - with(density) { 12.dp.toPx() }
                )
                val morphed = animConfig.computeMorphedRect(startRect, wPx, hPx, p, isClosing = !isOpening)
                val cornerDp = (animConfig.effectiveCornerDp(p, isClosing = !isOpening) * 0.35f).coerceAtLeast(0f).dp
                val gridScale = lerp(1f, animConfig.gridZoom.coerceIn(0.78f, 1.05f), p)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = gridScale
                            scaleY = gridScale
                        }
                        .background(
                            Brush.verticalGradient(
                                listOf(primary.copy(alpha = 0.28f), tertiary.copy(alpha = 0.18f), surface)
                            )
                        )
                )

                if (p > 0.02f) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(morphed.left.roundToInt(), morphed.top.roundToInt()) }
                            .size(
                                width = with(density) { morphed.width().coerceAtLeast(6f).toDp() },
                                height = with(density) { morphed.height().coerceAtLeast(6f).toDp() }
                            )
                            .clip(RoundedCornerShape(cornerDp))
                            .background(primary.copy(alpha = lerp(0.95f, 0.25f, p)))
                            .border(1.dp, onSurface.copy(alpha = 0.25f), RoundedCornerShape(cornerDp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(startRect.left.roundToInt(), startRect.top.roundToInt()) }
                            .size(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(primary)
                    )
                }
            }

            // Live Curve Plot + Metrics
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Open: ${animConfig.curve.displayName} · Close: ${animConfig.closeCurve.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                PhysicsCurveGraph(
                    config = animConfig,
                    activeProgress = cycle.value,
                    isClosingMode = !isOpening,
                    showDualCurves = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                )
                Text(
                    text = "Arc ${animConfig.closingArcLiftDp.roundToInt()}dp · Zoom ${String.format("%.2fx", animConfig.gridZoom)} · Recoil ${(animConfig.homeRecoilStrength * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PhysicsCurveGraph(
    config: AnimationConfig,
    activeProgress: Float? = null,
    isClosingMode: Boolean = false,
    showDualCurves: Boolean = true,
    modifier: Modifier = Modifier
) {
    val openColor = MaterialTheme.colorScheme.primary
    val closeColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    val dotColor = if (isClosingMode) closeColor else openColor

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
    ) {
        val pad = 8.dp.toPx()
        val w = (size.width - pad * 2f).coerceAtLeast(1f)
        val h = (size.height - pad * 2f).coerceAtLeast(1f)

        // Baseline & 1.0 target reference lines
        drawLine(gridColor, Offset(pad, pad + h), Offset(pad + w, pad + h), 1.dp.toPx())
        drawLine(
            gridColor,
            Offset(pad, pad + h * 0.16f),
            Offset(pad + w, pad + h * 0.16f),
            1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
        )

        val steps = 48
        if (showDualCurves || !isClosingMode) {
            val openPath = Path()
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val yNorm = evaluateCurveSample(
                    curve = config.curve,
                    stiffness = config.stiffness,
                    dampingRatio = config.dampingRatio,
                    t = t
                )
                val x = pad + t * w
                val y = pad + h * (1f - yNorm * 0.84f)
                if (i == 0) openPath.moveTo(x, y) else openPath.lineTo(x, y)
            }
            drawPath(
                path = openPath,
                color = openColor.copy(alpha = if (isClosingMode && showDualCurves) 0.45f else 1f),
                style = Stroke(width = (if (isClosingMode) 1.8.dp else 2.5.dp).toPx(), cap = StrokeCap.Round)
            )
        }

        if (showDualCurves || isClosingMode) {
            val closePath = Path()
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val yNorm = evaluateCurveSample(
                    curve = config.closeCurve,
                    stiffness = config.closeStiffness,
                    dampingRatio = config.closeDampingRatio,
                    t = t
                )
                val x = pad + t * w
                val y = pad + h * (1f - yNorm * 0.84f)
                if (i == 0) closePath.moveTo(x, y) else closePath.lineTo(x, y)
            }
            drawPath(
                path = closePath,
                color = closeColor.copy(alpha = if (!isClosingMode && showDualCurves) 0.55f else 1f),
                style = Stroke(
                    width = (if (isClosingMode) 2.5.dp else 1.8.dp).toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = if (isClosingMode) null else PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)
                )
            )
        }

        if (activeProgress != null) {
            val p = activeProgress.coerceIn(0f, 1.25f)
            val x = pad + (p.coerceIn(0f, 1f)) * w
            val y = pad + h * (1f - p * 0.84f)
            drawCircle(color = dotColor, radius = 4.5.dp.toPx(), center = Offset(x, y))
        }
    }
}

private fun evaluateCurveSample(
    curve: AnimationCurve,
    stiffness: Float,
    dampingRatio: Float,
    t: Float
): Float {
    return when (curve) {
        AnimationCurve.SPRING -> {
            val zeta = dampingRatio.coerceIn(0.45f, 1.15f)
            val omega = (kotlin.math.sqrt(stiffness.coerceIn(100f, 1000f)) / 4.2f)
            val decay = kotlin.math.exp(-zeta * omega * t)
            if (zeta < 1f) {
                val wd = omega * kotlin.math.sqrt(1f - zeta * zeta)
                1f - decay * (kotlin.math.cos(wd * t) + (zeta / kotlin.math.sqrt(1f - zeta * zeta)) * sin(wd * t))
            } else {
                1f - decay * (1f + omega * t)
            }
        }
        AnimationCurve.FAST_OUT_SLOW_IN -> 1f - (1f - t) * (1f - t) * (1f - t)
        AnimationCurve.EMPHASIZED -> {
            val u = t.coerceIn(0f, 1f)
            u * u * (3f - 2f * u)
        }
        AnimationCurve.OVERSHOOT -> {
            val s = 1.70158f
            val u = t - 1f
            u * u * ((s + 1f) * u + s) + 1f
        }
        AnimationCurve.LINEAR -> t
    }
}
