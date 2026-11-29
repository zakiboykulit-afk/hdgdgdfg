package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import com.example.ui.components.LockScreenAndAodView
import com.example.ui.customization.CustomizationConfig
import com.example.ui.customization.SuperWallpaperPreset
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LockScreenDirectAodTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `double tap home to aod renders AOD directly without intermediate Lock Screen`() {
        composeRule.setContent {
            LockScreenAndAodView(
                config = CustomizationConfig(
                    superWallpaper = SuperWallpaperPreset.MOON,
                    aodEnabled = true
                ),
                startInAod = true,
                startScreenOff = false,
                animateEntryFromHome = true,
                hasExternalSuperWallpaperBackdrop = true,
                onUnlockToHome = {}
            )
        }
        // Frame 0 goes straight to AOD without showing Lock Screen shortcuts or clock drag handle
        composeRule.onNodeWithTag("lock_aod_screen").assertIsDisplayed()
        composeRule.onAllNodesWithTag("lock_left_shortcut").assertCountEquals(0)
        composeRule.onAllNodesWithTag("lock_clock_drag_handle").assertCountEquals(0)
    }
}
