package dev.tripmory.feature.collections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun CollectionsRoute(
    onOpenCollection: (String) -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CollectionsScreen(
        uiState = uiState,
        onOpenCollection = onOpenCollection,
    )
}
