package dev.tripmory.core.domain.scan

/**
 * Scan window as an epoch-millisecond half-open interval [startInclusive, endExclusive).
 */
data class ScanDateRange(
    val startInclusiveMs: Long,
    val endExclusiveMs: Long,
) {
    init {
        require(endExclusiveMs > startInclusiveMs) {
            "Scan range must have endExclusiveMs after startInclusiveMs"
        }
    }
}
