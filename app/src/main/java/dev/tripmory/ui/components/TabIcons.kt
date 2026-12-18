package dev.tripmory.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

// Outlined icons for the unselected bottom-tab state. Filled counterparts live
// in TripmoryApp so both variants of the same icon name never collide.
internal val TripsTabIcon: ImageVector get() = Icons.Outlined.Home
internal val FootprintTabIcon: ImageVector get() = Icons.Outlined.Place
internal val SettingsTabIcon: ImageVector get() = Icons.Outlined.Settings

// Four-square "collections" glyph; drawn locally to avoid a heavy icon pack.
private fun collectionGridIcon(filled: Boolean): ImageVector =
    ImageVector.Builder(
        name = "Collections",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = if (filled) SolidColor(Color.Black) else null,
            stroke = if (filled) null else SolidColor(Color.Black),
            strokeLineWidth = 2f,
        ) {
            moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
            moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
            moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
            moveTo(14f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(14f, 20f); close()
        }
    }.build()

internal val CollectionsTabIcon: ImageVector get() = collectionGridIcon(filled = false)
internal val CollectionsTabSelectedIcon: ImageVector get() = collectionGridIcon(filled = true)

// Four-point sparkle for the AI summary tab.
private fun summarySparkleIcon(filled: Boolean): ImageVector =
    ImageVector.Builder(
        name = "SummarySparkle",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(
            fill = if (filled) SolidColor(Color.Black) else null,
            stroke = if (filled) null else SolidColor(Color.Black),
            strokeLineWidth = 2f,
        ) {
            moveTo(12f, 3f)
            lineTo(14.2f, 9.8f)
            lineTo(21f, 12f)
            lineTo(14.2f, 14.2f)
            lineTo(12f, 21f)
            lineTo(9.8f, 14.2f)
            lineTo(3f, 12f)
            lineTo(9.8f, 9.8f)
            close()
        }
    }.build()

internal val SummaryTabIcon: ImageVector get() = summarySparkleIcon(filled = false)
internal val SummaryTabSelectedIcon: ImageVector get() = summarySparkleIcon(filled = true)
