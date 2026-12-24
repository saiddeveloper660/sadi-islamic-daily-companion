package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.PrayerStatus
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.security.SecurityUtil
import com.example.ui.util.BanglaUtil
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.format.DateTimeFormatter

class BackupManager(
    private val context: Context,
    private val database: AppDatabase,
    private val preferencesRepository: UserPreferencesRepository
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(SadiBackupPayload::class.java).indent("  ")
    private val dataAdapter = moshi.adapter(SadiBackupData::class.java)

    companion object {
        const val CURRENT_FORMAT_VERSION = 2
        const val PRE_RESTORE_BACKUP_FILENAME = "pre_restore_backup.json"
    }

    /**
     * Creates a complete backup payload and writes it to the specified OutputStream (e.g. SAF Uri).
     */
    suspend fun createBackup(
        outputStream: OutputStream,
        password: String? = null
    ): BackupResult = withContext(Dispatchers.IO) {
        try {
            val prayerDao = database.prayerDao()
            val qadaDao = database.qadaDao()
            val dhikrDao = database.dhikrDao()
            val diaryDao = database.diaryDao()

            val prayers = prayerDao.getAllPrayerRecordsSync()
            val qadas = qadaDao.getAllQadaRecordsSync()
            val dhikrs = dhikrDao.getAllSessionsSync()
            val diaries = diaryDao.getAllEntriesSync()
            val prefs = preferencesRepository.userPreferencesFlow.first()

            val counts = BackupRecordCounts(
                prayersCount = prayers.size,
                qadaCount = qadas.size,
                dhikrSessionsCount = dhikrs.size,
                diaryEntriesCount = diaries.size
            )

            val backupData = SadiBackupData(
                prayers = prayers,
                qada = qadas,
                dhikr = dhikrs,
                diary = diaries,
                preferences = UserPreferencesBackup(
                    useBanglaNumerals = prefs.useBanglaNumerals,
                    vibrationEnabled = prefs.vibrationEnabled,
                    soundEnabled = prefs.soundEnabled,
                    activeDhikrName = prefs.activeDhikrName,
                    activeDhikrArabic = prefs.activeDhikrArabic,
                    activeDhikrCount = prefs.activeDhikrCount,
                    activeDhikrTarget = prefs.activeDhikrTarget
                )
            )

            val dataJson = dataAdapter.toJson(backupData)
            val checksum = SecurityUtil.computeSha256Checksum(dataJson)
            val nowMillis = System.currentTimeMillis()
            val nowIso = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(nowMillis))

            val isEncrypted = !password.isNullOrBlank()
            val manifest = BackupManifest(
                appName = "Sadi",
                formatVersion = CURRENT_FORMAT_VERSION,
                createdAt = nowIso,
                timestamp = nowMillis,
                isEncrypted = isEncrypted,
                checksumSha256 = checksum,
                recordCounts = counts
            )

            val fullPayload = SadiBackupPayload(manifest = manifest, data = backupData)
            val jsonString = payloadAdapter.toJson(fullPayload)

            val bytesToWrite = if (isEncrypted) {
                SecurityUtil.encryptBackup(jsonString, password!!.toCharArray())
            } else {
                jsonString.toByteArray(Charsets.UTF_8)
            }

            outputStream.use { out ->
                out.write(bytesToWrite)
                out.flush()
            }

            val sizeBytes = bytesToWrite.size.toLong()
            val sizeFormatted = formatFileSize(sizeBytes)
            preferencesRepository.updateLastBackupInfo(nowMillis, "", sizeFormatted)

            val successMsg = if (isEncrypted) {
                "সফলভাবে পাসওয়ার্ড দ্বারা সুরক্ষিত ব্যাকআপ তৈরি হয়েছে (${counts.prayersCount} নামাজ, ${counts.qadaCount} কাজা, ${counts.diaryEntriesCount} ডায়েরি রেকর্ড)।"
            } else {
                "সফলভাবে আন-এনক্রিপ্টকৃত ব্যাকআপ তৈরি হয়েছে (${counts.prayersCount} নামাজ, ${counts.qadaCount} কাজা, ${counts.diaryEntriesCount} ডায়েরি রেকর্ড)।"
            }

            BackupResult.Success(successMsg, counts, sizeBytes)
        } catch (e: Exception) {
            BackupResult.Error("ব্যাকআপ তৈরিতে ত্রুটি দেখা দিয়েছে: ${e.localizedMessage ?: "অজানা সমস্যা"}", e)
        }
    }

    /**
     * Creates a backup file directly in the app's external files directory for immediate saving / sharing.
     */
    suspend fun createBackupDirectFile(
        filename: String,
        password: String? = null
    ): Pair<BackupResult, File?> = withContext(Dispatchers.IO) {
        try {
            val dir = context.getExternalFilesDir(null) ?: context.filesDir
            val backupFile = File(dir, filename)
            val outputStream = backupFile.outputStream()
            val result = createBackup(outputStream, password)
            if (result is BackupResult.Success) {
                Pair(result, backupFile)
            } else {
                Pair(result, null)
            }
        } catch (e: Exception) {
            Pair(BackupResult.Error("ব্যাকআপ ফাইল তৈরিতে ব্যর্থ: ${e.localizedMessage ?: "অজানা"}", e), null)
        }
    }

    /**
     * Builds an Intent to share or export the backup file to any external app (Drive, WhatsApp, Files, etc.)
     */
    fun getShareBackupIntent(file: File): android.content.Intent {
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = if (file.name.endsWith(".sadi")) "application/octet-stream" else "application/json"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            putExtra(android.content.Intent.EXTRA_SUBJECT, "সাদি ব্যাকআপ ফাইল")
            putExtra(android.content.Intent.EXTRA_TEXT, "সাদি অ্যাপের ডেটা ব্যাকআপ ফাইল (${file.name})")
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Inspects a chosen backup file stream, decrypts if password is provided, and validates integrity.
     */
    suspend fun inspectAndValidateBackup(
        inputStream: InputStream,
        password: String? = null
    ): RestorePreviewResult = withContext(Dispatchers.IO) {
        try {
            val bytes = inputStream.use { it.readBytes() }
            if (bytes.isEmpty()) {
                return@withContext RestorePreviewResult.Error("নির্বাচিত ব্যাকআপ ফাইলটি সম্পূর্ণ খালি।")
            }

            val isEncrypted = SecurityUtil.isEncryptedBackup(bytes)
            if (isEncrypted && password.isNullOrBlank()) {
                return@withContext RestorePreviewResult.PasswordRequired(isEncrypted = true)
            }

            val jsonString = if (isEncrypted) {
                try {
                    SecurityUtil.decryptBackup(bytes, password!!.toCharArray())
                } catch (e: Exception) {
                    return@withContext RestorePreviewResult.Error("ভুল পাসওয়ার্ড অথবা এনক্রিপ্টেড ব্যাকআপ ফাইলটি ক্ষতিগ্রস্ত।")
                }
            } else {
                String(bytes, Charsets.UTF_8)
            }

            val payload = try {
                payloadAdapter.fromJson(jsonString)
            } catch (e: Exception) {
                null
            }

            if (payload == null) {
                return@withContext RestorePreviewResult.Error("ব্যাকআপ ফাইলের গঠন বৈধ নয় বা ডেটা অপাঠ্য।")
            }

            val manifest = payload.manifest
            if (manifest.appName != "Sadi") {
                return@withContext RestorePreviewResult.Error("এই ফাইলটি সাদি (Sadi) অ্যাপের বৈধ ব্যাকআপ ফাইল নয়।")
            }

            if (manifest.formatVersion > CURRENT_FORMAT_VERSION) {
                return@withContext RestorePreviewResult.Error("ব্যাকআপ ফাইলটির সংস্করণ (${manifest.formatVersion}) আপনার বর্তমান অ্যাপের সংস্করণের চেয়ে নতুন। দয়া করে অ্যাপ আপডেট করুন।")
            }

            // Verify checksum if present
            if (manifest.checksumSha256.isNotBlank()) {
                val dataJson = dataAdapter.toJson(payload.data)
                val computedChecksum = SecurityUtil.computeSha256Checksum(dataJson)
                if (computedChecksum != manifest.checksumSha256) {
                    return@withContext RestorePreviewResult.Error("ব্যাকআপ ফাইলের ইন্টিগ্রিটি বা চেকসাম পরীক্ষা ব্যর্থ হয়েছে! ফাইলটি বিকৃত বা অসম্পূর্ণ হতে পারে।")
                }
            }

            RestorePreviewResult.Valid(
                manifest = manifest,
                payload = payload,
                sizeBytes = bytes.size.toLong()
            )
        } catch (e: Exception) {
            RestorePreviewResult.Error("ব্যাকআপ ফাইল যাচাই করতে ব্যর্থ: ${e.localizedMessage ?: "অজানা ত্রুটি"}")
        }
    }

    /**
     * Creates an internal pre-restore backup snapshot to guarantee rollback capability.
     */
    private suspend fun createPreRestoreSnapshot(): Boolean = withContext(Dispatchers.IO) {
        try {
            val snapshotFile = File(context.filesDir, PRE_RESTORE_BACKUP_FILENAME)
            snapshotFile.outputStream().use { out ->
                createBackup(out, password = null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Executes the restore in an atomic database transaction.
     */
    suspend fun restoreData(
        payload: SadiBackupPayload,
        strategy: RestoreStrategy
    ): BackupResult = withContext(Dispatchers.IO) {
        try {
            // Save automatic pre-restore snapshot
            createPreRestoreSnapshot()

            val prayerDao = database.prayerDao()
            val qadaDao = database.qadaDao()
            val dhikrDao = database.dhikrDao()
            val diaryDao = database.diaryDao()

            val backupData = payload.data

            database.withTransaction {
                when (strategy) {
                    RestoreStrategy.REPLACE -> {
                        // Safe clean replacement
                        prayerDao.clearAll()
                        qadaDao.clearAll()
                        dhikrDao.clearAll()
                        diaryDao.clearAll()

                        if (backupData.prayers.isNotEmpty()) {
                            prayerDao.insertAll(backupData.prayers)
                        }
                        if (backupData.qada.isNotEmpty()) {
                            qadaDao.insertAll(backupData.qada)
                        }
                        if (backupData.dhikr.isNotEmpty()) {
                            dhikrDao.insertSessions(backupData.dhikr)
                        }
                        if (backupData.diary.isNotEmpty()) {
                            diaryDao.insertAll(backupData.diary)
                        }
                    }

                    RestoreStrategy.MERGE -> {
                        // Merge prayers: keep existing or insert new, avoiding losing already fulfilled prayers
                        val existingPrayers = prayerDao.getAllPrayerRecordsSync()
                            .associateBy { "${it.date}_${it.prayerName}" }

                        val prayersToInsert = mutableListOf<com.example.data.local.PrayerRecord>()
                        for (bp in backupData.prayers) {
                            val key = "${bp.date}_${bp.prayerName}"
                            val existing = existingPrayers[key]
                            if (existing == null) {
                                prayersToInsert.add(bp)
                            } else if (existing.status == PrayerStatus.NOT_RECORDED.name &&
                                bp.status != PrayerStatus.NOT_RECORDED.name
                            ) {
                                prayersToInsert.add(bp.copy(id = existing.id))
                            }
                        }
                        if (prayersToInsert.isNotEmpty()) {
                            prayerDao.insertAll(prayersToInsert)
                        }

                        // Merge Qada: avoid exact duplicate originalMissedDate + prayerName
                        val existingQadas = qadaDao.getAllQadaRecordsSync()
                        val existingQadaKeys = existingQadas.map { "${it.originalMissedDate}_${it.prayerName}" }.toSet()

                        val qadasToInsert = backupData.qada.filter {
                            !existingQadaKeys.contains("${it.originalMissedDate}_${it.prayerName}")
                        }.map { it.copy(id = 0) } // allow room autogenerate unique IDs
                        if (qadasToInsert.isNotEmpty()) {
                            qadaDao.insertAll(qadasToInsert)
                        }

                        // Merge Dhikr: insert all distinct sessions
                        val existingTimestamps = dhikrDao.getAllSessionsSync().map { it.timestamp }.toSet()
                        val dhikrsToInsert = backupData.dhikr.filter { !existingTimestamps.contains(it.timestamp) }
                            .map { it.copy(id = 0) }
                        if (dhikrsToInsert.isNotEmpty()) {
                            dhikrDao.insertSessions(dhikrsToInsert)
                        }

                        // Merge Diary: keep newer or insert missing
                        val existingDiaries = diaryDao.getAllEntriesSync().associateBy { it.date }
                        val diariesToInsert = mutableListOf<com.example.data.local.DiaryEntry>()
                        for (bd in backupData.diary) {
                            val existing = existingDiaries[bd.date]
                            if (existing == null || bd.updatedAt > existing.updatedAt) {
                                diariesToInsert.add(bd)
                            }
                        }
                        if (diariesToInsert.isNotEmpty()) {
                            diaryDao.insertAll(diariesToInsert)
                        }
                    }
                }
            }

            // Restore user preferences
            val prefBackup = backupData.preferences
            preferencesRepository.setUseBanglaNumerals(prefBackup.useBanglaNumerals)
            preferencesRepository.setVibrationEnabled(prefBackup.vibrationEnabled)
            preferencesRepository.setSoundEnabled(prefBackup.soundEnabled)
            preferencesRepository.saveActiveTasbih(
                name = prefBackup.activeDhikrName,
                arabic = prefBackup.activeDhikrArabic,
                count = prefBackup.activeDhikrCount,
                target = prefBackup.activeDhikrTarget
            )

            val counts = BackupRecordCounts(
                prayersCount = backupData.prayers.size,
                qadaCount = backupData.qada.size,
                dhikrSessionsCount = backupData.dhikr.size,
                diaryEntriesCount = backupData.diary.size
            )

            BackupResult.Success(
                messageBangla = "ব্যাকআপ সফলভাবে রিস্টোর সম্পন্ন হয়েছে! ${counts.prayersCount} নামাজ, ${counts.qadaCount} কাজা এবং ${counts.diaryEntriesCount} ডায়েরি রেকর্ড সমন্বয় করা হয়েছে।",
                recordCounts = counts,
                sizeBytes = 0L
            )
        } catch (e: Exception) {
            BackupResult.Error("ব্যাকআপ রিস্টোর করার সময় সমস্যা হয়েছে: ${e.localizedMessage ?: "অজানা ত্রুটি"}", e)
        }
    }

    private fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${"%.1f".format(bytes / 1024f)} KB"
            else -> "${"%.2f".format(bytes / (1024f * 1024f))} MB"
        }
    }
}
