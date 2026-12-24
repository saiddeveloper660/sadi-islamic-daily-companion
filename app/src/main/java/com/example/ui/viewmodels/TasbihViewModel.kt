package com.example.ui.viewmodels

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.DhikrSessionRecord
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.SadiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DhikrPreset(
    val nameBangla: String,
    val textArabic: String,
    val meaningBangla: String
)

val DefaultDhikrPresets = listOf(
    DhikrPreset("সুবহানাল্লাহ", "سُبْحَانَ اللَّهِ", "আল্লাহ পরম পবিত্র ও মহিমান্বিত"),
    DhikrPreset("আলহামদুলিল্লাহ", "الْحَمْدُ لِلَّهِ", "সকল প্রশংসা কেবলই আল্লাহর জন্য"),
    DhikrPreset("আল্লাহু আকবার", "اللَّهُ أَكْبَرُ", "আল্লাহ সর্বশ্রেষ্ঠ"),
    DhikrPreset("আস্তাগফিরুল্লাহ", "أَسْتَغْفِرُ اللَّهَ", "আমি আল্লাহর নিকট ক্ষমা প্রার্থনা করছি"),
    DhikrPreset("লা ইলাহা ইল্লাল্লাহ", "لَا إِلٰهَ إِلَّا اللَّهُ", "আল্লাহ ব্যতীত কোনো সত্য উপাস্য নেই"),
    DhikrPreset("দরূদ শরীফ", "ٱللَّٰهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ", "হে আল্লাহ! মুহাম্মদ (সাঃ)-এর ওপর রহমত বর্ষণ করুন")
)

class TasbihViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SadiRepository(AppDatabase.getDatabase(application))
    private val preferencesRepository = UserPreferencesRepository(application)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var toneGenerator: ToneGenerator? = null

    init {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60)
        } catch (_: Exception) {}
    }

    private val _currentDhikr = MutableStateFlow(DefaultDhikrPresets[0])
    val currentDhikr: StateFlow<DhikrPreset> = _currentDhikr.asStateFlow()

    private val _count = MutableStateFlow(0)
    val count: StateFlow<Int> = _count.asStateFlow()

    // 0 = unlimited mode
    private val _target = MutableStateFlow(33)
    val target: StateFlow<Int> = _target.asStateFlow()

    private val _targetReached = MutableStateFlow(false)
    val targetReached: StateFlow<Boolean> = _targetReached.asStateFlow()

    val sessionHistory: StateFlow<List<DhikrSessionRecord>> = repository.getAllDhikrSessions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            val prefs = preferencesRepository.userPreferencesFlow.first()
            _count.value = prefs.activeDhikrCount
            _target.value = prefs.activeDhikrTarget
            val preset = DefaultDhikrPresets.firstOrNull { it.nameBangla == prefs.activeDhikrName }
                ?: DhikrPreset(prefs.activeDhikrName, prefs.activeDhikrArabic, "")
            _currentDhikr.value = preset
            if (_target.value > 0 && _count.value >= _target.value) {
                _targetReached.value = true
            }
        }
    }

    fun selectPreset(preset: DhikrPreset) {
        saveCurrentSessionIfValuable()
        _currentDhikr.value = preset
        _count.value = 0
        _targetReached.value = false
        persistState()
    }

    fun setCustomDhikr(name: String, arabic: String = "") {
        saveCurrentSessionIfValuable()
        _currentDhikr.value = DhikrPreset(name, arabic, "কাস্টম জিকির")
        _count.value = 0
        _targetReached.value = false
        persistState()
    }

    fun setTarget(newTarget: Int) {
        _target.value = newTarget
        _targetReached.value = newTarget > 0 && _count.value >= newTarget
        persistState()
    }

    fun increment(vibrationEnabled: Boolean, soundEnabled: Boolean) {
        val currTarget = _target.value
        if (currTarget > 0 && _count.value >= currTarget) {
            // Target is already reached; stop incrementing to prevent accidental overrun
            _targetReached.value = true
            triggerHapticFeedback(true, vibrationEnabled)
            return
        }

        val newCount = _count.value + 1
        _count.value = newCount

        val reached = currTarget > 0 && newCount >= currTarget
        _targetReached.value = reached

        triggerHapticFeedback(reached, vibrationEnabled)
        if (soundEnabled) {
            playTapSound(reached)
        }

        if (reached) {
            saveCurrentSessionIfValuable()
        }

        persistState()
    }

    fun undo() {
        if (_count.value > 0) {
            _count.value -= 1
            if (_target.value > 0 && _count.value < _target.value) {
                _targetReached.value = false
            }
            persistState()
        }
    }

    fun reset() {
        saveCurrentSessionIfValuable()
        _count.value = 0
        _targetReached.value = false
        persistState()
    }

    fun startNewSession() {
        saveCurrentSessionIfValuable()
        _count.value = 0
        _targetReached.value = false
        persistState()
    }

    private fun saveCurrentSessionIfValuable() {
        val currentCount = _count.value
        if (currentCount > 0) {
            val dhikr = _currentDhikr.value
            val targetVal = _target.value
            viewModelScope.launch {
                repository.saveDhikrSession(
                    dhikrName = dhikr.nameBangla,
                    arabicText = dhikr.textArabic,
                    targetCount = targetVal,
                    completedCount = currentCount
                )
            }
        }
    }

    private fun persistState() {
        viewModelScope.launch {
            val dhikr = _currentDhikr.value
            preferencesRepository.saveActiveTasbih(
                name = dhikr.nameBangla,
                arabic = dhikr.textArabic,
                count = _count.value,
                target = _target.value
            )
        }
    }

    private fun triggerHapticFeedback(isTarget: Boolean, enabled: Boolean) {
        if (!enabled || vibrator == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (isTarget) {
                    vibrator.vibrate(
                        VibrationEffect.createWaveform(
                            longArrayOf(0, 100, 80, 150),
                            intArrayOf(0, 255, 0, 255),
                            -1
                        )
                    )
                } else {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(35, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(if (isTarget) 200 else 30)
            }
        } catch (_: Exception) {}
    }

    private fun playTapSound(isTarget: Boolean) {
        try {
            toneGenerator?.startTone(
                if (isTarget) ToneGenerator.TONE_PROP_PROMPT else ToneGenerator.TONE_PROP_BEEP,
                50
            )
        } catch (_: Exception) {}
    }

    override fun onCleared() {
        super.onCleared()
        try {
            toneGenerator?.release()
            toneGenerator = null
        } catch (_: Exception) {}
    }
}
