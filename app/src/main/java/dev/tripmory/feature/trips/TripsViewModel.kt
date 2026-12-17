package dev.tripmory.feature.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tripmory.core.data.scan.ScanRepository
import dev.tripmory.core.data.scan.ScanRun
import dev.tripmory.core.data.scan.ScanRunState
import dev.tripmory.core.data.scan.ScanSummary
import dev.tripmory.core.domain.scan.ScanDateRanges
import dev.tripmory.core.domain.scan.ScanRangePreset
import dev.tripmory.core.domain.trip.TripTitleFormatter
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TripCardUi(
    val id: String,
    val title: String,
    val dayCount: Int,
    val photoCount: Int,
    val coverContentUri: String?,
)

data class TripsUiState(
    val loading: Boolean = true,
    val selectedPreset: ScanRangePreset = ScanRangePreset.THREE_MONTHS,
    val trips: List<TripCardUi> = emptyList(),
    val scanSummary: ScanSummary? = null,
    val scanRun: ScanRun? = null,
    val isStartingScan: Boolean = false,
) {
    val isScanning: Boolean
        get() = isStartingScan ||
            scanRun?.state == ScanRunState.ENQUEUED ||
            scanRun?.state == ScanRunState.RUNNING
}

@HiltViewModel
class TripsViewModel @Inject constructor(
    private val scanRepository: ScanRepository,
) : ViewModel() {
    private val selectedPreset = MutableStateFlow(ScanRangePreset.THREE_MONTHS)
    private val startingScan = MutableStateFlow(false)

    val uiState: StateFlow<TripsUiState> = combine(
        scanRepository.observeTrips(),
        scanRepository.observeCurrentScan(),
        scanRepository.observeLatestScanRun(),
        selectedPreset,
        startingScan,
    ) { trips, currentScan, scanRun, preset, isStarting ->
        val zoneId = ZoneId.systemDefault()
        TripsUiState(
            loading = false,
            selectedPreset = preset,
            trips = trips.map { trip ->
                TripCardUi(
                    id = trip.id,
                    title = trip.title ?: TripTitleFormatter.fallbackTitle(
                        startAt = trip.startAt,
                        endAt = trip.endAt,
                        zoneId = zoneId,
                    ),
                    dayCount = trip.dayCount,
                    photoCount = trip.photoCount,
                    coverContentUri = trip.coverContentUri,
                )
            },
            scanSummary = currentScan,
            scanRun = scanRun,
            isStartingScan = isStarting,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TripsUiState(),
    )

    fun onPresetSelected(preset: ScanRangePreset) {
        if (uiState.value.isScanning) return
        selectedPreset.value = preset
    }

    fun startScan() {
        if (startingScan.value || uiState.value.isScanning) return

        startingScan.value = true
        try {
            val range = ScanDateRanges.rangeFor(
                preset = selectedPreset.value,
                now = Instant.now(),
                zoneId = ZoneId.systemDefault(),
            )
            scanRepository.startScan(range)
        } finally {
            startingScan.value = false
        }
    }

    fun cancelScan() {
        scanRepository.cancelScan()
    }
}
