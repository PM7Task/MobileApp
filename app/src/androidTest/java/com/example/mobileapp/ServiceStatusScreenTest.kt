package com.example.mobileapp

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.example.mobileapp.domain.ServiceStatus
import com.example.mobileapp.feature.status.ServiceStatusScreen
import com.example.mobileapp.feature.status.StatusUiState
import com.example.mobileapp.ui.theme.MobileAppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ServiceStatusScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun displaysAnOfflineResultAndOffersRetry() {
        var retries = 0
        compose.setContent {
            MobileAppTheme {
                ServiceStatusScreen(StatusUiState.Result(ServiceStatus.Offline), onRefresh = { retries++ })
            }
        }
        compose.onNodeWithText(context.getString(R.string.status_offline)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.check_connection)).performClick()
        compose.runOnIdle { assertEquals(1, retries) }
    }

    @Test
    fun disablesRefreshWhileChecking() {
        compose.setContent {
            MobileAppTheme {
                ServiceStatusScreen(StatusUiState.Checking, onRefresh = {})
            }
        }
        compose.onNodeWithText(context.getString(R.string.check_connection)).assertIsNotEnabled()
    }

    @Test
    fun displaysARequestActionWhenLocalPermissionIsMissing() {
        var requests = 0
        compose.setContent {
            MobileAppTheme {
                ServiceStatusScreen(
                    StatusUiState.Result(ServiceStatus.LocalPermissionRequired),
                    onRefresh = { requests++ },
                )
            }
        }
        compose.onNodeWithText(context.getString(R.string.status_local_permission)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.allow_local_network)).performClick()
        compose.runOnIdle { assertEquals(1, requests) }
    }
}
