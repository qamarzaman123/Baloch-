package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.ui.VoiceBossUiState
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.theme.VoiceBossTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name matches Voice Boss`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Voice Boss", appName)
    }

    @Test
    fun `home screen displays mic button and transcript cards`() {
        var micClicked = false
        composeTestRule.setContent {
            VoiceBossTheme {
                HomeScreen(
                    uiState = VoiceBossUiState(
                        lastTranscript = "Rehan ko Call karo",
                        lastActionText = "Rehan ko call laga di",
                        lastActionSuccess = true
                    ),
                    onMicClick = { micClicked = true },
                    onToggleAlwaysListening = {},
                    onOpenSetup = {},
                    onRunSampleCommand = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mic_main_button").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("you_said_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("boss_action_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("always_listening_switch").performScrollTo().assertIsDisplayed()
        assertTrue(micClicked)
    }

    @Test
    fun `setup screen exposes accessibility and permission buttons`() {
        var a11yOpened = false
        composeTestRule.setContent {
            VoiceBossTheme {
                SetupScreen(
                    uiState = VoiceBossUiState(),
                    onRequestMic = {},
                    onRequestContacts = {},
                    onRequestCallPhone = {},
                    onRequestNotifications = {},
                    onOpenAccessibilitySettings = { a11yOpened = true },
                    onOpenAppInfo = {},
                    onSelectLanguage = {},
                    onToggleTts = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("perm_accessibility_btn").assertIsDisplayed().performClick()
        assertTrue(a11yOpened)
    }
}
