package dev.tripmory.core.data.media

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.BaseColumns
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tripmory.core.domain.scan.ScanDateRange
import java.io.IOException
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * Reads MediaStore image metadata in pages.
 *
 * Time precedence follows docs/02-architecture.md §8.2: MediaStore DATE_TAKEN
 * first, then EXIF DateTimeOriginal, then MediaStore added/modified time.
 * EXIF is opened for every row as a readability probe and for GPS fallback;
 * unreadable/unsupported rows are skipped and counted.
 *
 * GPS metadata on Android 10+ is only read while ACCESS_MEDIA_LOCATION is
 * granted; no live location permission is requested or used.
 */
@Singleton
class MediaStorePhotoSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : PhotoSource {
    override suspend fun read(
        range: ScanDateRange,
        onProgress: suspend (processed: Int, total: Int) -> Unit,
    ): PhotoReadResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val collectionUri = collectionUri()
        val gpsAllowed = isGpsReadAllowed()
        val projection = projection(includeGps = gpsAllowed)
        val zoneId = ZoneId.systemDefault()
        val selection = dateSelection()
        val selectionArgs = dateSelectionArgs(range)

        val total = countRows(resolver, collectionUri, selection, selectionArgs)
        val photos = ArrayList<ScannedPhoto>()
        var skipped = 0
        var processed = 0
        var lastId = 0L

        onProgress(0, total)

        while (true) {
            currentCoroutineContext().ensureActive()
            val page = queryPage(
                resolver = resolver,
                collectionUri = collectionUri,
                projection = projection,
                selection = selection,
                selectionArgs = selectionArgs,
                lastId = lastId,
            ) ?: break
            if (page.isEmpty()) break

            for (row in page) {
                lastId = maxOf(lastId, row.mediaId)
                val photo = try {
                    readPhoto(
                        row = row,
                        resolver = resolver,
                        collectionUri = collectionUri,
                        zoneId = zoneId,
                        gpsAllowed = gpsAllowed,
                    )
                } catch (e: SecurityException) {
                    throw e
                } catch (_: Exception) {
                    // A damaged/unusual image must not abort the whole scan.
                    null
                }
                if (photo == null) {
                    skipped++
                } else if (photo.takenAtEpochMs >= range.startInclusiveMs &&
                    photo.takenAtEpochMs < range.endExclusiveMs
                ) {
                    photos += photo
                }
                processed++
            }

            onProgress(processed, total)
            if (page.size < PAGE_SIZE) break
        }

