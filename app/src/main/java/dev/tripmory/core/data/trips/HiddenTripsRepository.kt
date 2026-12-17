package dev.tripmory.core.data.trips

import dev.tripmory.core.data.db.dao.HiddenTripDao
import dev.tripmory.core.data.db.entity.HiddenTripEntity
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class HiddenTripSummary(
    val tripId: String,
    val title: String,
    val startAt: Instant,
    val endAt: Instant,
    val hiddenAt: Instant,
)

@Singleton
class HiddenTripsRepository @Inject constructor(
    private val hiddenTripDao: HiddenTripDao,
) {
    fun observeHiddenTrips(): Flow<List<HiddenTripSummary>> =
        hiddenTripDao.observeAll().map { rows ->
            rows.map { row ->
                HiddenTripSummary(
                    tripId = row.tripId,
                    title = row.titleSnapshot,
                    startAt = Instant.ofEpochMilli(row.startAtEpochMs),
                    endAt = Instant.ofEpochMilli(row.endAtEpochMs),
                    hiddenAt = Instant.ofEpochMilli(row.hiddenAtEpochMs),
                )
            }
        }

    suspend fun hideTrip(
        tripId: String,
        titleSnapshot: String,
        startAt: Instant,
        endAt: Instant,
    ) {
        hiddenTripDao.hide(
            HiddenTripEntity(
                tripId = tripId,
                startAtEpochMs = startAt.toEpochMilli(),
                endAtEpochMs = endAt.toEpochMilli(),
                titleSnapshot = titleSnapshot,
                hiddenAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun restoreTrip(tripId: String) {
        hiddenTripDao.restore(tripId)
    }
}
