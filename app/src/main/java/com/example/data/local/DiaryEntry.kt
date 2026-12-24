package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diary_entries")
data class DiaryEntry(
    @PrimaryKey
    val date: String, // YYYY-MM-DD (one entry per day, easily editable/extendable)
    val title: String,
    val content: String,
    val moodRating: Int = 0, // 0 = not set, 1 = বিষণ্ণ, 2 = চিন্তিত, 3 = স্বাভাবিক, 4 = আনন্দিত, 5 = শোকরগুজার
    val checklistJson: String = "", // Comma-delimited or JSON of routine checklist items
    val updatedAt: Long = System.currentTimeMillis()
)
