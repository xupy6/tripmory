package dev.tripmory.core.domain.place

import java.util.Locale
import kotlin.math.pow
import kotlin.math.round

/**
 * Coordinate cache key derived by quantizing WGS84 coordinates. The initial
 * design uses a 0.001° grid (three decimals).
 */
object LocationCacheKey {
    fun from(
        latitude: Double,
        longitude: Double,
        decimals: Int = 3,
    ): String {
        require(decimals in 0..6) { "decimals must be between 0 and 6" }

        val factor = 10.0.pow(decimals)
        fun quantize(value: Double): Double {
            val rounded = round(value * factor) / factor
            return if (rounded == 0.0) 0.0 else rounded
        }

        val format = "%.${decimals}f,%.${decimals}f"
        return String.format(Locale.ROOT, format, quantize(latitude), quantize(longitude))
    }
}
