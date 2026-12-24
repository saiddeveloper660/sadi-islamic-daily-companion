package com.example.data.preferences

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sadi_user_preferences")

@Immutable
data class UserPreferences(
    val useBanglaNumerals: Boolean = true,
    val appLanguage: String = "bn", // "bn" or "en"
    val isAppLockEnabled: Boolean = false,
    val pinSalt: String = "",
    val pinHash: String = "",
    val isBiometricEnabled: Boolean = true,
    val autoLockTimeoutMinutes: Int = 0, // 0 = Immediately
    val lockOnBackground: Boolean = true,
    val securityQuestionCategory: Int = 1,
    val securityAnswerSalt: String = "",
    val securityAnswerHash: String = "",
    val vibrationEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val activeDhikrName: String = "সুবহানাল্লাহ",
    val activeDhikrArabic: String = "سُبْحَانَ اللَّهِ",
    val activeDhikrCount: Int = 0,
    val activeDhikrTarget: Int = 33,
    val lastBackupTimestamp: Long = 0L,
    val lastBackupUri: String = "",
    val lastBackupSizeFormatted: String = "",
    val appTheme: String = "EMERALD", // EMERALD, MIDNIGHT_BLUE, AMBER_GOLD, OLIVE_SAGE, CALM_VIOLET
    val darkModeOption: String = "SYSTEM", // SYSTEM, LIGHT, DARK
    // Notification & Calendar Preferences
    val notificationsEnabled: Boolean = false,
    val dailyDateNotificationEnabled: Boolean = true,
    val dailyNotificationHour: Int = 7,
    val dailyNotificationMinute: Int = 0,
    val prayerTrackingReminderEnabled: Boolean = false,
    val notifyShowEnglishDate: Boolean = true,
    val notifyShowBengaliDate: Boolean = true,
    val notifyShowHijriDate: Boolean = true,
    val notifyShowWeekday: Boolean = true,
    val hijriDayOffset: Int = 0, // -2 to +2 days for moon sighting adjustment
    val prayerTimeAlertEnabled: Boolean = false,
    val prayerAlarmEnabled: Boolean = false,
    val prayerAlarmToneUri: String = "",
    val prayerAlarmToneTitle: String = "",
    // Custom Profile Header (Name, Bio, Local Photo)
    val customProfileName: String = "",
    val customProfileBio: String = "",
    val customProfilePhotoPath: String = "",
    // Prayer Location & Mazhab Preferences
    val autoLocationEnabled: Boolean = false,
    val selectedCityName: String = "ঢাকা, বাংলাদেশ",
    val latitude: Double = 23.8103,
    val longitude: Double = 90.4125,
    val useHanafiAsr: Boolean = true,
    // Bookmarks & Practice Tracker
    val bookmarkedItemIds: Set<String> = emptySet(),
    val practiceTrackerDate: String = "",
    val completedPracticeIds: Set<String> = emptySet()
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val USE_BANGLA_NUMERALS = booleanPreferencesKey("use_bangla_numerals")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK_TIMEOUT_MINUTES = intPreferencesKey("auto_lock_timeout_minutes")
        val LOCK_ON_BACKGROUND = booleanPreferencesKey("lock_on_background")
        val SECURITY_QUESTION_CATEGORY = intPreferencesKey("security_question_category")
        val SECURITY_ANSWER_SALT = stringPreferencesKey("security_answer_salt")
        val SECURITY_ANSWER_HASH = stringPreferencesKey("security_answer_hash")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val ACTIVE_DHIKR_NAME = stringPreferencesKey("active_dhikr_name")
        val ACTIVE_DHIKR_ARABIC = stringPreferencesKey("active_dhikr_arabic")
        val ACTIVE_DHIKR_COUNT = intPreferencesKey("active_dhikr_count")
        val ACTIVE_DHIKR_TARGET = intPreferencesKey("active_dhikr_target")
        val LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")
        val LAST_BACKUP_URI = stringPreferencesKey("last_backup_uri")
        val LAST_BACKUP_SIZE_FORMATTED = stringPreferencesKey("last_backup_size_formatted")
        val APP_THEME = stringPreferencesKey("app_theme")
        val DARK_MODE_OPTION = stringPreferencesKey("dark_mode_option")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DAILY_DATE_NOTIFICATION_ENABLED = booleanPreferencesKey("daily_date_notification_enabled")
        val DAILY_NOTIFICATION_HOUR = intPreferencesKey("daily_notification_hour")
        val DAILY_NOTIFICATION_MINUTE = intPreferencesKey("daily_notification_minute")
        val PRAYER_TRACKING_REMINDER_ENABLED = booleanPreferencesKey("prayer_tracking_reminder_enabled")
        val NOTIFY_SHOW_ENGLISH_DATE = booleanPreferencesKey("notify_show_english_date")
        val NOTIFY_SHOW_BENGALI_DATE = booleanPreferencesKey("notify_show_bengali_date")
        val NOTIFY_SHOW_HIJRI_DATE = booleanPreferencesKey("notify_show_hijri_date")
        val NOTIFY_SHOW_WEEKDAY = booleanPreferencesKey("notify_show_weekday")
        val HIJRI_DAY_OFFSET = intPreferencesKey("hijri_day_offset")
        val PRAYER_TIME_ALERT_ENABLED = booleanPreferencesKey("prayer_time_alert_enabled")
        val PRAYER_ALARM_ENABLED = booleanPreferencesKey("prayer_alarm_enabled")
        val PRAYER_ALARM_TONE_URI = stringPreferencesKey("prayer_alarm_tone_uri")
        val PRAYER_ALARM_TONE_TITLE = stringPreferencesKey("prayer_alarm_tone_title")
        val CUSTOM_PROFILE_NAME = stringPreferencesKey("custom_profile_name")
        val CUSTOM_PROFILE_BIO = stringPreferencesKey("custom_profile_bio")
        val CUSTOM_PROFILE_PHOTO_PATH = stringPreferencesKey("custom_profile_photo_path")
        val AUTO_LOCATION_ENABLED = booleanPreferencesKey("auto_location_enabled")
        val SELECTED_CITY_NAME = stringPreferencesKey("selected_city_name")
        val LATITUDE = doublePreferencesKey("prayer_latitude")
        val LONGITUDE = doublePreferencesKey("prayer_longitude")
        val USE_HANAFI_ASR = booleanPreferencesKey("use_hanafi_asr")
        val BOOKMARKED_ITEM_IDS = stringSetPreferencesKey("bookmarked_item_ids")
        val PRACTICE_TRACKER_DATE = stringPreferencesKey("practice_tracker_date")
        val COMPLETED_PRACTICE_IDS = stringSetPreferencesKey("completed_practice_ids")
    }

    val userPreferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            useBanglaNumerals = prefs[Keys.USE_BANGLA_NUMERALS] ?: true,
            appLanguage = prefs[Keys.APP_LANGUAGE] ?: "bn",
            isAppLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            isBiometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: true,
            autoLockTimeoutMinutes = prefs[Keys.AUTO_LOCK_TIMEOUT_MINUTES] ?: 0,
            lockOnBackground = prefs[Keys.LOCK_ON_BACKGROUND] ?: true,
            securityQuestionCategory = prefs[Keys.SECURITY_QUESTION_CATEGORY] ?: 1,
            securityAnswerSalt = prefs[Keys.SECURITY_ANSWER_SALT] ?: "",
            securityAnswerHash = prefs[Keys.SECURITY_ANSWER_HASH] ?: "",
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: false,
            activeDhikrName = prefs[Keys.ACTIVE_DHIKR_NAME] ?: "সুবহানাল্লাহ",
            activeDhikrArabic = prefs[Keys.ACTIVE_DHIKR_ARABIC] ?: "سُبْحَانَ اللَّهِ",
            activeDhikrCount = prefs[Keys.ACTIVE_DHIKR_COUNT] ?: 0,
            activeDhikrTarget = prefs[Keys.ACTIVE_DHIKR_TARGET] ?: 33,
            lastBackupTimestamp = prefs[Keys.LAST_BACKUP_TIMESTAMP] ?: 0L,
            lastBackupUri = prefs[Keys.LAST_BACKUP_URI] ?: "",
            lastBackupSizeFormatted = prefs[Keys.LAST_BACKUP_SIZE_FORMATTED] ?: "",
            appTheme = prefs[Keys.APP_THEME] ?: "EMERALD",
            darkModeOption = prefs[Keys.DARK_MODE_OPTION] ?: "SYSTEM",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            dailyDateNotificationEnabled = prefs[Keys.DAILY_DATE_NOTIFICATION_ENABLED] ?: true,
            dailyNotificationHour = prefs[Keys.DAILY_NOTIFICATION_HOUR] ?: 7,
            dailyNotificationMinute = prefs[Keys.DAILY_NOTIFICATION_MINUTE] ?: 0,
            prayerTrackingReminderEnabled = prefs[Keys.PRAYER_TRACKING_REMINDER_ENABLED] ?: false,
            notifyShowEnglishDate = prefs[Keys.NOTIFY_SHOW_ENGLISH_DATE] ?: true,
            notifyShowBengaliDate = prefs[Keys.NOTIFY_SHOW_BENGALI_DATE] ?: true,
            notifyShowHijriDate = prefs[Keys.NOTIFY_SHOW_HIJRI_DATE] ?: true,
            notifyShowWeekday = prefs[Keys.NOTIFY_SHOW_WEEKDAY] ?: true,
            hijriDayOffset = (prefs[Keys.HIJRI_DAY_OFFSET] ?: 0).coerceIn(-2, 2),
            prayerTimeAlertEnabled = prefs[Keys.PRAYER_TIME_ALERT_ENABLED] ?: false,
            prayerAlarmEnabled = prefs[Keys.PRAYER_ALARM_ENABLED] ?: false,
            prayerAlarmToneUri = prefs[Keys.PRAYER_ALARM_TONE_URI] ?: "",
            prayerAlarmToneTitle = prefs[Keys.PRAYER_ALARM_TONE_TITLE] ?: "",
            customProfileName = prefs[Keys.CUSTOM_PROFILE_NAME] ?: "",
            customProfileBio = prefs[Keys.CUSTOM_PROFILE_BIO] ?: "",
            customProfilePhotoPath = prefs[Keys.CUSTOM_PROFILE_PHOTO_PATH] ?: "",
            autoLocationEnabled = prefs[Keys.AUTO_LOCATION_ENABLED] ?: false,
            selectedCityName = prefs[Keys.SELECTED_CITY_NAME] ?: "ঢাকা, বাংলাদেশ",
            latitude = prefs[Keys.LATITUDE] ?: 23.8103,
            longitude = prefs[Keys.LONGITUDE] ?: 90.4125,
            useHanafiAsr = prefs[Keys.USE_HANAFI_ASR] ?: true,
            bookmarkedItemIds = prefs[Keys.BOOKMARKED_ITEM_IDS] ?: emptySet(),
            practiceTrackerDate = prefs[Keys.PRACTICE_TRACKER_DATE] ?: "",
            completedPracticeIds = prefs[Keys.COMPLETED_PRACTICE_IDS] ?: emptySet()
        )
    }

    suspend fun setAppTheme(theme: String) {
        context.dataStore.edit { it[Keys.APP_THEME] = theme }
    }

    suspend fun setDarkModeOption(option: String) {
        context.dataStore.edit { it[Keys.DARK_MODE_OPTION] = option }
    }

    suspend fun setUseBanglaNumerals(enabled: Boolean) {
        context.dataStore.edit { it[Keys.USE_BANGLA_NUMERALS] = enabled }
    }

    suspend fun setAppLanguage(languageCode: String) {
        context.dataStore.edit { it[Keys.APP_LANGUAGE] = languageCode }
    }

    suspend fun setAppLock(
        enabled: Boolean,
        pinHash: String = "",
        pinSalt: String = "",
        questionCategory: Int? = null,
        answerHash: String? = null,
        answerSalt: String? = null
    ) {
        context.dataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = enabled
            if (pinHash.isNotEmpty()) it[Keys.PIN_HASH] = pinHash
            if (pinSalt.isNotEmpty()) it[Keys.PIN_SALT] = pinSalt
            if (questionCategory != null) it[Keys.SECURITY_QUESTION_CATEGORY] = questionCategory
            if (answerHash != null) it[Keys.SECURITY_ANSWER_HASH] = answerHash
            if (answerSalt != null) it[Keys.SECURITY_ANSWER_SALT] = answerSalt
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setAutoLockTimeoutMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.AUTO_LOCK_TIMEOUT_MINUTES] = minutes }
    }

    suspend fun setLockOnBackground(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOCK_ON_BACKGROUND] = enabled }
    }

    suspend fun setSecurityQuestion(category: Int, answerHash: String, answerSalt: String) {
        context.dataStore.edit {
            it[Keys.SECURITY_QUESTION_CATEGORY] = category
            it[Keys.SECURITY_ANSWER_HASH] = answerHash
            it[Keys.SECURITY_ANSWER_SALT] = answerSalt
        }
    }

    suspend fun updateLastBackupInfo(timestamp: Long, uri: String, sizeFormatted: String) {
        context.dataStore.edit {
            it[Keys.LAST_BACKUP_TIMESTAMP] = timestamp
            it[Keys.LAST_BACKUP_URI] = uri
            it[Keys.LAST_BACKUP_SIZE_FORMATTED] = sizeFormatted
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun saveActiveTasbih(name: String, arabic: String, count: Int, target: Int) {
        context.dataStore.edit {
            it[Keys.ACTIVE_DHIKR_NAME] = name
            it[Keys.ACTIVE_DHIKR_ARABIC] = arabic
            it[Keys.ACTIVE_DHIKR_COUNT] = count
            it[Keys.ACTIVE_DHIKR_TARGET] = target
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDailyDateNotificationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_DATE_NOTIFICATION_ENABLED] = enabled }
    }

    suspend fun setDailyNotificationTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.DAILY_NOTIFICATION_HOUR] = hour.coerceIn(0, 23)
            it[Keys.DAILY_NOTIFICATION_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setPrayerTrackingReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRAYER_TRACKING_REMINDER_ENABLED] = enabled }
    }

    suspend fun setNotifyShowEnglishDate(show: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_SHOW_ENGLISH_DATE] = show }
    }

    suspend fun setNotifyShowBengaliDate(show: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_SHOW_BENGALI_DATE] = show }
    }

    suspend fun setNotifyShowHijriDate(show: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_SHOW_HIJRI_DATE] = show }
    }

    suspend fun setNotifyShowWeekday(show: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFY_SHOW_WEEKDAY] = show }
    }

    suspend fun setHijriDayOffset(offset: Int) {
        context.dataStore.edit { it[Keys.HIJRI_DAY_OFFSET] = offset.coerceIn(-2, 2) }
    }

    suspend fun setPrayerTimeAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRAYER_TIME_ALERT_ENABLED] = enabled }
    }

    suspend fun setPrayerAlarmEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PRAYER_ALARM_ENABLED] = enabled }
    }

    suspend fun setPrayerAlarmTone(uri: String, title: String) {
        context.dataStore.edit {
            it[Keys.PRAYER_ALARM_TONE_URI] = uri
            it[Keys.PRAYER_ALARM_TONE_TITLE] = title
        }
    }

    suspend fun updateCustomProfile(name: String, bio: String, photoPath: String? = null) {
        context.dataStore.edit {
            it[Keys.CUSTOM_PROFILE_NAME] = name.trim()
            it[Keys.CUSTOM_PROFILE_BIO] = bio.trim()
            if (photoPath != null) {
                it[Keys.CUSTOM_PROFILE_PHOTO_PATH] = photoPath
            }
        }
    }

    suspend fun setAutoLocationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_LOCATION_ENABLED] = enabled }
    }

    suspend fun updatePrayerLocation(cityName: String, latitude: Double, longitude: Double) {
        context.dataStore.edit {
            it[Keys.SELECTED_CITY_NAME] = cityName
            it[Keys.LATITUDE] = latitude
            it[Keys.LONGITUDE] = longitude
        }
    }

    suspend fun setUseHanafiAsr(useHanafi: Boolean) {
        context.dataStore.edit { it[Keys.USE_HANAFI_ASR] = useHanafi }
    }

    suspend fun toggleBookmark(itemId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.BOOKMARKED_ITEM_IDS] ?: emptySet()
            prefs[Keys.BOOKMARKED_ITEM_IDS] = if (itemId in current) {
                current - itemId
            } else {
                current + itemId
            }
        }
    }

    suspend fun togglePracticeItem(todayIso: String, practiceId: String) {
        context.dataStore.edit { prefs ->
            val storedDate = prefs[Keys.PRACTICE_TRACKER_DATE] ?: ""
            val current = if (storedDate == todayIso) {
                prefs[Keys.COMPLETED_PRACTICE_IDS] ?: emptySet()
            } else {
                emptySet()
            }
            prefs[Keys.PRACTICE_TRACKER_DATE] = todayIso
            prefs[Keys.COMPLETED_PRACTICE_IDS] = if (practiceId in current) {
                current - practiceId
            } else {
                current + practiceId
            }
        }
    }
}
