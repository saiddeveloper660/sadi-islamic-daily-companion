package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "qada_records",
    indices = [
        Index(value = ["prayerRecordId"]),
        Index(value = ["prayerName"]),
        Index(value = ["isCompleted"]),
        Index(value = ["originalMissedDate"]),
        Index(value = ["completionDate"])
    ]
)
data class QadaRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val prayerRecordId: Long? = null, // Link to original PrayerRecord if tied to a specific tracked day
    val prayerName: String, // FAJR, DHUHR, ASR, MAGHRIB, ISHA
    val originalMissedDate: String, // YYYY-MM-DD
    val isCompleted: Boolean = false,
    val completionDate: String? = null, // YYYY-MM-DD
    val completionTimestamp: Long? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
