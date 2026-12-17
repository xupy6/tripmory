package dev.tripmory.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = BrandBurgundy,
    onPrimary = Color.White,
    secondary = BrandMuted,
    onSecondary = Color.White,
    background = BrandCream,
    onBackground = BrandInk,
    surface = BrandSurface,
    onSurface = BrandInk,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB3BC),
    onPrimary = Color(0xFF5A0018),
    secondary = Color(0xFFE4C0C4),
    onSecondary = Color(0xFF3F2B2F),
    background = Color(0xFF1C1113),
    onBackground = Color(0xFFF5DDE0),
    surface = Color(0xFF231719),
    onSurface = Color(0xFFF5DDE0),
)

@Composable
fun TripmoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
