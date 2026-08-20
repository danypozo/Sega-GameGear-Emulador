package com.example.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.data.model.RomEntity
import com.example.data.model.SaveStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RomDao {
    @Query("SELECT * FROM roms ORDER BY lastPlayedTimestamp DESC, title ASC")
    fun getAllRoms(): Flow<List<RomEntity>>

    @Query("SELECT * FROM roms WHERE isFavorite = 1 ORDER BY title ASC")
    fun getFavoriteRoms(): Flow<List<RomEntity>>

    @Query("SELECT * FROM roms WHERE title LIKE '%' || :query || '%' OR genre LIKE '%' || :query || '%'")
    fun searchRoms(query: String): Flow<List<RomEntity>>

    @Query("SELECT * FROM roms WHERE id = :id LIMIT 1")
    suspend fun getRomById(id: String): RomEntity?

    @Query("SELECT * FROM roms")
    suspend fun getAllRomsList(): List<RomEntity>

    @Query("DELETE FROM roms WHERE isBuiltIn = 1")
    suspend fun deleteBuiltInRoms()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRom(rom: RomEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoms(roms: List<RomEntity>)

    @Update
    suspend fun updateRom(rom: RomEntity)

    @Delete
    suspend fun deleteRom(rom: RomEntity)

    @Query("DELETE FROM roms WHERE id = :id")
    suspend fun deleteRomById(id: String)
}

@Dao
interface SaveStateDao {
    @Query("SELECT * FROM save_states WHERE romId = :romId ORDER BY slotIndex ASC")
    fun getStatesForRom(romId: String): Flow<List<SaveStateEntity>>

    @Query("SELECT * FROM save_states WHERE romId = :romId AND slotIndex = :slotIndex LIMIT 1")
    suspend fun getStateBySlot(romId: String, slotIndex: Int): SaveStateEntity?

    @Query("SELECT * FROM save_states ORDER BY timestamp DESC")
    fun getAllStates(): Flow<List<SaveStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertState(state: SaveStateEntity)

    @Delete
    suspend fun deleteState(state: SaveStateEntity)

    @Query("DELETE FROM save_states WHERE romId = :romId")
    suspend fun deleteStatesForRom(romId: String)
}

@Database(
    entities = [RomEntity::class, SaveStateEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun romDao(): RomDao
    abstract fun saveStateDao(): SaveStateDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gamegear_gear_database.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
