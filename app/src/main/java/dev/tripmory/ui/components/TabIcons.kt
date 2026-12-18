package dev.tripmory.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

// Outlined icons for the unselected bottom-tab state. Filled counterparts live
// in TripmoryApp so both variants of the same icon name never collide.
internal val TripsTabIcon: ImageVector get() = Icons.Outlined.Home
internal val FootprintTabIcon: ImageVector get() = Icons.Outlined.Place
internal val SettingsTabIcon: ImageVector get() = Icons.Outlined.Settings
