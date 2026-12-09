package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.PrayerHistoryItem
import com.example.data.repository.PrayerReport
import com.example.data.repository.QadaSummary
import com.example.data.repository.SadiRepository
import com.example.data.repository.TotalPrayerStatsDashboard
import com.example.notifications.PrayerTimeAlertScheduler
import com.example.ui.util.BanglaUtil
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class ReportTimeRange(val labelBangla: String) {
    TODAY("আজ"),
    THIS_WEEK("এই সপ্তাহ"),
    THIS_MONTH("এই মাস"),
    ALL_TIME("সর্বমোট")
}

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SadiRepository(AppDatabase.getDatabase(application))

    private val _selectedRange = MutableStateFlow(ReportTimeRange.THIS_WEEK)
    val selectedRange: StateFlow<ReportTimeRange> = _selectedRange.asStateFlow()

    val statsDashboard: StateFlow<TotalPrayerStatsDashboard> = repository.getTotalPrayerStatsDashboard()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TotalPrayerStatsDashboard()
        )

    val qadaSummary: StateFlow<QadaSummary> = repository.getQadaSummary()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = QadaSummary(0, 0, emptyMap(), emptyMap())
        )

    val dhikrSessionsCount: StateFlow<Int> = repository.getDhikrSessionCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val diaryEntriesCount: StateFlow<Int> = repository.getDiaryEntryCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val report: StateFlow<PrayerReport> = _selectedRange
        .flatMapLatest { range ->
            val today = LocalDate.now()
            val earliestStr = withContext(Dispatchers.IO) { repository.getEarliestPrayerDate() }
            val earliestDate = if (earliestStr != null) {
                try {
                    LocalDate.parse(earliestStr)
                } catch (_: Exception) {
                    today
                }
            } else {
                today
            }

            val (startDate, endDate) = when (range) {
                ReportTimeRange.TODAY -> Pair(today.toString(), today.toString())
                ReportTimeRange.THIS_WEEK -> {
                    val defaultStart = today.minusDays(6)
                    val actualStart = if (earliestDate.isAfter(defaultStart)) earliestDate else defaultStart
                    Pair(actualStart.toString(), today.toString())
                }
                ReportTimeRange.THIS_MONTH -> {
                    val defaultStart = today.minusDays(29)
                    val actualStart = if (earliestDate.isAfter(defaultStart)) earliestDate else defaultStart
                    Pair(actualStart.toString(), today.toString())
                }
                ReportTimeRange.ALL_TIME -> {
                    Pair(earliestDate.toString(), today.toString())
                }
            }
            repository.getPrayerReport(startDate, endDate)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PrayerReport("", "", 1, 5, 0, 0, 0, 5, 0)
        )

    fun selectRange(range: ReportTimeRange) {
        _selectedRange.value = range
    }

    fun markHistoryItemAsQazaCompleted(
        item: PrayerHistoryItem,
        completionDate: String = BanglaUtil.todayDateString(),
        notes: String? = null
    ) {
        viewModelScope.launch {
            repository.markHistoryItemAsQazaCompleted(item, completionDate, notes)
            val prefs = UserPreferencesRepository(getApplication()).userPreferencesFlow.first()
            PrayerTimeAlertScheduler.syncSchedule(getApplication(), prefs)
            WidgetUpdater.refreshAllWidgets(getApplication())
        }
    }

    fun revertHistoryItemToMissed(item: PrayerHistoryItem) {
        viewModelScope.launch {
            repository.revertHistoryItemToMissed(item)
            val prefs = UserPreferencesRepository(getApplication()).userPreferencesFlow.first()
            PrayerTimeAlertScheduler.syncSchedule(getApplication(), prefs)
            WidgetUpdater.refreshAllWidgets(getApplication())
        }
    }

    suspend fun getExportData(): String {
        return repository.generateCsvExport()
    }
}
