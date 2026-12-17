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
                SettingsEvent.TripRestored -> context.getString(R.string.settings_restore_feedback)
                SettingsEvent.RestoreFailed -> context.getString(R.string.settings_restore_failed)
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    SettingsScreen(
        uiState = uiState,
        onRestoreTrip = viewModel::restoreTrip,
    )
}
