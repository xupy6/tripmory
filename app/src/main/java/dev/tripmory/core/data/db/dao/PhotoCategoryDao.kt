package dev.tripmory.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.tripmory.core.data.db.entity.PhotoCategoryEntity
import dev.tripmory.core.data.db.model.CategoryCoverRow
import dev.tripmory.core.data.db.model.CategoryPhotoRow
import dev.tripmory.core.data.db.model.CategorySummaryRow
import dev.tripmory.core.data.db.model.CategoryTripRow
import dev.tripmory.core.data.db.model.ClassifyPhotoRow
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoCategoryDao {
    /**
     * Trip photos without any classification row yet. A photo is marked with
     * the sentinel category when examined, so failures are not retried forever.
     */
    @Query(
        """
        SELECT DISTINCT p.mediaId AS mediaId, p.contentUri AS contentUri
        FROM photos p
        INNER JOIN trip_photos tp ON tp.mediaId = p.mediaId
        WHERE p.mediaId NOT IN (SELECT mediaId FROM photo_categories)
        ORDER BY p.takenAtEpochMs DESC
        LIMIT :limit
        """,
    )
    suspend fun unclassified(limit: Int): List<ClassifyPhotoRow>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1
            FROM photos p
            INNER JOIN trip_photos tp ON tp.mediaId = p.mediaId
            WHERE p.mediaId NOT IN (SELECT mediaId FROM photo_categories)
        )
        """,
    )
    suspend fun hasUnclassified(): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(rows: List<PhotoCategoryEntity>)

    @Query("DELETE FROM photo_categories")
    suspend fun deleteAll()

    @Query(
        """
        SELECT COUNT(DISTINCT p.mediaId)
        FROM photos p
        INNER JOIN trip_photos tp ON tp.mediaId = p.mediaId
        WHERE p.mediaId NOT IN (SELECT mediaId FROM photo_categories)
        """,
    )
    fun observeRemainingCount(): Flow<Int>

    @Query(
        """
        SELECT
            pc.categoryId AS categoryId,
            COUNT(DISTINCT p.mediaId) AS photoCount,
            COUNT(DISTINCT tp.tripId) AS tripCount
        FROM photo_categories pc
        INNER JOIN photos p ON p.mediaId = pc.mediaId
        INNER JOIN trip_photos tp ON tp.mediaId = pc.mediaId
        LEFT JOIN hidden_trips h ON h.tripId = tp.tripId
        WHERE h.tripId IS NULL
          AND pc.categoryId != '__none__'
        GROUP BY pc.categoryId
        """,
    )
    fun observeSummary(): Flow<List<CategorySummaryRow>>

    @Query(
        """
        SELECT
            pc.categoryId AS categoryId,
            p.contentUri AS contentUri,
            p.takenAtEpochMs AS takenAtEpochMs
        FROM photo_categories pc
        INNER JOIN photos p ON p.mediaId = pc.mediaId
        INNER JOIN trip_photos tp ON tp.mediaId = pc.mediaId
        LEFT JOIN hidden_trips h ON h.tripId = tp.tripId
        WHERE h.tripId IS NULL
          AND pc.categoryId != '__none__'
        GROUP BY pc.categoryId, p.mediaId
        ORDER BY p.takenAtEpochMs DESC
        """,
    )
    fun observeCovers(): Flow<List<CategoryCoverRow>>

    @Query(
        """
        SELECT
            p.mediaId AS mediaId,
            p.contentUri AS contentUri,
            p.takenAtEpochMs AS takenAtEpochMs,
            MAX(pg.label) AS placeLabel
        FROM photo_categories pc
        INNER JOIN photos p ON p.mediaId = pc.mediaId
        INNER JOIN trip_photos tp ON tp.mediaId = pc.mediaId
        LEFT JOIN hidden_trips h ON h.tripId = tp.tripId
        LEFT JOIN place_groups pg ON pg.id = tp.placeGroupId
        WHERE pc.categoryId = :categoryId
          AND pc.categoryId != '__none__'
          AND h.tripId IS NULL
        GROUP BY p.mediaId, p.contentUri, p.takenAtEpochMs
        ORDER BY p.takenAtEpochMs DESC
        """,
    )
    fun observeCategoryPhotos(categoryId: String): Flow<List<CategoryPhotoRow>>

    @Query(
        """
        SELECT DISTINCT pc.categoryId AS categoryId, tp.tripId AS tripId
        FROM photo_categories pc
        INNER JOIN trip_photos tp ON tp.mediaId = pc.mediaId
        INNER JOIN trips t ON t.id = tp.tripId
        LEFT JOIN hidden_trips h ON h.tripId = t.id
        WHERE h.tripId IS NULL
          AND pc.categoryId != '__none__'
        """,
    )
    fun observeCategoryTripRows(): Flow<List<CategoryTripRow>>
}
