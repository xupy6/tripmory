package dev.tripmory.core.domain.place

import org.junit.Assert.assertEquals
import org.junit.Test

class LocationCacheKeyTest {
    @Test
    fun quantizesToThreeDecimals() {
        assertEquals(
            "25.607,100.268",
            LocationCacheKey.from(25.60651, 100.26761),
        )
    }

    @Test
    fun normalizesNegativeZero() {
        assertEquals(
            "0.000,0.000",
            LocationCacheKey.from(-0.0004, -0.0004),
        )
    }

    @Test
    fun supportsFewerDecimals() {
        assertEquals(
            "25.61,100.27",
            LocationCacheKey.from(25.60651, 100.26761, decimals = 2),
        )
    }
}
