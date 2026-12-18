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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
    )
}

@Composable
fun MapScreen(
    uiState: MapUiState,
    onYearSelected: (Int?) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.map_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.map_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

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

            !uiState.amapReady -> MapMessageCard(
                modifier = Modifier.weight(1f),
                title = stringResource(
                    when {
                        uiState.keyConfigured == false && uiState.consent -> R.string.map_no_key_title
                        uiState.keyConfigured == true && !uiState.consent ->
                            R.string.map_no_consent_title
                        else -> R.string.map_setup_title
                    },
                ),
                body = stringResource(
                    when {
                        uiState.keyConfigured == false && uiState.consent -> R.string.map_no_key_body
                        uiState.keyConfigured == true && !uiState.consent ->
                            R.string.map_no_consent_body
                        else -> R.string.map_setup_body
                    },
                ),
                actionLabel = stringResource(R.string.map_open_settings),
                onAction = onOpenSettings,
            )

            uiState.sdkState == MapSdkState.FAILED -> MapMessageCard(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.map_sdk_failed_title),
                body = stringResource(R.string.map_sdk_failed_body),
                actionLabel = stringResource(R.string.map_open_settings),
                onAction = onOpenSettings,
            )

            uiState.sdkState == MapSdkState.NEEDS_RESTART -> MapMessageCard(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.map_needs_restart_title),
                body = stringResource(R.string.map_needs_restart_body),
            )

            uiState.sdkState != MapSdkState.READY -> MapCentered(modifier = Modifier.weight(1f)) {
                CircularProgressIndicator()
            }

            else -> {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = uiState.selectedYear == null,
                            onClick = { onYearSelected(null) },
                            label = { Text(stringResource(R.string.map_year_all)) },
                        )
                        uiState.availableYears.forEach { year ->
                            FilterChip(
                                selected = uiState.selectedYear == year,
                                onClick = { onYearSelected(year) },
                                label = { Text(stringResource(R.string.map_year_label, year)) },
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
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.map_offline),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                FootprintMap(
                    trips = uiState.trips,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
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
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        ) {
            Column(
                modifier = Modifier.padding(PaddingValues(horizontal = 20.dp, vertical = 22.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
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
                    Button(onClick = onAction) {
                        Text(actionLabel)
                    }
                }
            }
        }
    }
}
