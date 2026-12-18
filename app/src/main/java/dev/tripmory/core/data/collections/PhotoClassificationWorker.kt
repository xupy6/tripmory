package dev.tripmory.core.data.collections

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException

/**
 * Classifies trip photos online-free/offline with the bundled ML Kit model.
 * Work is chunked and retried so a large library cannot run past WorkManager's
 * execution limit; results are written after each photo and are resumable.
 */
@HiltWorker
class PhotoClassificationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val repository: MemoryCollectionsRepository,
    private val classifier: PhotoClassifier,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        var processed = 0
        while (processed < MAX_PER_RUN) {
            val batch = repository.unclassified(BATCH_SIZE)
            if (batch.isEmpty()) break
            for (photo in batch) {
                val categories = try {
                    classifier.classify(photo.contentUri)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    emptyList()
                }
                repository.saveClassification(
                    mediaId = photo.mediaId,
                    categoryIds = categories,
                    classifiedAtEpochMs = System.currentTimeMillis(),
                )
                processed++
            }
        }
        return if (repository.hasUnclassified()) Result.retry() else Result.success()
    }

    private companion object {
        const val BATCH_SIZE = 20
        const val MAX_PER_RUN = 300
    }
}
