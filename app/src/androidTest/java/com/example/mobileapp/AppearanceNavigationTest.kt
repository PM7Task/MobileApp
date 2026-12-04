package com.example.mobileapp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.mobileapp.data.AppearancePreferences
import com.example.mobileapp.data.ThemeMode
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class AppearanceNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun opensSettingsPersistsThemeAndReturnsToSignIn() {
        val preferences = AppearancePreferences(compose.activity.applicationContext)
        try {
            compose.onNodeWithText(compose.activity.getString(R.string.appearance_open)).performScrollTo().performClick()
            compose.onNodeWithText(compose.activity.getString(R.string.appearance_title)).assertIsDisplayed()
            val dark = compose.activity.getString(R.string.appearance_dark)
            compose.onNodeWithText(dark).performClick()
            compose.waitUntil(10_000) {
                compose.onAllNodes(hasText(dark) and isSelected()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(dark).assertIsSelected()
            compose.activityRule.scenario.recreate()
            compose.waitUntil(10_000) {
                compose.onAllNodes(hasText(dark) and isSelected()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText(dark).assertIsSelected()
            compose.onNodeWithText(compose.activity.getString(R.string.appearance_back)).performClick()
            compose.onNodeWithText(compose.activity.getString(R.string.auth_login)).assertIsDisplayed()
        } finally {
            runBlocking { preferences.setTheme(ThemeMode.System) }
        }
    }
}
