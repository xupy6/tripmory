package dev.tripmory.core.domain.memories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryCategoryMatcherTest {
    @Test
    fun `maps food sea snow and night labels`() {
        val labels = listOf(
            DetectedLabel("Seafood", 0.9f),
            DetectedLabel("Beach", 0.8f),
            DetectedLabel("Snow", 0.7f),
            DetectedLabel("Night", 0.6f),
        )
        val result = MemoryCategoryMatcher.match(labels)
        assertTrue(MemoryCategory.FOOD.id in result)
        assertTrue(MemoryCategory.SEA_LAKE.id in result)
        // At most two categories are kept per photo.
        assertEquals(2, result.size)
    }

    @Test
    fun `ice cream is food not snow`() {
        val result = MemoryCategoryMatcher.match(listOf(DetectedLabel("Ice cream", 0.95f)))
        assertTrue(MemoryCategory.FOOD.id in result)
        assertFalse(MemoryCategory.SNOW.id in result)
    }

    @Test
    fun `dark photo falls back to night when labels are generic`() {
        val result = MemoryCategoryMatcher.match(
            labels = listOf(DetectedLabel("City", 0.55f)),
            averageLuminance = 0.1f,
        )
        assertEquals(listOf(MemoryCategory.NIGHT.id), result)
    }

    @Test
    fun `no labels and bright photo yields no collection`() {
        val result = MemoryCategoryMatcher.match(emptyList(), averageLuminance = 0.6f)
        assertTrue(result.isEmpty())
    }
}
