package dev.tripmory.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.tripmory.ui.theme.GlassAmbientBlue
import dev.tripmory.ui.theme.GlassAmbientBlueDark
import dev.tripmory.ui.theme.GlassAmbientLavender
import dev.tripmory.ui.theme.GlassAmbientMint
import dev.tripmory.ui.theme.GlassAmbientPeach
import dev.tripmory.ui.theme.GlassAmbientTealDark
import dev.tripmory.ui.theme.GlassAmbientVioletDark
import dev.tripmory.ui.theme.GlassBarFallbackDark
import dev.tripmory.ui.theme.GlassBarFallbackLight
import dev.tripmory.ui.theme.GlassBarTintDark
import dev.tripmory.ui.theme.GlassBarTintLight
import dev.tripmory.ui.theme.GlassBorderTopDark
import dev.tripmory.ui.theme.GlassBorderTopLight
import dev.tripmory.ui.theme.GlassPanelFillDark
import dev.tripmory.ui.theme.GlassPanelFillLight

/**
 * Dimensions shared by the floating glass tab bar, the screen content that has
 * to clear it and the Snackbar that sits above it. Keeping them in one place so
 * pages and the bar stay in sync.
 */
object GlassTabBarDefaults {
    val tabBarHeight = 56.dp
    val bottomGap = 12.dp
    val horizontalMargin = 20.dp

    /** Bottom content padding (above the navigation bar inset) for tab pages. */
    val contentClearance = 92.dp

    /** Distance from the bottom (above the navigation bar inset) for a Snackbar. */
    val snackbarClearance = 88.dp

    /** Distance from the bottom (above the navigation bar inset) when no bar is shown. */
    val snackbarClearanceWithoutBar = 16.dp
}

/**
 * Soft aurora-like backdrop drawn inside the Haze source layer. It is almost
 * white in light mode with faint blue/lavender/mint/peach glows, which gives the
 * translucent glass surfaces and the floating bar something to refract.
 */
@Composable
fun GlassBackdrop(modifier: Modifier = Modifier) {
    val dark = isSystemInDarkTheme()
    Canvas(modifier = modifier) {
        drawRect(color = if (dark) Color(0xFF000000) else Color(0xFFFFFFFF))
        if (dark) {
            glow(GlassAmbientBlueDark, anchor = Offset(0.06f, 0.0f), radiusFactor = 0.9f, alpha = 0.5f)
            glow(GlassAmbientVioletDark, anchor = Offset(0.98f, 0.06f), radiusFactor = 0.85f, alpha = 0.45f)
            glow(GlassAmbientTealDark, anchor = Offset(0.1f, 0.98f), radiusFactor = 0.9f, alpha = 0.35f)
        } else {
            glow(GlassAmbientBlue, anchor = Offset(0.0f, 0.0f), radiusFactor = 0.95f, alpha = 0.5f)
            glow(GlassAmbientLavender, anchor = Offset(1.0f, 0.04f), radiusFactor = 0.85f, alpha = 0.42f)
            glow(GlassAmbientMint, anchor = Offset(0.05f, 1.0f), radiusFactor = 0.9f, alpha = 0.32f)
            glow(GlassAmbientPeach, anchor = Offset(1.0f, 0.96f), radiusFactor = 0.8f, alpha = 0.3f)
        }
    }
}

private fun DrawScope.glow(color: Color, anchor: Offset, radiusFactor: Float, alpha: Float) {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
            center = Offset(size.width * anchor.x, size.height * anchor.y),
            radius = maxOf(size.width, size.height) * radiusFactor,
        ),
    )
}

/**
 * Lightweight frosted inset panel without a drop shadow, for secondary
 * information such as the day summary or an inline hint.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = isSystemInDarkTheme()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (dark) GlassPanelFillDark else GlassPanelFillLight)
            .border(
                width = 1.dp,
                color = if (dark) GlassBorderTopDark else GlassBorderTopLight,
                shape = shape,
            )
            .padding(contentPadding),
        content = content,
    )
}

/**
 * Haze style for the floating glass bar: transparent backing, 55% white tint,
 * a 24dp blur and a light noise grain. [HazeStyle.fallbackTint] is set
 * explicitly so Android 8-11 (which use a scrim instead of a RenderEffect) still
 * get a readable translucent bar instead of a fully transparent one.
 */
@Composable
fun rememberGlassHazeStyle(): HazeStyle {
    val dark = isSystemInDarkTheme()
    return remember(dark) {
        HazeStyle(
            backgroundColor = Color.Transparent,
            tint = HazeTint(if (dark) GlassBarTintDark else GlassBarTintLight),
            blurRadius = 24.dp,
            noiseFactor = 0.08f,
            fallbackTint = HazeTint(if (dark) GlassBarFallbackDark else GlassBarFallbackLight),
        )
    }
}
