package dev.tripmory.core.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import dev.tripmory.core.data.db.entity.ScanMetaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanMetaDao {
    @Query("SELECT * FROM scan_meta WHERE id = ${ScanMetaEntity.SINGLETON_ID}")
    fun observe(): Flow<ScanMetaEntity?>

    @Query("SELECT * FROM scan_meta WHERE id = ${ScanMetaEntity.SINGLETON_ID}")
    suspend fun get(): ScanMetaEntity?

    @Upsert
    suspend fun upsert(meta: ScanMetaEntity)
}
