package dev.tripmory.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tripmory.core.data.trips.HiddenTripsRepository
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HiddenTripUi(
    val tripId: String,
    val title: String,
    val hiddenAt: Instant,
)

data class SettingsUiState(
    val loading: Boolean = true,
    val hiddenTrips: List<HiddenTripUi> = emptyList(),
)

sealed interface SettingsEvent {
    data object TripRestored : SettingsEvent
    data object RestoreFailed : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val hiddenTripsRepository: HiddenTripsRepository,
) : ViewModel() {
    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = hiddenTripsRepository.observeHiddenTrips()
        .map { hiddenTrips ->
            SettingsUiState(
                loading = false,
                hiddenTrips = hiddenTrips.map { trip ->
                    HiddenTripUi(
                        tripId = trip.tripId,
                        title = trip.title,
                        hiddenAt = trip.hiddenAt,
                    )
                },
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun restoreTrip(tripId: String) {
        viewModelScope.launch {
            try {
                hiddenTripsRepository.restoreTrip(tripId)
                _events.send(SettingsEvent.TripRestored)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(SettingsEvent.RestoreFailed)
            }
        }
    }
}
