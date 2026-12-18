package dev.tripmory.core.data.media

import dev.tripmory.core.domain.scan.ScanDateRange

/**
 * Reads photo metadata from the device for a scan range.
 */
interface PhotoSource {
    /**
     * @param onProgress called with (rowsProcessed, totalRows). [totalRows] is
     * null when the provider cannot cheaply report a total; MediaStore does not
     * allow a COUNT(*) projection on newer Android versions.
     */
    suspend fun read(
        range: ScanDateRange,
        onProgress: suspend (processed: Int, total: Int?) -> Unit,
    ): PhotoReadResult
}
