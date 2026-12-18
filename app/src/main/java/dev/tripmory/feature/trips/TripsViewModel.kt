package dev.tripmory.feature.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tripmory.core.data.collections.PhotoClassificationScheduler
import dev.tripmory.core.data.location.LocationEnrichmentScheduler
import dev.tripmory.core.data.scan.ScanRepository
import dev.tripmory.core.data.scan.ScanRun
import dev.tripmory.core.data.scan.ScanRunState
import dev.tripmory.core.data.scan.ScanSummary
import dev.tripmory.core.data.trips.HiddenTripsRepository
import dev.tripmory.core.domain.scan.ScanDateRanges
import dev.tripmory.core.domain.scan.ScanRangePreset
import dev.tripmory.core.domain.scan.ScanRangeSelection
import dev.tripmory.core.domain.trip.TripTitleFormatter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TripCardUi(
    val id: String,
    val title: String,
    val startAt: Instant,
    val endAt: Instant,
    val dayCount: Int,
    val photoCount: Int,
    val coverContentUri: String?,
    val photoContentUris: List<String>,
    val placeGroupCount: Int?,
    val locationCount: Int?,
)

data class TripsUiState(
    val loading: Boolean = true,
    val selectedRange: ScanRangeSelection = ScanRangeSelection.Preset(ScanRangePreset.THREE_MONTHS),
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

sealed interface TripsEvent {
    data object TripHidden : TripsEvent
    data object HideFailed : TripsEvent
}

@HiltViewModel
class TripsViewModel @Inject constructor(
    private val scanRepository: ScanRepository,
    private val hiddenTripsRepository: HiddenTripsRepository,
    private val locationEnrichmentScheduler: LocationEnrichmentScheduler,
    private val photoClassificationScheduler: PhotoClassificationScheduler,
) : ViewModel() {
    init {
        // Existing scans from before the free provider may still have unresolved
        // groups; resolve them automatically once network consent is present.
        viewModelScope.launch {
            runCatching { locationEnrichmentScheduler.enqueueIfReady() }
        }
        // Local, keyless photo classification; also re-runs after rule upgrades.
        runCatching { photoClassificationScheduler.enqueue() }
    }
    private val selectedRange = MutableStateFlow<ScanRangeSelection>(
        ScanRangeSelection.Preset(ScanRangePreset.THREE_MONTHS),
    )
    private val startingScan = MutableStateFlow(false)
    private val _events = Channel<TripsEvent>(Channel.BUFFERED)
    val events: Flow<TripsEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<TripsUiState> = combine(
        scanRepository.observeTrips(),
        scanRepository.observeCurrentScan(),
        scanRepository.observeLatestScanRun(),
        selectedRange,
        startingScan,
    ) { trips, currentScan, scanRun, range, isStarting ->
        val zoneId = ZoneId.systemDefault()
        TripsUiState(
            loading = false,
            selectedRange = range,
            trips = trips.map { trip ->
                TripCardUi(
                    id = trip.id,
                    title = trip.title ?: TripTitleFormatter.fallbackTitle(
                        startAt = trip.startAt,
                        endAt = trip.endAt,
                        zoneId = zoneId,
                    ),
                    startAt = trip.startAt,
                    endAt = trip.endAt,
                    dayCount = trip.dayCount,
                    photoCount = trip.photoCount,
                    coverContentUri = trip.coverContentUri,
                    photoContentUris = trip.previewContentUris,
                    placeGroupCount = trip.placeGroupCount,
                    locationCount = trip.locationCount,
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
        selectedRange.value = ScanRangeSelection.Preset(preset)
    }

    /**
     * Stores an explicit start/end date pair for the next scan. Both dates are
     * inclusive whole local days; reversed input is normalized so the range is
     * always valid (start <= end).
     */
    fun onCustomRangeSelected(startDate: LocalDate, endDateInclusive: LocalDate) {
        if (uiState.value.isScanning) return
        val start = if (endDateInclusive.isBefore(startDate)) endDateInclusive else startDate
        val end = if (endDateInclusive.isBefore(startDate)) startDate else endDateInclusive
        selectedRange.value = ScanRangeSelection.Custom(
            startDate = start,
            endDateInclusive = end,
        )
    }

    fun startScan() {
        if (startingScan.value || uiState.value.isScanning) return

        startingScan.value = true
        try {
            val range = ScanDateRanges.rangeFor(
                selection = selectedRange.value,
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

    fun hideTrip(trip: TripCardUi) {
        viewModelScope.launch {
            try {
                hiddenTripsRepository.hideTrip(
                    tripId = trip.id,
                    titleSnapshot = trip.title,
                    startAt = trip.startAt,
                    endAt = trip.endAt,
                )
                _events.send(TripsEvent.TripHidden)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(TripsEvent.HideFailed)
            }
        }
    }
}
