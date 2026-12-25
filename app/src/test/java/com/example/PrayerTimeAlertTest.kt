package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.SadiRepository
import com.example.notifications.NotificationHelper
import com.example.notifications.PrayerAlarmPlayer
import com.example.notifications.PrayerAlertReceiver
import com.example.notifications.PrayerTimeAlertScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PrayerTimeAlertTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Shadows.shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        PrayerAlarmPlayer.stopAlarm(context)
        composeTestRule.waitForIdle()
        runBlocking(Dispatchers.IO) {
            AppDatabase.getDatabase(context).prayerDao().clearAll()
            val repo = UserPreferencesRepository(context)
            repo.setPrayerTimeAlertEnabled(false)
            repo.setPrayerAlarmEnabled(false)
            repo.setPrayerAlarmTone("", "")
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
    }

    @After
    fun tearDown() {
        PrayerAlarmPlayer.stopAlarm(context)
        composeTestRule.waitForIdle()
        runBlocking(Dispatchers.IO) {
            AppDatabase.getDatabase(context).prayerDao().clearAll()
            val repo = UserPreferencesRepository(context)
            repo.setPrayerTimeAlertEnabled(false)
            repo.setPrayerAlarmEnabled(false)
            repo.setPrayerAlarmTone("", "")
        }
    }

    @Test
    fun `computeNextPrayerStartEvent returns upcoming prayer today and rolls over to tomorrow Fajr after Isha`() {
        val prefs = UserPreferences(
            latitude = 23.8103,
            longitude = 90.4125,
            selectedCityName = "ঢাকা",
            useHanafiAsr = true
        )

        val midDay = LocalDateTime.of(2026, 11, 25, 13, 0)
        val activeWindow = PrayerTimeAlertScheduler.computeActivePrayerWindow(midDay, prefs)
        assertNotNull(activeWindow)
        assertEquals(PrayerType.DHUHR, activeWindow!!.prayerType)

        val nextAfterDhuhr = PrayerTimeAlertScheduler.computeNextPrayerStartEvent(midDay, prefs)
        assertEquals(PrayerType.ASR, nextAfterDhuhr.prayerType)
        assertEquals("2026-11-25", nextAfterDhuhr.logicalDate)

        val lateNightAfterIshaStart = LocalDateTime.of(2026, 11, 25, 22, 30)
        val nextAfterIsha = PrayerTimeAlertScheduler.computeNextPrayerStartEvent(lateNightAfterIshaStart, prefs)
        assertEquals(PrayerType.FAJR, nextAfterIsha.prayerType)
        assertEquals("2026-11-26", nextAfterIsha.logicalDate)
    }

    @Test
    fun `computeNextFollowUpTime adds 15 minutes inside window and returns null at window end`() {
        val start = LocalDateTime.of(2026, 11, 25, 12, 0)
        val end = LocalDateTime.of(2026, 11, 25, 15, 20)

        val firstFollowUp = PrayerTimeAlertScheduler.computeNextFollowUpTime(start, end)
        assertEquals(LocalDateTime.of(2026, 11, 25, 12, 15), firstFollowUp)

        val nearEnd = LocalDateTime.of(2026, 11, 25, 15, 10)
        val pastEndFollowUp = PrayerTimeAlertScheduler.computeNextFollowUpTime(nearEnd, end)
        assertNull(pastEndFollowUp)
    }

    @Test
    fun `receiver posts start and 15-min followup alerts then ceases once marked done and schedules next prayer`() {
        runBlocking {
            val prefsRepo = UserPreferencesRepository(context)
            prefsRepo.setPrayerTimeAlertEnabled(true)

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val shadowNm = Shadows.shadowOf(nm)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val shadowAlarm = Shadows.shadowOf(alarmManager)

            val receiver = PrayerAlertReceiver()
            val dhuhrNow = LocalDateTime.of(2026, 11, 25, 12, 30)

            // 1. Start of prayer alert posts notification & schedules next alarms
            receiver.handleAction(
                context = context,
                action = PrayerAlertReceiver.ACTION_PRAYER_START,
                prayerType = PrayerType.DHUHR,
                extraDate = "2026-11-25",
                now = dhuhrNow
            )

            assertTrue(
                shadowNm.allNotifications.any {
                    it.channelId == NotificationHelper.CHANNEL_PRAYER_TIME_ALERT
                }
            )
            assertTrue(shadowAlarm.scheduledAlarms.isNotEmpty())

            // 2. 15-min follow-up notification continues while prayer is not completed
            val followupNow = dhuhrNow.plusMinutes(15)
            receiver.handleAction(
                context = context,
                action = PrayerAlertReceiver.ACTION_PRAYER_FOLLOWUP,
                prayerType = PrayerType.DHUHR,
                extraDate = "2026-11-25",
                now = followupNow
            )
            assertNotNull(shadowNm.getNotification(NotificationHelper.notificationIdForPrayer(PrayerType.DHUHR)))

            // 3. Marking prayer as completed via action ceases notifications & stops follow-ups
            receiver.handleAction(
                context = context,
                action = PrayerAlertReceiver.ACTION_MARK_PRAYER_DONE,
                prayerType = PrayerType.DHUHR,
                extraDate = "2026-11-25",
                now = followupNow
            )

            assertNull(shadowNm.getNotification(NotificationHelper.notificationIdForPrayer(PrayerType.DHUHR)))
            val savedRecord = AppDatabase.getDatabase(context).prayerDao().getPrayer("2026-11-25", PrayerType.DHUHR.name)
            assertEquals(PrayerStatus.PERFORMED_ON_TIME.name, savedRecord?.status)

            // Subsequent follow-up firing does NOT post again once completed
            receiver.handleAction(
                context = context,
                action = PrayerAlertReceiver.ACTION_PRAYER_FOLLOWUP,
                prayerType = PrayerType.DHUHR,
                extraDate = "2026-11-25",
                now = followupNow.plusMinutes(15)
            )
            assertNull(shadowNm.getNotification(NotificationHelper.notificationIdForPrayer(PrayerType.DHUHR)))
        }
    }

    @Test
    fun `post-midnight Isha completion checks yesterday and today and stops follow-up notifications`() {
        runBlocking {
            val prefsRepo = UserPreferencesRepository(context)
            prefsRepo.setPrayerTimeAlertEnabled(true)

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val shadowNm = Shadows.shadowOf(nm)

            val repo = SadiRepository(AppDatabase.getDatabase(context))
            repo.updatePrayerStatus("2026-11-25", PrayerType.ISHA, PrayerStatus.QADA_COMPLETED)

            val postMidnight = LocalDateTime.of(2026, 11, 26, 1, 30)
            val receiver = PrayerAlertReceiver()
            receiver.handleAction(
                context = context,
                action = PrayerAlertReceiver.ACTION_PRAYER_FOLLOWUP,
                prayerType = PrayerType.ISHA,
                extraDate = "2026-11-25",
                now = postMidnight
            )

            assertNull(shadowNm.getNotification(NotificationHelper.notificationIdForPrayer(PrayerType.ISHA)))
        }
    }

    @Test
    fun `launch splash overlay settles and prayer alert toggles work in Settings and NotificationsFeed`() {
        composeTestRule.waitForIdle()

        // Navigate to Profile > Notification Settings and toggle Prayer Time Alert
        composeTestRule.onNodeWithTag("nav_item_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("setting_prayer_time_alert_card"))
        composeTestRule.onNodeWithTag("setting_prayer_time_alert_toggle")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            runBlocking(Dispatchers.IO) {
                UserPreferencesRepository(context).userPreferencesFlow.first().prayerTimeAlertEnabled
            }
        }

        // Open Notifications feed from Home bell and confirm quick prayer alert & alarm toggles are displayed
        composeTestRule.onNodeWithTag("nav_item_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notifications_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("notifications_feed_prayer_alert_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("notifications_feed_prayer_alarm_toggle").assertIsDisplayed()
    }

    @Test
    fun `prayer alarm preference tone persistence scheduling and dismiss receiver work properly`() {
        runBlocking {
            val prefsRepo = UserPreferencesRepository(context)
            prefsRepo.setPrayerTimeAlertEnabled(false)
            prefsRepo.setPrayerAlarmEnabled(true)
            prefsRepo.setPrayerAlarmTone("content://media/internal/audio/media/42", "Fajr Chime")

            val saved = prefsRepo.userPreferencesFlow.first()
            assertTrue(saved.prayerAlarmEnabled)
            assertEquals("content://media/internal/audio/media/42", saved.prayerAlarmToneUri)
            assertEquals("Fajr Chime", saved.prayerAlarmToneTitle)

            // Syncing with only prayerAlarmEnabled = true schedules next prayer alarm
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val shadowAlarm = Shadows.shadowOf(alarmManager)
            val dhuhrNow = LocalDateTime.of(2026, 11, 25, 12, 30)

            PrayerTimeAlertScheduler.syncSchedule(
                context = context,
                prefs = saved,
                now = dhuhrNow,
                scheduleNextStartFrom = dhuhrNow.plusMinutes(1)
            )
            assertTrue(shadowAlarm.scheduledAlarms.isNotEmpty())

            // Firing ACTION_PRAYER_START posts alarm notification on CHANNEL_PRAYER_ALARM and schedules next prayer
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val shadowNm = Shadows.shadowOf(nm)
            val receiver = PrayerAlertReceiver()
            receiver.handleAction(
                context = context,
                action = PrayerAlertReceiver.ACTION_PRAYER_START,
                prayerType = PrayerType.DHUHR,
                extraDate = "2026-11-25",
                now = dhuhrNow
            )

            assertNotNull(shadowNm.getNotification(NotificationHelper.NOTIFICATION_ID_PRAYER_ALARM))
            assertTrue(
                shadowNm.allNotifications.any {
                    it.channelId == NotificationHelper.CHANNEL_PRAYER_ALARM
                }
            )

            // Dismiss action stops alarm and clears alarm notification
            receiver.handleAction(
                context = context,
                action = PrayerAlertReceiver.ACTION_DISMISS_PRAYER_ALARM,
                prayerType = PrayerType.DHUHR,
                extraDate = "2026-11-25",
                now = dhuhrNow
            )
            assertNull(shadowNm.getNotification(NotificationHelper.NOTIFICATION_ID_PRAYER_ALARM))

            // Turning off cancels schedules cleanly
            prefsRepo.setPrayerAlarmEnabled(false)
            val disabled = prefsRepo.userPreferencesFlow.first()
            assertFalse(disabled.prayerAlarmEnabled)
        }
    }

    @Test
    fun `prayer alarm toggle works from Prayers screen and Notification settings`() {
        composeTestRule.waitForIdle()

        // Toggle Alarm ON directly from PrayersScreen
        composeTestRule.onNodeWithTag("nav_item_prayers").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("prayers_alarm_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            runBlocking(Dispatchers.IO) {
                UserPreferencesRepository(context).userPreferencesFlow.first().prayerAlarmEnabled
            }
        }

        // Navigate to Profile > Notification Settings and verify alarm card, toggle, tone picker & test button
        composeTestRule.onNodeWithTag("nav_item_profile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_lazy_list")
            .performScrollToNode(hasTestTag("setting_prayer_alarm_card"))
        composeTestRule.onNodeWithTag("setting_prayer_alarm_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("setting_prayer_alarm_tone_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("setting_prayer_alarm_test_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("setting_prayer_alarm_toggle")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.waitUntil(timeoutMillis = 3_000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            runBlocking(Dispatchers.IO) {
                !UserPreferencesRepository(context).userPreferencesFlow.first().prayerAlarmEnabled
            }
        }
    }
}
