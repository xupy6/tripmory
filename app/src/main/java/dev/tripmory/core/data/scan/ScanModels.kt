package dev.tripmory.core.data.scan

import java.time.Instant

data class TripSummary(
    val id: String,
    val title: String?,
    val startAt: Instant,
    val endAt: Instant,
    val photoCount: Int,
    val dayCount: Int,
    val coverContentUri: String?,
    val previewContentUris: List<String> = emptyList(),
    val placeGroupCount: Int? = null,
    val locationCount: Int? = null,
)

data class ScanSummary(
    val rangeStartMs: Long,
    val rangeEndMs: Long,
    val completedAtMs: Long,
    val scannedCount: Int,
    val skippedCount: Int,
)

enum class ScanRunState {
    ENQUEUED,
    RUNNING,
    SUCCEEDED,
    FAILED,
    CANCELED,
}

enum class ScanPhase {
    READING,
    DETECTING,
    SAVING,
}

data class ScanRun(
    val requestedAtMs: Long,
    val state: ScanRunState,
    val phase: ScanPhase?,
    val done: Int?,
    val total: Int?,
    val error: String? = null,
    val errorDetail: String? = null,
    val debugSummary: String? = null,
)
