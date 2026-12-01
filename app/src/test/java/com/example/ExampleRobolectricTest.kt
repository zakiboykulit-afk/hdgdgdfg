package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.graphics.RectF
import android.os.Process
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.system.InstalledApp
import com.example.data.db.FolderAppRef
import com.example.data.db.FolderChildrenCodec
import com.example.data.db.GridPlacementHelper
import com.example.data.db.HomeItemEntity
import com.example.data.db.HomeItemType
import com.example.data.db.LauncherDatabase
import com.example.ui.customization.AodWallpaperShape
import com.example.ui.customization.AppFontOption
import com.example.ui.customization.CustomizationConfig
import com.example.ui.customization.DockStyle
import com.example.ui.customization.FingerprintAnimStyle
import com.example.ui.customization.HomeUnlockAnimationStyle
import com.example.ui.customization.IconShapeMask
import com.example.ui.customization.LockClockStyle
import com.example.ui.customization.LockPasswordCodec
import com.example.ui.customization.SuperWallpaperPreset
import com.example.ui.customization.SuperWallpaperTimeMood
import com.example.ui.customization.LiquidGlassConfig
import com.example.ui.customization.ThemeAccentPalette
import com.example.ui.customization.ThemeMode
import com.example.ui.components.Asteroid3DParticle
import com.example.ui.components.projectAsteroid3D
import com.example.ui.transition.AnimationConfig
import com.example.ui.transition.AppTransitionController
import com.example.ui.transition.CubicBezierCurve
import com.example.ui.transition.MotionBlurHelper
import com.example.ui.transition.TransitionPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("CrystalOSLauncher", appName)
    }

    @Test
    fun `room database persists home items and folders`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, LauncherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.homeItemDao()

        val encodedChildren = FolderChildrenCodec.encode(
            listOf(
                FolderAppRef("com.android.settings", "com.android.settings.Settings", 0L, "Settings"),
                FolderAppRef("com.android.dialer", "com.android.dialer.Dialer", 0L, "Phone")
            )
        )

        dao.insert(
            HomeItemEntity(
                itemType = HomeItemType.FOLDER,
                page = 0,
                col = 2,
                row = 3,
                label = "Tools",
                folderChildrenJson = encodedChildren
            )
        )

        val stored = dao.getAllOnce()
        assertEquals(1, stored.size)
        assertEquals(HomeItemType.FOLDER, stored.first().itemType)
        assertEquals("Tools", stored.first().label)
        val decoded = FolderChildrenCodec.decode(stored.first().folderChildrenJson)
        assertEquals(2, decoded.size)
        assertEquals("Phone", decoded[1].label)
        db.close()
    }

    @Test
    fun `customization config json export and import preserves settings`() {
        val original = CustomizationConfig(
            themeMode = ThemeMode.DARK,
            accentPalette = ThemeAccentPalette.OCEAN_STEEL,
            appFont = AppFontOption.SPACE_GROTESK,
            fontScale = 1.15f,
            iconShapeMask = IconShapeMask.SQUIRCLE,
            dockStyle = DockStyle.FLOATING_CAPSULE,
            dockPaddingHorizontalDp = 22f,
            dockPaddingVerticalDp = 14f,
            dockVerticalOffsetDp = -6f,
            lockClockStyle = LockClockStyle.TALL_GLASS,
            lockClockWidthScale = 0.88f,
            lockClockHeightScale = 1.85f,
            lockClockWeight = 250,
            lockClockOpacity = 0.68f,
            lockClockBlurDp = 3.5f,
            lockUseSystemWallpaper = true,
            realScreenOffAutoAod = true,
            powerButtonLockScreen = true,
            autoAodOnPowerButtonOff = true,
            aodWallpaperShrink = false,
            aodWallpaperShape = AodWallpaperShape.SQUIRCLE,
            aodMonogramText = "NEXUS",
            superWallpaper = SuperWallpaperPreset.SNOW_MOUNTAIN,
            superWallpaperTimeMood = SuperWallpaperTimeMood.NIGHT,
            superWallpaperNoBlur = true,
            homeUnlockAnimation = HomeUnlockAnimationStyle.FLY_ZOOM,
            homeUnlockMotionBlur = true
        )
        val json = original.toJsonString()
        val parsed = CustomizationConfig.fromJsonString(json)
        assertNotNull(parsed)
        assertEquals(ThemeMode.DARK, parsed!!.themeMode)
        assertEquals(ThemeAccentPalette.OCEAN_STEEL, parsed.accentPalette)
        assertEquals(AppFontOption.SPACE_GROTESK, parsed.appFont)
        assertEquals(IconShapeMask.SQUIRCLE, parsed.iconShapeMask)
        assertEquals(DockStyle.FLOATING_CAPSULE, parsed.dockStyle)
        assertEquals(22f, parsed.dockPaddingHorizontalDp, 0.001f)
        assertEquals(14f, parsed.dockPaddingVerticalDp, 0.001f)
        assertEquals(-6f, parsed.dockVerticalOffsetDp, 0.001f)
        assertEquals(LockClockStyle.TALL_GLASS, parsed.lockClockStyle)
        assertEquals(0.88f, parsed.lockClockWidthScale, 0.001f)
        assertEquals(1.85f, parsed.lockClockHeightScale, 0.001f)
        assertEquals(250, parsed.lockClockWeight)
        assertEquals(0.68f, parsed.lockClockOpacity, 0.001f)
        assertEquals(3.5f, parsed.lockClockBlurDp, 0.001f)
        assertEquals(true, parsed.lockUseSystemWallpaper)
        assertEquals(true, parsed.realScreenOffAutoAod)
        assertEquals(true, parsed.powerButtonLockScreen)
        assertEquals(true, parsed.autoAodOnPowerButtonOff)
        assertEquals(false, parsed.aodWallpaperShrink)
        assertEquals(AodWallpaperShape.SQUIRCLE, parsed.aodWallpaperShape)
        assertEquals("NEXUS", parsed.aodMonogramText)
        assertEquals(SuperWallpaperPreset.SNOW_MOUNTAIN, parsed.superWallpaper)
        assertEquals(SuperWallpaperTimeMood.NIGHT, parsed.superWallpaperTimeMood)
        assertEquals(true, parsed.superWallpaperNoBlur)
        assertEquals(HomeUnlockAnimationStyle.FLY_ZOOM, parsed.homeUnlockAnimation)
        assertEquals(true, parsed.homeUnlockMotionBlur)
    }

    @Test
    fun `batch reposition places 6 selected apps around widgets and relocates displaced items`() {
        val widget = HomeItemEntity(
            id = 1L,
            itemType = HomeItemType.WIDGET,
            page = 0,
            col = 2,
            row = 1,
            spanX = 2,
            spanY = 2,
            label = "Weather"
        )
        val moving = (1..6).map { idx ->
            HomeItemEntity(
                id = 10L + idx,
                itemType = HomeItemType.APP,
                page = 0,
                col = (idx - 1) % 4,
                row = 3 + ((idx - 1) / 4),
                label = "App $idx"
            )
        }
        val stationaryAtTarget = HomeItemEntity(
            id = 30L,
            itemType = HomeItemType.APP,
            page = 0,
            col = 0,
            row = 1,
            label = "Stationary"
        )

        val allHome = listOf(widget) + moving + listOf(stationaryAtTarget)
        val plan = GridPlacementHelper.computeBatchHomeReposition(
            movingItems = moving,
            allHomeItems = allHome,
            targetPage = 0,
            targetCol = 0,
            targetRow = 1,
            cols = 4,
            rows = 5,
            pageCount = 1
        )

        val updatedById = plan.updatedItems.associateBy { it.id }
        // All 6 moving items updated + 1 displaced stationary item
        assertEquals(6, moving.count { it.id in updatedById })
        assertTrue(stationaryAtTarget.id in updatedById)

        // No moving item overlaps the 2x2 widget at (2..3, 1..2)
        moving.forEach { item ->
            val moved = updatedById[item.id]!!
            assertFalse(moved.isDock)
            assertFalse(
                GridPlacementHelper.rectsOverlap(
                    moved.col, moved.row, 1, 1,
                    widget.col, widget.row, widget.spanX, widget.spanY
                )
            )
        }

        // All updated items occupy unique grid coordinates
        val coords = plan.updatedItems.map { Triple(it.page, it.col, it.row) }
        assertEquals(coords.size, coords.toSet().size)
    }

    @Test
    fun `decoupled morph kinematics and adaptive accent extraction behave cleanly`() {
        val start = RectF(100f, 1600f, 260f, 1760f)
        val screenW = 1080f
        val screenH = 2400f
        val standardConfig = AnimationConfig(
            widthPercent = 1.0f,
            heightPercent = 1.0f,
            posYOffset = 0.0f,
            closeWidthPercent = 1.0f,
            closeHeightPercent = 1.0f,
            closePosYOffset = 0.0f
        )

        val openMid = standardConfig.computeMorphedRect(
            startRect = start,
            screenW = screenW,
            screenH = screenH,
            progress = 0.5f,
            isClosing = false
        )
        val closeMid = standardConfig.computeMorphedRect(
            startRect = start,
            screenW = screenW,
            screenH = screenH,
            progress = 0.5f,
            isClosing = true
        )
        val settled = standardConfig.computeMorphedRect(
            startRect = start,
            screenW = screenW,
            screenH = screenH,
            progress = 1.0f,
            isClosing = false
        )

        // Closing contracts dimensions earlier than opening, while opening snaps center toward screen faster
        assertTrue(closeMid.width() < openMid.width())
        assertTrue(closeMid.height() < openMid.height())
        assertTrue(openMid.centerY() < closeMid.centerY())

        // With centered start rect, stronger closing parabolic arc lift pulls closeMid higher
        val centeredStart = RectF(460f, 1120f, 620f, 1280f)
        val openCenteredMid = standardConfig.computeMorphedRect(centeredStart, screenW, screenH, 0.5f, isClosing = false)
        val closeCenteredMid = standardConfig.computeMorphedRect(centeredStart, screenW, screenH, 0.5f, isClosing = true)
        assertTrue(closeCenteredMid.centerY() < openCenteredMid.centerY())

        // Verify default animation config matches user-calibrated defaults
        assertEquals(439, AnimationConfig.DEFAULT.durationMs)
        assertEquals(0.56f, AnimationConfig.DEFAULT.widthPercent, 0.001f)
        assertEquals(0.39f, AnimationConfig.DEFAULT.heightPercent, 0.001f)
        assertEquals(0.47f, AnimationConfig.DEFAULT.posYOffset, 0.001f)
        assertEquals(421, AnimationConfig.DEFAULT.closeDurationMs)
        assertEquals(0.61f, AnimationConfig.DEFAULT.closeWidthPercent, 0.001f)
        assertEquals(0.42f, AnimationConfig.DEFAULT.closeHeightPercent, 0.001f)
        assertEquals(0.58f, AnimationConfig.DEFAULT.closePosYOffset, 0.001f)

        assertEquals(0f, settled.left, 0.5f)
        assertEquals(0f, settled.top, 0.5f)
        assertEquals(screenW, settled.right, 0.5f)
        assertEquals(screenH, settled.bottom, 0.5f)

        // Verify adaptive icon accent extraction picks up vibrant blue dominance
        val blueBitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        blueBitmap.eraseColor(Color.rgb(32, 132, 246))
        val accent = MotionBlurHelper.extractAdaptiveAccentArgb(blueBitmap, Color.WHITE)
        assertTrue(Color.blue(accent) > Color.red(accent))
        blueBitmap.recycle()
    }

    @Test
    fun `custom icon corner radius home screen padding offsets and password security behave properly`() {
        val secretPin = "2580"
        val hash = LockPasswordCodec.hashPassword(secretPin)
        assertTrue(LockPasswordCodec.isNumericOnly(secretPin))
        assertFalse(LockPasswordCodec.isNumericOnly("pass123"))
        assertTrue(LockPasswordCodec.verifyPassword(secretPin, hash))
        assertFalse(LockPasswordCodec.verifyPassword("0000", hash))

        val config = CustomizationConfig(
            iconShapeMask = IconShapeMask.CUSTOM,
            iconCornerRadiusPercent = 38f,
            homeScreenPaddingHorizontalDp = 24f,
            homeScreenPaddingVerticalDp = 32f,
            homeGridVerticalOffsetDp = -75f,
            dockVerticalOffsetDp = 42f,
            fingerprintAnimStyle = FingerprintAnimStyle.CYBER_BEAM,
            lockPasswordEnabled = true,
            lockPasswordHash = hash,
            lockPasswordIsNumeric = true,
            lockPasswordLength = 4
        )
        assertNotNull(config.resolvedIconShape())

        val json = config.toJsonString()
        // Password hash must never leak into exported JSON profiles
        assertFalse(json.contains(hash))

        val parsed = CustomizationConfig.fromJsonString(json)
        assertNotNull(parsed)
        assertEquals(IconShapeMask.CUSTOM, parsed!!.iconShapeMask)
        assertEquals(38f, parsed.iconCornerRadiusPercent, 0.001f)
        assertEquals(24f, parsed.homeScreenPaddingHorizontalDp, 0.001f)
        assertEquals(32f, parsed.homeScreenPaddingVerticalDp, 0.001f)
        assertEquals(-75f, parsed.homeGridVerticalOffsetDp, 0.001f)
        assertEquals(42f, parsed.dockVerticalOffsetDp, 0.001f)
        assertEquals(FingerprintAnimStyle.CYBER_BEAM, parsed.fingerprintAnimStyle)
        // Lock password remains disabled upon importing an external profile
        assertFalse(parsed.lockPasswordEnabled)
        assertEquals("", parsed.lockPasswordHash)

        // AnimationConfig presets & custom closingArcLiftDp check
        assertEquals(28f, AnimationConfig.IOS_SILK.closingArcLiftDp, 0.001f)
        assertEquals(52f, AnimationConfig.HYPEROS_SPRING.closingArcLiftDp, 0.001f)
        assertEquals(48f, AnimationConfig.ORIGIN_SILK.closingArcLiftDp, 0.001f)
    }

    @Test
    fun `independent close animation and fake navigation bar swipe bias track left center right`() {
        val screenW = 1080f
        val screenH = 2400f
        val centeredStart = RectF(460f, 1900f, 620f, 2060f)

        val asymmetricConfig = AnimationConfig.ORIGIN_SILK.copy(
            closeTrackNavSwipeX = true,
            closeSwipeFollowStrength = 1.0f
        )

        // Open and close resolve independent mid-flight corners and motion blur
        assertTrue(asymmetricConfig.effectiveCornerDp(0.5f, isClosing = true) > asymmetricConfig.effectiveCornerDp(0.5f, isClosing = false))
        assertTrue(asymmetricConfig.effectiveMotionBlur(isClosing = true) > asymmetricConfig.effectiveMotionBlur(isClosing = false))

        // Horizontal swipe tracking along the Fake Navigation Bar pulls close path Left < Middle < Right
        val closeLeft = asymmetricConfig.computeMorphedRect(
            startRect = centeredStart,
            screenW = screenW,
            screenH = screenH,
            progress = 0.5f,
            isClosing = true,
            swipeBiasX = -0.9f
        )
        val closeCenter = asymmetricConfig.computeMorphedRect(
            startRect = centeredStart,
            screenW = screenW,
            screenH = screenH,
            progress = 0.5f,
            isClosing = true,
            swipeBiasX = 0f
        )
        val closeRight = asymmetricConfig.computeMorphedRect(
            startRect = centeredStart,
            screenW = screenW,
            screenH = screenH,
            progress = 0.5f,
            isClosing = true,
            swipeBiasX = 0.9f
        )

        assertTrue(closeLeft.centerX() < closeCenter.centerX() - 120f)
        assertTrue(closeRight.centerX() > closeCenter.centerX() + 120f)

        // Settled icon (p = 0) and fullscreen (p = 1) still land cleanly on exact targets regardless of swipeBiasX
        val settledIcon = asymmetricConfig.computeMorphedRect(centeredStart, screenW, screenH, 0f, isClosing = true, swipeBiasX = 0.9f)
        assertEquals(centeredStart.centerX(), settledIcon.centerX(), 0.5f)
        assertEquals(centeredStart.centerY(), settledIcon.centerY(), 0.5f)

        // When closeTrackNavSwipeX is disabled, swipeBiasX does not pull horizontally
        val noTrackConfig = asymmetricConfig.copy(closeTrackNavSwipeX = false)
        val noTrackLeft = noTrackConfig.computeMorphedRect(centeredStart, screenW, screenH, 0.5f, isClosing = true, swipeBiasX = -0.9f)
        val noTrackRight = noTrackConfig.computeMorphedRect(centeredStart, screenW, screenH, 0.5f, isClosing = true, swipeBiasX = 0.9f)
        assertEquals(noTrackLeft.centerX(), noTrackRight.centerX(), 0.5f)
    }

    @Test
    fun `tapping another icon supersedes current app without close animation while opening new app on top`() {
        val job = SupervisorJob()
        val testScope = CoroutineScope(job + Dispatchers.Unconfined)
        val controller = AppTransitionController(testScope)
        val user = Process.myUserHandle()

        val appA = InstalledApp("com.test.notes", "Main", "Notes", user, 0L, false, 'N')
        val appB = InstalledApp("com.test.photos", "Main", "Photos", user, 0L, false, 'P')
        val appC = InstalledApp("com.test.music", "Main", "Music", user, 0L, false, 'M')

        controller.startOpen(
            app = appA,
            icon = null,
            androidIconBitmap = null,
            surfaceColorArgb = Color.WHITE,
            sourceBounds = Rect(100, 400, 220, 520),
            config = AnimationConfig.ORIGIN_SILK,
            onReadyToLaunchApp = { true }
        )
        assertEquals(1, controller.activeWindows.size)
        assertEquals(TransitionPhase.OPENING, controller.activeWindows[0].phase)

        // Tap App B mid-flight -> App A is SUPERSEDED (no shrink-back close animation) while App B OPENS on top
        controller.startOpen(
            app = appB,
            icon = null,
            androidIconBitmap = null,
            surfaceColorArgb = Color.WHITE,
            sourceBounds = Rect(400, 400, 520, 520),
            config = AnimationConfig.ORIGIN_SILK,
            onReadyToLaunchApp = { true }
        )
        assertEquals(2, controller.activeWindows.size)
        assertEquals(appA.componentKey, controller.activeWindows[0].app.componentKey)
        assertEquals(TransitionPhase.SUPERSEDED, controller.activeWindows[0].phase)
        assertFalse(controller.activeWindows[0].isClosingParabolic)
        assertEquals(appB.componentKey, controller.activeWindows[1].app.componentKey)
        assertEquals(TransitionPhase.OPENING, controller.activeWindows[1].phase)
        assertFalse(appA.componentKey in controller.hiddenComponentKeys)
        assertTrue(appB.componentKey in controller.hiddenComponentKeys)

        // Tap App C immediately -> App A & App B fade without close animation while App C OPENS on top
        controller.startOpen(
            app = appC,
            icon = null,
            androidIconBitmap = null,
            surfaceColorArgb = Color.WHITE,
            sourceBounds = Rect(700, 400, 820, 520),
            config = AnimationConfig.ORIGIN_SILK,
            onReadyToLaunchApp = { true }
        )
        assertEquals(3, controller.activeWindows.size)
        assertEquals(TransitionPhase.SUPERSEDED, controller.activeWindows[0].phase)
        assertEquals(TransitionPhase.SUPERSEDED, controller.activeWindows[1].phase)
        assertFalse(controller.activeWindows[0].isClosingParabolic)
        assertFalse(controller.activeWindows[1].isClosingParabolic)
        assertEquals(TransitionPhase.OPENING, controller.activeWindows[2].phase)

        controller.resetToIdle()
        testScope.cancel()
    }

    @Test
    fun `custom fingerprint text, PNG path preservation, and scenic wallpaper preset serialize cleanly`() {
        val original = CustomizationConfig(
            superWallpaper = SuperWallpaperPreset.NONE,
            fingerprintAnimStyle = FingerprintAnimStyle.MINIMAL_HALO,
            fingerprintCustomImagePath = "/data/user/0/com.example/files/custom_fingerprint_123.png",
            fingerprintCustomText = "Folio Unlock"
        )
        assertEquals("Classic Scenic", SuperWallpaperPreset.NONE.displayName)

        val json = original.toJsonString()
        // Local device file path stays local and is NOT exported into shareable JSON
        assertFalse(json.contains("custom_fingerprint_123"))

        val imported = CustomizationConfig.fromJsonString(
            raw = json,
            preserveFingerprintPath = "/data/user/0/com.example/files/preserved_fp.png"
        )
        assertNotNull(imported)
        assertEquals(SuperWallpaperPreset.NONE, imported!!.superWallpaper)
        assertEquals("Folio Unlock", imported.fingerprintCustomText)
        assertEquals("/data/user/0/com.example/files/preserved_fp.png", imported.fingerprintCustomImagePath)
    }

    @Test
    fun `moon super wallpaper preset and lunar lock profile serialize cleanly`() {
        val moonConfig = CustomizationConfig(
            superWallpaper = SuperWallpaperPreset.MOON,
            superWallpaperTimeMood = SuperWallpaperTimeMood.NIGHT
        )
        assertEquals("Moon", SuperWallpaperPreset.MOON.displayName)
        val json = moonConfig.toJsonString()
        val parsed = CustomizationConfig.fromJsonString(json)
        assertNotNull(parsed)
        assertEquals(SuperWallpaperPreset.MOON, parsed!!.superWallpaper)
        assertEquals(SuperWallpaperTimeMood.NIGHT, parsed.superWallpaperTimeMood)

        val profiles = com.example.ui.customization.LockCardProfile.defaultPresets(moonConfig)
        assertTrue(profiles.any { it.id == "lunar" && it.superWallpaper == SuperWallpaperPreset.MOON })
    }

    @Test
    fun `custom transition speed scale serializes, clamps, and scales durations accurately`() {
        val slow = CustomizationConfig(transitionSpeedScale = 0.50f)
        assertEquals(1080, slow.scaledTransitionMs(540))
        assertEquals(1360, slow.scaledTransitionMs(680))

        val fast = CustomizationConfig(transitionSpeedScale = 2.00f)
        assertEquals(270, fast.scaledTransitionMs(540))
        assertEquals(340, fast.scaledTransitionMs(680))

        val json = fast.toJsonString()
        val parsed = CustomizationConfig.fromJsonString(json)
        assertNotNull(parsed)
        assertEquals(2.00f, parsed!!.transitionSpeedScale, 0.001f)

        // Clamping out-of-range inputs
        val extreme = CustomizationConfig(transitionSpeedScale = 99f)
        assertEquals(216, extreme.scaledTransitionMs(540))
    }

    @Test
    fun `moon quality mode defaults to medium and serializes cleanly across tiers`() {
        assertEquals(
            com.example.ui.customization.MoonQualityMode.MEDIUM,
            CustomizationConfig.DEFAULT.moonQualityMode
        )
        assertEquals(0f, com.example.ui.customization.MoonQualityMode.LOW.shaderLevel, 0.001f)
        assertEquals(1f, com.example.ui.customization.MoonQualityMode.MEDIUM.shaderLevel, 0.001f)
        assertEquals(2f, com.example.ui.customization.MoonQualityMode.HIGH.shaderLevel, 0.001f)

        com.example.ui.customization.MoonQualityMode.entries.forEach { mode ->
            val cfg = CustomizationConfig(moonQualityMode = mode)
            val parsed = CustomizationConfig.fromJsonString(cfg.toJsonString())
            assertNotNull(parsed)
            assertEquals(mode, parsed!!.moonQualityMode)
        }
    }

    @Test
    fun `mars earth saturn and clouds super wallpapers serialize and mark procedural planet flag`() {
        val cosmicPresets = listOf(
            SuperWallpaperPreset.MOON,
            SuperWallpaperPreset.MARS,
            SuperWallpaperPreset.EARTH,
            SuperWallpaperPreset.SATURN,
            SuperWallpaperPreset.CLOUDS
        )
        cosmicPresets.forEach { preset ->
            assertTrue(preset.isProceduralPlanet)
            val cfg = CustomizationConfig(superWallpaper = preset)
            val parsed = CustomizationConfig.fromJsonString(cfg.toJsonString())
            assertNotNull(parsed)
            assertEquals(preset, parsed!!.superWallpaper)
        }
        assertFalse(SuperWallpaperPreset.SNOW_MOUNTAIN.isProceduralPlanet)
        assertFalse(SuperWallpaperPreset.NONE.isProceduralPlanet)
    }

    @Test
    fun `double tap home to aod resolves initial AOD state without lock screen stop`() {
        assertEquals(
            com.example.ui.components.LockDisplayState.AOD,
            com.example.ui.components.resolveInitialLockDisplayState(
                startInAod = true,
                startScreenOff = false,
                aodEnabled = true
            )
        )
        assertEquals(
            com.example.ui.components.LockDisplayState.LOCK_SCREEN,
            com.example.ui.components.resolveInitialLockDisplayState(
                startInAod = false,
                startScreenOff = false,
                aodEnabled = true
            )
        )
    }

    @Test
    fun `icon background extractor copies exact solid color and multi-stop gradients`() {
        // 1. AdaptiveIconDrawable with solid ColorDrawable background
        val solidBg = android.graphics.drawable.ColorDrawable(Color.rgb(248, 249, 250))
        val dummyFg = android.graphics.drawable.ColorDrawable(Color.BLUE)
        val adaptiveSolid = android.graphics.drawable.AdaptiveIconDrawable(solidBg, dummyFg)
        val extractedSolid = com.example.data.system.IconBackgroundExtractor.extractFromDrawableAndBitmap(
            drawable = adaptiveSolid,
            renderedBitmap = null
        )
        assertFalse(extractedSolid.isGradient)
        assertEquals(com.example.data.system.GradientDirection.SOLID, extractedSolid.direction)
        assertEquals(Color.rgb(248, 249, 250), extractedSolid.startArgb)
        assertTrue(extractedSolid.isLightSurface)

        // 2. AdaptiveIconDrawable with multi-stop diagonal GradientDrawable background
        val gradBg = android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.rgb(131, 58, 180), Color.rgb(253, 29, 29), Color.rgb(252, 176, 69))
        )
        val adaptiveGrad = android.graphics.drawable.AdaptiveIconDrawable(gradBg, dummyFg)
        val extractedGrad = com.example.data.system.IconBackgroundExtractor.extractFromDrawableAndBitmap(
            drawable = adaptiveGrad,
            renderedBitmap = null
        )
        assertTrue(extractedGrad.isGradient)
        assertEquals(com.example.data.system.GradientDirection.DIAGONAL_TL_BR, extractedGrad.direction)
        assertEquals(Color.rgb(131, 58, 180), extractedGrad.startArgb)
        assertEquals(Color.rgb(252, 176, 69), extractedGrad.endArgb)
        assertFalse(extractedGrad.isLightSurface)

        // 3. Non-adaptive vertical gradient bitmap (perimeter sampling ignores center glyph)
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        for (y in 0 until 64) {
            val t = y / 63f
            val r = (30 + (220 - 30) * t).toInt()
            val g = (90 + (50 - 90) * t).toInt()
            val b = (220 + (80 - 220) * t).toInt()
            for (x in 0 until 64) {
                // Simulate white glyph in center (22..42) that must not override perimeter gradient
                val isCenterGlyph = x in 22..42 && y in 22..42
                bmp.setPixel(x, y, if (isCenterGlyph) Color.WHITE else Color.rgb(r, g, b))
            }
        }
        val bmpGrad = com.example.data.system.IconBackgroundExtractor.extractFromBitmap(bmp)
        assertTrue(bmpGrad.isGradient)
        assertEquals(com.example.data.system.GradientDirection.VERTICAL, bmpGrad.direction)
        assertTrue(Color.blue(bmpGrad.startArgb) > Color.red(bmpGrad.startArgb))
        assertTrue(Color.red(bmpGrad.endArgb) > Color.blue(bmpGrad.endArgb))
    }

    @Test
    fun `customization config preserves app background toggle and opacity`() {
        assertTrue(CustomizationConfig.DEFAULT.appBackgroundEnabled)
        val custom = CustomizationConfig(appBackgroundEnabled = false, appBackgroundOpacity = 0.65f)
        val parsed = CustomizationConfig.fromJsonString(custom.toJsonString())
        assertNotNull(parsed)
        assertFalse(parsed!!.appBackgroundEnabled)
        assertEquals(0.65f, parsed.appBackgroundOpacity, 0.001f)
    }

    @Test
    fun `saturn asteroid generator creates non-empty distinct rocky sprites`() {
        val sprites = com.example.ui.components.generateSaturnAsteroidBitmaps(count = 4, sizePx = 48)
        assertEquals(4, sprites.size)
        sprites.forEach { bmp ->
            assertEquals(48, bmp.width)
            assertEquals(48, bmp.height)
            // Center pixel must be opaque rock, outer corner pixel must remain transparent sky
            assertTrue(Color.alpha(bmp.getPixel(24, 24)) > 200)
            assertEquals(0, Color.alpha(bmp.getPixel(1, 1)))
        }
        assertTrue((16..32).any { x -> sprites[0].getPixel(x, 24) != sprites[1].getPixel(x, 24) })
    }

    @Test
    fun `user json bezier animation config parses accurately and preserves overshoot curves`() {
        val rawJson = """
            {
                "version": 1,
                "appLaunchAnimationEnabled": true,
                "open": {
                    "duration": 400,
                    "advancedTexture": true,
                    "advancedBlur": 100,
                    "advancedScale": 10,
                    "advancedSmoothing": 0,
                    "position": [0, 0.4969952, 0, 0.9951267],
                    "width": [0.43404445, 0.7641226, 0.32482103, 1.030806],
                    "height": [0.3, 0.1, 0.10163762, 1],
                    "corner": [0.7966496, 0, 1, 0.5021033]
                },
                "close": {
                    "duration": 450,
                    "position": [0.35, -0.0135216415, 0.33, 1.2025241],
                    "width": [0.35, 1.0970553, 0.2009385, 1.0048077],
                    "height": [0.35, 1.1042669, 0.33, 1.0030048],
                    "corner": [0.35, 1.102464, 0.33, 0.40534854]
                }
            }
        """.trimIndent()

        val parsed = AnimationConfig.fromJsonString(rawJson)
        assertNotNull(parsed)
        val cfg = parsed!!
        assertEquals(1, cfg.version)
        assertTrue(cfg.appLaunchAnimationEnabled)
        assertTrue(cfg.useJsonBezierCurves)
        assertEquals(400, cfg.durationMs)
        assertEquals(450, cfg.closeDurationMs)
        assertTrue(cfg.advancedTexture)
        assertEquals(100, cfg.advancedBlur)
        assertEquals(10, cfg.advancedScale)
        assertEquals(0, cfg.advancedSmoothing)
        assertEquals(18f, cfg.effectiveBlurRadiusDp(), 0.01f)
        assertTrue(cfg.effectiveWallpaperScale() > 1.05f)
        assertTrue(cfg.effectiveGridZoom() < 1.0f)

        // Endpoints evaluate to 0 and 1 exactly
        assertEquals(0f, cfg.closePositionCurve.evaluate(0f), 0.001f)
        assertEquals(1f, cfg.closePositionCurve.evaluate(1f), 0.001f)
        // Close position curve has subtle initial anticipation (< 0) at t=0.005f and overshoots (> 1.015) before settling
        assertTrue(cfg.closePositionCurve.evaluate(0.005f) < 0f)
        val sampledClosePos = (1..40).map { i -> cfg.closePositionCurve.evaluate(i / 40f) }
        assertTrue(sampledClosePos.maxOrNull()!! > 1.015f)
        // Close width curve snaps early and gently overshoots (> 1.001) before settling
        assertTrue(cfg.closeWidthCurve.evaluate(0.25f) > 0.5f)
        val sampledCloseWidth = (1..40).map { i -> cfg.closeWidthCurve.evaluate(i / 40f) }
        assertTrue(sampledCloseWidth.maxOrNull()!! > 1.001f)

        val rectMid = cfg.computeMorphedRect(
            startRect = RectF(100f, 1600f, 240f, 1740f),
            screenW = 1080f,
            screenH = 2400f,
            progress = 0.5f,
            isClosing = false
        )
        assertTrue(rectMid.width() > 200f && rectMid.height() > 200f)
    }

    @Test
    fun `double tapping same app during opening fires launch without resetting or leaving stuck window`() {
        val testScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        try {
            val controller = AppTransitionController(testScope)
            val app = InstalledApp(
                packageName = "com.example.demo",
                activityName = "com.example.demo.Main",
                label = "Demo App",
                userHandle = Process.myUserHandle(),
                userSerialNumber = 0L,
                isSystemApp = false,
                sectionChar = 'D'
            )
            var launchCount = 0
            // 1st tap starts transition window
            controller.startOpen(
                app = app,
                icon = null,
                androidIconBitmap = null,
                surfaceColorArgb = Color.BLACK,
                sourceBounds = Rect(10, 20, 110, 120),
                config = AnimationConfig.USER_BEZIER_PRESET,
                onReadyToLaunchApp = {
                    launchCount++
                    true
                }
            )
            assertEquals(1, controller.activeWindows.size)
            assertEquals(TransitionPhase.OPENING, controller.phase)

            // Rapid 2nd tap while OPENING executes deferred external launch immediately without spawning duplicate
            controller.startOpen(
                app = app,
                icon = null,
                androidIconBitmap = null,
                surfaceColorArgb = Color.BLACK,
                sourceBounds = Rect(10, 20, 110, 120),
                config = AnimationConfig.USER_BEZIER_PRESET,
                onReadyToLaunchApp = {
                    launchCount++
                    true
                }
            )
            assertEquals(1, controller.activeWindows.size)
            assertEquals(1, launchCount)

            // When appLaunchAnimationEnabled = false, launches instantly with 0 overlay windows
            controller.startOpen(
                app = app,
                icon = null,
                androidIconBitmap = null,
                surfaceColorArgb = Color.BLACK,
                sourceBounds = Rect(10, 20, 110, 120),
                config = AnimationConfig(appLaunchAnimationEnabled = false),
                onReadyToLaunchApp = {
                    launchCount++
                    true
                }
            )
            assertEquals(0, controller.activeWindows.size)
            assertEquals(2, launchCount)
        } finally {
            testScope.cancel()
        }
    }

    @Test
    fun `liquid glass config resolves easy depth toggle and advanced 6 sliders and roundtrips json`() {
        val easyOff = LiquidGlassConfig(
            isAdvancedMode = false,
            easyTransparency = 0.72f,
            easyBlur = 0.55f,
            enableDepth = false
        ).resolveEffective()
        assertFalse(easyOff.depthEnabled)
        assertEquals(0f, easyOff.refraction, 0.001f)
        assertEquals(0f, easyOff.depth, 0.001f)
        assertEquals(0.72f, easyOff.transparency, 0.001f)

        val advanced = LiquidGlassConfig(
            isAdvancedMode = true,
            easyTransparency = 0.44f,
            refraction = 0.85f,
            blur = 0.62f,
            highlight = 0.78f,
            refractionHeight = 0.66f,
            vibrancy = 0.90f,
            depth = 0.74f
        )
        val effAdv = advanced.resolveEffective()
        assertTrue(effAdv.depthEnabled)
        assertEquals(0.85f, effAdv.refraction, 0.001f)
        assertEquals(0.62f, effAdv.blur, 0.001f)
        assertEquals(0.78f, effAdv.highlight, 0.001f)
        assertEquals(0.66f, effAdv.refractionHeight, 0.001f)
        assertEquals(0.90f, effAdv.vibrancy, 0.001f)
        assertEquals(0.74f, effAdv.depth, 0.001f)

        val cust = CustomizationConfig(liquidGlass = advanced)
        val parsed = CustomizationConfig.fromJsonString(cust.toJsonString())
        assertNotNull(parsed)
        assertTrue(parsed!!.liquidGlass.isAdvancedMode)
        assertEquals(0.85f, parsed.liquidGlass.refraction, 0.001f)
        assertEquals(0.90f, parsed.liquidGlass.vibrancy, 0.001f)
        assertEquals(0.74f, parsed.liquidGlass.depth, 0.001f)
    }

    @Test
    fun `home 3d asteroid projection scales with inverse depth and shifts strongly on near tilt`() {
        val nearRock = Asteroid3DParticle(
            spriteIndex = 0,
            laneFraction = 0f,
            phaseOffset = 0.5f,
            depthZ = 0.56f,
            speed = 0.01f,
            baseSizeDp = 30f,
            spinOffsetDeg = 0f,
            spinDegPerSec = 5f,
            tumblePhase = 0f,
            tumbleSpeedRad = 0.4f,
            alpha = 1f,
            tierMinQuality = 0
        )
        val farRock = nearRock.copy(depthZ = 1.75f)

        val nearRest = projectAsteroid3D(nearRock, 1080f, 2400f, 3f, 0f, 0f, 0f, tiltX = 0f, tiltY = 0f)
        val farRest = projectAsteroid3D(farRock, 1080f, 2400f, 3f, 0f, 0f, 0f, tiltX = 0f, tiltY = 0f)
        assertTrue(nearRest.projectedSizePx > farRest.projectedSizePx * 2f)

        val nearTilted = projectAsteroid3D(nearRock, 1080f, 2400f, 3f, 0f, 0f, 0f, tiltX = 1f, tiltY = 0.5f)
        val farTilted = projectAsteroid3D(farRock, 1080f, 2400f, 3f, 0f, 0f, 0f, tiltX = 1f, tiltY = 0.5f)
        val nearShift = kotlin.math.abs(nearTilted.screenX - nearRest.screenX)
        val farShift = kotlin.math.abs(farTilted.screenX - farRest.screenX)
        assertTrue(nearShift > farShift * 2f)
    }

    @Test
    fun `icon pack shape detector classifies square padded square circle teardrop and adw masks`() {
        fun makeMaskBitmap(size: Int, drawFn: (android.graphics.Canvas, android.graphics.Paint) -> Unit): Bitmap {
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = android.graphics.Paint.Style.FILL
            }
            drawFn(canvas, paint)
            return bmp
        }

        // 1. Full square with slight 4px rounded corner
        val squareBmp = makeMaskBitmap(96) { canvas, paint ->
            canvas.drawRoundRect(RectF(4f, 4f, 92f, 92f), 4f, 4f, paint)
        }
        val sqResult = com.example.data.system.IconPackShapeDetector.detectFromBitmaps(
            bitmaps = listOf(squareBmp),
            sourceLabel = "Unit test square"
        )
        assertEquals(com.example.data.system.DetectedShapeCategory.SQUARE, sqResult.category)
        assertTrue(sqResult.confidence >= 0.7f)

        // 2. Padded inner square (~76% fill fraction inside transparent margin) still detects as SQUARE
        val paddedSquareBmp = makeMaskBitmap(100) { canvas, paint ->
            canvas.drawRoundRect(RectF(12f, 12f, 88f, 88f), 4f, 4f, paint)
        }
        val paddedSqResult = com.example.data.system.IconPackShapeDetector.detectFromBitmaps(
            bitmaps = listOf(paddedSquareBmp),
            sourceLabel = "Unit test padded square"
        )
        assertEquals(com.example.data.system.DetectedShapeCategory.SQUARE, paddedSqResult.category)

        // 3. Circle
        val circleBmp = makeMaskBitmap(96) { canvas, paint ->
            canvas.drawCircle(48f, 48f, 44f, paint)
        }
        val circleResult = com.example.data.system.IconPackShapeDetector.detectFromBitmaps(
            bitmaps = listOf(circleBmp),
            sourceLabel = "Unit test circle"
        )
        assertEquals(com.example.data.system.DetectedShapeCategory.CIRCLE, circleResult.category)
        assertTrue(circleResult.confidence >= 0.7f)

        // 4. Teardrop pointing Bottom-End (3 rounded corners + 1 sharp bottom-right corner)
        val teardropBeBmp = makeMaskBitmap(96) { canvas, paint ->
            val path = android.graphics.Path().apply {
                addRoundRect(
                    RectF(6f, 6f, 90f, 90f),
                    floatArrayOf(42f, 42f, 42f, 42f, 4f, 4f, 42f, 42f),
                    android.graphics.Path.Direction.CW
                )
            }
            canvas.drawPath(path, paint)
        }
        val teardropBeResult = com.example.data.system.IconPackShapeDetector.detectFromBitmaps(
            bitmaps = listOf(teardropBeBmp),
            sourceLabel = "Unit test teardrop BE"
        )
        assertEquals(com.example.data.system.DetectedShapeCategory.TEARDROP, teardropBeResult.category)
        assertEquals(com.example.data.system.TeardropCorner.BOTTOM_END, teardropBeResult.teardropCorner)

        // 5. Teardrop pointing Bottom-Start
        val teardropBsBmp = makeMaskBitmap(96) { canvas, paint ->
            val path = android.graphics.Path().apply {
                addRoundRect(
                    RectF(6f, 6f, 90f, 90f),
                    floatArrayOf(42f, 42f, 42f, 42f, 42f, 42f, 4f, 4f),
                    android.graphics.Path.Direction.CW
                )
            }
            canvas.drawPath(path, paint)
        }
        val teardropBsResult = com.example.data.system.IconPackShapeDetector.detectFromBitmaps(
            bitmaps = listOf(teardropBsBmp),
            sourceLabel = "Unit test teardrop BS"
        )
        assertEquals(com.example.data.system.DetectedShapeCategory.TEARDROP, teardropBsResult.category)
        assertEquals(com.example.data.system.TeardropCorner.BOTTOM_START, teardropBsResult.teardropCorner)

        // 6. ADW inverted iconmask (opaque black ring around transparent inner circle cutout)
        val adwMaskBmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val adwCanvas = android.graphics.Canvas(adwMaskBmp)
        adwCanvas.drawColor(Color.BLACK)
        val clearPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        }
        adwCanvas.drawCircle(48f, 48f, 40f, clearPaint)
        val adwAnalysis = com.example.data.system.IconPackShapeDetector.analyzeBitmapShape(
            bitmap = adwMaskBmp,
            isAdwMask = true
        )
        assertNotNull(adwAnalysis)
        assertEquals(com.example.data.system.DetectedShapeCategory.CIRCLE, adwAnalysis!!.category)

        listOf(squareBmp, paddedSquareBmp, circleBmp, teardropBeBmp, teardropBsBmp, adwMaskBmp).forEach {
            it.recycle()
        }
    }

    @Test
    fun `customization config resolves match pack teardrop corner and explicit shape overrides`() {
        val detectedTeardrop = com.example.data.system.IconPackShapeResult(
            category = com.example.data.system.DetectedShapeCategory.TEARDROP,
            teardropCorner = com.example.data.system.TeardropCorner.BOTTOM_START,
            estimatedCornerPercent = 34,
            confidence = 0.91f,
            source = "Pack mask",
            sampleCount = 1
        )
        val autoCfg = CustomizationConfig(iconShapeMask = IconShapeMask.MATCH_PACK)
        assertEquals(IconShapeMask.TEARDROP, autoCfg.resolvedEffectiveMask(detectedTeardrop))
        assertEquals(
            com.example.data.system.TeardropCorner.BOTTOM_START,
            autoCfg.resolvedTeardropCorner(detectedTeardrop)
        )
        assertNotNull(autoCfg.resolvedIconShape(detectedTeardrop))
        assertEquals(34, autoCfg.resolvedIconCornerPercent(detectedTeardrop))

        // Explicit SQUARE override ignores detected teardrop
        val squareCfg = CustomizationConfig(iconShapeMask = IconShapeMask.SQUARE)
        assertEquals(IconShapeMask.SQUARE, squareCfg.resolvedEffectiveMask(detectedTeardrop))
        assertEquals(6, squareCfg.resolvedIconCornerPercent(detectedTeardrop))
        assertNotNull(squareCfg.resolvedIconShape(detectedTeardrop))

        // JSON serialization preserves MATCH_PACK and SQUARE
        val parsedSquare = CustomizationConfig.fromJsonString(squareCfg.toJsonString())
        assertNotNull(parsedSquare)
        assertEquals(IconShapeMask.SQUARE, parsedSquare!!.iconShapeMask)

        val parsedAuto = CustomizationConfig.fromJsonString(autoCfg.toJsonString())
        assertNotNull(parsedAuto)
        assertEquals(IconShapeMask.MATCH_PACK, parsedAuto!!.iconShapeMask)
    }

    @Test
    fun `icon background extractor reports fill fraction and opaque frame presence accurately`() {
        // Padded 74x74 square inside 100x100 bitmap
        val paddedSquare = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        val c1 = android.graphics.Canvas(paddedSquare)
        val p1 = android.graphics.Paint().apply { color = Color.rgb(42, 130, 240) }
        c1.drawRect(13f, 13f, 87f, 87f, p1)
        val paddedStyle = com.example.data.system.IconBackgroundExtractor.extractFromBitmap(paddedSquare)
        assertTrue(paddedStyle.hasOpaqueFrame)
        assertTrue(paddedStyle.contentFillFraction in 0.70f..0.82f)

        // Small unframed center glyph (e.g., thin diagonal cross with mostly transparent interior)
        val unframedGlyph = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        val c2 = android.graphics.Canvas(unframedGlyph)
        val p2 = android.graphics.Paint().apply {
            color = Color.WHITE
            strokeWidth = 6f
        }
        c2.drawLine(28f, 28f, 72f, 72f, p2)
        c2.drawLine(72f, 28f, 28f, 72f, p2)
        val glyphStyle = com.example.data.system.IconBackgroundExtractor.extractFromBitmap(unframedGlyph)
        assertFalse(glyphStyle.hasOpaqueFrame)

        paddedSquare.recycle()
        unframedGlyph.recycle()
    }
}

