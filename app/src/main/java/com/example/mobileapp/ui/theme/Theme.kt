package com.example.mobileapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF254B39),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDAE9DB),
    onPrimaryContainer = Color(0xFF173B29),
    secondary = Color(0xFF655026),
    tertiary = Color(0xFF355B73),
    tertiaryContainer = Color(0xFFFFE8B8),
    onTertiaryContainer = Color(0xFF4D380D),
    background = Color(0xFFF5F1E7),
    onBackground = Color(0xFF252B28),
    surface = Color.White,
    onSurface = Color(0xFF252B28),
    onSurfaceVariant = Color(0xFF47564C),
    outlineVariant = Color(0xFFCED6CC),
    errorContainer = Color(0xFFF9E2DC),
    onErrorContainer = Color(0xFF701F17),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB5D2BC),
    onPrimary = Color(0xFF183426),
    primaryContainer = Color(0xFF254B39),
    onPrimaryContainer = Color(0xFFD2EAD7),
    secondary = Color(0xFFDDC48B),
    tertiary = Color(0xFFA6CBE4),
    tertiaryContainer = Color(0xFF4D380D),
    onTertiaryContainer = Color(0xFFFFE8B8),
    background = Color(0xFF141C17),
    onBackground = Color(0xFFEAF0E9),
    surface = Color(0xFF202B24),
    onSurface = Color(0xFFEAF0E9),
    onSurfaceVariant = Color(0xFFC1CFC2),
    outlineVariant = Color(0xFF495B4F),
    errorContainer = Color(0xFF592723),
    onErrorContainer = Color(0xFFF9D5CE),
)

private val SmartHireShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun MobileAppTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        shapes = SmartHireShapes,
        content = content,
    )
}
