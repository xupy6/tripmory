package dev.tripmory.core.data.media

import dev.tripmory.core.domain.scan.ScanDateRange

/**
 * Reads photo metadata from the device for a scan range.
 */
interface PhotoSource {
    /**
     * @param onProgress called with (rowsProcessed, totalRows) for the range.
     */
    suspend fun read(
        range: ScanDateRange,
        onProgress: suspend (processed: Int, total: Int) -> Unit,
    ): PhotoReadResult
}
