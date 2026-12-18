package dev.tripmory.core.data.location

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.tripmory.core.data.settings.AmapSettingsRepository
import dev.tripmory.core.domain.amap.GeocodeFailureKind
import dev.tripmory.core.domain.amap.GeocodeOutcome
import dev.tripmory.core.domain.amap.SelectedPlaceLabel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Localizes current, unresolved place groups. It runs sequentially at low
 * rate, checks the current scan token before every write, and leaves groups
 * unresolved on failure so other features are never blocked.
 */
@HiltWorker
class LocationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val amapSettingsRepository: AmapSettingsRepository,
    private val geocoder: PlaceGeocoder,
    private val repository: LocationEnrichmentRepository,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        if (!amapSettingsRepository.isConsentGranted()) return Result.success()
        val scanToken = repository.currentScanToken() ?: return Result.success()
        val unresolved = repository.unresolvedGroups()
        if (unresolved.isEmpty()) {
            amapSettingsRepository.recordEnrichmentFailure(null)
            return Result.success()
        }

        var retryableFailure: GeocodeFailureKind? = null
        var emptyFailure: GeocodeFailureKind? = null
        var stopFailure: GeocodeFailureKind? = null
        var stateChanged = false

        for (group in unresolved) {
            if (!amapSettingsRepository.isConsentGranted() || repository.currentScanToken() != scanToken) {
                stateChanged = true
                break
            }

            val cached = repository.findCached(group.cacheKey)
            if (cached != null) {
                val applied = repository.applyResolvedGroup(
                    scanToken = scanToken,
                    groupId = group.id,
                    cacheKey = group.cacheKey,
                    place = SelectedPlaceLabel(
                        label = cached.label,
                        city = cached.city,
                        district = cached.district,
                    ),
                    fetchedAtEpochMs = null,
                )
                if (!applied) {
                    stateChanged = true
                    break
                }
                continue
            }

            val outcome = try {
                geocoder.reverseGeocode(group.representative)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                GeocodeOutcome.Failure(GeocodeFailureKind.UNKNOWN)
            }

            when (outcome) {
                is GeocodeOutcome.Success -> {
                    val applied = repository.applyResolvedGroup(
                        scanToken = scanToken,
                        groupId = group.id,
                        cacheKey = group.cacheKey,
                        place = outcome.place,
                        fetchedAtEpochMs = System.currentTimeMillis(),
                    )
                    if (!applied) {
                        stateChanged = true
                        break
                    }
                    // Keep requests sequential and well below public API limits.
                    delay(600)
                }

                is GeocodeOutcome.Failure -> {
                    when (outcome.kind) {
                        GeocodeFailureKind.NETWORK,
                        GeocodeFailureKind.TIMEOUT,
                        GeocodeFailureKind.SERVICE,
                        -> {
                            retryableFailure = outcome.kind
                            delay(600)
                        }

                        GeocodeFailureKind.INVALID_KEY,
                        GeocodeFailureKind.QUOTA,
                        GeocodeFailureKind.NEEDS_RESTART,
                        -> {
                            stopFailure = outcome.kind
                            break
                        }

                        GeocodeFailureKind.NOT_READY -> {
                            stateChanged = true
                            break
                        }

                        GeocodeFailureKind.EMPTY,
                        GeocodeFailureKind.UNKNOWN,
                        -> {
                            emptyFailure = outcome.kind
                        }
                    }
                }
            }
        }

        val tokenStillCurrent = repository.refreshTripTitles(scanToken)

        val shouldRetry = retryableFailure != null &&
            !stateChanged &&
            stopFailure == null &&
            runAttemptCount < MAX_RETRY_ATTEMPTS

        if (!stateChanged && tokenStillCurrent) {
            if (shouldRetry) {
                // Keep any previous status until the final attempt settles.
            } else {
                amapSettingsRepository.recordEnrichmentFailure(
                    stopFailure ?: retryableFailure ?: emptyFailure,
                )
            }
        }

        return if (shouldRetry) Result.retry() else Result.success()
    }

    private companion object {
        const val MAX_RETRY_ATTEMPTS = 2
    }
}
