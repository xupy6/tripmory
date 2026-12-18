package dev.tripmory.core.domain.insights

import java.time.YearMonth

/** Presentation period for a monthly (month != null) or yearly summary. */
data class SummaryPeriod(
    val year: Int,
    val month: Int? = null,
) {
    val isYear: Boolean get() = month == null

    fun label(): String = if (month == null) "${year}年" else "${year}年${month}月"
}

data class SummaryTrip(
    val id: String,
    val title: String?,
    val startAtEpochMs: Long,
    val endAtEpochMs: Long,
    val photoCount: Int,
    val locationCount: Int?,
    val categoryIds: Set<String>,
    val previewContentUris: List<String> = emptyList(),
)

/**
 * Deterministic, offline copywriting used when no AI service is available (or
 * before the user opts into online generation). Only facts from the user's
 * trips are used; no place or event is invented.
 */
object TravelSummaryCopy {
    fun localSummary(
        period: SummaryPeriod,
        trips: List<SummaryTrip>,
        categoryNames: Map<String, String>,
    ): String {
        if (trips.isEmpty()) return ""
        val label = period.label()
        val photos = trips.sumOf { it.photoCount }
        val places = trips.sumOf { it.locationCount ?: 0 }
        val titles = trips.mapNotNull { it.title?.let(::shortPlaceName) }.distinct()
        val categories = trips
            .flatMap { it.categoryIds }
            .distinct()
            .mapNotNull { categoryNames[it] }
            .distinct()

        val where = when {
            titles.isEmpty() -> ""
            trips.size == 1 -> "在${titles.first()}的旅程里"
            else -> "走过${joinTitles(titles)}，"
        }
        val opening = buildString {
            append(label).append("，")
            if (where.isNotEmpty()) append(where)
            if (trips.size == 1) {
                append("拍下 ").append(photos).append(" 张照片，走过 ").append(places).append(" 个地方。")
            } else {
                append("拍下 ").append(photos).append(" 张照片，走过 ").append(places).append(" 个地方。")
            }
        }
        val categoryLine = if (categories.isEmpty()) {
            ""
        } else {
            "相册里还留着${categories.joinToString("、")}的片段。"
        }
        val closing = if (period.isYear) {
            "愿新的一年，还有新的出发。"
        } else {
            "愿这个月的风景，留在相册里，也留在心里。"
        }
        return listOf(opening, categoryLine, closing)
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
    }

    fun prompt(
        period: SummaryPeriod,
        trips: List<SummaryTrip>,
        categoryNames: Map<String, String>,
    ): String {
        val photos = trips.sumOf { it.photoCount }
        val places = trips.sumOf { it.locationCount ?: 0 }
        val categories = trips
            .flatMap { it.categoryIds }
            .distinct()
            .mapNotNull { categoryNames[it] }
            .distinct()
        val kind = if (period.isYear) "年度" else "月度"
        val length = if (period.isYear) "120～180 字" else "80～130 字"
        return buildString {
            append("请根据下面的真实旅行数据，写一段${kind}旅行总结。")
            append("要求：中文、第一人称，语气温柔克制；$length；")
            append("不要编造数据之外的地点、人物或事件；不要使用标题、列表或 Markdown；只输出正文。\n\n")
            append("时间：").append(period.label()).append('\n')
            append("旅程数：").append(trips.size).append("；照片数：").append(photos)
            append("；去过的地点数：").append(places).append('\n')
            append("行程：\n")
            trips.forEach { trip ->
                val title = trip.title?.let(::shortPlaceName) ?: "未命名行程"
                append("- ").append(title).append("：")
                append(trip.photoCount).append(" 张照片，")
                append(trip.locationCount ?: 0).append(" 个地点\n")
            }
            if (categories.isNotEmpty()) {
                append("照片内容：").append(categories.joinToString("、")).append('\n')
            }
        }
    }

    fun periodsFor(trips: List<SummaryTrip>, zone: java.time.ZoneId): List<SummaryPeriod> {
        val years = trips.map { it.yearMonth(zone).year }.distinct().sortedDescending()
        val months = trips.map { it.yearMonth(zone) }.distinct()
            .sortedWith(compareByDescending<YearMonth> { it.year }.thenByDescending { it.monthValue })
            .map { SummaryPeriod(year = it.year, month = it.monthValue) }
        return years.map { SummaryPeriod(year = it) } + months
    }

    private fun SummaryTrip.yearMonth(zone: java.time.ZoneId): YearMonth =
        YearMonth.from(java.time.Instant.ofEpochMilli(startAtEpochMs).atZone(zone))

    private fun shortPlaceName(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val beforeDot = trimmed.substringBefore(" · ").trim()
        val candidate = if (beforeDot.isNotEmpty()) beforeDot else trimmed
        // A date-range fallback ("08.15–08.16") is not a place name.
        if (candidate.none { it in '\u4e00'..'\u9fff' }) return null
        return candidate
    }

    private fun joinTitles(titles: List<String>): String =
        if (titles.size <= 3) titles.joinToString("、") else titles.take(3).joinToString("、") + "等"
}
