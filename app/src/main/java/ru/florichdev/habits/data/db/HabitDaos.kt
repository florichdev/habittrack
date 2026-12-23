package ru.florichdev.habits.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits ORDER BY sortOrder ASC, id ASC")
    suspend fun getAll(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY sortOrder ASC, id ASC")
    suspend fun getActive(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): HabitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(habit: HabitEntity): Long

    @Update
    suspend fun update(habit: HabitEntity)

    @Query("UPDATE habits SET sortOrder = :order WHERE id = :id")
    suspend fun updateSortOrder(id: Long, order: Int)

    @Query("UPDATE habits SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("UPDATE habits SET createdEpochDay = :createdEpochDay WHERE id = :id")
    suspend fun updateCreatedEpochDay(id: Long, createdEpochDay: Long)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM habits")
    suspend fun deleteAll()
}

@Dao
interface HabitEntryDao {
    @Query("SELECT * FROM habit_entries")
    fun observeAll(): Flow<List<HabitEntryEntity>>

    @Query("SELECT * FROM habit_entries")
    suspend fun getAll(): List<HabitEntryEntity>

    @Query("SELECT * FROM habit_entries WHERE habitId = :habitId AND epochDay = :epochDay LIMIT 1")
    suspend fun getEntry(habitId: Long, epochDay: Long): HabitEntryEntity?

    @Query("SELECT * FROM habit_entries WHERE epochDay = :epochDay")
    suspend fun getEntriesForDay(epochDay: Long): List<HabitEntryEntity>

    @Query("SELECT * FROM habit_entries WHERE habitId = :habitId AND epochDay BETWEEN :startEpochDay AND :endEpochDay")
    suspend fun getEntriesForHabitInRange(habitId: Long, startEpochDay: Long, endEpochDay: Long): List<HabitEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: HabitEntryEntity): Long

    @Query("DELETE FROM habit_entries WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteEntry(habitId: Long, epochDay: Long)

    @Query("DELETE FROM habit_entries")
    suspend fun deleteAll()
}

@Dao
interface PauseDao {
    @Query("SELECT * FROM pauses ORDER BY startEpochDay DESC")
    fun observeAll(): Flow<List<PauseEntity>>

    @Query("SELECT * FROM pauses ORDER BY startEpochDay DESC")
    suspend fun getAll(): List<PauseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pause: PauseEntity): Long

    @Query("DELETE FROM pauses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM pauses")
    suspend fun deleteAll()
}

@Dao
interface SkipReasonDao {
    @Query("SELECT * FROM skip_reasons ORDER BY id ASC")
    fun observeAll(): Flow<List<SkipReasonEntity>>

    @Query("SELECT * FROM skip_reasons ORDER BY id ASC")
    suspend fun getAll(): List<SkipReasonEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(reason: SkipReasonEntity): Long

    @Query("DELETE FROM skip_reasons")
    suspend fun deleteAll()
}

