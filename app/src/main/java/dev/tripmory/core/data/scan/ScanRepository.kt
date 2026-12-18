package dev.tripmory.core.data.scan

import android.content.Context
import androidx.room.withTransaction
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tripmory.core.data.db.TripmoryDatabase
import dev.tripmory.core.data.db.model.TripCardRow
import dev.tripmory.core.data.db.model.TripPreviewPhotoRow
import dev.tripmory.core.data.db.entity.PhotoEntity
import dev.tripmory.core.data.db.entity.PlaceGroupEntity
import dev.tripmory.core.data.db.entity.ScanMetaEntity
import dev.tripmory.core.data.db.entity.TripEntity
import dev.tripmory.core.data.db.entity.TripPhotoEntity
import dev.tripmory.core.domain.scan.ScanDateRange
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * UI-facing scan/database boundary. Scan work runs in WorkManager; completed
 * results are committed by ScanWorker through [replaceScanResult].
 */
@Singleton
class ScanRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: TripmoryDatabase,
) {
    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    fun observeTrips(): Flow<List<TripSummary>> = combine(
        database.tripDao().observeTripCards(),
        database.tripDao().observeTripPreviewPhotos(),
    ) { rows: List<TripCardRow>, previewRows: List<TripPreviewPhotoRow> ->
        val previewsByTrip = previewRows.groupBy({ it.tripId }, { it.contentUri })
        rows.map { row ->
            val allPreviews = previewsByTrip[row.id].orEmpty()
            TripSummary(
                id = row.id,
                title = row.title,
                startAt = Instant.ofEpochMilli(row.startAtEpochMs),
                endAt = Instant.ofEpochMilli(row.endAtEpochMs),
                photoCount = row.photoCount,
                dayCount = row.dayCount,
                coverContentUri = row.coverContentUri,
                previewContentUris = samplePreviews(allPreviews),
                placeGroupCount = row.placeGroupCount.takeIf { it > 0 },
                locationCount = row.locationCount.takeIf { it > 0 },
            )
        }
    }

    /** Four photos spread across the trip so the collage feels varied. */
    private fun samplePreviews(uris: List<String>): List<String> {
        if (uris.size <= 4) return uris
        val last = uris.lastIndex
        return listOf(
            uris[0],
            uris[last / 3],
            uris[(last * 2) / 3],
            uris[last],
        ).distinct()
    }

    fun observeCurrentScan(): Flow<ScanSummary?> =
        database.scanMetaDao().observe().map { meta ->
            meta?.let {
                ScanSummary(
                    rangeStartMs = it.rangeStartMs,
                    rangeEndMs = it.rangeEndMs,
                    completedAtMs = it.completedAtMs,
                    scannedCount = it.scannedCount,
                    skippedCount = it.skippedCount,
                )
            }
        }

    fun observeLatestScanRun(): Flow<ScanRun?> =
        workManager.getWorkInfosForUniqueWorkFlow(ScanWorkKeys.UNIQUE_WORK_NAME)
            .map { infos ->
                infos.mapNotNull(::toScanRun).maxByOrNull { it.requestedAtMs }
            }

    fun startScan(range: ScanDateRange) {
        val requestedAtMs = System.currentTimeMillis()
        val request = OneTimeWorkRequestBuilder<ScanWorker>()
            .setInputData(
                workDataOf(
                    ScanWorkKeys.INPUT_RANGE_START_MS to range.startInclusiveMs,
                    ScanWorkKeys.INPUT_RANGE_END_MS to range.endExclusiveMs,
                ),
            )
            .addTag(ScanWorkKeys.TAG_PREFIX + requestedAtMs)
            .build()

        workManager.enqueueUniqueWork(
            ScanWorkKeys.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancelScan() {
        workManager.cancelUniqueWork(ScanWorkKeys.UNIQUE_WORK_NAME)
    }

    /**
     * Replaces all current derived rows and the photo metadata in the scanned
     * range atomically. Photos outside that range remain in the cache.
     */
    suspend fun replaceScanResult(
        photos: List<PhotoEntity>,
        trips: List<TripEntity>,
        placeGroups: List<PlaceGroupEntity>,
        tripPhotos: List<TripPhotoEntity>,
        meta: ScanMetaEntity,
    ) {
        database.withTransaction {
            database.tripDao().deleteAll()
            database.photoDao().deleteInRange(meta.rangeStartMs, meta.rangeEndMs)
            if (photos.isNotEmpty()) {
                database.photoDao().upsertAll(photos)
            }
            if (trips.isNotEmpty()) {
                database.tripDao().insertTrips(trips)
            }
            if (placeGroups.isNotEmpty()) {
                database.placeGroupDao().insertAll(placeGroups)
            }
            if (tripPhotos.isNotEmpty()) {
                database.tripDao().insertTripPhotos(tripPhotos)
            }
            database.scanMetaDao().upsert(meta)
        }
    }

    internal fun requestedAtFromTags(tags: Set<String>): Long? =
        tags.firstNotNullOfOrNull { tag ->
            if (tag.startsWith(ScanWorkKeys.TAG_PREFIX)) {
                tag.removePrefix(ScanWorkKeys.TAG_PREFIX).toLongOrNull()
            } else {
                null
            }
        }

    private fun toScanRun(info: WorkInfo): ScanRun? {
        val requestedAtMs = requestedAtFromTags(info.tags) ?: return null
        val state = when (info.state) {
            WorkInfo.State.BLOCKED, WorkInfo.State.ENQUEUED -> ScanRunState.ENQUEUED
            WorkInfo.State.RUNNING -> ScanRunState.RUNNING
            WorkInfo.State.SUCCEEDED -> ScanRunState.SUCCEEDED
            WorkInfo.State.FAILED -> ScanRunState.FAILED
            WorkInfo.State.CANCELLED -> ScanRunState.CANCELED
        }

        val progress = info.progress
        val phase = progress.getString(ScanWorkKeys.PROGRESS_PHASE)?.let { raw ->
            ScanPhase.entries.firstOrNull { it.name == raw }
        }
        val done = progress.getInt(ScanWorkKeys.PROGRESS_DONE, -1).takeIf { it >= 0 }
        val total = progress.getInt(ScanWorkKeys.PROGRESS_TOTAL, -1).takeIf { it >= 0 }

        return ScanRun(
            requestedAtMs = requestedAtMs,
            state = state,
            phase = phase,
            done = done,
            total = total,
            error = if (state == ScanRunState.FAILED) {
                info.outputData.getString(ScanWorkKeys.OUTPUT_ERROR)
            } else {
                null
            },
            errorDetail = if (state == ScanRunState.FAILED) {
                info.outputData.getString(ScanWorkKeys.OUTPUT_ERROR_DETAIL)
            } else {
                null
            },
            debugSummary = if (state == ScanRunState.SUCCEEDED) {
                info.outputData.getString(ScanWorkKeys.OUTPUT_DEBUG_SUMMARY)
            } else {
                null
            },
        )
    }
}
