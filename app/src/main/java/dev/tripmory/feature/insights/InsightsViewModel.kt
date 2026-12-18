package dev.tripmory.feature.insights

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tripmory.R
import dev.tripmory.core.data.ai.AiTextService
import dev.tripmory.core.data.insights.TravelSummaryRepository
import dev.tripmory.core.data.settings.AiSettingsRepository
import dev.tripmory.core.domain.insights.SummaryPeriod
import dev.tripmory.core.domain.insights.SummaryTrip
import dev.tripmory.core.domain.insights.TravelSummaryCopy
import dev.tripmory.core.domain.memories.MemoryCategory
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SummaryMode { YEAR, MONTH }

enum class SummarySource { LOCAL, AI }

data class InsightsUiState(
    val loading: Boolean = true,
    val mode: SummaryMode = SummaryMode.YEAR,
    val periods: List<SummaryPeriod> = emptyList(),
    val selectedPeriod: SummaryPeriod? = null,
    val tripCount: Int = 0,
    val photoCount: Int = 0,
    val placeCount: Int = 0,
    val summary: String = "",
    val source: SummarySource = SummarySource.LOCAL,
    val generating: Boolean = false,
    val aiKeyConfigured: Boolean = false,
    val aiError: Boolean = false,
)

@HiltViewModel
class InsightsViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val repository: TravelSummaryRepository,
    private val aiTextService: AiTextService,
    private val aiSettingsRepository: AiSettingsRepository,
) : ViewModel() {
    private val zoneId = ZoneId.systemDefault()
    private val categoryNames: Map<String, String> = mapOf(
        MemoryCategory.FOOD.id to context.getString(R.string.collections_category_food),
        MemoryCategory.SEA_LAKE.id to context.getString(R.string.collections_category_sea_lake),
        MemoryCategory.SNOW.id to context.getString(R.string.collections_category_snow),
        MemoryCategory.NIGHT.id to context.getString(R.string.collections_category_night),
        MemoryCategory.CITY.id to context.getString(R.string.collections_category_city),
        MemoryCategory.NATURE.id to context.getString(R.string.collections_category_nature),
        MemoryCategory.PLANTS.id to context.getString(R.string.collections_category_plants),
        MemoryCategory.ANIMALS.id to context.getString(R.string.collections_category_animals),
        MemoryCategory.PEOPLE.id to context.getString(R.string.collections_category_people),
    )

    private val _uiState = MutableStateFlow(InsightsUiState())
    val uiState: StateFlow<InsightsUiState> = _uiState.asStateFlow()

    private var allTrips: List<SummaryTrip> = emptyList()

    init {
        viewModelScope.launch {
            repository.observeTrips().collect { trips ->
                allTrips = trips
                val mode = _uiState.value.mode
                val periods = periodsFor(trips, mode)
                val selected = _uiState.value.selectedPeriod?.takeIf { it in periods } ?: periods.firstOrNull()
                _uiState.update {
                    it.copy(
                        loading = false,
                        mode = mode,
                        periods = periods,
                        selectedPeriod = selected,
                    )
                }
                rebuildLocal(selected)
            }
        }
        viewModelScope.launch {
            runCatching { aiSettingsRepository.refreshApiKeyConfigured() }
        }
        viewModelScope.launch {
            aiSettingsRepository.apiKeyConfigured.collect { configured ->
                _uiState.update { it.copy(aiKeyConfigured = configured == true) }
            }
        }
    }

    fun onModeSelected(mode: SummaryMode) {
        if (_uiState.value.generating) return
        val periods = periodsFor(allTrips, mode)
        val selected = periods.firstOrNull()
        _uiState.update {
            it.copy(
                mode = mode,
                periods = periods,
                selectedPeriod = selected,
                aiError = false,
            )
        }
        rebuildLocal(selected)
    }

    fun onPeriodSelected(period: SummaryPeriod) {
        if (_uiState.value.generating) return
        _uiState.update { it.copy(selectedPeriod = period, aiError = false) }
        rebuildLocal(period)
    }

    fun generateAiSummary() {
        val state = _uiState.value
        val period = state.selectedPeriod ?: return
        if (state.generating || !state.aiKeyConfigured) return
        val trips = tripsFor(period)
        if (trips.isEmpty()) return
        _uiState.update { it.copy(generating = true, aiError = false) }
        viewModelScope.launch {
            val prompt = TravelSummaryCopy.prompt(period, trips, categoryNames)
            val generated = runCatching { aiTextService.generate(prompt) }.getOrNull()
            _uiState.update { current ->
                if (current.selectedPeriod != period) {
                    current.copy(generating = false)
                } else if (generated.isNullOrBlank()) {
                    current.copy(
                        generating = false,
                        aiError = true,
                        source = SummarySource.LOCAL,
                    )
                } else {
                    current.copy(
                        generating = false,
                        aiError = false,
                        source = SummarySource.AI,
                        summary = generated,
                    )
                }
            }
        }
    }

    private fun rebuildLocal(period: SummaryPeriod?) {
        if (period == null) {
            _uiState.update {
                it.copy(
                    tripCount = 0,
                    photoCount = 0,
                    placeCount = 0,
                    summary = "",
                    source = SummarySource.LOCAL,
                )
            }
            return
        }
        val trips = tripsFor(period)
        _uiState.update {
            it.copy(
                tripCount = trips.size,
                photoCount = trips.sumOf { trip -> trip.photoCount },
                placeCount = trips.sumOf { trip -> trip.locationCount ?: 0 },
                summary = TravelSummaryCopy.localSummary(period, trips, categoryNames),
                source = SummarySource.LOCAL,
            )
        }
    }

    private fun tripsFor(period: SummaryPeriod): List<SummaryTrip> = allTrips.filter { trip ->
        val yearMonth = YearMonth.from(Instant.ofEpochMilli(trip.startAtEpochMs).atZone(zoneId))
        if (period.isYear) {
            yearMonth.year == period.year
        } else {
            yearMonth.year == period.year && yearMonth.monthValue == period.month
        }
    }

    private fun periodsFor(trips: List<SummaryTrip>, mode: SummaryMode): List<SummaryPeriod> =
        TravelSummaryCopy.periodsFor(trips, zoneId).filter { it.isYear == (mode == SummaryMode.YEAR) }
}
