package dev.tripmory.core.domain.geo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathTest {
    @Test
    fun samePointHasZeroDistance() {
        val point = GeoPoint(latitude = 39.9042, longitude = 116.4074)

        assertEquals(0.0, GeoMath.haversineKm(point, point), 1e-9)
    }

    @Test
    fun oneDegreeOfLatitudeAtEquatorIsAbout111Km() {
        val distance = GeoMath.haversineKm(
            GeoPoint(latitude = 0.0, longitude = 0.0),
            GeoPoint(latitude = 1.0, longitude = 0.0),
        )

        assertEquals(111.195, distance, 0.2)
    }

    @Test
    fun beijingToShanghaiIsAbout1068Km() {
        val distance = GeoMath.haversineKm(
            GeoPoint(latitude = 39.9042, longitude = 116.4074),
            GeoPoint(latitude = 31.2304, longitude = 121.4737),
        )

        assertEquals(1068.0, distance, 5.0)
    }

    @Test
    fun zeroCoordinatesAreNotUsablePhotoLocations() {
        assertFalse(GeoMath.isValidPhotoLocation(0.0, 0.0))
    }

    @Test
    fun missingOrOutOfRangeCoordinatesAreNotUsable() {
        assertFalse(GeoMath.isValidPhotoLocation(null, 116.4))
        assertFalse(GeoMath.isValidPhotoLocation(39.9, null))
        assertFalse(GeoMath.isValidPhotoLocation(91.0, 116.4))
        assertFalse(GeoMath.isValidPhotoLocation(39.9, 181.0))
        assertFalse(GeoMath.isValidPhotoLocation(Double.NaN, 116.4))
    }

    @Test
    fun realCoordinatesAreUsablePhotoLocations() {
        assertTrue(GeoMath.isValidPhotoLocation(39.9042, 116.4074))
        assertTrue(GeoMath.isValidPhotoLocation(0.0, 116.4))
    }

    @Test
    fun distanceIsSymmetric() {
        val a = GeoPoint(latitude = 30.5728, longitude = 104.0668)
        val b = GeoPoint(latitude = 29.5581, longitude = 106.5516)

        assertEquals(GeoMath.haversineKm(a, b), GeoMath.haversineKm(b, a), 1e-9)
    }
}
