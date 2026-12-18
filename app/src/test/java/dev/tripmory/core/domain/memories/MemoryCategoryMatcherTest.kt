package dev.tripmory.core.domain.memories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryCategoryMatcherTest {
    @Test
    fun `picks one best category instead of piling up labels`() {
        val result = MemoryCategoryMatcher.match(
            listOf(
                DetectedLabel("Food", 0.9f),
                DetectedLabel("Beach", 0.8f),
                DetectedLabel("Snow", 0.7f),
            ),
        )
        assertEquals(listOf(MemoryCategory.FOOD.id), result)
    }

    @Test
    fun `ice cream is food not snow`() {
        val result = MemoryCategoryMatcher.match(listOf(DetectedLabel("Ice cream", 0.95f)))
        assertEquals(listOf(MemoryCategory.FOOD.id), result)
    }

    @Test
    fun `dark photo with no usable labels falls back to night`() {
        val result = MemoryCategoryMatcher.match(
            labels = emptyList(),
            averageLuminance = 0.1f,
        )
        assertEquals(listOf(MemoryCategory.NIGHT.id), result)
    }

    @Test
    fun `specific travel category wins over a close people label`() {
        val result = MemoryCategoryMatcher.match(
            listOf(
                DetectedLabel("Person", 0.9f),
                DetectedLabel("Beach", 0.8f),
            ),
        )
        assertEquals(listOf(MemoryCategory.SEA_LAKE.id), result)
    }

    @Test
    fun `no labels and bright photo yields no collection`() {
        val result = MemoryCategoryMatcher.match(emptyList(), averageLuminance = 0.6f)
        assertTrue(result.isEmpty())
    }

    @Test
    fun `maps the expanded categories`() {
        assertEquals(
            listOf(MemoryCategory.CITY.id),
            MemoryCategoryMatcher.match(listOf(DetectedLabel("Skyline", 0.8f))),
        )
        assertEquals(
            listOf(MemoryCategory.NATURE.id),
            MemoryCategoryMatcher.match(listOf(DetectedLabel("Mountain", 0.8f))),
        )
        assertEquals(
            listOf(MemoryCategory.PLANTS.id),
            MemoryCategoryMatcher.match(listOf(DetectedLabel("Flower", 0.8f))),
        )
        assertEquals(
            listOf(MemoryCategory.ANIMALS.id),
            MemoryCategoryMatcher.match(listOf(DetectedLabel("Dog", 0.8f))),
        )
        assertEquals(
            listOf(MemoryCategory.PEOPLE.id),
            MemoryCategoryMatcher.match(listOf(DetectedLabel("Selfie", 0.8f))),
        )
        assertFalse(
            MemoryCategory.SNOW.id in MemoryCategoryMatcher.match(
                listOf(DetectedLabel("Ice cream", 0.9f)),
            ),
        )
    }
}
