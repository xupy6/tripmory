package dev.tripmory.feature.settings

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tripmory.R

@Composable
fun SettingsRoute(
    snackbarHostState: SnackbarHostState,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                SettingsEvent.TripRestored -> R.string.settings_restore_feedback
                SettingsEvent.RestoreFailed -> R.string.settings_restore_failed
                SettingsEvent.AmapKeySaved -> R.string.settings_amap_key_saved_feedback
                SettingsEvent.AmapKeyInvalidFormat -> R.string.settings_amap_key_invalid_feedback
                SettingsEvent.AmapKeySaveFailed -> R.string.settings_amap_key_save_failed
                SettingsEvent.AmapKeyCleared -> R.string.settings_amap_key_cleared_feedback
                SettingsEvent.AmapFailed -> R.string.settings_amap_failed_feedback
                SettingsEvent.AmapEnrichmentStarted -> R.string.settings_amap_enrichment_started
                SettingsEvent.AmapNotReady -> R.string.settings_amap_not_ready
                SettingsEvent.AiKeySaved -> R.string.settings_ai_key_saved_feedback
                SettingsEvent.AiKeyInvalidFormat -> R.string.settings_ai_key_invalid_feedback
                SettingsEvent.AiKeySaveFailed -> R.string.settings_ai_key_save_failed
                SettingsEvent.AiKeyCleared -> R.string.settings_ai_key_cleared_feedback
            }
            snackbarHostState.showSnackbar(context.getString(message))
        }
    }

    SettingsScreen(
        uiState = uiState,
        onRestoreTrip = viewModel::restoreTrip,
        onAmapKeyInputChanged = viewModel::onAmapKeyInputChanged,
        onSaveAmapKey = viewModel::saveAmapKey,
        onClearAmapKey = viewModel::clearAmapKey,
        onAmapConsentChanged = viewModel::setAmapConsent,
        onRetryLocationEnrichment = viewModel::retryLocationEnrichment,
        onAiKeyInputChanged = viewModel::onAiKeyInputChanged,
        onSaveAiKey = viewModel::saveAiKey,
        onClearAiKey = viewModel::clearAiKey,
    )
}
