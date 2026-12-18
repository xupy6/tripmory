package dev.tripmory.core.data.location

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tripmory.core.data.settings.AmapSettingsRepository
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enqueues the background place-enrichment pass. The key itself is never put
 * into WorkManager input; the worker reads it from SecretStore after checking
 * consent.
 */
@Singleton
class LocationEnrichmentScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val amapSettingsRepository: AmapSettingsRepository,
) {
    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    suspend fun enqueueIfReady(): Boolean {
        // Place names can be resolved by the free keyless provider; an AMap
        // key is optional. Only network consent is required.
        if (!amapSettingsRepository.isConsentGranted()) return false

        val request = OneTimeWorkRequestBuilder<LocationWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                30,
                TimeUnit.SECONDS,
            )
            .build()
        workManager.enqueueUniqueWork(
            LocationWorkKeys.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
        return true
    }

    fun cancel() {
        workManager.cancelUniqueWork(LocationWorkKeys.UNIQUE_WORK_NAME)
    }
}
