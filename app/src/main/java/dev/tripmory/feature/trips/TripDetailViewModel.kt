package dev.tripmory.feature.trips

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tripmory.core.data.trips.TripDetailRepository
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TripDetailUiState(
    val loading: Boolean = true,
    val trip: TripDetailUi? = null,
    val selectedDayIndex: Int = 0,
)

@HiltViewModel
class TripDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: TripDetailRepository,
) : ViewModel() {
    private val tripId: String = requireNotNull(savedStateHandle.get<String>("tripId"))

    private val selectedDayIndex = MutableStateFlow(0)

    val uiState: StateFlow<TripDetailUiState> = combine(
        repository.observeTripDetail(tripId),
        selectedDayIndex,
    ) { detail, requestedIndex ->
        if (detail == null) {
            TripDetailUiState(
                loading = false,
                trip = null,
                selectedDayIndex = 0,
            )
        } else {
            val trip = TripTimelineMapper.build(detail, ZoneId.systemDefault())
            val selected = if (trip.days.isEmpty()) {
                0
            } else {
                requestedIndex.coerceIn(0, trip.days.lastIndex)
            }
            TripDetailUiState(
                loading = false,
                trip = trip,
                selectedDayIndex = selected,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TripDetailUiState(),
    )

    fun onDaySelected(index: Int) {
        if (index >= 0) selectedDayIndex.value = index
    }
}
