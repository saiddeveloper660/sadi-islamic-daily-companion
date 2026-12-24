package com.example.data.backup

import com.example.data.local.DhikrSessionRecord
import com.example.data.local.DiaryEntry
import com.example.data.local.PrayerRecord
import com.example.data.local.QadaRecord
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BackupRecordCounts(
    val prayersCount: Int,
    val qadaCount: Int,
    val dhikrSessionsCount: Int,
    val diaryEntriesCount: Int
)

@JsonClass(generateAdapter = true)
data class BackupManifest(
    val appName: String = "Sadi",
    val formatVersion: Int = 2,
    val createdAt: String,
    val timestamp: Long,
    val isEncrypted: Boolean = false,
    val checksumSha256: String = "",
    val recordCounts: BackupRecordCounts
)

@JsonClass(generateAdapter = true)
data class UserPreferencesBackup(
    val useBanglaNumerals: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val activeDhikrName: String = "সুবহানাল্লাহ",
    val activeDhikrArabic: String = "سُبْحَانَ اللَّهِ",
    val activeDhikrCount: Int = 0,
    val activeDhikrTarget: Int = 33
)

@JsonClass(generateAdapter = true)
data class SadiBackupData(
    val prayers: List<PrayerRecord>,
    val qada: List<QadaRecord>,
    val dhikr: List<DhikrSessionRecord>,
    val diary: List<DiaryEntry>,
    val preferences: UserPreferencesBackup
)

@JsonClass(generateAdapter = true)
data class SadiBackupPayload(
    val manifest: BackupManifest,
    val data: SadiBackupData
)

enum class RestoreStrategy {
    REPLACE,
    MERGE
}

sealed class BackupResult {
    data class Success(val messageBangla: String, val recordCounts: BackupRecordCounts, val sizeBytes: Long) : BackupResult()
    data class Error(val errorMessageBangla: String, val exception: Throwable? = null) : BackupResult()
}

sealed class RestorePreviewResult {
    data class Valid(
        val manifest: BackupManifest,
        val payload: SadiBackupPayload,
        val sizeBytes: Long
    ) : RestorePreviewResult()
    data class PasswordRequired(val isEncrypted: Boolean = true) : RestorePreviewResult()
    data class Error(val errorMessageBangla: String) : RestorePreviewResult()
}
