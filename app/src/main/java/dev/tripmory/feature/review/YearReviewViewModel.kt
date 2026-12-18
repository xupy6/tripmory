package dev.tripmory.feature.review

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tripmory.R
import dev.tripmory.core.data.insights.TravelSummaryRepository
import dev.tripmory.core.domain.insights.SummaryTrip
import dev.tripmory.feature.collections.memoryCategoryTitleRes
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class YearReviewKind { COVER, JOURNEYS, MOMENTS, LETTER, END }

data class YearReviewPage(
    val kind: YearReviewKind,
    val eyebrow: String,
    val title: String,
    val body: String?,
    val footer: String?,
    val photoUri: String?,
    val smallPhotos: List<String> = emptyList(),
)

data class YearReviewUiState(
    val loading: Boolean = true,
    val year: Int,
    val pages: List<YearReviewPage> = emptyList(),
)

@HiltViewModel
class YearReviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    private val repository: TravelSummaryRepository,
) : ViewModel() {
    private val year: Int = requireNotNull(savedStateHandle.get<Int>("year"))
    private val zoneId = ZoneId.systemDefault()
    private val _uiState = MutableStateFlow(YearReviewUiState(year = year))
    val uiState: StateFlow<YearReviewUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeTrips().collect { trips ->
                val inYear = trips.filter { trip ->
                    Instant.ofEpochMilli(trip.startAtEpochMs).atZone(zoneId).year == year
                }
                _uiState.update {
                    it.copy(
                        loading = false,
                        pages = buildPages(inYear),
                    )
                }
            }
        }
    }

    private fun buildPages(trips: List<SummaryTrip>): List<YearReviewPage> {
        if (trips.isEmpty()) return emptyList()
        val photos = trips.flatMap { it.previewContentUris }.distinct()
        val places = trips.mapNotNull { it.title?.let(::placeName) }.distinct()
        val categories = trips
            .flatMap { it.categoryIds }
            .distinct()
            .map { context.getString(memoryCategoryTitleRes(it)) }
            .distinct()
        val photosCount = trips.sumOf { it.photoCount }
        val placesCount = trips.sumOf { it.locationCount ?: 0 }
        val stats = "${trips.size} 段旅程 · $photosCount 张照片 · $placesCount 个地方"
        val placeLine = if (places.isEmpty()) "一些想去的地方" else joinPlaces(places)
        val categoryLine = if (categories.isEmpty()) "那些只想留住的瞬间" else categories.joinToString("、")
        val letter = buildString {
            append("这一年，")
            if (places.isEmpty()) append("你走过一些地方") else append("你在${joinPlaces(places)}留下脚印")
            if (categories.isNotEmpty()) append("，也把${categories.joinToString("、")}装进了相册")
            append("。照片会替我们记住当时的天气和心情。")
            append("${year + 1}，继续出发。")
        }
        return listOf(
            YearReviewPage(
                kind = YearReviewKind.COVER,
                eyebrow = "TRIPMORY · 年度回顾",
                title = year.toString(),
                body = "年度旅行回忆",
                footer = stats,
                photoUri = photos.firstOrNull(),
            ),
            YearReviewPage(
                kind = YearReviewKind.JOURNEYS,
                eyebrow = "$year",
                title = "这一年，你走过",
                body = placeLine,
                footer = null,
                photoUri = photos.getOrNull(1),
                smallPhotos = photos.drop(1).take(3),
            ),
            YearReviewPage(
                kind = YearReviewKind.MOMENTS,
                eyebrow = "留在相册里的",
                title = "片刻",
                body = categoryLine,
                footer = null,
                photoUri = photos.getOrNull(4),
                smallPhotos = photos.take(4),
            ),
            YearReviewPage(
                kind = YearReviewKind.LETTER,
                eyebrow = "写给 $year",
                title = "这一年，谢谢自己",
                body = letter,
                footer = null,
                photoUri = null,
                smallPhotos = photos.take(3),
            ),
            YearReviewPage(
                kind = YearReviewKind.END,
                eyebrow = year.toString(),
                title = "继续出发",
                body = "下一段风景见",
                footer = "Tripmory",
                photoUri = photos.lastOrNull(),
            ),
        )
    }

    private fun joinPlaces(places: List<String>): String =
        if (places.size <= 3) places.joinToString("、") else places.take(3).joinToString("、") + "等"

    private fun placeName(raw: String): String {
        val beforeDot = raw.substringBefore(" · ").trim()
        return beforeDot.ifEmpty { raw.trim() }
    }
}
