package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.local.PrayerType
import com.example.data.preferences.UserPreferences
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.SadiStrings
import com.example.ui.util.CalendarUtil
import com.saiddeveloper660.sadi.R
import java.time.LocalDate

object NotificationHelper {
    const val CHANNEL_DAILY_DATE = "sadi_daily_date_channel"
    const val CHANNEL_PRAYER_REMINDER = "sadi_prayer_reminder_channel"
    const val CHANNEL_PRAYER_TIME_ALERT = "sadi_prayer_time_alert_channel"
    const val CHANNEL_PRAYER_ALARM = "sadi_prayer_alarm_channel"
    const val NOTIFICATION_ID_DAILY_DATE = 1001
    const val NOTIFICATION_ID_PRAYER_REMINDER = 1002
    const val NOTIFICATION_ID_PRAYER_TIME_BASE = 2100
    const val NOTIFICATION_ID_PRAYER_ALARM = 2200

    fun notificationIdForPrayer(prayerType: PrayerType): Int {
        return NOTIFICATION_ID_PRAYER_TIME_BASE + prayerType.ordinal
    }

    fun localizedPrayerName(prayerType: PrayerType, language: AppLanguage): String {
        return when (language) {
            AppLanguage.BN -> prayerType.banglaName
            AppLanguage.EN -> prayerType.englishName
            AppLanguage.AR -> prayerType.arabicName
            AppLanguage.UR -> when (prayerType) {
                PrayerType.FAJR -> "فجر"
                PrayerType.DHUHR -> "ظہر"
                PrayerType.ASR -> "عصر"
                PrayerType.MAGHRIB -> "مغرب"
                PrayerType.ISHA -> "عشاء"
            }
            AppLanguage.HI -> when (prayerType) {
                PrayerType.FAJR -> "फज्र"
                PrayerType.DHUHR -> "ज़ुहर"
                PrayerType.ASR -> "अस्र"
                PrayerType.MAGHRIB -> "मग़रिब"
                PrayerType.ISHA -> "इशा"
            }
        }
    }

    fun ensureChannels(context: Context, strings: SadiStrings = SadiStrings.forLanguage("bn")) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

            val dailyChannel = NotificationChannel(
                CHANNEL_DAILY_DATE,
                "দৈনিক তারিখ ও ইসলামিক রিমাইন্ডার",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "প্রতিদিন ইংরেজি, বাংলা ও হিজরি তারিখ এবং নামাজের রিমাইন্ডার"
            }

            val prayerChannel = NotificationChannel(
                CHANNEL_PRAYER_REMINDER,
                "নামাজ রেকর্ড অনুস্মারক",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "দৈনিক পাঁচ ওয়াক্ত নামাজ ট্র্যাকিং অনুস্মারক"
            }

            val prayerTimeAlertChannel = NotificationChannel(
                CHANNEL_PRAYER_TIME_ALERT,
                strings.prayerAlertChannelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = strings.prayerAlertChannelDesc
                enableVibration(true)
            }

            val prayerAlarmChannel = NotificationChannel(
                CHANNEL_PRAYER_ALARM,
                strings.prayerAlarmTitle,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = strings.prayerAlarmDesc
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }

            manager.createNotificationChannel(dailyChannel)
            manager.createNotificationChannel(prayerChannel)
            manager.createNotificationChannel(prayerTimeAlertChannel)
            manager.createNotificationChannel(prayerAlarmChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildDailyReminderBody(
        prefs: UserPreferences,
        date: LocalDate = LocalDate.now()
    ): String {
        val triple = CalendarUtil.getTripleCalendarDate(
            date = date,
            hijriOffsetDays = prefs.hijriDayOffset,
            useBanglaNumerals = prefs.useBanglaNumerals
        )
        val lines = mutableListOf<String>()

        if (prefs.notifyShowEnglishDate) {
            val engText = if (prefs.notifyShowWeekday) triple.englishWithWeekday else triple.englishFormatted
            lines.add("English: $engText")
        }
        if (prefs.notifyShowBengaliDate) {
            val bngText = if (prefs.notifyShowWeekday) triple.bengaliWithWeekday else triple.bengaliFormatted
            lines.add("বাংলা: $bngText")
        }
        if (prefs.notifyShowHijriDate) {
            val hijriText = if (prefs.notifyShowWeekday && !prefs.notifyShowEnglishDate && !prefs.notifyShowBengaliDate) {
                "${triple.arabicWeekday} • ${triple.hijriEnglishFormatted}"
            } else {
                triple.hijriEnglishFormatted
            }
            lines.add("Hijri: $hijriText")
        }
        if (lines.isEmpty() && prefs.notifyShowWeekday) {
            lines.add("${triple.banglaWeekday} (${triple.englishWeekday})")
        }
        if (lines.isEmpty()) {
            lines.add("আজকের সালাত ও জিকির নিয়মিত আদায় করুন।")
        }

        return lines.joinToString("\n")
    }

    fun showDailyDateNotification(
        context: Context,
        prefs: UserPreferences,
        date: LocalDate = LocalDate.now()
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context, SadiStrings.forLanguage(prefs.appLanguage))

        val body = buildDailyReminderBody(prefs, date)
        val firstLine = body.lineSequence().firstOrNull() ?: ""
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_DAILY_DATE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY_DATE)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Sadi – Daily Islamic Reminder")
            .setContentText(firstLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_DAILY_DATE, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showPrayerTrackingReminder(context: Context, recordedTodayCount: Int): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)

