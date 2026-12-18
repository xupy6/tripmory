package dev.tripmory.core.data.collections

import dev.tripmory.core.data.db.TripmoryDatabase
import dev.tripmory.core.data.db.entity.PhotoCategoryEntity
import dev.tripmory.core.domain.memories.MemoryCategory
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

data class MemoryCollection(
    val category: MemoryCategory,
    val photoCount: Int,
    val tripCount: Int,
    val covers: List<String>,
)

data class CollectionPhoto(
    val mediaId: Long,
    val contentUri: String,
    val takenAtEpochMs: Long,
    val placeLabel: String?,
)

@Singleton
class MemoryCollectionsRepository @Inject constructor(
    database: TripmoryDatabase,
) {
    private val dao = database.photoCategoryDao()

    /** Categories in product order, including empty ones; the UI filters them. */
    fun observeCollections(): Flow<List<MemoryCollection>> =
        combine(dao.observeSummary(), dao.observeCovers()) { summaries, covers ->
            val summaryById = summaries.associateBy { it.categoryId }
            val coversById = covers.groupBy { it.categoryId }
            MemoryCategory.entries.map { category ->
                val summary = summaryById[category.id]
                MemoryCollection(
                    category = category,
                    photoCount = summary?.photoCount ?: 0,
                    tripCount = summary?.tripCount ?: 0,
                    covers = coversById[category.id].orEmpty().map { it.contentUri }.take(MAX_COVERS),
                )
            }
        }

    fun observeRemainingCount(): Flow<Int> = dao.observeRemainingCount()

    fun observeCategoryPhotos(categoryId: String): Flow<List<CollectionPhoto>> =
        dao.observeCategoryPhotos(categoryId).map { rows ->
            rows.map { row ->
                CollectionPhoto(
                    mediaId = row.mediaId,
                    contentUri = row.contentUri,
                    takenAtEpochMs = row.takenAtEpochMs,
                    placeLabel = row.placeLabel,
                )
            }
        }

    suspend fun unclassified(limit: Int) = dao.unclassified(limit)

    suspend fun clearClassifications() = dao.deleteAll()

    suspend fun hasUnclassified(): Boolean = dao.hasUnclassified()

    suspend fun saveClassification(
        mediaId: Long,
        categoryIds: List<String>,
        classifiedAtEpochMs: Long,
    ) {
        val rows = if (categoryIds.isEmpty()) {
            listOf(
                PhotoCategoryEntity(
                    mediaId = mediaId,
                    categoryId = UNCATEGORIZED,
                    confidence = 0f,
                    classifiedAtEpochMs = classifiedAtEpochMs,
                ),
            )
        } else {
            categoryIds.map { id ->
                PhotoCategoryEntity(
                    mediaId = mediaId,
                    categoryId = id,
                    confidence = 1f,
                    classifiedAtEpochMs = classifiedAtEpochMs,
                )
            }
        }
        dao.insertAll(rows)
    }

    companion object {
        const val UNCATEGORIZED = "__none__"
        private const val MAX_COVERS = 4
    }
}
