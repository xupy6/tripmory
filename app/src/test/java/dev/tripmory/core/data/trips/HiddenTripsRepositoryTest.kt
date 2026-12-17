package dev.tripmory.core.data.trips

import dev.tripmory.core.data.db.dao.HiddenTripDao
import dev.tripmory.core.data.db.entity.HiddenTripEntity
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenTripsRepositoryTest {
    @Test
    fun hideAndRestoreUpdateTheHiddenList() = runBlocking {
        val dao = FakeHiddenTripDao()
        val repository = HiddenTripsRepository(dao)
        val startAt = Instant.ofEpochMilli(1_000L)
        val endAt = Instant.ofEpochMilli(5_000L)

        assertTrue(repository.observeHiddenTrips().first().isEmpty())

        repository.hideTrip(
            tripId = "trip-1",
            titleSnapshot = "10.03–10.05",
            startAt = startAt,
            endAt = endAt,
        )

        val hidden = repository.observeHiddenTrips().first()
        assertEquals(1, hidden.size)
        assertEquals("trip-1", hidden.single().tripId)
        assertEquals("10.03–10.05", hidden.single().title)
        assertEquals(startAt, hidden.single().startAt)
        assertEquals(endAt, hidden.single().endAt)
        assertTrue(hidden.single().hiddenAt.toEpochMilli() > 0L)

        repository.restoreTrip("trip-1")

        assertTrue(repository.observeHiddenTrips().first().isEmpty())
    }

    @Test
    fun hidingTheSameTripAgainUpdatesItsSnapshotWithoutDuplicating() = runBlocking {
        val dao = FakeHiddenTripDao()
        val repository = HiddenTripsRepository(dao)
        val startAt = Instant.ofEpochMilli(1_000L)
        val endAt = Instant.ofEpochMilli(5_000L)

        repository.hideTrip("trip-1", "旧标题", startAt, endAt)
        repository.hideTrip("trip-1", "新标题", startAt, endAt)

        val hidden = repository.observeHiddenTrips().first()
        assertEquals(1, hidden.size)
        assertEquals("新标题", hidden.single().title)
    }

    private class FakeHiddenTripDao : HiddenTripDao {
        private val rows = linkedMapOf<String, HiddenTripEntity>()
        private val state = MutableStateFlow<List<HiddenTripEntity>>(emptyList())

        override fun observeAll(): Flow<List<HiddenTripEntity>> = state

        override suspend fun hide(hiddenTrip: HiddenTripEntity) {
            rows[hiddenTrip.tripId] = hiddenTrip
            emit()
        }

        override suspend fun restore(tripId: String) {
            rows.remove(tripId)
            emit()
        }

        private fun emit() {
            state.value = rows.values.sortedByDescending { it.hiddenAtEpochMs }
        }
    }
}
