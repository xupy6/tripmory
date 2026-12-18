package dev.tripmory.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = IosBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = Color(0xFF003E7A),
    inversePrimary = IosBlueDark,
    secondary = IosSecondaryLabel,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5F1FF),
    onSecondaryContainer = Color(0xFF003E7A),
    tertiary = Color(0xFF5856D6),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE8E7FF),
    onTertiaryContainer = Color(0xFF1E1B58),
    background = IosBackground,
    onBackground = IosLabel,
    surface = IosSurface,
    onSurface = IosLabel,
    surfaceVariant = IosSecondaryBackground,
    onSurfaceVariant = IosSecondaryLabel,
    surfaceTint = Color.Transparent,
    inverseSurface = Color(0xFF1C1C1E),
    inverseOnSurface = Color.White,
    error = IosRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFE5E3),
    onErrorContainer = Color(0xFF8B0000),
    outline = IosOpaqueSeparator,
    outlineVariant = IosSeparator,
    scrim = Color.Black,
    surfaceBright = Color.White,
    surfaceDim = IosSeparator,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = IosTertiaryBackground,
    surfaceContainer = IosSecondaryBackground,
    surfaceContainerHigh = Color(0xFFEDEDF0),
    surfaceContainerHighest = IosSeparator,
)

private val DarkColors = darkColorScheme(
    primary = IosBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0A2A4A),
    onPrimaryContainer = Color(0xFFB8DBFF),
    inversePrimary = IosBlue,
    secondary = IosSecondaryLabelDark,
    onSecondary = Color.Black,
    secondaryContainer = IosSecondaryBackgroundDark,
    onSecondaryContainer = Color(0xFFE5E5EA),
    tertiary = Color(0xFF5E5CE6),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF2E2C6E),
    onTertiaryContainer = Color(0xFFE3E1FF),
    background = IosBackgroundDark,
    onBackground = IosLabelDark,
    surface = IosSurfaceDark,
    onSurface = IosLabelDark,
    surfaceVariant = IosSecondaryBackgroundDark,
    onSurfaceVariant = IosSecondaryLabelDark,
    surfaceTint = Color.Transparent,
    inverseSurface = Color(0xFFE5E5EA),
    inverseOnSurface = Color(0xFF1C1C1E),
    error = IosRedDark,
    onError = Color.White,
    errorContainer = Color(0xFF5A1A17),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF48484A),
    outlineVariant = IosSeparatorDark,
    scrim = Color.Black,
    surfaceBright = IosSecondaryBackgroundDark,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = IosSurfaceDark,
    surfaceContainer = IosSurfaceDark,
    surfaceContainerHigh = IosSecondaryBackgroundDark,
    surfaceContainerHighest = IosTertiaryBackgroundDark,
)

private val IosTypography = Typography(
    displayLarge = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold),
    displayMedium = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold),
    displaySmall = TextStyle(fontSize = 34.sp, lineHeight = 41.sp, fontWeight = FontWeight.Bold),
    headlineLarge = TextStyle(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium),
)

private val IosShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun TripmoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = IosTypography,
        shapes = IosShapes,
        content = content,
    )
}
