package dev.tripmory.feature.moments

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.tripmory.feature.trips.PhotoUi
import dev.tripmory.feature.trips.PhotoCaptionViewModel
import dev.tripmory.feature.trips.TripPhotoViewer

@Composable
fun MomentsRoute(
    onOpenSettings: () -> Unit,
    viewModel: MomentsViewModel = hiltViewModel(),
    captionViewModel: PhotoCaptionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedPhoto by remember { mutableStateOf<PhotoUi?>(null) }
    MomentsScreen(
        uiState = uiState,
        onOptionSelected = viewModel::onOptionSelected,
        onGenerateAi = viewModel::generateAiCopy,
        onOpenSettings = onOpenSettings,
        onPhotoClick = { selectedPhoto = it },
    )
    selectedPhoto?.let { photo ->
        TripPhotoViewer(
            photo = photo,
            onDismiss = { selectedPhoto = null },
            captionViewModel = captionViewModel,
        )
    }
}