        val body = "আজ এ পর্যন্ত $recordedTodayCount/৫ ওয়াক্ত নামাজ রেকর্ড করা হয়েছে। আপনার দৈনিক সালাত আপডেট করুন।"
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_PRAYER_REMINDER,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_PRAYER_REMINDER)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("সাদি – নামাজ ট্র্যাকিং অনুস্মারক")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_PRAYER_REMINDER, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun showPrayerTimeStartNotification(
        context: Context,
        prayerType: PrayerType,
        endTimeFormatted: String,
        logicalDate: String,
        prefs: UserPreferences
    ): Boolean {
        val strings = SadiStrings.forLanguage(prefs.appLanguage)
        val prayerLabel = localizedPrayerName(prayerType, strings.language)
        val title = "${strings.brandName} • ${strings.prayerAlertStartTitlePrefix}: $prayerLabel"
        val body = String.format(strings.prayerAlertStartBodyTemplate, prayerLabel, endTimeFormatted)
        return postPrayerTimeNotification(
            context = context,
            prayerType = prayerType,
            logicalDate = logicalDate,
            title = title,
            body = body,
            strings = strings
        )
    }

    fun showPrayerFollowUpNotification(
        context: Context,
        prayerType: PrayerType,
        endTimeFormatted: String,
        logicalDate: String,
        prefs: UserPreferences
    ): Boolean {
        val strings = SadiStrings.forLanguage(prefs.appLanguage)
        val prayerLabel = localizedPrayerName(prayerType, strings.language)
        val title = "${strings.brandName} • ${strings.prayerAlertFollowUpTitlePrefix}: $prayerLabel"
        val body = String.format(strings.prayerAlertFollowUpBodyTemplate, prayerLabel, endTimeFormatted)
        return postPrayerTimeNotification(
            context = context,
            prayerType = prayerType,
            logicalDate = logicalDate,
            title = title,
            body = body,
            strings = strings
        )
    }

    private fun postPrayerTimeNotification(
        context: Context,
        prayerType: PrayerType,
        logicalDate: String,
        title: String,
        body: String,
        strings: SadiStrings
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context, strings)

        val notificationId = notificationIdForPrayer(prayerType)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_MARK_PRAYER_DONE
            putExtra(PrayerAlertReceiver.EXTRA_PRAYER_TYPE, prayerType.name)
            putExtra(PrayerAlertReceiver.EXTRA_LOGICAL_DATE, logicalDate)
        }
        val markDonePendingIntent = PendingIntent.getBroadcast(
            context,
            3100 + prayerType.ordinal,
            markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_PRAYER_TIME_ALERT)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .addAction(0, strings.prayerAlertMarkDoneAction, markDonePendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelPrayerTimeAlert(context: Context, prayerType: PrayerType) {
        try {
            NotificationManagerCompat.from(context).cancel(notificationIdForPrayer(prayerType))
        } catch (_: Exception) {
        }
    }

    fun cancelAllPrayerTimeAlerts(context: Context) {
        PrayerType.entries.forEach { cancelPrayerTimeAlert(context, it) }
    }

    fun showPrayerAlarmNotification(
        context: Context,
        prayerType: PrayerType,
        formattedTime: String,
        logicalDate: String,
        prefs: UserPreferences
    ): Boolean {
        val strings = SadiStrings.forLanguage(prefs.appLanguage)
        ensureChannels(context, strings)

        val alarmIntent = PrayerAlarmActivity.createLaunchIntent(
            context = context,
            prayerType = prayerType,
            formattedTime = formattedTime,
            logicalDate = logicalDate
        )
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_PRAYER_ALARM,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_DISMISS_PRAYER_ALARM
            putExtra(PrayerAlertReceiver.EXTRA_PRAYER_TYPE, prayerType.name)
            putExtra(PrayerAlertReceiver.EXTRA_LOGICAL_DATE, logicalDate)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID_PRAYER_ALARM + 1,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markDoneIntent = Intent(context, PrayerAlertReceiver::class.java).apply {
            action = PrayerAlertReceiver.ACTION_MARK_PRAYER_DONE
            putExtra(PrayerAlertReceiver.EXTRA_PRAYER_TYPE, prayerType.name)
            putExtra(PrayerAlertReceiver.EXTRA_LOGICAL_DATE, logicalDate)
        }
        val markDonePendingIntent = PendingIntent.getBroadcast(
            context,
            NOTIFICATION_ID_PRAYER_ALARM + 2,
            markDoneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prayerLabel = localizedPrayerName(prayerType, strings.language)
        val title = if (formattedTime.isNotBlank()) {
            "${strings.brandName} • $prayerLabel ($formattedTime)"
        } else {
            "${strings.brandName} • $prayerLabel"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_PRAYER_ALARM)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(strings.alarmRingingMessage)
            .setStyle(NotificationCompat.BigTextStyle().bigText(strings.alarmRingingMessage))
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, strings.alarmDismissBtn, dismissPendingIntent)
            .addAction(0, strings.prayerAlertMarkDoneAction, markDonePendingIntent)
            .setDeleteIntent(dismissPendingIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_PRAYER_ALARM, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelPrayerAlarmNotification(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_PRAYER_ALARM)
        } catch (_: Exception) {
        }
    }
}
