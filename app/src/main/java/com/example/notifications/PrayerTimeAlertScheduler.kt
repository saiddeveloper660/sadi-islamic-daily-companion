package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.AppDatabase
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.util.DailySolarAndPrayerSchedule
import com.example.ui.util.PrayerTimeUtil
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class PrayerStartEvent(
    val prayerType: PrayerType,
    val triggerAt: LocalDateTime,
    val windowEnd: LocalDateTime,
    val logicalDate: String
)

data class ActivePrayerWindow(
    val prayerType: PrayerType,
    val windowStart: LocalDateTime,
    val windowEnd: LocalDateTime,
    val primaryLogicalDate: String,
    val candidateDatesForCompletionCheck: List<String>,
    val formattedEnd: String
)

object PrayerTimeAlertScheduler {

    const val FOLLOW_UP_INTERVAL_MINUTES = 15L
    private const val REQ_CODE_PRAYER_START = 4100
    private const val REQ_CODE_FOLLOW_UP_BASE = 4200

    fun isPrayerCompletedStatus(status: PrayerStatus): Boolean {
        return status == PrayerStatus.PERFORMED_ON_TIME || status == PrayerStatus.QADA_COMPLETED
    }

    fun computeNextFollowUpTime(
        now: LocalDateTime,
        windowEnd: LocalDateTime,
        intervalMinutes: Long = FOLLOW_UP_INTERVAL_MINUTES
    ): LocalDateTime? {
        val candidate = now.plusMinutes(intervalMinutes)
        return if (candidate.isBefore(windowEnd)) candidate else null
    }

    fun resolveWindowLogicalDates(
        now: LocalDateTime,
        schedule: DailySolarAndPrayerSchedule,
        prayerType: PrayerType
    ): List<String> {
        val today = now.toLocalDate()
        if (prayerType == PrayerType.ISHA) {
            val fajrStart = schedule.slots.first { it.prayerType == PrayerType.FAJR }.startTime
            if (now.toLocalTime().isBefore(fajrStart)) {
                return listOf(today.minusDays(1).toString(), today.toString())
            }
        }
        return listOf(today.toString())
    }

    fun computeActivePrayerWindow(
        now: LocalDateTime,
        prefs: UserPreferences
    ): ActivePrayerWindow? {
        val today = now.toLocalDate()
        val schedule = PrayerTimeUtil.computeSchedule(
            now = now,
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            cityName = prefs.selectedCityName,
            useHanafiAsr = prefs.useHanafiAsr,
            useBanglaNumerals = prefs.useBanglaNumerals
        )
        val activeType = schedule.currentPrayer ?: return null
        val slot = schedule.slots.first { it.prayerType == activeType }
        val fajrStart = schedule.slots.first { it.prayerType == PrayerType.FAJR }.startTime

        val windowStart: LocalDateTime
        val windowEnd: LocalDateTime
        val primaryDate: String
        val candidateDates: List<String>
        val formattedEnd: String

        if (activeType == PrayerType.ISHA) {
            if (now.toLocalTime().isBefore(fajrStart)) {
                val yesterdaySchedule = PrayerTimeUtil.computeSchedule(
                    now = today.minusDays(1).atTime(LocalTime.NOON),
                    latitude = prefs.latitude,
                    longitude = prefs.longitude,
                    cityName = prefs.selectedCityName,
                    useHanafiAsr = prefs.useHanafiAsr,
                    useBanglaNumerals = prefs.useBanglaNumerals
                )
                val yesterdayIsha = yesterdaySchedule.slots.first { it.prayerType == PrayerType.ISHA }
                windowStart = LocalDateTime.of(today.minusDays(1), yesterdayIsha.startTime)
                windowEnd = LocalDateTime.of(today, fajrStart)
                primaryDate = today.minusDays(1).toString()
                candidateDates = listOf(today.minusDays(1).toString(), today.toString())
                formattedEnd = PrayerTimeUtil.formatTime12Hour(fajrStart, prefs.useBanglaNumerals)
            } else {
                val tomorrowSchedule = PrayerTimeUtil.computeSchedule(
                    now = today.plusDays(1).atTime(LocalTime.NOON),
                    latitude = prefs.latitude,
                    longitude = prefs.longitude,
                    cityName = prefs.selectedCityName,
                    useHanafiAsr = prefs.useHanafiAsr,
                    useBanglaNumerals = prefs.useBanglaNumerals
                )
                val tomorrowFajrStart = tomorrowSchedule.slots.first { it.prayerType == PrayerType.FAJR }.startTime
                windowStart = LocalDateTime.of(today, slot.startTime)
                windowEnd = LocalDateTime.of(today.plusDays(1), tomorrowFajrStart)
                primaryDate = today.toString()
                candidateDates = listOf(today.toString())
                formattedEnd = PrayerTimeUtil.formatTime12Hour(tomorrowFajrStart, prefs.useBanglaNumerals)
            }
        } else {
            windowStart = LocalDateTime.of(today, slot.startTime)
            windowEnd = LocalDateTime.of(today, slot.endTime)
            primaryDate = today.toString()
            candidateDates = listOf(today.toString())
            formattedEnd = slot.formattedEnd
        }

        return ActivePrayerWindow(
            prayerType = activeType,
            windowStart = windowStart,
            windowEnd = windowEnd,
            primaryLogicalDate = primaryDate,
            candidateDatesForCompletionCheck = candidateDates,
            formattedEnd = formattedEnd
        )
    }

