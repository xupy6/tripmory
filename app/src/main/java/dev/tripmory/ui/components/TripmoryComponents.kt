package dev.tripmory.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tripmory.ui.theme.GlassBorderBottomDark
import dev.tripmory.ui.theme.GlassBorderBottomLight
import dev.tripmory.ui.theme.GlassBorderTopDark
import dev.tripmory.ui.theme.GlassBorderTopLight
import dev.tripmory.ui.theme.GlassCardFillBottomDark
import dev.tripmory.ui.theme.GlassCardFillBottomLight
import dev.tripmory.ui.theme.GlassCardFillTopDark
import dev.tripmory.ui.theme.GlassCardFillTopLight
import dev.tripmory.ui.theme.GlassPillBorderDark
import dev.tripmory.ui.theme.GlassPillBorderLight
import dev.tripmory.ui.theme.GlassPillFillDark
import dev.tripmory.ui.theme.GlassPillFillLight
import dev.tripmory.ui.theme.GlassShadowDark
import dev.tripmory.ui.theme.GlassShadowLight

/**
 * Floating frosted-glass card: translucent white gradient fill, a specular
 * top-to-bottom edge highlight and a soft shadow. It intentionally has no
 * opaque card background so the ambient backdrop and content show through.
 */
@Composable
fun IosCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    shape: Shape = RoundedCornerShape(28.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val fill = Brush.verticalGradient(
        colors = if (dark) {
            listOf(GlassCardFillTopDark, GlassCardFillBottomDark)
        } else {
            listOf(GlassCardFillTopLight, GlassCardFillBottomLight)
        },
    )
    val borderBrush = Brush.verticalGradient(
        colors = if (dark) {
            listOf(GlassBorderTopDark, GlassBorderBottomDark)
        } else {
            listOf(GlassBorderTopLight, GlassBorderBottomLight)
        },
    )
    val shadowColor = if (dark) GlassShadowDark else GlassShadowLight
    val base = modifier
        .fillMaxWidth()
        .shadow(
            elevation = 10.dp,
            shape = shape,
            clip = false,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
        .clip(shape)
        .background(fill)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
    val contentModifier = if (onClick != null) {
        base.clickable(role = Role.Button, onClick = onClick)
    } else {
        base
    }
    Column(
        modifier = contentModifier.padding(contentPadding),
        content = content,
    )
}

/** Large, bold page title. The subtitle is optional so pages can stay minimal. */
@Composable
fun IosScreenTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Small gray section label above a glass card or list. */
@Composable
fun IosSectionHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 6.dp),
    )
}

/** Filled blue capsule button. */
@Composable
fun IosPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dark = isSystemInDarkTheme()
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 50.dp),
        shape = RoundedCornerShape(percent = 50),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        border = BorderStroke(
            width = 1.dp,
            color = Color.White.copy(alpha = if (dark) 0.14f else 0.3f),
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Frosted secondary capsule button with a blue label. */
@Composable
fun IosSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dark = isSystemInDarkTheme()
    val container = if (dark) GlassPillFillDark else GlassPillFillLight
    val border = if (dark) GlassPillBorderDark else GlassPillBorderLight
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(percent = 50),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = MaterialTheme.colorScheme.primary,
            disabledContainerColor = container.copy(alpha = 0.5f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        border = BorderStroke(width = 1.dp, color = border),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Plain blue (or muted/red) text button. */
@Composable
fun IosTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        contentPadding = contentPadding,
        colors = ButtonDefaults.textButtonColors(contentColor = color),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Frosted filter pill: blue when selected, translucent white otherwise. */
@Composable
fun IosPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val dark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(percent = 50)
    val background = if (selected) {
        MaterialTheme.colorScheme.primary
    } else if (dark) {
        GlassPillFillDark
    } else {
        GlassPillFillLight
    }
    val borderColor = if (selected) {
        Color.White.copy(alpha = 0.32f)
    } else if (dark) {
        GlassPillBorderDark
    } else {
        GlassPillBorderLight
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) contentColor else contentColor.copy(alpha = 0.45f),
            maxLines = 1,
        )
    }
}

/** Hairline divider in a subtle separator color. */
@Composable
fun IosDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 0.75.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}
