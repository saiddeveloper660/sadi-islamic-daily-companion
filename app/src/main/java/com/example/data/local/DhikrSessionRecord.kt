package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dhikr_sessions")
data class DhikrSessionRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dhikrName: String,
    val arabicText: String,
    val targetCount: Int, // 33, 100, custom, or 0 (unlimited)
    val completedCount: Int,
    val timestamp: Long = System.currentTimeMillis()
)
