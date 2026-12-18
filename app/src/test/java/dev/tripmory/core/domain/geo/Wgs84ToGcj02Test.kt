package dev.tripmory.core.domain.geo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class Wgs84ToGcj02Test {
    @Test
    fun beijingIsShiftedByTheExpectedMarsOffset() {
        val converted = Wgs84ToGcj02.convert(39.9042, 116.4074)

        assertEquals(39.90560334316507, converted.latitude, 1e-9)
        assertEquals(116.41364225378803, converted.longitude, 1e-9)
        assertNotEquals(39.9042, converted.latitude)
    }

    @Test
    fun shanghaiIsShifted() {
        val converted = Wgs84ToGcj02.convert(31.2304, 121.4737)

        assertEquals(31.22845773757727, converted.latitude, 1e-9)
        assertEquals(121.47822305927693, converted.longitude, 1e-9)
    }

    @Test
    fun outsideMainlandChinaIsUnchanged() {
        val tokyo = Wgs84ToGcj02.convert(35.6762, 139.6503)

        assertEquals(35.6762, tokyo.latitude, 0.0)
        assertEquals(139.6503, tokyo.longitude, 0.0)
    }

    @Test
    fun gePointOverloadMatchesCoordinateOverload() {
        val point = GeoPoint(latitude = 32.0603, longitude = 118.7969)

        assertEquals(Wgs84ToGcj02.convert(32.0603, 118.7969), Wgs84ToGcj02.convert(point))
    }
}
