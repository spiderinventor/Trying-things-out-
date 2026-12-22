package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FormaNavigationTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun tapAllNavTabsAndCenterPlus_noCrash() {
        composeRule.waitForIdle()

        // Tap Studio tab (triggers horizontal scroll + squircle spring animation)
        composeRule.onNodeWithTag("nav_tab_studio").performClick()
        composeRule.mainClock.advanceTimeBy(150)
        composeRule.mainClock.advanceTimeBy(350)
        composeRule.mainClock.advanceTimeBy(800)
        composeRule.waitForIdle()

        // Tap Library tab (bridges across center '+' button)
        composeRule.onNodeWithTag("nav_tab_library").performClick()
        composeRule.mainClock.advanceTimeBy(400)
        composeRule.mainClock.advanceTimeBy(800)
        composeRule.waitForIdle()

        // Tap Theme tab
        composeRule.onNodeWithTag("nav_tab_theme").performClick()
        composeRule.mainClock.advanceTimeBy(600)
        composeRule.waitForIdle()

        // Tap Center Plus button
        composeRule.onNodeWithTag("nav_center_plus_button").performClick()
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.waitForIdle()

        // Select a widget kind from QuickCreate sheet to jump into Studio
        composeRule.onNodeWithTag("quick_create_kind_atmosphere").performClick()
        composeRule.mainClock.advanceTimeBy(800)
        composeRule.waitForIdle()
    }
}
