package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerDao {
    @Query("SELECT * FROM prayer_records WHERE date = :date ORDER BY id ASC")
    fun getPrayersForDate(date: String): Flow<List<PrayerRecord>>

    @Query("SELECT * FROM prayer_records WHERE date = :date ORDER BY id ASC")
    suspend fun getPrayersForDateSync(date: String): List<PrayerRecord>

    @Query("SELECT * FROM prayer_records WHERE date = :date AND prayerName = :prayerName LIMIT 1")
    suspend fun getPrayer(date: String, prayerName: String): PrayerRecord?

    @Query("SELECT * FROM prayer_records WHERE id = :id LIMIT 1")
    suspend fun getPrayerById(id: Long): PrayerRecord?

    @Query("SELECT * FROM prayer_records WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC, id ASC")
    fun getPrayersBetweenDates(startDate: String, endDate: String): Flow<List<PrayerRecord>>

    @Query("SELECT * FROM prayer_records WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC, id ASC")
    suspend fun getPrayersBetweenDatesSync(startDate: String, endDate: String): List<PrayerRecord>

    @Query("SELECT * FROM prayer_records ORDER BY date DESC, id ASC")
    fun getAllPrayerRecords(): Flow<List<PrayerRecord>>

    @Query("SELECT * FROM prayer_records ORDER BY date DESC, id ASC")
    suspend fun getAllPrayerRecordsSync(): List<PrayerRecord>

    @Query("SELECT MIN(date) FROM prayer_records WHERE status != 'NOT_RECORDED'")
    suspend fun getEarliestPrayerDate(): String?

    @Query("SELECT COUNT(*) FROM prayer_records WHERE date = :date AND status != 'NOT_RECORDED'")
    suspend fun getRecordedCountForDateSync(date: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(record: PrayerRecord): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<PrayerRecord>)

    @Update
    suspend fun update(record: PrayerRecord)

    @Query("DELETE FROM prayer_records WHERE id = :id")
    suspend fun deletePrayerById(id: Long)

    @Query("DELETE FROM prayer_records WHERE date = :date AND prayerName = :prayerName")
    suspend fun deletePrayer(date: String, prayerName: String)

    @Query("DELETE FROM prayer_records")
    suspend fun clearAll()
}
