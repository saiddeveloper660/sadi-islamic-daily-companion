package com.example.ui.viewmodels

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupResult
import com.example.data.backup.RestorePreviewResult
import com.example.data.backup.RestoreStrategy
import com.example.data.backup.SadiBackupPayload
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.security.SecurityUtil
import com.example.notifications.NotificationHelper
import com.example.notifications.PrayerAlarmPlayer
import com.example.notifications.ReminderScheduler
import com.example.ui.i18n.AppLanguage
import com.example.ui.util.LocationHelper
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val database = AppDatabase.getDatabase(application)
    val preferencesRepository = UserPreferencesRepository(application)
    val backupManager = BackupManager(application, database, preferencesRepository)

    val userPreferences: StateFlow<UserPreferences> = preferencesRepository.userPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferences()
        )

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _failedAttempts = MutableStateFlow(0)
    val failedAttempts: StateFlow<Int> = _failedAttempts.asStateFlow()

    private val _lockoutUntil = MutableStateFlow(0L)
    val lockoutUntil: StateFlow<Long> = _lockoutUntil.asStateFlow()

    private val _hasShownGoldenGreetingThisSession = MutableStateFlow(false)
    val hasShownGoldenGreetingThisSession: StateFlow<Boolean> = _hasShownGoldenGreetingThisSession.asStateFlow()

    private val _isFetchingLocation = MutableStateFlow(false)
    val isFetchingLocation: StateFlow<Boolean> = _isFetchingLocation.asStateFlow()

    fun markGoldenGreetingShown() {
        _hasShownGoldenGreetingThisSession.value = true
    }

    init {
        viewModelScope.launch {
            try {
                val prefs = preferencesRepository.userPreferencesFlow.first()
                if (prefs.isAppLockEnabled && prefs.pinHash.isNotEmpty()) {
                    _isLocked.value = true
                }
                withContext(Dispatchers.IO) {
                    NotificationHelper.ensureChannels(getApplication())
                    ReminderScheduler.syncSchedules(getApplication(), prefs)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun isCurrentlyLockedOut(): Boolean {
        val until = _lockoutUntil.value
        return until > System.currentTimeMillis()
    }

    fun remainingLockoutSeconds(): Int {
        val diff = _lockoutUntil.value - System.currentTimeMillis()
        return if (diff > 0) (diff / 1000).toInt() + 1 else 0
    }

    fun unlock(pin: String): Boolean {
        if (isCurrentlyLockedOut()) {
            return false
        }

        val prefs = userPreferences.value
        if (!prefs.isAppLockEnabled || prefs.pinHash.isEmpty()) {
            _isLocked.value = false
            _failedAttempts.value = 0
            return true
        }

        val isValid = SecurityUtil.verifyPin(pin, prefs.pinSalt, prefs.pinHash)
        if (isValid) {
            _isLocked.value = false
            _failedAttempts.value = 0
            _lockoutUntil.value = 0L
            return true
        } else {
            val newAttempts = _failedAttempts.value + 1
            _failedAttempts.value = newAttempts
            if (newAttempts >= 5) {
                // 30 seconds temporary lockout after 5 consecutive failures
                _lockoutUntil.value = System.currentTimeMillis() + 30_000L
            }
            return false
        }
    }

    fun unlockBiometric(): Boolean {
        if (isCurrentlyLockedOut()) return false
        _isLocked.value = false
        _failedAttempts.value = 0
        _lockoutUntil.value = 0L
        return true
    }

    private val _isSafPickerActive = MutableStateFlow(false)
    val isSafPickerActive: StateFlow<Boolean> = _isSafPickerActive.asStateFlow()

    fun setSafPickerActive(active: Boolean) {
        _isSafPickerActive.value = active
    }

    fun lock() {
        if (userPreferences.value.isAppLockEnabled) {
            _isLocked.value = true
        }
    }

    fun checkBackgroundTimeout(elapsedMillis: Long) {
        // If the user was picking a file via system document picker, do not lock out
        if (_isSafPickerActive.value) {
            _isSafPickerActive.value = false
            return
        }

        val prefs = userPreferences.value
        if (!prefs.isAppLockEnabled) return

        if (prefs.autoLockTimeoutMinutes == 0) {
            // Immediately
            if (prefs.lockOnBackground) {
                _isLocked.value = true
            }
        } else {
            val timeoutMillis = prefs.autoLockTimeoutMinutes * 60 * 1000L
            if (elapsedMillis >= timeoutMillis) {
                _isLocked.value = true
            }
        }
    }

    fun toggleBanglaNumerals(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUseBanglaNumerals(enabled)
            WidgetUpdater.refreshAllWidgets(getApplication())
        }
    }

    fun toggleVibration(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setVibrationEnabled(enabled)
        }
    }

    fun toggleSound(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSoundEnabled(enabled)
        }
    }

    fun setAppLock(
        pin: String,
        enabled: Boolean,
        questionCategory: Int = 1,
        answer: String = ""
    ) {
        viewModelScope.launch {
            if (enabled && pin.length >= 4) {
                val pinSalt = SecurityUtil.generateSalt()
                val pinHash = SecurityUtil.hashPin(pin, pinSalt)

                var ansSalt = ""
                var ansHash = ""
                if (answer.isNotBlank()) {
                    ansSalt = SecurityUtil.generateSalt()
                    ansHash = SecurityUtil.hashSecurityAnswer(answer, ansSalt)
                }

                preferencesRepository.setAppLock(
                    enabled = true,
                    pinHash = pinHash,
                    pinSalt = pinSalt,
                    questionCategory = questionCategory,
                    answerHash = ansHash,
                    answerSalt = ansSalt
                )
                _isLocked.value = false
            } else if (!enabled) {
                preferencesRepository.setAppLock(
                    enabled = false,
                    pinHash = "",
                    pinSalt = "",
                    questionCategory = 1,
                    answerHash = "",
                    answerSalt = ""
                )
                _isLocked.value = false
            }
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricEnabled(enabled)
        }
    }

    fun setAutoLockTimeoutMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setAutoLockTimeoutMinutes(minutes)
        }
    }

    fun setLockOnBackground(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setLockOnBackground(enabled)
        }
    }

    fun verifySecurityAnswer(answer: String): Boolean {
        val prefs = userPreferences.value
        return SecurityUtil.verifySecurityAnswer(
            answer = answer,
            salt = prefs.securityAnswerSalt,
            expectedHash = prefs.securityAnswerHash
        )
    }

    fun resetPinWithSecurityAnswer(answer: String, newPin: String): Boolean {
        if (!verifySecurityAnswer(answer)) return false
        if (newPin.length < 4) return false

        viewModelScope.launch {
            val newSalt = SecurityUtil.generateSalt()
            val newHash = SecurityUtil.hashPin(newPin, newSalt)
            preferencesRepository.setAppLock(
                enabled = true,
                pinHash = newHash,
                pinSalt = newSalt
            )
            _failedAttempts.value = 0
            _lockoutUntil.value = 0L
            _isLocked.value = false
        }
        return true
    }

    fun setAppTheme(theme: String) {
        viewModelScope.launch {
            preferencesRepository.setAppTheme(theme)
        }
    }

    fun setDarkModeOption(option: String) {
        viewModelScope.launch {
            preferencesRepository.setDarkModeOption(option)
        }
    }

    fun toggleDayNightMode(currentlyDark: Boolean) {
        setDarkModeOption(if (currentlyDark) "LIGHT" else "DARK")
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
            val updated = preferencesRepository.userPreferencesFlow.first()
            ReminderScheduler.syncSchedules(getApplication(), updated)
        }
    }

    fun setPrayerTimeAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerTimeAlertEnabled(enabled)
            val updated = preferencesRepository.userPreferencesFlow.first()
            if (!enabled) {
                NotificationHelper.cancelAllPrayerTimeAlerts(getApplication())
            } else {
                withContext(Dispatchers.IO) {
                    NotificationHelper.ensureChannels(getApplication())
                }
            }
            ReminderScheduler.syncSchedules(getApplication(), updated)
        }
    }

    fun setPrayerAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerAlarmEnabled(enabled)
            val updated = preferencesRepository.userPreferencesFlow.first()
            if (!enabled) {
                PrayerAlarmPlayer.stopAlarm(getApplication())
                NotificationHelper.cancelPrayerAlarmNotification(getApplication())
            } else {
                withContext(Dispatchers.IO) {
                    NotificationHelper.ensureChannels(getApplication())
                }
            }
            ReminderScheduler.syncSchedules(getApplication(), updated)
        }
    }

    fun setPrayerAlarmTone(uri: String, title: String) {
        viewModelScope.launch {
            preferencesRepository.setPrayerAlarmTone(uri, title)
        }
    }

    fun setDailyDateNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDailyDateNotificationEnabled(enabled)
            val updated = preferencesRepository.userPreferencesFlow.first()
            ReminderScheduler.syncSchedules(getApplication(), updated)
        }
    }

    fun setDailyNotificationTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyNotificationTime(hour, minute)
            val updated = preferencesRepository.userPreferencesFlow.first()
            ReminderScheduler.syncSchedules(getApplication(), updated)
        }
    }

    fun setPrayerTrackingReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerTrackingReminderEnabled(enabled)
            val updated = preferencesRepository.userPreferencesFlow.first()
            ReminderScheduler.syncSchedules(getApplication(), updated)
        }
    }

    fun setNotifyShowEnglishDate(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotifyShowEnglishDate(show)
        }
    }

    fun setNotifyShowBengaliDate(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotifyShowBengaliDate(show)
        }
    }

    fun setNotifyShowHijriDate(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotifyShowHijriDate(show)
        }
    }

    fun setNotifyShowWeekday(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotifyShowWeekday(show)
        }
    }

    fun setHijriDayOffset(offset: Int) {
        viewModelScope.launch {
            preferencesRepository.setHijriDayOffset(offset)
            WidgetUpdater.refreshAllWidgets(getApplication())
        }
    }

    fun sendTestNotification(): Boolean {
        return NotificationHelper.showDailyDateNotification(getApplication(), userPreferences.value)
    }

    suspend fun createBackup(
        outputStream: OutputStream,
        password: String? = null
    ): BackupResult {
        return backupManager.createBackup(outputStream, password)
    }

    suspend fun createBackupDirectFile(
        filename: String,
        password: String? = null
    ): Pair<BackupResult, java.io.File?> {
        return backupManager.createBackupDirectFile(filename, password)
    }

    fun getShareBackupIntent(file: java.io.File): android.content.Intent {
        return backupManager.getShareBackupIntent(file)
    }

    suspend fun inspectBackup(
        inputStream: InputStream,
        password: String? = null
    ): RestorePreviewResult {
        return backupManager.inspectAndValidateBackup(inputStream, password)
    }

    suspend fun restoreData(
        payload: SadiBackupPayload,
        strategy: RestoreStrategy
    ): BackupResult {
        return backupManager.restoreData(payload, strategy)
    }

    fun updateCustomProfile(name: String, bio: String, photoPath: String? = null) {
        viewModelScope.launch {
            preferencesRepository.updateCustomProfile(name, bio, photoPath)
        }
    }

    fun setAppLanguage(languageCode: String) {
        val normalized = AppLanguage.fromCode(languageCode).code
        viewModelScope.launch {
            preferencesRepository.setAppLanguage(normalized)
            preferencesRepository.setUseBanglaNumerals(normalized == "bn")
            WidgetUpdater.refreshAllWidgets(getApplication())
        }
    }

    fun updatePrayerLocation(cityName: String, latitude: Double, longitude: Double) {
        viewModelScope.launch {
            preferencesRepository.updatePrayerLocation(cityName, latitude, longitude)
            val updated = preferencesRepository.userPreferencesFlow.first()
            if (updated.prayerTimeAlertEnabled || updated.prayerAlarmEnabled) {
                ReminderScheduler.syncSchedules(getApplication(), updated)
            }
        }
    }

    fun setAutoLocationEnabled(
        enabled: Boolean,
        context: Context = getApplication(),
        onResult: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            preferencesRepository.setAutoLocationEnabled(enabled)
            if (enabled) {
                val resolved = fetchAndSaveDeviceLocation(context)
                onResult?.invoke(resolved)
            } else {
                onResult?.invoke(true)
            }
        }
    }

    fun refreshDeviceLocation(
        context: Context = getApplication(),
        onResult: ((Boolean) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val resolved = fetchAndSaveDeviceLocation(context)
            onResult?.invoke(resolved)
        }
    }

    fun syncAutoLocationIfPermitted(context: Context = getApplication()) {
        viewModelScope.launch {
            val prefs = userPreferences.value
            if (prefs.autoLocationEnabled && LocationHelper.hasLocationPermission(context)) {
                fetchAndSaveDeviceLocation(context)
            }
        }
    }

    private suspend fun fetchAndSaveDeviceLocation(context: Context): Boolean {
        _isFetchingLocation.value = true
        return try {
            val resolved = LocationHelper.resolveCurrentLocation(context)
            if (resolved != null) {
                preferencesRepository.updatePrayerLocation(
                    cityName = resolved.cityName,
                    latitude = resolved.latitude,
                    longitude = resolved.longitude
                )
                val updated = preferencesRepository.userPreferencesFlow.first()
                if (updated.prayerTimeAlertEnabled || updated.prayerAlarmEnabled) {
                    ReminderScheduler.syncSchedules(getApplication(), updated)
                }
                true
            } else {
                false
            }
        } finally {
            _isFetchingLocation.value = false
        }
    }

    fun setUseHanafiAsr(useHanafi: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUseHanafiAsr(useHanafi)
            val updated = preferencesRepository.userPreferencesFlow.first()
            if (updated.prayerTimeAlertEnabled || updated.prayerAlarmEnabled) {
                ReminderScheduler.syncSchedules(getApplication(), updated)
            }
        }
    }

    fun toggleBookmark(itemId: String) {
        viewModelScope.launch {
            preferencesRepository.toggleBookmark(itemId)
        }
    }

    fun togglePracticeItem(todayIso: String, practiceId: String) {
        viewModelScope.launch {
            preferencesRepository.togglePracticeItem(todayIso, practiceId)
        }
    }
}
