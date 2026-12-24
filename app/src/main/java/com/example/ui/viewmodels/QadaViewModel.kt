package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PrayerType
import com.example.data.local.QadaRecord
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.QadaSummary
import com.example.data.repository.SadiRepository
import com.example.notifications.PrayerTimeAlertScheduler
import com.example.ui.util.BanglaUtil
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class QadaViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SadiRepository(AppDatabase.getDatabase(application))

    val qadaSummary: StateFlow<QadaSummary> = repository.getQadaSummary()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = QadaSummary(
                totalOutstanding = 0,
                totalCompleted = 0,
                outstandingByPrayer = emptyMap(),
                completedByPrayer = emptyMap()
            )
        )

    val outstandingQadas: StateFlow<List<QadaRecord>> = repository.getOutstandingQadaRecords()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val completedQadas: StateFlow<List<QadaRecord>> = repository.getCompletedQadaRecords()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun markQadaAsCompleted(qadaId: Long, completionDate: String = BanglaUtil.todayDateString(), notes: String? = null) {
        viewModelScope.launch {
            repository.markQadaAsCompleted(qadaId, completionDate, notes)
            val prefs = UserPreferencesRepository(getApplication()).userPreferencesFlow.first()
            PrayerTimeAlertScheduler.syncSchedule(getApplication(), prefs)
            WidgetUpdater.refreshAllWidgets(getApplication())
        }
    }

    fun revertQadaCompletion(qadaId: Long) {
        viewModelScope.launch {
            repository.revertQadaCompletion(qadaId)
            val prefs = UserPreferencesRepository(getApplication()).userPreferencesFlow.first()
            PrayerTimeAlertScheduler.syncSchedule(getApplication(), prefs)
            WidgetUpdater.refreshAllWidgets(getApplication())
        }
    }

    fun addHistoricalQada(
        prayerType: PrayerType,
        originalMissedDate: String,
        isCompleted: Boolean = false,
        completionDate: String? = null,
        notes: String? = null
    ) {
        viewModelScope.launch {
            repository.addHistoricalQada(
                prayerType = prayerType,
                originalMissedDate = originalMissedDate,
                isCompleted = isCompleted,
                completionDate = completionDate,
                notes = notes
            )
            WidgetUpdater.refreshAllWidgets(getApplication())
        }
    }

    fun deleteQada(qadaId: Long) {
        viewModelScope.launch {
            repository.deleteQada(qadaId)
            WidgetUpdater.refreshAllWidgets(getApplication())
        }
    }
}
