package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DhikrDao {
    @Query("SELECT * FROM dhikr_sessions ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<DhikrSessionRecord>>

    @Query("SELECT * FROM dhikr_sessions ORDER BY timestamp DESC")
    suspend fun getAllSessionsSync(): List<DhikrSessionRecord>

    @Query("SELECT COUNT(*) FROM dhikr_sessions")
    fun getSessionCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: DhikrSessionRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessions(sessions: List<DhikrSessionRecord>)

    @Query("DELETE FROM dhikr_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("DELETE FROM dhikr_sessions")
    suspend fun clearAll()
}
