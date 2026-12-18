package dev.tripmory.core.domain.amap

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmapKeyFormatTest {
    @Test
    fun acceptsThirtyTwoHexCharactersWithOptionalSurroundingWhitespace() {
        assertTrue(AmapKeyFormat.isValid("0123456789abcdef0123456789ABCDEF"))
        assertTrue(AmapKeyFormat.isValid("  0123456789abcdef0123456789ABCDEF  "))
    }

    @Test
    fun rejectsWrongLengthAndNonHexCharacters() {
        assertFalse(AmapKeyFormat.isValid(""))
        assertFalse(AmapKeyFormat.isValid("0123456789abcdef0123456789abcde"))
        assertFalse(AmapKeyFormat.isValid("0123456789abcdef0123456789abcdeg"))
    }
}
