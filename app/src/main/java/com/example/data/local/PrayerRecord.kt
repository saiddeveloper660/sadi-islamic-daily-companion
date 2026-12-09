package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "prayer_records",
    indices = [
        Index(value = ["date", "prayerName"], unique = true),
        Index(value = ["date"]),
        Index(value = ["status"]),
        Index(value = ["date", "status"])
    ]
)
data class PrayerRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // ISO-8601: YYYY-MM-DD (original prayer date)
    val prayerName: String, // FAJR, DHUHR, ASR, MAGHRIB, ISHA
    val status: String, // NOT_RECORDED, PERFORMED_ON_TIME, MISSED, QADA_COMPLETED
    val recordedAt: Long = System.currentTimeMillis(),
    val notes: String? = null,
    val completionDate: String? = null, // ISO-8601 date when Qaza was completed later
    val completionTimestamp: Long? = null
)
