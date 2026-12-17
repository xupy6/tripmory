package dev.tripmory.core.data.scan

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.tripmory.core.data.location.LocationEnrichmentScheduler
import dev.tripmory.core.data.media.PhotoSource
import dev.tripmory.core.domain.photo.PhotoSignal
import dev.tripmory.core.domain.place.PlaceGrouper
import dev.tripmory.core.domain.scan.ScanDateRange
import dev.tripmory.core.domain.trip.TripDetector
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CancellationException

/**
 * Runs one scan in the background. Database writes happen once at the end in a
 * single transaction, so a failed/cancelled scan leaves the previous result
 * untouched.
 */
@HiltWorker
class ScanWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val photoSource: PhotoSource,
    private val scanRepository: ScanRepository,
    private val locationEnrichmentScheduler: LocationEnrichmentScheduler,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val range = readRange() ?: return Result.failure(
            workDataOf(ScanWorkKeys.OUTPUT_ERROR to "invalid_scan_range"),
        )

        return try {
            setProgress(
                workDataOf(ScanWorkKeys.PROGRESS_PHASE to ScanPhase.READING.name),
            )

            val readResult = photoSource.read(range) { processed, total ->
                val progress = mutableMapOf<String, Any?>(
                    ScanWorkKeys.PROGRESS_PHASE to ScanPhase.READING.name,
                    ScanWorkKeys.PROGRESS_DONE to processed,
                )
                if (total != null) {
                    progress[ScanWorkKeys.PROGRESS_TOTAL] = total
                }
                setProgress(workDataOf(*progress.toList().toTypedArray()))
            }

            setProgress(
                workDataOf(ScanWorkKeys.PROGRESS_PHASE to ScanPhase.DETECTING.name),
            )

            val zoneId = ZoneId.systemDefault()
            val signals = readResult.photos.map { photo ->
                PhotoSignal(
                    mediaId = photo.mediaId,
                    takenAt = Instant.ofEpochMilli(photo.takenAtEpochMs),
                    latitude = photo.latitude,
                    longitude = photo.longitude,
                    isScreenshot = photo.isScreenshot,
                )
            }
            val candidates = TripDetector(zoneId).detect(signals)
            val placeGrouper = PlaceGrouper(zoneId)
            val placeResults = candidates.associate { candidate ->
                candidate.id to placeGrouper.group(candidate, signals)
            }

            setProgress(
                workDataOf(ScanWorkKeys.PROGRESS_PHASE to ScanPhase.SAVING.name),
            )

            val commit = ScanResultAssembler.assemble(
                range = range,
                photos = readResult.photos,
                trips = candidates,
                placeResults = placeResults,
                zoneId = zoneId,
                completedAtMs = System.currentTimeMillis(),
                skippedCount = readResult.skippedCount,
            )
            scanRepository.replaceScanResult(
                photos = commit.photos,
                trips = commit.trips,
                placeGroups = commit.placeGroups,
                tripPhotos = commit.tripPhotos,
                meta = commit.meta,
            )

            // A successful scan result must stay successful even if optional
            // location enrichment cannot be scheduled.
            try {
                locationEnrichmentScheduler.enqueueIfReady()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The settings page can retry enrichment; the scan is complete.
            }

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            Result.failure(
                workDataOf(
                    ScanWorkKeys.OUTPUT_ERROR to "permission_revoked",
                    ScanWorkKeys.OUTPUT_ERROR_DETAIL to e.message?.take(ERROR_DETAIL_MAX_CHARS),
                ),
            )
        } catch (e: Exception) {
            Result.failure(
                workDataOf(
                    ScanWorkKeys.OUTPUT_ERROR to e.javaClass.simpleName,
                    ScanWorkKeys.OUTPUT_ERROR_DETAIL to e.message?.take(ERROR_DETAIL_MAX_CHARS),
                ),
            )
        }
    }

    private companion object {
        const val ERROR_DETAIL_MAX_CHARS = 240
    }

    private fun readRange(): ScanDateRange? {
        val start = inputData.getLong(ScanWorkKeys.INPUT_RANGE_START_MS, Long.MIN_VALUE)
        val end = inputData.getLong(ScanWorkKeys.INPUT_RANGE_END_MS, Long.MIN_VALUE)
        return try {
            ScanDateRange(startInclusiveMs = start, endExclusiveMs = end)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}
