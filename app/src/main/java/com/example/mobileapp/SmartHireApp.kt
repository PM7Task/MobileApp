package com.example.mobileapp

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.mobileapp.data.ThemeMode
import com.example.mobileapp.feature.settings.AppearanceScreen
import com.example.mobileapp.feature.settings.AppearanceViewModel
import com.example.mobileapp.feature.status.ServiceStatusRoute
import com.example.mobileapp.feature.status.ServiceStatusViewModel
import com.example.mobileapp.ui.theme.MobileAppTheme

private const val STATUS = "status"
private const val APPEARANCE = "appearance"

@Composable
internal fun SmartHireApp(
    service: ServiceStatusViewModel,
    appearance: AppearanceViewModel,
    onThemeApplied: (Boolean) -> Unit,
    onRefresh: () -> Unit,
) {
    val theme by appearance.theme.collectAsStateWithLifecycle()
    val darkTheme = when (theme) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val navigation = rememberNavController()
    SideEffect { onThemeApplied(darkTheme) }
    MobileAppTheme(darkTheme = darkTheme) {
        NavHost(navigation, startDestination = STATUS) {
            composable(STATUS) {
                ServiceStatusRoute(service, onRefresh) {
                    navigation.navigate(APPEARANCE) { launchSingleTop = true }
                }
            }
            composable(APPEARANCE) {
                val saveStatus by appearance.saveStatus.collectAsStateWithLifecycle()
                AppearanceScreen(
                    theme = theme,
                    saveStatus = saveStatus,
                    languageTag = AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag().orEmpty(),
                    onThemeSelected = appearance::selectTheme,
                    onLanguageSelected = { tag ->
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                    },
                    onBack = { navigation.popBackStack() },
                )
            }
        }
    }
}
