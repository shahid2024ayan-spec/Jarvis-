package com.openjarvis.assistant

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivitySmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeScreenLoadsAndProviderSettingsCanOpenAndClose() {
        composeRule.onNodeWithText("OPEN JARVIS").assertIsDisplayed()
        composeRule.onNodeWithText("AI Provider Settings").performClick()
        composeRule.onNodeWithText("Connect your model").assertIsDisplayed()
        composeRule.onNodeWithText("Back").performClick()
        composeRule.onNodeWithText("OPEN JARVIS").assertIsDisplayed()
    }

    @Test
    fun privateMemoryScreenCanOpenAndReturnHome() {
        composeRule.onNodeWithText("Private Memory & Notes").performClick()
        composeRule.onNodeWithText("Your notes, your control").assertIsDisplayed()
        composeRule.onNodeWithText("Back to Jarvis").performClick()
        composeRule.onNodeWithText("OPEN JARVIS").assertIsDisplayed()
    }
}
