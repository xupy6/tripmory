package dev.tripmory.feature.moments

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tripmory.core.data.ai.AiTextService
import dev.tripmory.core.data.settings.AiSettingsRepository
import dev.tripmory.core.data.trips.TripDetail
import dev.tripmory.core.data.trips.TripDetailRepository
import dev.tripmory.core.domain.moments.MomentsCopy
import dev.tripmory.core.domain.moments.MomentsInput
import dev.tripmory.core.domain.place.LocationSource
import dev.tripmory.core.domain.trip.TripTitleFormatter
import dev.tripmory.feature.trips.PhotoUi
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MomentsSource { LOCAL, AI }

data class MomentsUiState(
    val loading: Boolean = true,
    val tripTitle: String = "",
    val photos: List<PhotoUi> = emptyList(),
    val options: List<String> = emptyList(),
    val selectedOption: Int = 0,
    val source: MomentsSource = MomentsSource.LOCAL,
    val generating: Boolean = false,
    val aiKeyConfigured: Boolean = false,
    val aiError: Boolean = false,
) {
    val selectedText: String get() = options.getOrElse(selectedOption) { "" }
    val hasPhotoSelection: Boolean get() = photos.isNotEmpty()
}

@HiltViewModel
class MomentsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: TripDetailRepository,
    private val aiTextService: AiTextService,
    private val aiSettingsRepository: AiSettingsRepository,
) : ViewModel() {
    private val tripId: String = requireNotNull(savedStateHandle.get<String>("tripId"))
    private val zoneId = ZoneId.systemDefault()
    private val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private val dateTimeFormat = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.ROOT)

    private val _uiState = MutableStateFlow(MomentsUiState())
    val uiState: StateFlow<MomentsUiState> = _uiState.asStateFlow()

    private var currentInput: MomentsInput? = null

    init {
        viewModelScope.launch {
            runCatching { aiSettingsRepository.refreshApiKeyConfigured() }
        }
        viewModelScope.launch {
            aiSettingsRepository.apiKeyConfigured.collect { configured ->
                _uiState.update { it.copy(aiKeyConfigured = configured == true) }
            }
        }
        viewModelScope.launch {
            repository.observeTripDetail(tripId).collect { detail ->
                rebuild(detail)
            }
        }
    }

    fun onOptionSelected(index: Int) {
        if (index in _uiState.value.options.indices) {
            _uiState.update { it.copy(selectedOption = index, aiError = false) }
        }
    }

    fun generateAiCopy() {
        val state = _uiState.value
        val input = currentInput ?: return
        if (state.generating || !state.aiKeyConfigured) return
        _uiState.update { it.copy(generating = true, aiError = false) }
        viewModelScope.launch {
            val prompt = MomentsCopy.prompt(input)
            val generated = runCatching { aiTextService.generate(prompt) }.getOrNull()
            val parsed = generated?.let(MomentsCopy::parseAiOptions)
            _uiState.update { current ->
                if (parsed == null) {
                    current.copy(generating = false, aiError = true, source = MomentsSource.LOCAL)
                } else {
                    current.copy(
                        generating = false,
                        aiError = false,
                        options = parsed,
                        selectedOption = 0,
                        source = MomentsSource.AI,
                    )
                }
            }
        }
    }

    private fun rebuild(detail: TripDetail?) {
        if (detail == null) {
            currentInput = null
            _uiState.update { it.copy(loading = false, tripTitle = "", photos = emptyList(), options = emptyList()) }
            return
        }
        val title = detail.title ?: TripTitleFormatter.fallbackTitle(
            startAt = detail.startAt,
            endAt = detail.endAt,
            zoneId = zoneId,
        )
        val placeNames = detail.placeGroups.values.mapNotNull { it.label?.takeIf(String::isNotBlank) }.distinct()
        val input = MomentsInput(
            tripTitle = title,
            dayCount = detail.dayCount,
            photoCount = detail.photoCount,
            placeNames = placeNames,
        )
        currentInput = input
        val selected = pickBestPhotos(detail.photos).map { photo ->
            val takenAt = photo.takenAt
            val placeLabel = photo.placeGroupId?.let { id -> detail.placeGroups[id]?.label }
            PhotoUi(
                mediaId = photo.mediaId,
                contentUri = photo.contentUri,
                timeLabel = takenAt.atZone(zoneId).format(timeFormat),
                dateTimeLabel = takenAt.atZone(zoneId).format(dateTimeFormat),
                locationSource = if (placeLabel != null) LocationSource.EXACT else photo.locationSource,
                placeLabel = placeLabel,
            )
        }
        _uiState.update {
            it.copy(
                loading = false,
                tripTitle = title,
                photos = selected,
                options = MomentsCopy.localOptions(input),
                selectedOption = 0,
                source = MomentsSource.LOCAL,
                aiError = false,
            )
        }
    }

    /**
     * Picks nine "share-ready" photos without a heavy beauty model: skip
     * screenshots, prefer sharper/higher-resolution shots that have a real
     * place, then round-robin across days so one day cannot fill the grid.
     */
    private fun pickBestPhotos(
        photos: List<dev.tripmory.core.data.trips.TripDetailPhoto>,
    ): List<dev.tripmory.core.data.trips.TripDetailPhoto> {
        if (photos.size <= MAX_PHOTOS) return photos
        val candidates = photos.filterNot { it.isScreenshot }.ifEmpty { photos }
        val byDay = candidates.groupBy { it.dayKey }.toSortedMap()
        val rankedByDay = byDay.mapValues { (_, list) -> list.sortedByDescending(::photoQuality) }
        val picked = mutableListOf<dev.tripmory.core.data.trips.TripDetailPhoto>()
        val pickedIds = mutableSetOf<Long>()
        var round = 0
        while (picked.size < MAX_PHOTOS) {
            var added = false
            for (list in rankedByDay.values) {
                val photo = list.getOrNull(round) ?: continue
                if (pickedIds.add(photo.mediaId)) {
                    picked += photo
                    added = true
                    if (picked.size == MAX_PHOTOS) break
                }
            }
            if (!added) break
            round++
        }
        if (picked.size < MAX_PHOTOS) {
            candidates.sortedByDescending(::photoQuality).forEach { photo ->
                if (picked.size < MAX_PHOTOS && pickedIds.add(photo.mediaId)) picked += photo
            }
        }
        return picked.sortedBy { it.takenAt }
    }

    private fun photoQuality(photo: dev.tripmory.core.data.trips.TripDetailPhoto): Double {
        val pixels = photo.width.toDouble() * photo.height.toDouble()
        val resolution = if (pixels > 0) kotlin.math.sqrt(pixels) / 100.0 else 0.0
        val ratio = if (photo.width > 0 && photo.height > 0) {
            photo.width.toDouble() / photo.height.toDouble()
        } else {
            1.0
        }
        // Favour ordinary portrait/landscape photos over extreme panoramas;
        // near-square images fill a nine-grid neatly.
        val shapePenalty = kotlin.math.abs(ratio - 1.0) * 10.0
        val placeBonus = if (photo.placeGroupId != null) 25.0 else 0.0
        val gpsBonus = if (photo.locationSource == LocationSource.EXACT) 15.0 else 0.0
        return resolution + placeBonus + gpsBonus - shapePenalty
    }

    private companion object {
        const val MAX_PHOTOS = 9
    }
}
