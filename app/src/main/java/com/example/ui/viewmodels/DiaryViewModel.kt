package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.DiaryEntry
import com.example.data.repository.SadiRepository
import com.example.ui.util.BanglaUtil
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SadiRepository(AppDatabase.getDatabase(application))

    val allEntries: StateFlow<List<DiaryEntry>> = repository.getAllDiaryEntries()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<DiaryEntry>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) {
                repository.getAllDiaryEntries()
            } else {
                repository.searchDiary(query.trim())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun getEntryForDate(date: String): StateFlow<DiaryEntry?> {
        return repository.getDiaryEntry(date)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )
    }

    fun saveEntry(
        date: String,
        title: String,
        content: String,
        moodRating: Int,
        checklistJson: String
    ) {
        viewModelScope.launch {
            repository.saveDiaryEntry(
                DiaryEntry(
                    date = date,
                    title = title.trim(),
                    content = content.trim(),
                    moodRating = moodRating,
                    checklistJson = checklistJson,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteEntry(date: String) {
        viewModelScope.launch {
            repository.deleteDiaryEntry(date)
        }
    }
}
