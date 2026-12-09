package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppDatabase
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.SadiRepository
import com.example.ui.util.BanglaUtil
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class PrayerAlertReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_PRAYER_START = "com.saiddeveloper660.sadi.ACTION_PRAYER_START"
        const val ACTION_PRAYER_FOLLOWUP = "com.saiddeveloper660.sadi.ACTION_PRAYER_FOLLOWUP"
        const val ACTION_MARK_PRAYER_DONE = "com.saiddeveloper660.sadi.ACTION_MARK_PRAYER_DONE"
        const val ACTION_DISMISS_PRAYER_ALARM = "com.saiddeveloper660.sadi.ACTION_DISMISS_PRAYER_ALARM"
        const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
        const val EXTRA_LOGICAL_DATE = "extra_logical_date"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val prayerType = PrayerType.fromName(intent.getStringExtra(EXTRA_PRAYER_TYPE))
        val extraDate = intent.getStringExtra(EXTRA_LOGICAL_DATE).orEmpty()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleAction(context, action, prayerType, extraDate)
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    suspend fun handleAction(
        context: Context,
        action: String,
        prayerType: PrayerType,
        extraDate: String,
        now: LocalDateTime = LocalDateTime.now()
    ) {
        val prefs = UserPreferencesRepository(context).userPreferencesFlow.first()
        when (action) {
            ACTION_DISMISS_PRAYER_ALARM -> {
                PrayerAlarmPlayer.stopAlarm(context)
                NotificationHelper.cancelPrayerAlarmNotification(context)
            }

            ACTION_MARK_PRAYER_DONE -> {
                PrayerAlarmPlayer.stopAlarm(context)
                NotificationHelper.cancelPrayerAlarmNotification(context)
                val targetDate = extraDate.ifBlank {
                    PrayerTimeAlertScheduler.computeActivePrayerWindow(now, prefs)
                        ?.takeIf { it.prayerType == prayerType }
                        ?.primaryLogicalDate
                        ?: BanglaUtil.todayDateString()
                }
                val repo = SadiRepository(AppDatabase.getDatabase(context))
                repo.updatePrayerStatus(
                    date = targetDate,
                    prayerType = prayerType,
                    newStatus = PrayerStatus.PERFORMED_ON_TIME
                )
                WidgetUpdater.refreshAllWidgets(context)
                PrayerTimeAlertScheduler.onPrayerStatusChanged(
                    context = context,
                    prayerType = prayerType,
                    newStatus = PrayerStatus.PERFORMED_ON_TIME
                )
            }

            ACTION_PRAYER_START -> {
                if (!prefs.prayerTimeAlertEnabled && !prefs.prayerAlarmEnabled) {
                    NotificationHelper.cancelAllPrayerTimeAlerts(context)
                    NotificationHelper.cancelPrayerAlarmNotification(context)
                    return
                }
                val activeWindow = PrayerTimeAlertScheduler.computeActivePrayerWindow(now, prefs)
                val targetDates = if (activeWindow != null && activeWindow.prayerType == prayerType) {
                    activeWindow.candidateDatesForCompletionCheck
                } else {
                    listOf(extraDate.ifBlank { now.toLocalDate().toString() })
                }
                val primaryDate = activeWindow?.primaryLogicalDate
                    ?: extraDate.ifBlank { now.toLocalDate().toString() }

                val completed = PrayerTimeAlertScheduler.isPrayerCompletedInDb(
                    context = context,
                    prayerType = prayerType,
                    candidateDates = targetDates
                )
                if (!completed) {
                    val endFormatted = activeWindow?.formattedEnd ?: ""
                    if (prefs.prayerTimeAlertEnabled) {
                        NotificationHelper.showPrayerTimeStartNotification(
                            context = context,
                            prayerType = prayerType,
                            endTimeFormatted = endFormatted,
                            logicalDate = primaryDate,
                            prefs = prefs
                        )
                    }
                    if (prefs.prayerAlarmEnabled) {
                        val formattedStart = com.example.ui.util.PrayerTimeUtil.formatTime12Hour(
                            (activeWindow?.windowStart ?: now).toLocalTime(),
                            prefs.useBanglaNumerals
                        )
                        PrayerAlarmPlayer.startAlarm(
                            context = context,
                            toneUriString = prefs.prayerAlarmToneUri,
                            vibrate = prefs.vibrationEnabled
                        )
                        NotificationHelper.showPrayerAlarmNotification(
                            context = context,
                            prayerType = prayerType,
                            formattedTime = formattedStart,
                            logicalDate = primaryDate,
                            prefs = prefs
                        )
                        runCatching {
                            context.startActivity(
                                PrayerAlarmActivity.createLaunchIntent(
                                    context = context,
                                    prayerType = prayerType,
                                    formattedTime = formattedStart,
                                    logicalDate = primaryDate
                                )
                            )
                        }
                    }
                } else {
                    NotificationHelper.cancelPrayerTimeAlert(context, prayerType)
                }

                // Reset and schedule both next follow-up (if uncompleted) and next subsequent prayer's start alert/alarm
                PrayerTimeAlertScheduler.syncSchedule(
                    context = context,
                    prefs = prefs,
                    now = now,
                    scheduleNextStartFrom = now.plusMinutes(1)
                )
            }

            ACTION_PRAYER_FOLLOWUP -> {
                if (!prefs.prayerTimeAlertEnabled) {
                    NotificationHelper.cancelAllPrayerTimeAlerts(context)
                    return
                }
                val activeWindow = PrayerTimeAlertScheduler.computeActivePrayerWindow(now, prefs)
                if (activeWindow == null || activeWindow.prayerType != prayerType) {
                    // Window has ended; cease follow-ups for this prayer and sync next prayer
                    NotificationHelper.cancelPrayerTimeAlert(context, prayerType)
                    PrayerTimeAlertScheduler.syncSchedule(context, prefs, now)
                    return
                }

                val completed = PrayerTimeAlertScheduler.isPrayerCompletedInDb(
                    context = context,
                    prayerType = prayerType,
                    candidateDates = activeWindow.candidateDatesForCompletionCheck
                )
                if (completed) {
                    NotificationHelper.cancelPrayerTimeAlert(context, prayerType)
                    PrayerTimeAlertScheduler.syncSchedule(context, prefs, now)
                    return
                }

                NotificationHelper.showPrayerFollowUpNotification(
                    context = context,
                    prayerType = prayerType,
                    endTimeFormatted = activeWindow.formattedEnd,
                    logicalDate = activeWindow.primaryLogicalDate,
                    prefs = prefs
                )
                PrayerTimeAlertScheduler.scheduleNextFollowUpIfNeeded(
                    context = context,
                    prayerType = prayerType,
                    prefs = prefs,
                    now = now
                )
            }
        }
    }
}
