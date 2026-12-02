package com.example.data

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

@Entity(tableName = "cv_profiles")
data class CvEntity(
    @PrimaryKey val id: String,
    val title: String,
    val updatedAt: Long,
    val payloadJson: String
)

@Entity(tableName = "template_presets")
data class TemplatePresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isBuiltIn: Boolean,
    val createdAt: Long,
    val payloadJson: String
)

@Dao
interface CvDao {
    @Query("SELECT * FROM cv_profiles ORDER BY updatedAt DESC")
    fun observeAllCvs(): Flow<List<CvEntity>>

    @Query("SELECT * FROM cv_profiles WHERE id = :id LIMIT 1")
    fun observeCvById(id: String): Flow<CvEntity?>

    @Query("SELECT * FROM cv_profiles WHERE id = :id LIMIT 1")
    suspend fun getCvById(id: String): CvEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCv(entity: CvEntity)

    @Query("DELETE FROM cv_profiles WHERE id = :id")
    suspend fun deleteCvById(id: String)
}

@Dao
interface TemplatePresetDao {
    @Query("SELECT * FROM template_presets ORDER BY isBuiltIn DESC, createdAt ASC")
    fun observeAllPresets(): Flow<List<TemplatePresetEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(entities: List<TemplatePresetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreset(entity: TemplatePresetEntity)

    @Query("DELETE FROM template_presets WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomPresetById(id: String)
}

@Database(
    entities = [CvEntity::class, TemplatePresetEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FolioDatabase : RoomDatabase() {
    abstract fun cvDao(): CvDao
    abstract fun templatePresetDao(): TemplatePresetDao

    companion object {
        @Volatile
        private var INSTANCE: FolioDatabase? = null

        fun getInstance(context: Context): FolioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FolioDatabase::class.java,
                    "foliocraft_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
