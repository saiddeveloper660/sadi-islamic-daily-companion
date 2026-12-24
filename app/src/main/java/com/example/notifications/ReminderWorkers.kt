package com.example.notifications

import android.content.Context
import androidx.work.Configuration
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.util.BanglaUtil
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

class DailyDateNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefsRepo = UserPreferencesRepository(applicationContext)
        val prefs = prefsRepo.userPreferencesFlow.first()

        if (prefs.notificationsEnabled && prefs.dailyDateNotificationEnabled) {
            NotificationHelper.showDailyDateNotification(applicationContext, prefs)
            // Schedule tomorrow's reminder at the same customized time
            ReminderScheduler.scheduleNextDailyNotification(
                context = applicationContext,
                hour = prefs.dailyNotificationHour,
                minute = prefs.dailyNotificationMinute,
                forceNextDay = true
            )
        }
        return Result.success()
    }
}

class PrayerTrackingReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesRepository(applicationContext).userPreferencesFlow.first()
        if (!prefs.notificationsEnabled || !prefs.prayerTrackingReminderEnabled) {
            return Result.success()
        }

        // Respect quiet hours (only notify between 7 AM and 10 PM)
        val hour = LocalTime.now().hour
        if (hour in 7..22) {
            val recorded = AppDatabase.getDatabase(applicationContext)
                .prayerDao()
                .getRecordedCountForDateSync(BanglaUtil.todayDateString())
            if (recorded < 5) {
                NotificationHelper.showPrayerTrackingReminder(applicationContext, recorded)
            }
        }
        return Result.success()
    }
}

class WidgetMidnightRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        WidgetUpdater.refreshAllWidgets(applicationContext)
        ReminderScheduler.scheduleMidnightWidgetRefresh(applicationContext, forceNextDay = true)
        return Result.success()
    }
}

class PrayerAlertSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = UserPreferencesRepository(applicationContext).userPreferencesFlow.first()
        PrayerTimeAlertScheduler.syncSchedule(applicationContext, prefs)
        return Result.success()
    }
}

object ReminderScheduler {
    const val WORK_DAILY_DATE = "sadi_daily_date_notification"
    const val WORK_PRAYER_TRACKING = "sadi_prayer_tracking_reminder"
    const val WORK_WIDGET_MIDNIGHT = "sadi_widget_midnight_refresh"
    const val WORK_PRAYER_TIME_ALERT_SYNC = "sadi_prayer_time_alert_sync"

    private fun getWorkManagerOrNull(context: Context): WorkManager? {
        return try {
            WorkManager.getInstance(context)
        } catch (_: IllegalStateException) {
            try {
                val appContext = context.applicationContext ?: context
                WorkManager.initialize(appContext, Configuration.Builder().build())
                WorkManager.getInstance(appContext)
            } catch (_: Exception) {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun computeDelayMillis(
        hour: Int,
        minute: Int,
        now: LocalDateTime = LocalDateTime.now(),
        forceNextDay: Boolean = false
    ): Long {
        var target = now.withHour(hour.coerceIn(0, 23))
            .withMinute(minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (forceNextDay || !target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return Duration.between(now, target).toMillis().coerceAtLeast(1_000L)
    }

    fun syncSchedules(context: Context, prefs: UserPreferences) {
        val workManager = getWorkManagerOrNull(context) ?: return

        try {
            if (prefs.notificationsEnabled && prefs.dailyDateNotificationEnabled) {
                scheduleNextDailyNotification(
                    context = context,
                    hour = prefs.dailyNotificationHour,
                    minute = prefs.dailyNotificationMinute,
                    forceNextDay = false
                )
            } else {
                workManager.cancelUniqueWork(WORK_DAILY_DATE)
            }

            if (prefs.notificationsEnabled && prefs.prayerTrackingReminderEnabled) {
                val periodicRequest = PeriodicWorkRequestBuilder<PrayerTrackingReminderWorker>(
                    6, TimeUnit.HOURS
                ).setInitialDelay(2, TimeUnit.HOURS).build()
                workManager.enqueueUniquePeriodicWork(
                    WORK_PRAYER_TRACKING,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    periodicRequest
                )
            } else {
                workManager.cancelUniqueWork(WORK_PRAYER_TRACKING)
            }

            scheduleMidnightWidgetRefresh(context, forceNextDay = false)

            if (prefs.prayerTimeAlertEnabled || prefs.prayerAlarmEnabled) {
                val alertSyncRequest = PeriodicWorkRequestBuilder<PrayerAlertSyncWorker>(
                    1, TimeUnit.HOURS
                ).build()
                workManager.enqueueUniquePeriodicWork(
                    WORK_PRAYER_TIME_ALERT_SYNC,
                    ExistingPeriodicWorkPolicy.KEEP,
                    alertSyncRequest
                )
            } else {
                workManager.cancelUniqueWork(WORK_PRAYER_TIME_ALERT_SYNC)
            }

            CoroutineScope(Dispatchers.IO).launch {
                PrayerTimeAlertScheduler.syncSchedule(context, prefs)
            }
        } catch (_: Exception) {
        }
    }

    fun scheduleNextDailyNotification(
        context: Context,
        hour: Int,
        minute: Int,
        forceNextDay: Boolean
    ) {
        val workManager = getWorkManagerOrNull(context) ?: return
        val delayMs = computeDelayMillis(hour, minute, forceNextDay = forceNextDay)
        val request = OneTimeWorkRequestBuilder<DailyDateNotificationWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()

        workManager.enqueueUniqueWork(
            WORK_DAILY_DATE,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun scheduleMidnightWidgetRefresh(context: Context, forceNextDay: Boolean) {
        val workManager = getWorkManagerOrNull(context) ?: return
        val delayMs = computeDelayMillis(hour = 0, minute = 1, forceNextDay = forceNextDay)
        val request = OneTimeWorkRequestBuilder<WidgetMidnightRefreshWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()

        workManager.enqueueUniqueWork(
            WORK_WIDGET_MIDNIGHT,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
