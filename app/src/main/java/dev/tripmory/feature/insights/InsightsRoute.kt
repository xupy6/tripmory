package dev.tripmory.feature.insights

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun InsightsRoute(
    onOpenSettings: () -> Unit,
    onOpenYearReview: (Int) -> Unit,
    viewModel: InsightsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    InsightsScreen(
        uiState = uiState,
        onModeSelected = viewModel::onModeSelected,
        onPeriodSelected = viewModel::onPeriodSelected,
        onGenerateAi = viewModel::generateAiSummary,
        onOpenSettings = onOpenSettings,
        onOpenYearReview = onOpenYearReview,
    )
}
