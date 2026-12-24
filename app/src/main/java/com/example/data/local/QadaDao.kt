package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QadaDao {
    @Query("SELECT * FROM qada_records ORDER BY isCompleted ASC, originalMissedDate ASC, id ASC")
    fun getAllQadaRecords(): Flow<List<QadaRecord>>

    @Query("SELECT * FROM qada_records ORDER BY isCompleted ASC, originalMissedDate ASC, id ASC")
    suspend fun getAllQadaRecordsSync(): List<QadaRecord>

    @Query("SELECT * FROM qada_records WHERE isCompleted = 0 ORDER BY originalMissedDate ASC, id ASC")
    fun getOutstandingQadas(): Flow<List<QadaRecord>>

    @Query("SELECT * FROM qada_records WHERE isCompleted = 0 ORDER BY originalMissedDate ASC, id ASC")
    suspend fun getOutstandingQadasSync(): List<QadaRecord>

    @Query("SELECT * FROM qada_records WHERE isCompleted = 1 ORDER BY completionTimestamp DESC, completionDate DESC")
    fun getCompletedQadas(): Flow<List<QadaRecord>>

    @Query("SELECT * FROM qada_records WHERE isCompleted = 1 ORDER BY completionTimestamp DESC, completionDate DESC")
    suspend fun getCompletedQadasSync(): List<QadaRecord>

    @Query("SELECT * FROM qada_records WHERE prayerRecordId = :prayerRecordId LIMIT 1")
    suspend fun getQadaByPrayerRecordId(prayerRecordId: Long): QadaRecord?

    @Query("SELECT * FROM qada_records WHERE id = :id LIMIT 1")
    suspend fun getQadaById(id: Long): QadaRecord?

    @Query("SELECT * FROM qada_records WHERE prayerName = :prayerName AND isCompleted = 0")
    suspend fun getOutstandingByPrayerName(prayerName: String): List<QadaRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQada(record: QadaRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<QadaRecord>)

    @Update
    suspend fun updateQada(record: QadaRecord)

    @Query("DELETE FROM qada_records WHERE id = :id")
    suspend fun deleteQada(id: Long)

    @Query("DELETE FROM qada_records WHERE prayerRecordId = :prayerRecordId")
    suspend fun deleteQadaByPrayerRecordId(prayerRecordId: Long)

    @Query("DELETE FROM qada_records")
    suspend fun clearAll()
}