    fun computeNextPrayerStartEvent(
        now: LocalDateTime,
        prefs: UserPreferences
    ): PrayerStartEvent {
        val today = now.toLocalDate()
        val nowTime = now.toLocalTime()
        val todaySchedule = PrayerTimeUtil.computeSchedule(
            now = now,
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            cityName = prefs.selectedCityName,
            useHanafiAsr = prefs.useHanafiAsr,
            useBanglaNumerals = prefs.useBanglaNumerals
        )

        val upcomingSlot = todaySchedule.slots.firstOrNull { it.startTime.isAfter(nowTime) }
        if (upcomingSlot != null) {
            val triggerAt = LocalDateTime.of(today, upcomingSlot.startTime)
            val windowEnd = if (upcomingSlot.prayerType == PrayerType.ISHA) {
                val tomorrowSchedule = PrayerTimeUtil.computeSchedule(
                    now = today.plusDays(1).atTime(LocalTime.NOON),
                    latitude = prefs.latitude,
                    longitude = prefs.longitude,
                    cityName = prefs.selectedCityName,
                    useHanafiAsr = prefs.useHanafiAsr,
                    useBanglaNumerals = prefs.useBanglaNumerals
                )
                val tomorrowFajr = tomorrowSchedule.slots.first { it.prayerType == PrayerType.FAJR }.startTime
                LocalDateTime.of(today.plusDays(1), tomorrowFajr)
            } else {
                LocalDateTime.of(today, upcomingSlot.endTime)
            }
            return PrayerStartEvent(
                prayerType = upcomingSlot.prayerType,
                triggerAt = triggerAt,
                windowEnd = windowEnd,
                logicalDate = today.toString()
            )
        }

        // All 5 prayer start times for today have started; next start is tomorrow's Fajr
        val tomorrow = today.plusDays(1)
        val tomorrowSchedule = PrayerTimeUtil.computeSchedule(
            now = tomorrow.atTime(LocalTime.NOON),
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            cityName = prefs.selectedCityName,
            useHanafiAsr = prefs.useHanafiAsr,
            useBanglaNumerals = prefs.useBanglaNumerals
        )
        val fajrSlot = tomorrowSchedule.slots.first { it.prayerType == PrayerType.FAJR }
        return PrayerStartEvent(
            prayerType = PrayerType.FAJR,
            triggerAt = LocalDateTime.of(tomorrow, fajrSlot.startTime),
            windowEnd = LocalDateTime.of(tomorrow, fajrSlot.endTime),
            logicalDate = tomorrow.toString()
        )
    }

