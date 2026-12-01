package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.example.ui.customization.AodWallpaperShape
import com.example.ui.customization.MoonQualityMode
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.customization.SuperWallpaperTimeMood
import java.util.Calendar

internal fun resolveEffectiveSuperMood(timeMood: SuperWallpaperTimeMood): SuperWallpaperTimeMood {
    return if (timeMood == SuperWallpaperTimeMood.AUTO) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..7 -> SuperWallpaperTimeMood.DAWN
            in 8..18 -> SuperWallpaperTimeMood.CRISP_DAY
            else -> SuperWallpaperTimeMood.NIGHT
        }
    } else {
        timeMood
    }
}

/**
 * Full-resolution, ZERO-BLUR Xiaomi-style Super Wallpaper dispatcher spanning
 * Always-On Display -> Lock Screen -> 3D Fly-Through -> Home Screen & Page Swipes.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun MountainSuperWallpaperLayer(
    preset: SuperWallpaperPreset,
    timeMood: SuperWallpaperTimeMood,
    isShowingLockOrAod: Boolean,
    wakeProgress: Float = 1f,
    aodVisibility: Float = 1f,
    lockDragFraction: Float = 0f,
    unlockFlyProgress: Float = 1f,
    homePageProgress: Float = 0f,
    drawerProgress: Float = 0f,
    appLaunchProgress: Float = 0f,
    wallpaperTargetScale: Float = 1.08f,
    burnShiftX: Int = 0,
    burnShiftY: Int = 0,
    aodWallpaperShrink: Boolean = true,
    aodWallpaperShape: AodWallpaperShape = AodWallpaperShape.CIRCLE,
    aodPortalSizeFraction: Float = 0.39f,
    screenCornerDp: Float = 28f,
    moonQualityMode: MoonQualityMode = MoonQualityMode.MEDIUM,
    animateLiveSpin: Boolean = true,
    wakeProgressProvider: (() -> Float)? = null,
    aodVisibilityProvider: (() -> Float)? = null,
    lockDragFractionProvider: (() -> Float)? = null,
    unlockFlyProgressProvider: (() -> Float)? = null,
    homePageProgressProvider: (() -> Float)? = null,
    drawerProgressProvider: (() -> Float)? = null,
    appLaunchProgressProvider: (() -> Float)? = null,
    burnShiftXProvider: (() -> Int)? = null,
    burnShiftYProvider: (() -> Int)? = null,
    tiltProvider: (() -> Offset)? = null,
    modifier: Modifier = Modifier
) {
    when {
        preset == SuperWallpaperPreset.NONE -> Unit
        preset == SuperWallpaperPreset.SNOW_MOUNTAIN -> {
            SnowMountainSuperWallpaperLayer(
                timeMood = timeMood,
                isShowingLockOrAod = isShowingLockOrAod,
                wakeProgress = wakeProgress,
                aodVisibility = aodVisibility,
                lockDragFraction = lockDragFraction,
                unlockFlyProgress = unlockFlyProgress,
                homePageProgress = homePageProgress,
                drawerProgress = drawerProgress,
                appLaunchProgress = appLaunchProgress,
                wallpaperTargetScale = wallpaperTargetScale,
                burnShiftX = burnShiftX,
                burnShiftY = burnShiftY,
                qualityMode = moonQualityMode,
                animateLiveSpin = animateLiveSpin,
                wakeProgressProvider = wakeProgressProvider,
                aodVisibilityProvider = aodVisibilityProvider,
                lockDragFractionProvider = lockDragFractionProvider,
                unlockFlyProgressProvider = unlockFlyProgressProvider,
                homePageProgressProvider = homePageProgressProvider,
                drawerProgressProvider = drawerProgressProvider,
                appLaunchProgressProvider = appLaunchProgressProvider,
                burnShiftXProvider = burnShiftXProvider,
                burnShiftYProvider = burnShiftYProvider,
                tiltProvider = tiltProvider,
                modifier = modifier
            )
        }
        preset == SuperWallpaperPreset.MOON -> {
            MoonSuperWallpaperLayer(
                timeMood = timeMood,
                isShowingLockOrAod = isShowingLockOrAod,
                wakeProgress = wakeProgress,
                aodVisibility = aodVisibility,
                lockDragFraction = lockDragFraction,
                unlockFlyProgress = unlockFlyProgress,
                homePageProgress = homePageProgress,
                drawerProgress = drawerProgress,
                appLaunchProgress = appLaunchProgress,
                wallpaperTargetScale = wallpaperTargetScale,
                burnShiftX = burnShiftX,
                burnShiftY = burnShiftY,
                qualityMode = moonQualityMode,
                animateLiveSpin = animateLiveSpin,
                wakeProgressProvider = wakeProgressProvider,
                aodVisibilityProvider = aodVisibilityProvider,
                lockDragFractionProvider = lockDragFractionProvider,
                unlockFlyProgressProvider = unlockFlyProgressProvider,
                homePageProgressProvider = homePageProgressProvider,
                drawerProgressProvider = drawerProgressProvider,
                appLaunchProgressProvider = appLaunchProgressProvider,
                burnShiftXProvider = burnShiftXProvider,
                burnShiftYProvider = burnShiftYProvider,
                tiltProvider = tiltProvider,
                modifier = modifier
            )
        }
        preset.isProceduralPlanet -> {
            PlanetarySuperWallpaperLayer(
                preset = preset,
                timeMood = timeMood,
                isShowingLockOrAod = isShowingLockOrAod,
                wakeProgress = wakeProgress,
                aodVisibility = aodVisibility,
                lockDragFraction = lockDragFraction,
                unlockFlyProgress = unlockFlyProgress,
                homePageProgress = homePageProgress,
                drawerProgress = drawerProgress,
                appLaunchProgress = appLaunchProgress,
                wallpaperTargetScale = wallpaperTargetScale,
                burnShiftX = burnShiftX,
                burnShiftY = burnShiftY,
                qualityMode = moonQualityMode,
                animateLiveSpin = animateLiveSpin,
                wakeProgressProvider = wakeProgressProvider,
                aodVisibilityProvider = aodVisibilityProvider,
                lockDragFractionProvider = lockDragFractionProvider,
                unlockFlyProgressProvider = unlockFlyProgressProvider,
                homePageProgressProvider = homePageProgressProvider,
                drawerProgressProvider = drawerProgressProvider,
                appLaunchProgressProvider = appLaunchProgressProvider,
                burnShiftXProvider = burnShiftXProvider,
                burnShiftYProvider = burnShiftYProvider,
                tiltProvider = tiltProvider,
                modifier = modifier
            )
        }
        else -> {
            ScenicAndGeometrySuperWallpaperLayer(
                preset = preset,
                timeMood = timeMood,
                isShowingLockOrAod = isShowingLockOrAod,
                wakeProgress = wakeProgress,
                aodVisibility = aodVisibility,
                lockDragFraction = lockDragFraction,
                unlockFlyProgress = unlockFlyProgress,
                homePageProgress = homePageProgress,
                drawerProgress = drawerProgress,
                appLaunchProgress = appLaunchProgress,
                burnShiftX = burnShiftX,
                burnShiftY = burnShiftY,
                qualityMode = moonQualityMode,
                animateLiveSpin = animateLiveSpin,
                wakeProgressProvider = wakeProgressProvider,
                aodVisibilityProvider = aodVisibilityProvider,
                lockDragFractionProvider = lockDragFractionProvider,
                unlockFlyProgressProvider = unlockFlyProgressProvider,
                homePageProgressProvider = homePageProgressProvider,
                drawerProgressProvider = drawerProgressProvider,
                appLaunchProgressProvider = appLaunchProgressProvider,
                burnShiftXProvider = burnShiftXProvider,
                burnShiftYProvider = burnShiftYProvider,
                tiltProvider = tiltProvider,
                modifier = modifier
            )
        }
    }
}
