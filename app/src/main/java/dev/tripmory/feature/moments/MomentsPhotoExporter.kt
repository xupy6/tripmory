package dev.tripmory.feature.moments

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import dev.tripmory.feature.trips.PhotoUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Copies the chosen photos into Pictures/TripMory so they can be picked in
 * WeChat Moments. Uses scoped MediaStore on Android 10+ (no storage permission).
 * Returns the number saved, or -1 for unsupported older systems.
 */
suspend fun savePhotosToGallery(
    context: Context,
    photos: List<PhotoUi>,
    tripTitle: String,
): Int = withContext(Dispatchers.IO) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext -1
    val resolver = context.contentResolver
    val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    val safeTitle = tripTitle
        .replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
        .trim('_')
        .take(24)
        .ifBlank { "Trip" }
    var saved = 0
    photos.forEachIndexed { index, photo ->
        val source = Uri.parse(photo.contentUri)
        val mime = resolver.getType(source) ?: "image/jpeg"
        val extension = when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/heic" -> "heic"
            "image/heif" -> "heif"
            else -> "jpg"
        }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "TripMory_${safeTitle}_${index + 1}.$extension")
            put(MediaStore.Images.Media.MIME_TYPE, mime)
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/TripMory")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val target = runCatching { resolver.insert(collection, values) }.getOrNull()
        if (target == null) return@forEachIndexed
        try {
            val input = resolver.openInputStream(source) ?: error("source unreadable")
            val output = resolver.openOutputStream(target) ?: error("target unwritable")
            input.use { src -> output.use { dst -> src.copyTo(dst) } }
            val done = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(target, done, null, null)
            saved++
        } catch (_: Exception) {
            runCatching { resolver.delete(target, null, null) }
        }
    }
    saved
}