    suspend fun isPrayerCompletedInDb(
        context: Context,
        prayerType: PrayerType,
        candidateDates: List<String>
    ): Boolean {
        val dao = AppDatabase.getDatabase(context).prayerDao()
        for (dateStr in candidateDates) {
            val record = dao.getPrayer(dateStr, prayerType.name)
            if (record != null && isPrayerCompletedStatus(PrayerStatus.fromName(record.status))) {
                return true
            }
        }
        return false
    }

    suspend fun syncSchedule(
        context: Context,
        prefs: UserPreferences,
        now: LocalDateTime = LocalDateTime.now(),
        scheduleNextStartFrom: LocalDateTime = now
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val anyStartTriggerEnabled = prefs.prayerTimeAlertEnabled || prefs.prayerAlarmEnabled
        if (!anyStartTriggerEnabled) {
            cancelAllScheduledAlarms(context, alarmManager)
            NotificationHelper.cancelAllPrayerTimeAlerts(context)
            NotificationHelper.cancelPrayerAlarmNotification(context)
            return
        }

        // 1. Always schedule the next prayer start alert/alarm (automatic reset for next prayer)
        val nextStart = computeNextPrayerStartEvent(scheduleNextStartFrom, prefs)
        scheduleAlarmAt(
            context = context,
            alarmManager = alarmManager,
            triggerAt = nextStart.triggerAt,
            requestCode = REQ_CODE_PRAYER_START,
            intent = buildStartIntent(context, nextStart.prayerType, nextStart.logicalDate),
            useAlarmClock = prefs.prayerAlarmEnabled
        )

        // 2. If 15-min follow-up notifications are enabled & inside an active window, manage follow-up
        if (!prefs.prayerTimeAlertEnabled) {
            PrayerType.entries.forEach { cancelFollowUpAlarm(context, alarmManager, it) }
            NotificationHelper.cancelAllPrayerTimeAlerts(context)
            return
        }

        val activeWindow = computeActivePrayerWindow(now, prefs)
        if (activeWindow != null) {
            val completed = isPrayerCompletedInDb(
                context = context,
                prayerType = activeWindow.prayerType,
                candidateDates = activeWindow.candidateDatesForCompletionCheck
            )
            // Cancel follow-ups for all other prayers cleanly
            PrayerType.entries.filter { it != activeWindow.prayerType }.forEach { other ->
                cancelFollowUpAlarm(context, alarmManager, other)
            }

            if (completed) {
                NotificationHelper.cancelPrayerTimeAlert(context, activeWindow.prayerType)
                cancelFollowUpAlarm(context, alarmManager, activeWindow.prayerType)
            } else {
                val nextFollowUp = computeNextFollowUpTime(now, activeWindow.windowEnd)
                if (nextFollowUp != null) {
                    scheduleAlarmAt(
                        context = context,
                        alarmManager = alarmManager,
                        triggerAt = nextFollowUp,
                        requestCode = REQ_CODE_FOLLOW_UP_BASE + activeWindow.prayerType.ordinal,
                        intent = buildFollowUpIntent(context, activeWindow.prayerType, activeWindow.primaryLogicalDate)
                    )
                } else {
                    cancelFollowUpAlarm(context, alarmManager, activeWindow.prayerType)
                }
            }
        } else {
            PrayerType.entries.forEach { cancelFollowUpAlarm(context, alarmManager, it) }
        }
    }

