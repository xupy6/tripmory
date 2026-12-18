package dev.tripmory.feature.trips

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tripmory.core.data.settings.AmapSettingsRepository
import dev.tripmory.core.data.trips.TripDetailRepository
import dev.tripmory.core.domain.place.PlaceLabelStatus
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AmapSetupHint {
    NO_KEY,
    NO_CONSENT,
    NO_KEY_OR_CONSENT,
}

data class TripDetailUiState(
    val loading: Boolean = true,
    val trip: TripDetailUi? = null,
    val selectedDayIndex: Int = 0,
    val amapHint: AmapSetupHint? = null,
)

@HiltViewModel
class TripDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: TripDetailRepository,
    private val amapSettingsRepository: AmapSettingsRepository,
) : ViewModel() {
    private val tripId: String = requireNotNull(savedStateHandle.get<String>("tripId"))

    private val selectedDayIndex = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            try {
                amapSettingsRepository.refreshApiKeyConfigured()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The setup hint stays hidden until the key state is known.
            }
        }
    }

    val uiState: StateFlow<TripDetailUiState> = combine(
        repository.observeTripDetail(tripId),
        selectedDayIndex,
        amapSettingsRepository.apiKeyConfigured,
        amapSettingsRepository.amapConsent,
    ) { detail, requestedIndex, keyConfigured, amapConsent ->
        if (detail == null) {
            TripDetailUiState(
                loading = false,
                trip = null,
                selectedDayIndex = 0,
                amapHint = null,
            )
        } else {
            val trip = TripTimelineMapper.build(detail, ZoneId.systemDefault())
            val selected = if (trip.days.isEmpty()) {
                0
            } else {
                requestedIndex.coerceIn(0, trip.days.lastIndex)
            }
            val hasUnresolvedGroups = detail.placeGroups.values.any { group ->
                group.labelStatus == PlaceLabelStatus.UNRESOLVED
            }
            val amapHint = when {
                !hasUnresolvedGroups || keyConfigured == null -> null
                keyConfigured && amapConsent -> null
                !keyConfigured && !amapConsent -> AmapSetupHint.NO_KEY_OR_CONSENT
                !keyConfigured -> AmapSetupHint.NO_KEY
                else -> AmapSetupHint.NO_CONSENT
            }
            TripDetailUiState(
                loading = false,
                trip = trip,
                selectedDayIndex = selected,
                amapHint = amapHint,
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
