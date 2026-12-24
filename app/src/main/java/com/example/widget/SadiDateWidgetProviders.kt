package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.util.BanglaUtil
import com.example.ui.util.CalendarUtil
import com.saiddeveloper660.sadi.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

object WidgetUpdater {
    const val ACTION_WIDGET_REFRESH = "com.saiddeveloper660.sadi.ACTION_WIDGET_REFRESH"

    fun refreshAllWidgets(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val appWidgetManager = AppWidgetManager.getInstance(context)
                val prefs = UserPreferencesRepository(context).userPreferencesFlow.first()
                val recordedToday = try {
                    AppDatabase.getDatabase(context)
                        .prayerDao()
                        .getRecordedCountForDateSync(BanglaUtil.todayDateString())
                } catch (_: Exception) {
                    0
                }

                val smallIds = appWidgetManager.getAppWidgetIds(
                    ComponentName(context, SadiSmallDateWidgetProvider::class.java)
                )
                for (id in smallIds) {
                    updateSmallWidget(context, appWidgetManager, id, prefs)
                }

                val mediumIds = appWidgetManager.getAppWidgetIds(
                    ComponentName(context, SadiMediumDateWidgetProvider::class.java)
                )
                for (id in mediumIds) {
                    updateMediumWidget(context, appWidgetManager, id, prefs, recordedToday)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun updateSmallWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        prefs: UserPreferences
    ) {
        val triple = CalendarUtil.getTripleCalendarDate(
            date = LocalDate.now(),
            hijriOffsetDays = prefs.hijriDayOffset,
            useBanglaNumerals = prefs.useBanglaNumerals
        )
        val views = RemoteViews(context.packageName, R.layout.widget_sadi_small_date).apply {
            setTextViewText(R.id.widget_small_weekday, "${triple.banglaWeekday} • ${triple.englishWeekday}")
            setTextViewText(R.id.widget_small_bengali, triple.bengaliFormatted)
            setTextViewText(R.id.widget_small_hijri, triple.hijriEnglishFormatted)
            setTextViewText(R.id.widget_small_english, triple.englishFormatted)
            setOnClickPendingIntent(R.id.widget_small_root, openAppPendingIntent(context, 2001))
        }
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    fun updateMediumWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        prefs: UserPreferences,
        recordedToday: Int
    ) {
        val triple = CalendarUtil.getTripleCalendarDate(
            date = LocalDate.now(),
            hijriOffsetDays = prefs.hijriDayOffset,
            useBanglaNumerals = prefs.useBanglaNumerals
        )
        val waqtText = CalendarUtil.getIndicativeWaqtLabel(LocalTime.now())
        val progressText = "আজ: ${BanglaUtil.toBangla(recordedToday, prefs.useBanglaNumerals)}/${BanglaUtil.toBangla(5, prefs.useBanglaNumerals)} ওয়াক্ত"

        val views = RemoteViews(context.packageName, R.layout.widget_sadi_medium_date).apply {
            setTextViewText(R.id.widget_medium_weekday, "${triple.banglaWeekday} • ${triple.englishWeekday} • ${triple.arabicWeekday}")
            setTextViewText(R.id.widget_medium_english, triple.englishFormatted)
            setTextViewText(R.id.widget_medium_bengali, triple.bengaliFormatted)
            setTextViewText(R.id.widget_medium_hijri, "${triple.hijriEnglishFormatted} (${triple.hijriArabicFormatted})")
            setTextViewText(R.id.widget_medium_footer, "$waqtText  |  $progressText")
            setOnClickPendingIntent(R.id.widget_medium_root, openAppPendingIntent(context, 2002))
            setOnClickPendingIntent(R.id.widget_medium_refresh_btn, refreshPendingIntent(context))
        }
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun openAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun refreshPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, SadiMediumDateWidgetProvider::class.java).apply {
            action = ACTION_WIDGET_REFRESH
        }
        return PendingIntent.getBroadcast(
            context,
            2099,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class SadiSmallDateWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).userPreferencesFlow.first()
                for (id in appWidgetIds) {
                    WidgetUpdater.updateSmallWidget(context, appWidgetManager, id, prefs)
                }
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == WidgetUpdater.ACTION_WIDGET_REFRESH
        ) {
            WidgetUpdater.refreshAllWidgets(context)
        }
    }
}

class SadiMediumDateWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(context).userPreferencesFlow.first()
                val recorded = try {
                    AppDatabase.getDatabase(context)
                        .prayerDao()
                        .getRecordedCountForDateSync(BanglaUtil.todayDateString())
                } catch (_: Exception) {
                    0
                }
                for (id in appWidgetIds) {
                    WidgetUpdater.updateMediumWidget(context, appWidgetManager, id, prefs, recorded)
                }
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == WidgetUpdater.ACTION_WIDGET_REFRESH
        ) {
            WidgetUpdater.refreshAllWidgets(context)
        }
    }
}
