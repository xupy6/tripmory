package dev.tripmory.core.data.insights

import dev.tripmory.core.data.db.TripmoryDatabase
import dev.tripmory.core.data.db.model.CategoryTripRow
import dev.tripmory.core.data.db.model.TripCardRow
import dev.tripmory.core.domain.insights.SummaryTrip
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Aggregates current, non-hidden trips with their content categories for summaries. */
@Singleton
class TravelSummaryRepository @Inject constructor(
    private val database: TripmoryDatabase,
) {
    fun observeTrips(): Flow<List<SummaryTrip>> = combine(
        database.tripDao().observeTripCards(),
        database.photoCategoryDao().observeCategoryTripRows(),
        database.tripDao().observeTripPreviewPhotos(),
    ) { tripRows: List<TripCardRow>, categoryRows: List<CategoryTripRow>, previewRows ->
        val categoriesByTrip = categoryRows.groupBy({ it.tripId }, { it.categoryId })
        val previewsByTrip = previewRows.groupBy({ it.tripId }, { it.contentUri })
        tripRows.map { row ->
            SummaryTrip(
                id = row.id,
                title = row.title,
                startAtEpochMs = row.startAtEpochMs,
                endAtEpochMs = row.endAtEpochMs,
                photoCount = row.photoCount,
                locationCount = row.locationCount,
                categoryIds = categoriesByTrip[row.id].orEmpty().toSet(),
                previewContentUris = previewsByTrip[row.id].orEmpty().take(4),
            )
        }
    }
}
