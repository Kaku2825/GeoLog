package com.geolog.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY createdAt ASC")
    suspend fun getAllOnce(): List<ProjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface RecordDao {
    @Query("SELECT * FROM records WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeByProject(projectId: String): Flow<List<RecordEntity>>

    @Query("SELECT * FROM records WHERE projectId = :projectId ORDER BY createdAt ASC")
    suspend fun getByProjectAsc(projectId: String): List<RecordEntity>

    @Query("SELECT COUNT(*) FROM records WHERE projectId = :projectId")
    suspend fun countByProject(projectId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: RecordEntity)

    @Update
    suspend fun update(record: RecordEntity)

    @Query("DELETE FROM records WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM records WHERE projectId = :projectId")
    suspend fun deleteByProject(projectId: String)
}

@Database(
    entities = [ProjectEntity::class, RecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GeoLogDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun recordDao(): RecordDao

    companion object {
        @Volatile
        private var INSTANCE: GeoLogDatabase? = null

        fun getInstance(context: Context): GeoLogDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GeoLogDatabase::class.java,
                    "geolog.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
