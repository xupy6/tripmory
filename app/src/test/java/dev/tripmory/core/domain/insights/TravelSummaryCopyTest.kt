package dev.tripmory.core.domain.insights

import org.junit.Assert.assertTrue
import org.junit.Test

class TravelSummaryCopyTest {
    private val trips = listOf(
        SummaryTrip(
            id = "a",
            title = "南京市 · 2天",
            startAtEpochMs = 1_787_000_000_000,
            endAtEpochMs = 1_787_100_000_000,
            photoCount = 16,
            locationCount = 8,
            categoryIds = setOf("food", "night"),
        ),
        SummaryTrip(
            id = "b",
            title = "合肥市 · 2天",
            startAtEpochMs = 1_786_000_000_000,
            endAtEpochMs = 1_786_100_000_000,
            photoCount = 91,
            locationCount = 8,
            categoryIds = setOf("food"),
        ),
    )
    private val categories = mapOf("food" to "美食", "night" to "夜景")

    @Test
    fun `local copy uses only real trip facts`() {
        val text = TravelSummaryCopy.localSummary(
            period = SummaryPeriod(year = 2026),
            trips = trips,
            categoryNames = categories,
        )
        assertTrue(text.contains("107 张照片"))
        assertTrue(text.contains("16 个地方"))
        assertTrue(text.contains("南京市"))
        assertTrue(text.contains("美食"))
        assertTrue(text.contains("夜景"))
    }

    @Test
    fun `prompt includes trip and category facts`() {
        val prompt = TravelSummaryCopy.prompt(
            period = SummaryPeriod(year = 2026, month = 8),
            trips = trips,
            categoryNames = categories,
        )
        assertTrue(prompt.contains("月度"))
        assertTrue(prompt.contains("南京市"))
        assertTrue(prompt.contains("美食"))
        assertTrue(prompt.contains("107"))
    }

    @Test
    fun `periods include years and months`() {
        val periods = TravelSummaryCopy.periodsFor(trips, java.time.ZoneId.of("Asia/Shanghai"))
        assertTrue(periods.any { it.isYear && it.year == 2026 })
        assertTrue(periods.any { !it.isYear })
    }
}
