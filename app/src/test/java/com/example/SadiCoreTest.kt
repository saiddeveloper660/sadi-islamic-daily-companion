package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.DiaryEntry
import com.example.data.local.PrayerRecord
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import com.example.data.repository.PrayerReport
import com.example.data.repository.SadiRepository
import com.example.data.security.SecurityUtil
import com.example.ui.util.BanglaUtil
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SadiCoreTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: SadiRepository

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SadiRepository(db)
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun testUnrecordedPrayerIsNotCountedAsMissed() = runBlocking {
        val testDate = "2026-10-14"

        // Mark only Fajr as PERFORMED_ON_TIME, Dhuhr as MISSED.
        // Asr, Maghrib, Isha remain unrecorded (not inserted / NOT_RECORDED).
        repository.updatePrayerStatus(testDate, PrayerType.FAJR, PrayerStatus.PERFORMED_ON_TIME)
        repository.updatePrayerStatus(testDate, PrayerType.DHUHR, PrayerStatus.MISSED)

        val daySummary = repository.getPrayersForDate(testDate).first()
        assertEquals(2, daySummary.totalRecorded)
        assertEquals(1, daySummary.performedOnTimeCount)
        assertEquals(1, daySummary.missedCount)
        assertEquals(0, daySummary.qadaCompletedCount)

        // Asr, Maghrib, Isha must be null/unrecorded and NOT treated as missed
        assertNull(daySummary.asr)
        assertNull(daySummary.maghrib)
        assertNull(daySummary.isha)

        // Check report calculation for that day
        val report: PrayerReport = repository.getPrayerReport(testDate, testDate).first()
        assertEquals(5, report.expectedPrayers)
        assertEquals(2, report.recordedTotal)
        assertEquals(1, report.onTimeCount)
        assertEquals(1, report.missedOutstandingCount)
        assertEquals(3, report.unrecordedCount) // Exactly 3 unrecorded, NOT missed!

        // On-time percentage should be 1 / 2 * 100 = 50%
        val pct = report.onTimePercentageOfRecorded
        assertNotNull(pct)
        assertEquals(50f, pct!!, 0.01f)
    }

    @Test
    fun testMissedPrayerRemainsInHistoryAfterQadaCompleted() = runBlocking {
        val testDate = "2026-10-10"

        // Step 1: Mark Asr as missed on 2026-10-10
        repository.updatePrayerStatus(testDate, PrayerType.ASR, PrayerStatus.MISSED, "সফরে ট্রেন বিলম্ব ছিল")

        val outstandingBefore = repository.getOutstandingQadaRecords().first()
        assertEquals(1, outstandingBefore.size)
        val qadaItem = outstandingBefore[0]
        assertEquals("ASR", qadaItem.prayerName)
        assertEquals(testDate, qadaItem.originalMissedDate)
        assertFalse(qadaItem.isCompleted)

        // Step 2: Complete this Qada on 2026-10-14
        val completionDate = "2026-10-14"
        repository.markQadaAsCompleted(qadaItem.id, completionDate = completionDate)

        // Step 3: Verify outstanding is now 0 and completed history is 1
        val outstandingAfter = repository.getOutstandingQadaRecords().first()
        val completedAfter = repository.getCompletedQadaRecords().first()
        assertEquals(0, outstandingAfter.size)
        assertEquals(1, completedAfter.size)

        val completedItem = completedAfter[0]
        // CRITICAL: Original missed date must still be preserved!
        assertEquals(testDate, completedItem.originalMissedDate)
        assertEquals(completionDate, completedItem.completionDate)
        assertTrue(completedItem.isCompleted)

        // Original prayer record status in daily ledger is also updated to QADA_COMPLETED
        val daySummary = repository.getPrayersForDate(testDate).first()
        assertEquals(PrayerStatus.QADA_COMPLETED.name, daySummary.asr?.status)
    }

    @Test
    fun testQadaRevertRestoresOutstandingWithoutDataLoss() = runBlocking {
        val testDate = "2026-10-01"
        repository.updatePrayerStatus(testDate, PrayerType.MAGHRIB, PrayerStatus.MISSED)

        val qada = repository.getOutstandingQadaRecords().first()[0]
        repository.markQadaAsCompleted(qada.id, "2026-10-02")
        assertEquals(1, repository.getCompletedQadaRecords().first().size)

        // Now revert mistake
        repository.revertQadaCompletion(qada.id)
        assertEquals(1, repository.getOutstandingQadaRecords().first().size)
        assertEquals(0, repository.getCompletedQadaRecords().first().size)

        val daySummary = repository.getPrayersForDate(testDate).first()
        assertEquals(PrayerStatus.MISSED.name, daySummary.maghrib?.status)
    }

    @Test
    fun testDhikrTargetProtectionAndBanglaConversion() {
        val count = 33
        val converted = BanglaUtil.toBangla(count, useBanglaDigits = true)
        assertEquals("৩৩", converted)

        val englishFormatted = BanglaUtil.toBangla(count, useBanglaDigits = false)
        assertEquals("33", englishFormatted)

        val number2026 = BanglaUtil.toBangla(2026, useBanglaDigits = true)
        assertEquals("২০২৬", number2026)
    }

    @Test
    fun testPinSecurityHashingAndVerification() {
        val pin = "7890"
        val salt = SecurityUtil.generateSalt()
        val hash = SecurityUtil.hashPin(pin, salt)

        // Correct PIN verifies
        assertTrue(SecurityUtil.verifyPin("7890", salt, hash))

        // Incorrect PIN fails
        assertFalse(SecurityUtil.verifyPin("0000", salt, hash))
        assertFalse(SecurityUtil.verifyPin("7891", salt, hash))
        assertFalse(SecurityUtil.verifyPin("", salt, hash))
    }

    @Test
    fun testDiaryPersistenceAndSearch() = runBlocking {
        val entry1 = DiaryEntry(
            date = "2026-10-14",
            title = "আজকের শোকরগুজারি",
            content = "আল্লাহর রহমতে আজ পাঁচ ওয়াক্ত সময়মতো আদায় করেছি।",
            moodRating = 5,
            checklistJson = "কুরআন তিলাওয়াত,সদকা"
        )
        val entry2 = DiaryEntry(
            date = "2026-10-13",
            title = "তাহাজ্জুদের অনুভূতি",
            content = "খুব প্রশান্তি লাভ করলাম শেষ রাতের ইবাদতে।",
            moodRating = 5,
            checklistJson = "তাহাজ্জুদ নামাজ"
        )
        repository.saveDiaryEntry(entry1)
        repository.saveDiaryEntry(entry2)

        val all = repository.getAllDiaryEntries().first()
        assertEquals(2, all.size)

        // Search for 'তাহাজ্জুদ'
        val searchTahajjud = repository.searchDiary("তাহাজ্জুদ").first()
        assertEquals(1, searchTahajjud.size)
        assertEquals("2026-10-13", searchTahajjud[0].date)

        // Search for 'রহমত'
        val searchRahmat = repository.searchDiary("রহমত").first()
        assertEquals(1, searchRahmat.size)
        assertEquals("2026-10-14", searchRahmat[0].date)
    }

    @Test
    fun testCsvExportCompleteness() = runBlocking {
        repository.updatePrayerStatus("2026-10-14", PrayerType.FAJR, PrayerStatus.PERFORMED_ON_TIME)
        repository.addHistoricalQada(PrayerType.ISHA, "2026-09-01", isCompleted = false)
        repository.saveDiaryEntry(
            DiaryEntry("2026-10-14", "টেস্ট ডায়েরি", "বিসমিল্লাহ", 5, "কুরআন")
        )

        val csv = repository.generateCsvExport()
        assertTrue(csv.contains("সাদি (Sadi) নামাজ ট্র্যাকার ডেটা এক্সপোর্ট"))
        assertTrue(csv.contains("ফজর"))
        assertTrue(csv.contains("এশা"))
        assertTrue(csv.contains("টেস্ট ডায়েরি"))
    }

    @Test
    fun testSecurityQuestionAnswerNormalizationAndHashing() {
        val rawAnswer = "  ঢাকা কলেজ   "
        val salt = SecurityUtil.generateSalt()
        val hash = SecurityUtil.hashSecurityAnswer(rawAnswer, salt)

        // Case and whitespace normalized matching
        assertTrue(SecurityUtil.verifySecurityAnswer("ঢাকা কলেজ", salt, hash))
        assertTrue(SecurityUtil.verifySecurityAnswer("  ঢাকা কলেজ  ", salt, hash))

        // English text case insensitivity
        val engAnswer = "Green"
        val engSalt = SecurityUtil.generateSalt()
        val engHash = SecurityUtil.hashSecurityAnswer(engAnswer, engSalt)
        assertTrue(SecurityUtil.verifySecurityAnswer("green", engSalt, engHash))
        assertTrue(SecurityUtil.verifySecurityAnswer("GREEN", engSalt, engHash))
        assertTrue(SecurityUtil.verifySecurityAnswer("  Green  ", engSalt, engHash))
        assertFalse(SecurityUtil.verifySecurityAnswer("Blue", engSalt, engHash))
    }

    @Test
    fun testBackupEncryptionAndDecryptionRoundTrip() {
        val sampleJson = """{"appName":"Sadi","formatVersion":2,"test":"data_sample_123"}"""
        val password = "StrongUserPassword@2026"

        val encryptedBytes = SecurityUtil.encryptBackup(sampleJson, password.toCharArray())
        assertTrue(SecurityUtil.isEncryptedBackup(encryptedBytes))

        // Decrypt with correct password
        val decrypted = SecurityUtil.decryptBackup(encryptedBytes, password.toCharArray())
        assertEquals(sampleJson, decrypted)

        // Decrypt with wrong password must throw error
        var failed = false
        try {
            SecurityUtil.decryptBackup(encryptedBytes, "WrongPassword".toCharArray())
        } catch (_: Exception) {
            failed = true
        }
        assertTrue(failed)
    }

    @Test
    fun testBackupChecksumValidation() {
        val content = """{"prayers":[],"qada":[],"dhikr":[],"diary":[]}"""
        val checksum1 = SecurityUtil.computeSha256Checksum(content)
        val checksum2 = SecurityUtil.computeSha256Checksum(content)
        assertEquals(checksum1, checksum2)
        assertEquals(64, checksum1.length) // 64 hex chars for SHA-256

        val modifiedContent = """{"prayers":[],"qada":[],"dhikr":[],"diary":[{"id":1}]}"""
        val modifiedChecksum = SecurityUtil.computeSha256Checksum(modifiedContent)
        org.junit.Assert.assertNotEquals(checksum1, modifiedChecksum)
    }
}
