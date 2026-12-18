package dev.tripmory.feature.collections

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tripmory.core.data.collections.MemoryCollectionsRepository
import dev.tripmory.core.domain.place.LocationSource
import dev.tripmory.feature.trips.PhotoUi
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class CollectionDetailUiState(
    val loading: Boolean = true,
    @StringRes val titleRes: Int = dev.tripmory.R.string.collections_unknown_category,
    val photos: List<PhotoUi> = emptyList(),
)

@HiltViewModel
class CollectionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: MemoryCollectionsRepository,
) : ViewModel() {
    private val categoryId: String = savedStateHandle.get<String>("categoryId").orEmpty()
    private val zoneId = ZoneId.systemDefault()
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private val dateTimeFormat = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.ROOT)

    val uiState: StateFlow<CollectionDetailUiState> = repository.observeCategoryPhotos(categoryId)
        .map { rows ->
            CollectionDetailUiState(
                loading = false,
                titleRes = memoryCategoryTitleRes(categoryId),
                photos = rows.map { row ->
                    val takenAt = Instant.ofEpochMilli(row.takenAtEpochMs)
                    PhotoUi(
                        mediaId = row.mediaId,
                        contentUri = row.contentUri,
                        timeLabel = takenAt.atZone(zoneId).format(timeFormat),
                        dateTimeLabel = takenAt.atZone(zoneId).format(dateTimeFormat),
                        locationSource = if (row.placeLabel != null) {
                            LocationSource.EXACT
                        } else {
                            LocationSource.UNKNOWN
                        },
                        placeLabel = row.placeLabel,
                    )
                },
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CollectionDetailUiState(),
        )
}
