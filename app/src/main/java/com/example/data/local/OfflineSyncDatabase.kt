package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "pending_sync_ops")
data class PendingSyncOpEntity(
    @PrimaryKey val dedupKey: String,
    val opType: String, // "ATTENDANCE"
    val targetId: String,
    val targetName: String,
    val targetType: String,
    val mode: String,
    val method: String,
    val status: String,
    val dateKey: String,
    val timeLabel: String,
    val syncState: String = "PENDING", // PENDING, FAILED
    val lastError: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface PendingSyncDao {
    @Query("SELECT * FROM pending_sync_ops ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<PendingSyncOpEntity>>

    @Query("SELECT * FROM pending_sync_ops ORDER BY createdAtMillis ASC")
    suspend fun getAllOnce(): List<PendingSyncOpEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(op: PendingSyncOpEntity)

    @Query("DELETE FROM pending_sync_ops WHERE dedupKey = :dedupKey")
    suspend fun deleteByKey(dedupKey: String)

    @Query("UPDATE pending_sync_ops SET syncState = 'FAILED', lastError = :error WHERE dedupKey = :dedupKey")
    suspend fun markFailed(dedupKey: String, error: String)
}

@Database(entities = [PendingSyncOpEntity::class], version = 1, exportSchema = false)
abstract class OfflineSyncDatabase : RoomDatabase() {
    abstract fun pendingSyncDao(): PendingSyncDao

    companion object {
        @Volatile
        private var INSTANCE: OfflineSyncDatabase? = null

        fun getInstance(context: Context): OfflineSyncDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OfflineSyncDatabase::class.java,
                    "kcspb_offline_queue.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
    }
}
