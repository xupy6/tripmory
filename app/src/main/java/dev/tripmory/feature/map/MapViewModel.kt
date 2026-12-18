package dev.tripmory.feature.map

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tripmory.core.data.amap.AmapInitResult
import dev.tripmory.core.data.amap.AmapSdkInitializer
import dev.tripmory.core.data.map.MapRepository
import dev.tripmory.core.data.network.NetworkMonitor
import dev.tripmory.core.data.settings.AmapSettingsRepository
import dev.tripmory.core.domain.map.FootprintTrip
import dev.tripmory.core.domain.map.FootprintYearFilter
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MapSdkState {
    IDLE,
    READY,
    NEEDS_RESTART,
    FAILED,
}

data class MapUiState(
    val loading: Boolean = true,
    val trips: List<FootprintTrip> = emptyList(),
    val availableYears: List<Int> = emptyList(),
    val selectedYear: Int? = null,
    val totalPointCount: Int = 0,
    val visiblePointCount: Int = 0,
    val keyConfigured: Boolean? = null,
    val consent: Boolean = false,
    val sdkState: MapSdkState = MapSdkState.IDLE,
    val isOnline: Boolean = true,
    val focusPlaceGroupId: String? = null,
    val focusLabel: String? = null,
)

@HiltViewModel
class MapViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val mapRepository: MapRepository,
    private val amapSettingsRepository: AmapSettingsRepository,
    private val amapSdkInitializer: AmapSdkInitializer,
    private val networkMonitor: NetworkMonitor,
) : ViewModel() {
    private val zoneId = ZoneId.systemDefault()
    private val selectedYear = MutableStateFlow<Int?>(null)
    private val sdkState = MutableStateFlow(MapSdkState.IDLE)

    private val initialFocusId = savedStateHandle.get<String>("focusPlaceGroupId")
        ?.takeIf { it.isNotBlank() }
    private val initialFocusLabel = savedStateHandle.get<String>("focusLabel")
        ?.takeIf { it.isNotBlank() }
    private val focus = MutableStateFlow(
        initialFocusId?.let { MapFocus(placeGroupId = it, label = initialFocusLabel) },
    )

    init {
        if (initialFocusId != null) {
            selectedYear.value = null
        }
        viewModelScope.launch {
            try {
                amapSettingsRepository.refreshApiKeyConfigured()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The UI waits for a known key state before initializing the SDK.
            }
        }
        viewModelScope.launch {
            combine(
                amapSettingsRepository.apiKeyConfigured,
                amapSettingsRepository.amapConsent,
            ) { keyConfigured, consent ->
                keyConfigured == true && consent
            }.distinctUntilChanged().collectLatest { ready ->
                if (!ready) {
                    sdkState.value = MapSdkState.IDLE
                } else {
                    val result = try {
                        amapSdkInitializer.ensureInitialized()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        AmapInitResult.FAILED
                    }
                    sdkState.value = when (result) {
                        AmapInitResult.READY -> MapSdkState.READY
                        AmapInitResult.NEEDS_RESTART -> MapSdkState.NEEDS_RESTART
                        AmapInitResult.FAILED -> MapSdkState.FAILED
                        AmapInitResult.NOT_READY -> MapSdkState.IDLE
                    }
                }
            }
        }
    }

    private val dataState = combine(
        mapRepository.observeFootprint(),
        selectedYear,
    ) { trips, requestedYear ->
        val years = FootprintYearFilter.availableYears(trips, zoneId)
        val effectiveYear = requestedYear?.takeIf { it in years }
        val visibleTrips = FootprintYearFilter.forYear(trips, effectiveYear, zoneId)
        MapData(
            trips = visibleTrips,
            availableYears = years,
            selectedYear = effectiveYear,
            totalPointCount = trips.sumOf { it.points.size },
            visiblePointCount = visibleTrips.sumOf { it.points.size },
        )
    }

    private val configState = combine(
        amapSettingsRepository.apiKeyConfigured,
        amapSettingsRepository.amapConsent,
    ) { keyConfigured, consent -> MapConfig(keyConfigured, consent) }

    val uiState: StateFlow<MapUiState> = combine(
        dataState,
        configState,
        sdkState,
        networkMonitor.isOnline,
        focus,
    ) { data, config, sdk, online, currentFocus ->
        MapUiState(
            loading = false,
            trips = data.trips,
            availableYears = data.availableYears,
            selectedYear = data.selectedYear,
            totalPointCount = data.totalPointCount,
            visiblePointCount = data.visiblePointCount,
            keyConfigured = config.keyConfigured,
            consent = config.consent,
            sdkState = sdk,
            isOnline = online,
            focusPlaceGroupId = currentFocus?.placeGroupId,
            focusLabel = currentFocus?.label,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MapUiState(),
    )

    fun onYearSelected(year: Int?) {
        if (year == null || year in uiState.value.availableYears) {
            selectedYear.value = year
            focus.value = null
        }
    }

    fun clearFocus() {
        focus.value = null
    }

    private data class MapFocus(
        val placeGroupId: String,
        val label: String?,
    )

    private data class MapData(
        val trips: List<FootprintTrip>,
        val availableYears: List<Int>,
        val selectedYear: Int?,
        val totalPointCount: Int,
        val visiblePointCount: Int,
    )

    private data class MapConfig(
        val keyConfigured: Boolean?,
        val consent: Boolean,
    )
}