    suspend fun scheduleNextFollowUpIfNeeded(
        context: Context,
        prayerType: PrayerType,
        prefs: UserPreferences,
        now: LocalDateTime = LocalDateTime.now()
    ) {
        if (!prefs.prayerTimeAlertEnabled) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val activeWindow = computeActivePrayerWindow(now, prefs)
        if (activeWindow == null || activeWindow.prayerType != prayerType) {
            cancelFollowUpAlarm(context, alarmManager, prayerType)
            return
        }
        val completed = isPrayerCompletedInDb(
            context = context,
            prayerType = prayerType,
            candidateDates = activeWindow.candidateDatesForCompletionCheck
        )
        if (completed) {
            NotificationHelper.cancelPrayerTimeAlert(context, prayerType)
            cancelFollowUpAlarm(context, alarmManager, prayerType)
            return
        }
        val nextFollowUp = computeNextFollowUpTime(now, activeWindow.windowEnd)
        if (nextFollowUp != null) {
            scheduleAlarmAt(
                context = context,
                alarmManager = alarmManager,
                triggerAt = nextFollowUp,
                requestCode = REQ_CODE_FOLLOW_UP_BASE + prayerType.ordinal,
                intent = buildFollowUpIntent(context, prayerType, activeWindow.primaryLogicalDate)
            )
        } else {
            cancelFollowUpAlarm(context, alarmManager, prayerType)
        }
    }

    suspend fun onPrayerStatusChanged(
        context: Context,
        prayerType: PrayerType,
        newStatus: PrayerStatus
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        if (isPrayerCompletedStatus(newStatus)) {
            NotificationHelper.cancelPrayerTimeAlert(context, prayerType)
            cancelFollowUpAlarm(context, alarmManager, prayerType)
        }
        val prefs = UserPreferencesRepository(context).userPreferencesFlow.first()
        syncSchedule(context, prefs)
    }

    fun cancelFollowUpAlarm(
        context: Context,
        alarmManager: AlarmManager?,
        prayerType: PrayerType
    ) {
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_CODE_FOLLOW_UP_BASE + prayerType.ordinal,
            buildFollowUpIntent(context, prayerType, ""),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager?.cancel(pi)
            pi.cancel()
        }
    }

    fun cancelAllScheduledAlarms(context: Context, alarmManager: AlarmManager?) {
        val startPi = PendingIntent.getBroadcast(
            context,
            REQ_CODE_PRAYER_START,
            Intent(context, PrayerAlertReceiver::class.java).apply {
                action = PrayerAlertReceiver.ACTION_PRAYER_START
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (startPi != null) {
            alarmManager?.cancel(startPi)
            startPi.cancel()
        }
        PrayerType.entries.forEach { cancelFollowUpAlarm(context, alarmManager, it) }
    }

    private fun buildStartIntent(
        context: Context,
        prayerType: PrayerType,
        logicalDate: String
    ): Intent {
        return Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_PRAYER_START
            putExtra(PrayerAlertReceiver.EXTRA_PRAYER_TYPE, prayerType.name)
            putExtra(PrayerAlertReceiver.EXTRA_LOGICAL_DATE, logicalDate)
        }
    }

    private fun buildFollowUpIntent(
        context: Context,
        prayerType: PrayerType,
        logicalDate: String
    ): Intent {
        return Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_PRAYER_FOLLOWUP
            putExtra(PrayerAlertReceiver.EXTRA_PRAYER_TYPE, prayerType.name)
            putExtra(PrayerAlertReceiver.EXTRA_LOGICAL_DATE, logicalDate)
        }
    }

    private fun scheduleAlarmAt(
        context: Context,
        alarmManager: AlarmManager?,
        triggerAt: LocalDateTime,
        requestCode: Int,
        intent: Intent,
        useAlarmClock: Boolean = false
    ) {
        if (alarmManager == null) return
        val triggerMillis = triggerAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (useAlarmClock) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    requestCode + 50,
                    Intent(context, com.example.MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerMillis, showIntent),
                    pendingIntent
                )
                return
            }

            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            try {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            } catch (_: Exception) {
            }
        } catch (_: Exception) {
        }
    }
}
