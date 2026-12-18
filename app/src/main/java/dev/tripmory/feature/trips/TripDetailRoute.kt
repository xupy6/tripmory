package dev.tripmory.feature.trips

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun TripDetailRoute(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlaceOnMap: (placeGroupId: String, label: String?) -> Unit,
    viewModel: TripDetailViewModel = hiltViewModel(),
    captionViewModel: PhotoCaptionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedPhoto by remember { mutableStateOf<PhotoUi?>(null) }

    TripDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onDaySelected = viewModel::onDaySelected,
        onPhotoClick = { selectedPhoto = it },
        onOpenSettings = onOpenSettings,
        onOpenPlaceOnMap = onOpenPlaceOnMap,
    )

    selectedPhoto?.let { photo ->
        TripPhotoViewer(
            photo = photo,
            onDismiss = { selectedPhoto = null },
            captionViewModel = captionViewModel,
        )
    }
}
