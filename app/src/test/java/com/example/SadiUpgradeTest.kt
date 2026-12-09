package com.example

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupResult
import com.example.data.backup.RestorePreviewResult
import com.example.data.backup.RestoreStrategy
import com.example.data.local.AppDatabase
import com.example.data.local.PrayerRecord
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.SadiRepository
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import com.example.ui.util.CalendarUtil
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SadiUpgradeTest {

    @get:org.junit.Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `triple calendar converts gregorian bengali and hijri accurately`() {
        val date = LocalDate.of(2026, 11, 11)
        val triple = CalendarUtil.getTripleCalendarDate(
            date = date,
            hijriOffsetDays = 0,
            useBanglaNumerals = true
        )

        assertEquals("11 November 2026", triple.englishFormatted)
        assertEquals("Wednesday, 11 November 2026", triple.englishWithWeekday)
        assertEquals("বুধবার", triple.banglaWeekday)
        assertEquals(26, triple.bengaliDay)
        assertEquals("কার্তিক", triple.bengaliMonthName)
        assertEquals(1433, triple.bengaliYear)
        assertEquals("বুধবার, ২৬ কার্তিক ১৪৩৩", triple.bengaliWithWeekday)

        // Hijri offset test (-1 and +1 shifts day appropriately)
        val minusOne = CalendarUtil.getTripleCalendarDate(date, hijriOffsetDays = -1, useBanglaNumerals = false)
        val plusOne = CalendarUtil.getTripleCalendarDate(date, hijriOffsetDays = 1, useBanglaNumerals = false)
        assertTrue(minusOne.hijriDay != plusOne.hijriDay || minusOne.hijriMonth != plusOne.hijriMonth)
    }

    @Test
    fun `bengali leap year falgun has 31 days`() {
        // 2024 is a leap year; Falgun 1430 starts Feb 14, 2024 and ends Mar 15, 2024 (31 days)
        val chaitra1 = LocalDate.of(2024, 3, 16)
        val (day, month, year) = CalendarUtil.toBengaliCalendar(chaitra1)
        assertEquals(1, day)
        assertEquals("চৈত্র", month)
        assertEquals(1430, year)

        val falgun31 = LocalDate.of(2024, 3, 15)
        val (fDay, fMonth, fYear) = CalendarUtil.toBengaliCalendar(falgun31)
        assertEquals(31, fDay)
        assertEquals("ফাল্গুন", fMonth)
        assertEquals(1430, fYear)
    }

    @Test
    fun `room migration 1 to 2 preserves existing data and backfills completionDate`() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.currentTimeMillis()}.db"
        context.deleteDatabase(dbName)

        // 1. Create authentic v1 SQLite schema & insert pre-existing user records
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `prayer_records` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `date` TEXT NOT NULL,
                                `prayerName` TEXT NOT NULL,
                                `status` TEXT NOT NULL,
                                `recordedAt` INTEGER NOT NULL,
                                `notes` TEXT
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_prayer_records_date_prayerName` ON `prayer_records` (`date`, `prayerName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_prayer_records_date` ON `prayer_records` (`date`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_prayer_records_status` ON `prayer_records` (`status`)")

                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `qada_records` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `prayerRecordId` INTEGER,
                                `prayerName` TEXT NOT NULL,
                                `originalMissedDate` TEXT NOT NULL,
                                `isCompleted` INTEGER NOT NULL,
                                `completionDate` TEXT,
                                `completionTimestamp` INTEGER,
                                `notes` TEXT,
                                `createdAt` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_qada_records_prayerRecordId` ON `qada_records` (`prayerRecordId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_qada_records_prayerName` ON `qada_records` (`prayerName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_qada_records_isCompleted` ON `qada_records` (`isCompleted`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_qada_records_originalMissedDate` ON `qada_records` (`originalMissedDate`)")

                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `dhikr_sessions` (
                                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                `dhikrName` TEXT NOT NULL,
                                `arabicText` TEXT NOT NULL,
                                `targetCount` INTEGER NOT NULL,
                                `completedCount` INTEGER NOT NULL,
                                `timestamp` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )

                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `diary_entries` (
                                `date` TEXT NOT NULL,
                                `title` TEXT NOT NULL,
                                `content` TEXT NOT NULL,
                                `moodRating` INTEGER NOT NULL,
                                `checklistJson` TEXT NOT NULL,
                                `updatedAt` INTEGER NOT NULL,
                                PRIMARY KEY(`date`)
                            )
                            """.trimIndent()
                        )

                        // Insert pre-existing v1 rows
                        db.insert(
                            "prayer_records",
                            SQLiteDatabase.CONFLICT_ABORT,
                            ContentValues().apply {
                                put("id", 10L)
                                put("date", "2026-10-01")
                                put("prayerName", "FAJR")
                                put("status", "QADA_COMPLETED")
                                put("recordedAt", 1000L)
                                put("notes", "Old v1 record")
                            }
                        )
                        db.insert(
                            "qada_records",
                            SQLiteDatabase.CONFLICT_ABORT,
                            ContentValues().apply {
                                put("id", 5L)
                                put("prayerRecordId", 10L)
                                put("prayerName", "FAJR")
                                put("originalMissedDate", "2026-10-01")
                                put("isCompleted", 1)
                                put("completionDate", "2026-10-05")
                                put("completionTimestamp", 2000L)
                                put("createdAt", 1000L)
                            }
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        helper.writableDatabase.close()
        helper.close()

        // 2. Open with Room v2 + MIGRATION_1_2 (validates full schema & indexes)
        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_1_2)
            .allowMainThreadQueries()
            .build()

        val prayer = migratedDb.prayerDao().getPrayerById(10L)
        assertNotNull(prayer)
        assertEquals("2026-10-01", prayer!!.date)
        assertEquals("QADA_COMPLETED", prayer.status)
        assertEquals("2026-10-05", prayer.completionDate)
        assertEquals(2000L, prayer.completionTimestamp)
        assertEquals("Old v1 record", prayer.notes)

        migratedDb.close()
        context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `stats dashboard separates performedOnTime from qaza completed and prevents duplicates`() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repository = SadiRepository(db)

        val today = LocalDate.now().toString()
        val yesterday = LocalDate.now().minusDays(1).toString()

        // Track 2 on-time prayers, 2 missed prayers today & yesterday, plus 1 standalone historical Qada
        repository.updatePrayerStatus(today, PrayerType.FAJR, PrayerStatus.PERFORMED_ON_TIME)
        repository.updatePrayerStatus(today, PrayerType.DHUHR, PrayerStatus.MISSED)
        repository.updatePrayerStatus(yesterday, PrayerType.ASR, PrayerStatus.PERFORMED_ON_TIME)
        repository.updatePrayerStatus(yesterday, PrayerType.MAGHRIB, PrayerStatus.MISSED)
        repository.addHistoricalQada(PrayerType.ISHA, "2025-01-15", isCompleted = false, notes = "Old qada")

        val initialDashboard = repository.getTotalPrayerStatsDashboard().first()
        assertEquals(5, initialDashboard.allTime.totalRecorded)
        assertEquals(2, initialDashboard.allTime.performedOnTime)
        assertEquals(3, initialDashboard.allTime.totalMissed)
        assertEquals(3, initialDashboard.allTime.totalQaza)
        assertEquals(0, initialDashboard.allTime.completedQaza)
        assertEquals(3, initialDashboard.allTime.remainingQaza)
        // Strict: only on-time prayers count toward onTimePercentage (2 / 5 = 40%)
        assertEquals(40f, initialDashboard.allTime.onTimePercentage!!, 0.01f)
        assertEquals(40f, initialDashboard.allTime.overallCompletionPercentage!!, 0.01f)

        // Complete the missed Maghrib from yesterday on today's date
        val missedMaghrib = initialDashboard.historyItems.first {
            it.originalDate == yesterday && it.prayerType == PrayerType.MAGHRIB
        }
        repository.markHistoryItemAsQazaCompleted(missedMaghrib, completionDate = today)
        // Calling a second time must be idempotent and never create duplicates
        repository.markHistoryItemAsQazaCompleted(missedMaghrib, completionDate = today)

        val updatedDashboard = repository.getTotalPrayerStatsDashboard().first()
        assertEquals(5, updatedDashboard.allTime.totalRecorded)
        // CRITICAL RULE: Completed Qaza MUST NEVER increase performedOnTime!
        assertEquals(2, updatedDashboard.allTime.performedOnTime)
        assertEquals(3, updatedDashboard.allTime.totalMissed)
        assertEquals(3, updatedDashboard.allTime.totalQaza)
        assertEquals(1, updatedDashboard.allTime.completedQaza)
        assertEquals(2, updatedDashboard.allTime.remainingQaza)
        assertEquals(40f, updatedDashboard.allTime.onTimePercentage!!, 0.01f)
        assertEquals(60f, updatedDashboard.allTime.overallCompletionPercentage!!, 0.01f)

        // Verify original date is preserved and completion date saved separately
        val updatedMaghrib = updatedDashboard.historyItems.first { it.uniqueKey == missedMaghrib.uniqueKey }
        assertEquals(yesterday, updatedMaghrib.originalDate)
        assertEquals(PrayerStatus.QADA_COMPLETED, updatedMaghrib.status)
        assertEquals(today, updatedMaghrib.completionDate)

        // Revert Qaza back to Missed and check consistency
        repository.revertHistoryItemToMissed(updatedMaghrib)
        val revertedDashboard = repository.getTotalPrayerStatsDashboard().first()
        assertEquals(0, revertedDashboard.allTime.completedQaza)
        assertEquals(3, revertedDashboard.allTime.remainingQaza)
        val revertedMaghrib = revertedDashboard.historyItems.first { it.uniqueKey == missedMaghrib.uniqueKey }
        assertNull(revertedMaghrib.completionDate)
        assertEquals(PrayerStatus.MISSED, revertedMaghrib.status)

        db.close()
        }
    }

    @Test
    fun `notification body builder respects user field toggles and scheduler computes next delay`() {
        val prefsAll = UserPreferences(
            useBanglaNumerals = true,
            notifyShowEnglishDate = true,
            notifyShowBengaliDate = true,
            notifyShowHijriDate = true,
            notifyShowWeekday = true
        )
        val fullBody = NotificationHelper.buildDailyReminderBody(prefsAll, LocalDate.of(2026, 11, 11))
        assertTrue(fullBody.contains("Wednesday, 11 November 2026"))
        assertTrue(fullBody.contains("বুধবার, ২৬ কার্তিক ১৪৩৩"))
        assertTrue(fullBody.contains("Hijri:"))

        val prefsOnlyEnglishNoWeekday = prefsAll.copy(
            notifyShowEnglishDate = true,
            notifyShowBengaliDate = false,
            notifyShowHijriDate = false,
            notifyShowWeekday = false
        )
        val partialBody = NotificationHelper.buildDailyReminderBody(prefsOnlyEnglishNoWeekday, LocalDate.of(2026, 11, 11))
        assertEquals("English: 11 November 2026", partialBody)
        assertFalse(partialBody.contains("Wednesday"))

        val now = LocalDateTime.of(2026, 11, 11, 10, 0)
        // Future time today (18:00) -> 8 hours
        assertEquals(8 * 3600_000L, ReminderScheduler.computeDelayMillis(18, 0, now = now))
        // Past time today (07:00) -> tomorrow 07:00 -> 21 hours
        assertEquals(21 * 3600_000L, ReminderScheduler.computeDelayMillis(7, 0, now = now))
    }

    @Test
    fun `backup and restore roundtrip handles v2 prayer schema`() {
        runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefsRepo = UserPreferencesRepository(context)
        val backupManager = BackupManager(context, db, prefsRepo)

        db.prayerDao().insertOrUpdate(
            PrayerRecord(
                date = "2026-11-10",
                prayerName = PrayerType.FAJR.name,
                status = PrayerStatus.QADA_COMPLETED.name,
                completionDate = "2026-11-11",
                completionTimestamp = 9999L
            )
        )

        val out = ByteArrayOutputStream()
        val backupResult = backupManager.createBackup(out)
        assertTrue(backupResult is BackupResult.Success)

        val preview = backupManager.inspectAndValidateBackup(ByteArrayInputStream(out.toByteArray()))
        assertTrue(preview is RestorePreviewResult.Valid)
        val valid = preview as RestorePreviewResult.Valid
        assertEquals(1, valid.payload.data.prayers.size)
        assertEquals("2026-11-11", valid.payload.data.prayers.first().completionDate)

        // Restore into wiped DB
        val restoreRes = backupManager.restoreData(valid.payload, RestoreStrategy.REPLACE)
        assertTrue(restoreRes is BackupResult.Success)
        val restoredPrayers = db.prayerDao().getAllPrayerRecordsSync()
        assertEquals(1, restoredPrayers.size)
        assertEquals("2026-11-11", restoredPrayers.first().completionDate)

        db.close()
        }
    }

    @Test
    fun `main activity launches and displays home screen cards cleanly`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("top_left_profile_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sadi_brand_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notifications_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_quote_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_lazy_list")
            .performScrollToNode(hasTestTag("home_triple_calendar_card"))
        composeTestRule.onNodeWithTag("home_triple_calendar_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_lazy_list")
            .performScrollToNode(hasTestTag("home_qada_prominent_card"))
        composeTestRule.onNodeWithTag("home_qada_prominent_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_lazy_list")
            .performScrollToNode(hasTestTag("home_total_stats_card"))
        composeTestRule.onNodeWithTag("home_total_stats_card").assertIsDisplayed()

        // Navigate to Total Prayer Stats Dashboard and Detailed History
        composeTestRule.onNodeWithTag("home_total_stats_card").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stats_hero_card").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_filter_remaining_qaza").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Back to Dashboard -> Home
        composeTestRule.onNodeWithTag("nav_back_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_back_button").performClick()
        composeTestRule.waitForIdle()

        // Switch through new 5 Bottom Navigation tabs
        composeTestRule.onNodeWithTag("nav_item_prayers").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_all_features").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_history").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_item_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("profile_developer_card"))
        composeTestRule.onNodeWithTag("profile_developer_card").assertIsDisplayed()
    }
}
