package dev.tripmory.feature.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.tripmory.R
import dev.tripmory.core.domain.insights.SummaryPeriod
import dev.tripmory.ui.components.GlassPanel
import dev.tripmory.ui.components.GlassTabBarDefaults
import dev.tripmory.ui.components.IosCard
import dev.tripmory.ui.components.IosPill
import dev.tripmory.ui.components.IosPrimaryButton
import dev.tripmory.ui.components.IosSecondaryButton
import dev.tripmory.ui.components.IosScreenTitle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    uiState: InsightsUiState,
    onModeSelected: (SummaryMode) -> Unit,
    onPeriodSelected: (SummaryPeriod) -> Unit,
    onGenerateAi: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenYearReview: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAiKeyDialog by rememberSaveable { mutableStateOf(false) }

    if (uiState.loading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 12.dp,
            bottom = GlassTabBarDefaults.contentClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            IosScreenTitle(
                title = stringResource(R.string.insights_title),
                subtitle = stringResource(R.string.insights_subtitle),
            )
        }
        if (uiState.periods.isEmpty()) {
            item {
                GlassPanel(contentPadding = PaddingValues(18.dp)) {
                    Text(
                        text = stringResource(R.string.insights_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.insights_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@LazyColumn
        }
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IosPill(
                    text = stringResource(R.string.insights_mode_year),
                    selected = uiState.mode == SummaryMode.YEAR,
                    enabled = !uiState.generating,
                    onClick = { onModeSelected(SummaryMode.YEAR) },
                )
                IosPill(
                    text = stringResource(R.string.insights_mode_month),
                    selected = uiState.mode == SummaryMode.MONTH,
                    enabled = !uiState.generating,
                    onClick = { onModeSelected(SummaryMode.MONTH) },
                )
            }
        }
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                uiState.periods.forEach { period ->
                    IosPill(
                        text = period.label(),
                        selected = uiState.selectedPeriod == period,
                        enabled = !uiState.generating,
                        onClick = { onPeriodSelected(period) },
                    )
                }
            }
        }
        item {
            GlassPanel(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = stringResource(
                        R.string.insights_stats,
                        uiState.tripCount,
                        uiState.photoCount,
                        uiState.placeCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            IosCard(contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = stringResource(
                        if (uiState.source == SummarySource.AI) {
                            R.string.insights_source_ai
                        } else {
                            R.string.insights_source_local
                        },
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.summary,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        uiState.selectedPeriod?.takeIf { it.isYear }?.year?.let { year ->
            item {
                IosSecondaryButton(
                    text = stringResource(R.string.insights_open_year_review),
                    onClick = { onOpenYearReview(year) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (uiState.aiError) {
            item {
                Text(
                    text = stringResource(R.string.insights_ai_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        item {
            IosPrimaryButton(
                text = stringResource(
                    if (uiState.generating) R.string.insights_generating else R.string.insights_generate_ai,
                ),
                onClick = {
                    if (uiState.aiKeyConfigured) {
                        onGenerateAi()
                    } else {
                        showAiKeyDialog = true
                    }
                },
                enabled = !uiState.generating && uiState.selectedPeriod != null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Text(
                text = stringResource(R.string.insights_ai_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (showAiKeyDialog) {
        AlertDialog(
            onDismissRequest = { showAiKeyDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.insights_ai_key_title)) },
            text = { Text(stringResource(R.string.insights_ai_key_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAiKeyDialog = false
                        onOpenSettings()
                    },
                ) {
                    Text(stringResource(R.string.insights_ai_key_go))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAiKeyDialog = false }) {
                    Text(stringResource(R.string.insights_ai_key_offline))
                }
            },
        )
    }
}
