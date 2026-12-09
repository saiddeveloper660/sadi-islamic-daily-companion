package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import com.example.data.repository.DayPrayerSummary
import com.example.data.repository.SadiRepository
import com.example.notifications.PrayerTimeAlertScheduler
import com.example.ui.util.BanglaUtil
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PrayerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SadiRepository(AppDatabase.getDatabase(application))

    private val _selectedDate = MutableStateFlow(BanglaUtil.todayDateString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    val dayPrayerSummary: StateFlow<DayPrayerSummary> = _selectedDate
        .flatMapLatest { date -> repository.getPrayersForDate(date) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DayPrayerSummary(_selectedDate.value, null, null, null, null, null)
        )

    fun setDate(date: String) {
        _selectedDate.value = date
    }

    fun goToPreviousDay() {
        val current = BanglaUtil.parseDate(_selectedDate.value)
        _selectedDate.value = current.minusDays(1).toString()
    }

    fun goToNextDay() {
        val current = BanglaUtil.parseDate(_selectedDate.value)
        _selectedDate.value = current.plusDays(1).toString()
    }

    fun goToToday() {
        _selectedDate.value = BanglaUtil.todayDateString()
    }

    fun updatePrayer(prayerType: PrayerType, newStatus: PrayerStatus, notes: String? = null) {
        viewModelScope.launch {
            repository.updatePrayerStatus(
                date = _selectedDate.value,
                prayerType = prayerType,
                newStatus = newStatus,
                notes = notes
            )
            PrayerTimeAlertScheduler.onPrayerStatusChanged(
                context = getApplication(),
                prayerType = prayerType,
                newStatus = newStatus
            )
            WidgetUpdater.refreshAllWidgets(getApplication())
        }
    }
}
