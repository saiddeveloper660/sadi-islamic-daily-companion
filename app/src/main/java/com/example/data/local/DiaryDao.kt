package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_entries ORDER BY date DESC")
    fun getAllEntries(): Flow<List<DiaryEntry>>

    @Query("SELECT * FROM diary_entries ORDER BY date DESC")
    suspend fun getAllEntriesSync(): List<DiaryEntry>

    @Query("SELECT COUNT(*) FROM diary_entries")
    fun getEntryCount(): Flow<Int>

    @Query("SELECT * FROM diary_entries WHERE date = :date LIMIT 1")
    fun getEntryForDate(date: String): Flow<DiaryEntry?>

    @Query("SELECT * FROM diary_entries WHERE date = :date LIMIT 1")
    suspend fun getEntryForDateSync(date: String): DiaryEntry?

    @Query("SELECT * FROM diary_entries WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' ORDER BY date DESC")
    fun searchEntries(query: String): Flow<List<DiaryEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(entry: DiaryEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<DiaryEntry>)

    @Query("DELETE FROM diary_entries WHERE date = :date")
    suspend fun deleteEntry(date: String)

    @Query("DELETE FROM diary_entries")
    suspend fun clearAll()
}
