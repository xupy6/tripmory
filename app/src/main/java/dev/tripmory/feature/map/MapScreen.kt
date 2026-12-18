package dev.tripmory.feature.map

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tripmory.R
import dev.tripmory.ui.components.FloatingIconButton
import dev.tripmory.ui.components.GlassTabBarDefaults
import dev.tripmory.ui.components.IosCard
import dev.tripmory.ui.components.IosPill
import dev.tripmory.ui.components.IosPrimaryButton
import dev.tripmory.ui.components.IosScreenTitle
import dev.tripmory.ui.components.IosTextButton

@Composable
fun MapRoute(
    onOpenSettings: () -> Unit,
    viewModel: MapViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MapScreen(
        uiState = uiState,
        onYearSelected = viewModel::onYearSelected,
        onOpenSettings = onOpenSettings,
        onClearFocus = viewModel::clearFocus,
    )
}

@Composable
fun MapScreen(
    uiState: MapUiState,
    onYearSelected: (Int?) -> Unit,
    onOpenSettings: () -> Unit,
    onClearFocus: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val mapReady = uiState.amapReady && uiState.sdkState == MapSdkState.READY
    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        IosScreenTitle(
            title = stringResource(R.string.map_title),
            subtitle = stringResource(R.string.map_subtitle),
            // Leave room for the floating glass back button pinned by TripmoryApp.
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 64.dp),
        )

        when {
            uiState.loading -> MapCentered(modifier = Modifier.weight(1f)) {
                CircularProgressIndicator()
            }

            uiState.totalPointCount == 0 -> MapMessageCard(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.map_empty_title),
                body = stringResource(R.string.map_empty_body),
            )

            uiState.keyConfigured == null -> MapCentered(modifier = Modifier.weight(1f)) {
                CircularProgressIndicator()
            }

            else -> {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IosPill(
                            text = stringResource(R.string.map_year_all),
                            selected = uiState.selectedYear == null,
                            onClick = { onYearSelected(null) },
                        )
                        uiState.availableYears.forEach { year ->
                            IosPill(
                                text = stringResource(R.string.map_year_label, year),
                                selected = uiState.selectedYear == year,
                                onClick = { onYearSelected(year) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (uiState.selectedYear == null) {
                            stringResource(
                                R.string.map_summary_all,
                                uiState.trips.size,
                                uiState.visiblePointCount,
                            )
                        } else {
                            stringResource(
                                R.string.map_summary_year,
                                uiState.selectedYear,
                                uiState.trips.size,
                                uiState.visiblePointCount,
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!uiState.isOnline) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.map_offline),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (uiState.focusPlaceGroupId != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    start = 12.dp,
                                    top = 2.dp,
                                    bottom = 2.dp,
                                    end = 2.dp,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Place,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        R.string.map_focus_banner,
                                        uiState.focusLabel ?: stringResource(
                                            R.string.map_focus_unresolved,
                                        ),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                FloatingIconButton(
                                    icon = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.map_focus_clear),
                                    onClick = onClearFocus,
                                    size = 32.dp,
                                    iconSize = 16.dp,
                                )
                            }
                        }
                    }
                    if (!mapReady) {
                        val localNote = stringResource(
                            when {
                                uiState.sdkState == MapSdkState.FAILED -> R.string.map_local_note_error
                                uiState.sdkState == MapSdkState.NEEDS_RESTART ->
                                    R.string.map_local_note_restart
                                !uiState.amapReady && uiState.keyConfigured == true &&
                                    !uiState.consent -> R.string.map_local_note_consent
                                !uiState.amapReady -> R.string.map_local_note_setup
                                else -> R.string.map_local_note_loading
                            },
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = localNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            if (!uiState.amapReady || uiState.sdkState == MapSdkState.FAILED) {
                                FloatingIconButton(
                                    icon = Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.map_open_settings),
                                    onClick = onOpenSettings,
                                    size = 32.dp,
                                    iconSize = 16.dp,
                                )
                            }
                        }
                    }
                }
                val mapModifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = GlassTabBarDefaults.contentClearance,
                    )
                if (mapReady) {
                    FootprintMap(
                        trips = uiState.trips,
                        modifier = mapModifier,
                        focusPlaceGroupId = uiState.focusPlaceGroupId,
                    )
                } else {
                    LocalFootprintMap(
                        trips = uiState.trips,
                        focusPlaceGroupId = uiState.focusPlaceGroupId,
                        modifier = mapModifier,
                    )
                }
            }
        }
    }
}

private val MapUiState.amapReady: Boolean
    get() = keyConfigured == true && consent

@Composable
private fun MapCentered(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun MapMessageCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        IosCard {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    IosPrimaryButton(
                        text = actionLabel,
                        onClick = onAction,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
