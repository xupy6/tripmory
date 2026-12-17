package dev.tripmory.core.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Metadata of the most recent successful scan. Only one row exists (id = 0).
 */
@Entity(tableName = "scan_meta")
data class ScanMetaEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val rangeStartMs: Long,
    val rangeEndMs: Long,
    val completedAtMs: Long,
    val scannedCount: Int,
    val skippedCount: Int,
) {
    companion object {
        const val SINGLETON_ID = 0
    }
}
