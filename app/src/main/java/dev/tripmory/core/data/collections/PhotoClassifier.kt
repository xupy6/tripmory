package dev.tripmory.core.data.collections

import android.content.Context
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import dev.tripmory.core.domain.memories.DetectedLabel
import dev.tripmory.core.domain.memories.MemoryCategoryMatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Local, keyless, offline image classification boundary. */
fun interface PhotoClassifier {
    suspend fun classify(contentUri: String): List<String>
}

/**
 * On-device ML Kit image labeling (bundled model, no API key, no network).
 * A dark average luminance is passed as an extra signal so night photos still
 * land in 夜景 even when the labeler only returns generic scene labels.
 */
@Singleton
class MlKitPhotoClassifier @Inject constructor(
    @ApplicationContext private val context: Context,
) : PhotoClassifier {
    private val labeler by lazy {
        ImageLabeling.getClient(
            ImageLabelerOptions.Builder()
                .setConfidenceThreshold(CONFIDENCE_THRESHOLD)
                .build(),
        )
    }

    override suspend fun classify(contentUri: String): List<String> = withContext(Dispatchers.IO) {
        try {
            val bitmap = loadThumbnail(contentUri) ?: return@withContext emptyList()
            val image = InputImage.fromBitmap(bitmap, 0)
            val labels = Tasks.await(labeler.process(image)).map { label ->
                DetectedLabel(text = label.text, confidence = label.confidence)
            }
            val darkness = averageLuminance(bitmap)
            MemoryCategoryMatcher.match(labels = labels, averageLuminance = darkness)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun loadThumbnail(contentUri: String): Bitmap? {
        val request = ImageRequest.Builder(context)
            .data(contentUri)
            .size(256)
            .allowHardware(false)
            .build()
        return context.imageLoader.execute(request).drawable?.toBitmap()
    }

    /** Returns 0..1 average luminance from a small sampled copy of the photo. */
    private fun averageLuminance(bitmap: Bitmap): Float {
        val sample = Bitmap.createScaledBitmap(bitmap, SAMPLE_SIZE, SAMPLE_SIZE, true)
        val pixels = IntArray(SAMPLE_SIZE * SAMPLE_SIZE)
        sample.getPixels(pixels, 0, SAMPLE_SIZE, 0, 0, SAMPLE_SIZE, SAMPLE_SIZE)
        var sum = 0.0
        pixels.forEach { color ->
            val red = (color shr 16) and 0xFF
            val green = (color shr 8) and 0xFF
            val blue = color and 0xFF
            sum += (0.299 * red + 0.587 * green + 0.114 * blue) / 255.0
        }
        return (sum / pixels.size).toFloat()
    }

    private companion object {
        const val CONFIDENCE_THRESHOLD = 0.45f
        const val SAMPLE_SIZE = 32
    }
}