        PhotoReadResult(photos = photos, skippedCount = skipped)
    }

    private fun readPhoto(
        row: RawRow,
        resolver: ContentResolver,
        collectionUri: Uri,
        zoneId: ZoneId,
        gpsAllowed: Boolean,
    ): ScannedPhoto? {
        if (row.width <= 0 || row.height <= 0 || row.sizeBytes <= 0) return null
        val mimeType = row.mimeType ?: return null
        if (!mimeType.startsWith("image/")) return null

        val contentUri = ContentUris.withAppendedId(collectionUri, row.mediaId)
        val exif = readExif(resolver, contentUri, zoneId, gpsAllowed) ?: return null

        val takenAtMs: Long
        val takenAtSource: TakenAtSource
        when {
            row.dateTakenMs != null -> {
                takenAtMs = row.dateTakenMs
                takenAtSource = TakenAtSource.MEDIASTORE
            }
            exif.takenAtMs != null -> {
                takenAtMs = exif.takenAtMs
                takenAtSource = TakenAtSource.EXIF
            }
            row.dateAddedMs != null -> {
                takenAtMs = row.dateAddedMs
                takenAtSource = TakenAtSource.ESTIMATED
            }
            row.dateModifiedMs != null -> {
                takenAtMs = row.dateModifiedMs
                takenAtSource = TakenAtSource.ESTIMATED
            }
            else -> return null
        }

        val (latitude, longitude) = when {
            !gpsAllowed -> null to null
            isValidLocation(row.latitude, row.longitude) -> row.latitude to row.longitude
            isValidLocation(exif.latitude, exif.longitude) -> exif.latitude to exif.longitude
            else -> null to null
        }

        return ScannedPhoto(
            mediaId = row.mediaId,
            contentUri = contentUri.toString(),
            takenAtEpochMs = takenAtMs,
            takenAtSource = takenAtSource,
            latitude = latitude,
            longitude = longitude,
            width = row.width,
            height = row.height,
            orientation = row.orientation,
            mimeType = mimeType,
            sizeBytes = row.sizeBytes,
            isScreenshot = ScreenshotHeuristics.looksLikeScreenshot(row.path, row.displayName),
        )
    }

    private fun readExif(
        resolver: ContentResolver,
        contentUri: Uri,
        zoneId: ZoneId,
        gpsAllowed: Boolean,
    ): ExifData? {
        val exif = try {
            val input = resolver.openInputStream(contentUri) ?: return null
            input.use { stream -> ExifInterface(stream) }
        } catch (e: SecurityException) {
            throw e
        } catch (_: IOException) {
            return null
        }

        val takenAtMs = ExifDateParser.parseEpochMs(
            dateTimeOriginal = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL),
            offsetTimeOriginal = exif.getAttribute(ExifInterface.TAG_OFFSET_TIME_ORIGINAL),
            zoneId = zoneId,
        )

        val latLong = if (gpsAllowed) {
            try {
                exif.getLatLong()
            } catch (_: SecurityException) {
                null
            } catch (_: RuntimeException) {
                null
            }
        } else {
            null
        }

        val latitude = latLong?.getOrNull(0)
        val longitude = latLong?.getOrNull(1)
        return ExifData(
            takenAtMs = takenAtMs,
            latitude = latitude.takeIf { isValidLocation(it, longitude) },
            longitude = longitude.takeIf { isValidLocation(latitude, it) },
        )
    }

    private fun countRows(
        resolver: ContentResolver,
        collectionUri: Uri,
        selection: String,
        selectionArgs: Array<String>,
    ): Int {
        return resolver.query(
            collectionUri,
            arrayOf("COUNT(*)"),
            selection,
            selectionArgs,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getLong(0).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
            } else {
                0
            }
        } ?: 0
    }

    private fun queryPage(
        resolver: ContentResolver,
        collectionUri: Uri,
        projection: Array<String>,
        selection: String,
        selectionArgs: Array<String>,
        lastId: Long,
    ): List<RawRow>? {
        val queryArgs = Bundle().apply {
            putString(
                ContentResolver.QUERY_ARG_SQL_SELECTION,
                "$selection AND ${BaseColumns._ID} > ?",
            )
            putStringArray(
                ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS,
                selectionArgs + lastId.toString(),
            )
            putString(
                ContentResolver.QUERY_ARG_SQL_SORT_ORDER,
                "${BaseColumns._ID} ASC",
            )
            putInt(ContentResolver.QUERY_ARG_LIMIT, PAGE_SIZE)
        }

        return resolver.query(collectionUri, projection, queryArgs, null)?.use { cursor ->
            val rows = ArrayList<RawRow>(cursor.count)
            while (cursor.moveToNext()) {
                rows += cursor.toRawRow()
            }
            rows
        }
    }

    @Suppress("DEPRECATION")
    private fun projection(includeGps: Boolean): Array<String> {
        val columns = mutableListOf(
            BaseColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.Images.ImageColumns.DATE_TAKEN,
            MediaStore.MediaColumns.DATE_ADDED,
            MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.WIDTH,
            MediaStore.MediaColumns.HEIGHT,
            MediaStore.Images.ImageColumns.ORIENTATION,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.SIZE,
        )
        if (includeGps) {
            columns += MediaStore.Images.ImageColumns.LATITUDE
            columns += MediaStore.Images.ImageColumns.LONGITUDE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            columns += MediaStore.MediaColumns.RELATIVE_PATH
        } else {
            columns += MediaStore.MediaColumns.DATA
        }
        return columns.toTypedArray()
    }

    private fun dateSelection(): String {
        val dateTaken = MediaStore.Images.ImageColumns.DATE_TAKEN
        val dateAdded = MediaStore.MediaColumns.DATE_ADDED
        return "(($dateTaken >= ? AND $dateTaken < ?) OR " +
            "(($dateTaken IS NULL OR $dateTaken = 0) AND $dateAdded >= ? AND $dateAdded < ?))"
    }

    private fun dateSelectionArgs(range: ScanDateRange): Array<String> {
        val startMs = range.startInclusiveMs
        val endMs = range.endExclusiveMs
        // DATE_TAKEN is milliseconds; DATE_ADDED is seconds since epoch.
        val startSec = Math.floorDiv(startMs, 1_000L)
        val endSec = Math.floorDiv(endMs + 999L, 1_000L)
        return arrayOf(
            startMs.toString(),
            endMs.toString(),
            startSec.toString(),
            endSec.toString(),
        )
    }

    private fun collectionUri(): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
    }

    private fun isGpsReadAllowed(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_MEDIA_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun isValidLocation(latitude: Double?, longitude: Double?): Boolean {
        if (latitude == null || longitude == null) return false
        return latitude.isFinite() &&
            longitude.isFinite() &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0
    }

    @Suppress("DEPRECATION")
    private fun Cursor.toRawRow(): RawRow {
        val dateTakenMs = longOrNull(MediaStore.Images.ImageColumns.DATE_TAKEN)
            ?.takeIf { it > 0L }
        val dateAddedSec = longOrNull(MediaStore.MediaColumns.DATE_ADDED)
            ?.takeIf { it > 0L }
        val dateModifiedSec = longOrNull(MediaStore.MediaColumns.DATE_MODIFIED)
            ?.takeIf { it > 0L }

        val path = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            stringOrNull(MediaStore.MediaColumns.RELATIVE_PATH)
        } else {
            @Suppress("DEPRECATION")
            stringOrNull(MediaStore.MediaColumns.DATA)
        }

        return RawRow(
            mediaId = getLong(getColumnIndexOrThrow(BaseColumns._ID)),
            displayName = stringOrNull(MediaStore.MediaColumns.DISPLAY_NAME),
            dateTakenMs = dateTakenMs,
            dateAddedMs = dateAddedSec?.times(1_000L),
            dateModifiedMs = dateModifiedSec?.times(1_000L),
            latitude = doubleOrNull(MediaStore.Images.ImageColumns.LATITUDE),
            longitude = doubleOrNull(MediaStore.Images.ImageColumns.LONGITUDE),
            width = intOrZero(MediaStore.MediaColumns.WIDTH),
            height = intOrZero(MediaStore.MediaColumns.HEIGHT),
            orientation = intOrZero(MediaStore.Images.ImageColumns.ORIENTATION),
            mimeType = stringOrNull(MediaStore.MediaColumns.MIME_TYPE),
            sizeBytes = longOrZero(MediaStore.MediaColumns.SIZE),
            path = path,
        )
    }

    private fun Cursor.stringOrNull(column: String): String? {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getString(index) else null
    }

    private fun Cursor.longOrNull(column: String): Long? {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getLong(index) else null
    }

    private fun Cursor.doubleOrNull(column: String): Double? {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getDouble(index) else null
    }

    private fun Cursor.intOrZero(column: String): Int {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getInt(index) else 0
    }

    private fun Cursor.longOrZero(column: String): Long {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getLong(index) else 0L
    }

    private data class RawRow(
        val mediaId: Long,
        val displayName: String?,
        val dateTakenMs: Long?,
        val dateAddedMs: Long?,
        val dateModifiedMs: Long?,
        val latitude: Double?,
        val longitude: Double?,
        val width: Int,
        val height: Int,
        val orientation: Int,
        val mimeType: String?,
        val sizeBytes: Long,
        val path: String?,
    )

    private data class ExifData(
        val takenAtMs: Long?,
        val latitude: Double?,
        val longitude: Double?,
    )

    private companion object {
        const val PAGE_SIZE = 200
    }
}
